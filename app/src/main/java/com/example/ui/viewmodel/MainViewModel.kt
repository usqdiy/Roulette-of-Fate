package com.example.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.FateRouletteDatabase
import com.example.data.repository.GameRepository
import com.example.domain.GameRules
import com.example.domain.SpinEngine
import com.example.domain.SpinInput
import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Penalty
import com.example.domain.model.Player
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.RoundRecord
import com.example.domain.model.ScreenCorner
import com.example.domain.model.SliceType
import com.example.domain.model.SpinMode
import com.example.util.ArcadeFeedback
import com.example.util.DefaultData
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class SetupFlowMode { NEW_GAME, EDIT_PLAYERS, EDIT_SLICES, EDIT_PENALTIES }

enum class GamePhase { IDLE, SPINNING_WHEEL, DRAWING_NAME, RESULT_READY }

/** [id]는 목록에서 줄을 구분하는 값, [playerId]는 지금 게임에 있는 사람이면 그 사람의 id */
data class PlayerDraft(val seatIndex: Int, val name: String, val colorHex: Long, val id: Long, val playerId: Long = 0L)

data class SpinGameState(
    val phase: GamePhase = GamePhase.IDLE,
    val wheelStartRotationDeg: Float = 0f,
    val wheelTargetRotationDeg: Float = 0f,
    val wheelAnimationDurationMs: Int = 4900,
    val spinSequenceToken: Int = 0,
    val round: ActiveRound? = null,
    val drawDisplayName: String = "",
    val confettiToken: Int = 0,
    val showTargetPicker: Boolean = false,
    val userNotice: String? = null
) {
    val isBusy: Boolean
        get() = phase == GamePhase.SPINNING_WHEEL || phase == GamePhase.DRAWING_NAME
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(FateRouletteDatabase.getInstance(application))
    private val spinEngine = SpinEngine()
    private val feedback = ArcadeFeedback(application)

    val players: StateFlow<List<Player>> = repository.players.eager(emptyList())
    val slices: StateFlow<List<RouletteSlice>> = repository.slices.eager(emptyList())
    /** 직접 저장한 세트와 지우지 않은 기본 세트 */
    val sets: StateFlow<List<RouletteSet>> = combine(repository.savedSets, repository.settings) { saved, s ->
        saved + DefaultData.builtInSets.filter { it.id !in s.hiddenSetIds }
    }.eager(DefaultData.builtInSets)
    val roundRecords: StateFlow<List<RoundRecord>> = repository.roundRecords.eager(emptyList())
    val settings: StateFlow<AppSettings> = repository.settings.eager(AppSettings())

    /** 종료 조건을 채웠고 아직 "계속하기"를 고르지 않은 상태 */
    val gameFinished: StateFlow<Boolean> =
        combine(repository.players, repository.roundRecords, repository.settings) { p, r, s ->
            !s.endDismissed && GameRules.isEndReached(s, p, r.size)
        }.eager(false)

    private val _openAward = Channel<Unit>(Channel.CONFLATED)
    val openAward: Flow<Unit> = _openAward.receiveAsFlow()

    private val _setupFlowMode = MutableStateFlow(SetupFlowMode.NEW_GAME)
    val setupFlowMode: StateFlow<SetupFlowMode> = _setupFlowMode.asStateFlow()

    private val _playerDrafts = MutableStateFlow(initialPlayerDrafts(4))
    val playerDrafts: StateFlow<List<PlayerDraft>> = _playerDrafts.asStateFlow()

    private val _sliceDrafts = MutableStateFlow(DefaultData.defaultSlices())
    val sliceDrafts: StateFlow<List<RouletteSlice>> = _sliceDrafts.asStateFlow()

    private val _penaltyDrafts = MutableStateFlow(DefaultData.penalties)
    val penaltyDrafts: StateFlow<List<Penalty>> = _penaltyDrafts.asStateFlow()
    private val penalties: StateFlow<List<Penalty>> = repository.penalties.eager(DefaultData.penalties)

    private val _gameState = MutableStateFlow(SpinGameState())
    val gameState: StateFlow<SpinGameState> = _gameState.asStateFlow()

    /** 저장 작업이 끝나기 전에 같은 버튼이 다시 눌리는 것을 막는다. */
    private var working = true

    init {
        // 앱이 꺼지기 전에 끝내지 못한 라운드가 있으면 결과 카드부터 이어간다.
        viewModelScope.launch {
            repository.activeRound()?.let { round ->
                _gameState.value = SpinGameState(
                    phase = GamePhase.RESULT_READY,
                    wheelStartRotationDeg = round.stopAngle,
                    wheelTargetRotationDeg = round.stopAngle,
                    round = round
                )
            }
            working = false
        }
    }

    private fun <T> Flow<T>.eager(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    /** 한 번에 하나씩만 실행한다. */
    private fun work(block: suspend () -> Unit) {
        if (working) return
        working = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                working = false
            }
        }
    }

    fun isReduceMotionEnabled(): Boolean = Settings.Global.getFloat(
        getApplication<Application>().contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) <= 0f

    // ---- 편집 중인 목록 ----

    private data class DraftContent(val players: List<String>, val slices: List<RouletteSlice>, val penalties: List<Penalty>)

    private var original: DraftContent? = null

    private fun draftContent() = DraftContent(
        _playerDrafts.value.map { it.name },
        _sliceDrafts.value.map { it.copy(id = 0L) },
        _penaltyDrafts.value.map { it.copy(id = 0L) }
    )

    /** 편집을 시작한 뒤로 달라진 내용이 있는지 */
    fun hasUnsavedChanges(): Boolean = original != null && original != draftContent()

    private fun List<RouletteSlice>.withNewIds() = map { it.copy(id = newDraftId()) }

    private fun beginSetup(mode: SetupFlowMode) {
        _setupFlowMode.value = mode
        // 지난 게임의 이름과 룰렛을 그대로 불러와 다시 입력하지 않게 한다.
        _playerDrafts.value = currentPlayerDrafts(keepAutoNames = mode == SetupFlowMode.EDIT_PLAYERS)
        _sliceDrafts.value = slices.value.ifEmpty { DefaultData.defaultSlices() }.withNewIds()
        _penaltyDrafts.value = penalties.value.map { it.copy(id = newDraftId()) }
        original = draftContent()
    }

    fun beginNewGameSetup() = beginSetup(SetupFlowMode.NEW_GAME)
    fun beginEditPlayersSetup() = beginSetup(SetupFlowMode.EDIT_PLAYERS)
    fun beginEditSlicesSetup() = beginSetup(SetupFlowMode.EDIT_SLICES)
    fun beginEditPenaltiesSetup() = beginSetup(SetupFlowMode.EDIT_PENALTIES)

    // ---- 인원 설정 ----

    /** 진행 중인 게임에서는 자리가 당겨져도 이름이 바뀌지 않도록 자동 이름도 그대로 둔다. */
    private fun currentPlayerDrafts(keepAutoNames: Boolean): List<PlayerDraft> =
        players.value.map { p ->
            val blank = !keepAutoNames && p.name == autoName(p.seatIndex)
            PlayerDraft(p.seatIndex, if (blank) "" else p.name, p.colorHex, newDraftId(), p.id)
        }.ifEmpty { initialPlayerDrafts(4) }

    fun setPlayerCount(targetCount: Int) {
        val count = targetCount.coerceIn(SpinEngine.MIN_PLAYERS, SpinEngine.MAX_PLAYERS)
        _playerDrafts.update { list -> list.take(count) + initialPlayerDrafts(count).drop(list.size) }
    }

    fun updatePlayerDraftName(id: Long, name: String) {
        _playerDrafts.update { list -> list.map { if (it.id == id) it.copy(name = name.take(16)) else it } }
    }

    fun removePlayerDraft(id: Long): List<IndexedValue<PlayerDraft>> {
        if (_playerDrafts.value.size <= SpinEngine.MIN_PLAYERS) return emptyList()
        return _playerDrafts.takeOut { it.id == id }.also { _playerDrafts.update(::reseat) }
    }

    fun restorePlayerDrafts(removed: List<IndexedValue<PlayerDraft>>) =
        _playerDrafts.update { reseat(it.putBack(removed).take(SpinEngine.MAX_PLAYERS)) }

    private fun reseat(list: List<PlayerDraft>) =
        list.mapIndexed { i, d -> d.copy(seatIndex = i, colorHex = DefaultData.playerColorForSeat(i)) }

    private fun autoName(seatIndex: Int) =
        getApplication<Application>().getString(R.string.player_name_placeholder, seatIndex + 1)

    private fun resolvedPlayers(drafts: List<PlayerDraft>): List<Player> = drafts.mapIndexed { i, d ->
        Player(id = d.playerId, seatIndex = i, name = d.name.trim().ifEmpty { autoName(i) }, colorHex = d.colorHex)
    }

    fun findDuplicatePlayerName(drafts: List<PlayerDraft>): String? {
        val seen = mutableSetOf<String>()
        return resolvedPlayers(drafts).firstOrNull { !seen.add(it.name) }?.name
    }

    fun commitPlayerDrafts(onComplete: () -> Unit) {
        val drafts = _playerDrafts.value
        if (findDuplicatePlayerName(drafts) != null) return
        if (_setupFlowMode.value != SetupFlowMode.EDIT_PLAYERS) return onComplete()
        work {
            repository.updatePlayersKeepProgress(resolvedPlayers(drafts))
            onComplete()
        }
    }

    // ---- 룰렛 설정 ----

    fun addSliceDraft(slice: RouletteSlice) = appendSliceDrafts(listOf(slice))

    private fun appendSliceDrafts(added: List<RouletteSlice>) = editSlices { it + added.withNewIds() }

    private fun editSlices(change: (List<RouletteSlice>) -> List<RouletteSlice>) =
        _sliceDrafts.update { DefaultData.reindex(change(it).take(SpinEngine.MAX_SLICES)) }

    fun appendSliceNames(names: List<String>) = appendSliceDrafts(names.map(DefaultData::namedSlice))

    fun updateSliceDraft(index: Int, slice: RouletteSlice) =
        editSlices { list -> list.mapIndexed { i, old -> if (i == index) slice else old } }

    fun moveSliceDraft(from: Int, to: Int) = editSlices { it.moved(from, to) }

    fun moveSliceDraftById(id: Long, targetId: Long) =
        editSlices { list -> list.moved(list.indexOfFirst { it.id == id }, list.indexOfFirst { it.id == targetId }) }

    fun removeSliceDrafts(ids: Set<Long>): List<IndexedValue<RouletteSlice>> =
        _sliceDrafts.takeOut { it.id in ids }.also { editSlices { it } }

    fun restoreSliceDrafts(removed: List<IndexedValue<RouletteSlice>>) = editSlices { it.putBack(removed) }

    /** 고른 칸 바로 아래에 같은 칸을 하나씩 더 넣는다. */
    fun duplicateSliceDrafts(ids: Set<Long>) = editSlices { list ->
        list.flatMap { if (it.id in ids) listOf(it, it.copy(id = newDraftId())) else listOf(it) }
    }

    /** null인 항목은 바꾸지 않는다. */
    fun changeSliceDrafts(ids: Set<Long>, type: SliceType?, score: Int?, coins: Int?) = editSlices { list ->
        list.map {
            if (it.id !in ids) it
            else it.copy(type = type ?: it.type, score = score ?: it.score, coins = coins ?: it.coins)
        }
    }

    /** 불러오기 전의 칸을 돌려주어 실행 취소에 쓴다. */
    fun loadSetIntoDraft(set: RouletteSet): List<RouletteSlice> {
        val before = _sliceDrafts.value
        editSlices { set.slices.withNewIds() }
        return before
    }

    fun replaceSliceDrafts(slices: List<RouletteSlice>) = editSlices { slices }

    // ---- 룰렛 세트 ----

    fun saveDraftAsSet(name: String) {
        val clean = name.trim().take(20)
        if (clean.isEmpty()) return
        viewModelScope.launch { repository.saveSet(clean, _sliceDrafts.value) }
    }

    fun deleteSets(sets: List<RouletteSet>) {
        viewModelScope.launch { repository.deleteSets(sets) }
    }

    fun restoreSets(sets: List<RouletteSet>) {
        viewModelScope.launch { repository.restoreSets(sets) }
    }

    fun renameSet(set: RouletteSet, name: String) {
        viewModelScope.launch { repository.renameSet(set, name.trim().take(20)) }
    }

    /** 게임 화면에서 룰렛만 바로 바꾼다. 점수와 코인은 그대로 둔다. */
    fun applySetToGame(set: RouletteSet) {
        if (_gameState.value.phase != GamePhase.IDLE) return
        work {
            repository.updateSlices(DefaultData.reindex(set.slices))
            notice(R.string.sets_applied, set.name)
        }
    }

    fun saveEditedSlices(onComplete: () -> Unit) {
        if (!isPlayable(_sliceDrafts.value)) return
        work {
            repository.updateSlices(_sliceDrafts.value)
            onComplete()
        }
    }

    // ---- 벌칙 ----

    fun appendPenalties(names: List<String>) =
        _penaltyDrafts.update { list -> list + names.map { Penalty(it, id = newDraftId()) } }

    fun updatePenalty(id: Long, penalty: Penalty) =
        _penaltyDrafts.update { list -> list.map { if (it.id == id) penalty else it } }

    fun movePenaltyById(id: Long, targetId: Long) = _penaltyDrafts.update { list ->
        list.moved(list.indexOfFirst { it.id == id }, list.indexOfFirst { it.id == targetId })
    }

    fun removePenalties(ids: Set<Long>): List<IndexedValue<Penalty>> = _penaltyDrafts.takeOut { it.id in ids }

    fun restorePenalties(removed: List<IndexedValue<Penalty>>) = _penaltyDrafts.update { it.putBack(removed) }

    /** 새 게임이면 여기서 시작하고, 편집 중이면 벌칙만 저장한다. */
    fun savePenalties(onComplete: () -> Unit) = work {
        // 거부했을 때 쓸 벌칙이 하나는 있어야 한다.
        if (_penaltyDrafts.value.isEmpty()) return@work
        repository.updatePenalties(_penaltyDrafts.value)
        if (_setupFlowMode.value == SetupFlowMode.NEW_GAME) {
            repository.startNewGame(resolvedPlayers(_playerDrafts.value), _sliceDrafts.value)
            resetRoundState()
        }
        onComplete()
    }

    // ---- 모서리 입력 ----

    private class CornerPress(var held: Boolean, var downAt: Long)

    private val cornerPresses = mutableMapOf<ScreenCorner, CornerPress>()

    fun onCornerDown(corner: ScreenCorner) {
        if (_gameState.value.phase != GamePhase.IDLE) return
        cornerPresses[corner] = CornerPress(held = true, downAt = SystemClock.elapsedRealtime())
    }

    fun onCornerUp(corner: ScreenCorner) {
        cornerPresses[corner]?.held = false
    }

    /** 한 라운드에만 쓰고 바로 지운다. 다음 라운드에 쓰려면 다시 눌러야 한다. */
    private fun consumeSpinMode(s: AppSettings): SpinMode {
        val now = SystemClock.elapsedRealtime()
        fun armed(corner: ScreenCorner): Boolean {
            val press = cornerPresses[corner] ?: return false
            return press.held || (!s.holdOnly && now - press.downAt <= 2000L)
        }
        val mode = when {
            armed(s.trickCorner) -> SpinMode.TRICK
            armed(s.dealerCorner) -> SpinMode.DEALER
            else -> SpinMode.NORMAL
        }
        cornerPresses.clear()
        return mode
    }

    // ---- 룰렛 진행 ----

    fun startSpin() {
        if (_gameState.value.phase != GamePhase.IDLE || working) return
        val mode = consumeSpinMode(settings.value)
        work {
            val round = decideRound(mode, emptySet(), avoidRespin = false) ?: return@work
            repository.beginRound(round)
            animate(round)
        }
    }

    /** "한 번 더" 칸에서 같은 라운드를 이어서 다시 돌린다. */
    fun respin() {
        val round = readyRound() ?: return
        if (round.slice.type != SliceType.RESPIN) return
        work {
            val next = decideRound(round.mode, round.excludedIds, avoidRespin = true) ?: return@work
            repository.beginRound(next)
            animate(next)
        }
    }

    /** 결과를 먼저 정한다. 화면은 이 결과에 맞춰 멈추기만 한다. */
    private suspend fun decideRound(mode: SpinMode, excluded: Set<Long>, avoidRespin: Boolean): ActiveRound? {
        val everyone = repository.playersOnce()
        val active = everyone.filter { !it.resting }
        val wheel = repository.slicesOnce()
        if (active.size < SpinEngine.MIN_PLAYERS || wheel.size < SpinEngine.MIN_SLICES) return null
        val s = repository.settingsOnce()
        val result = spinEngine.spin(
            SpinInput(
                players = active,
                slices = wheel,
                mode = mode,
                protectedPlayerId = everyone.firstOrNull { it.seatIndex == s.dealerSeat }?.id,
                trickTargetPlayerId = everyone.firstOrNull { it.seatIndex == s.trickSeat }?.id,
                excludedPlayerIds = excluded,
                avoidRespin = avoidRespin,
                currentRotationDegrees = restingRotation()
            )
        )
        return ActiveRound(
            slice = wheel[result.sliceIndex],
            winnerIds = result.winnerPlayerIds,
            mode = mode,
            excludedIds = excluded,
            stopAngle = result.targetStopAngleDegrees
        )
    }

    /** 각도가 계속 커져 정밀도가 떨어지지 않도록 한 바퀴 안의 값으로 줄인다. */
    private fun restingRotation(): Double =
        SpinEngine.normalizeDegrees(_gameState.value.wheelTargetRotationDeg.toDouble())

    private fun animate(round: ActiveRound) {
        val start = restingRotation().toFloat()
        _gameState.update {
            it.copy(
                phase = GamePhase.SPINNING_WHEEL,
                wheelStartRotationDeg = start,
                wheelTargetRotationDeg = round.stopAngle,
                wheelAnimationDurationMs = if (isReduceMotionEnabled()) 280 else 4900,
                spinSequenceToken = it.spinSequenceToken + 1,
                round = round,
                drawDisplayName = "",
                showTargetPicker = false
            )
        }
    }

    fun onWheelTick() = feedback.tick(settings.value)

    fun onWheelSpinFinished() {
        val state = _gameState.value
        val round = state.round ?: return
        if (state.phase != GamePhase.SPINNING_WHEEL) return

        viewModelScope.launch {
            val everyone = repository.playersOnce()
            val needsDraw = round.slice.type.drawsPeople && round.winnerIds.isNotEmpty()
            if (needsDraw) {
                _gameState.update { it.copy(phase = GamePhase.DRAWING_NAME) }
                cycleNames(everyone.filter { !it.resting }.map { it.name })
                val winners = everyone.filter { it.id in round.winnerIds }.joinToString(" · ") { it.name }
                _gameState.update { it.copy(drawDisplayName = winners) }
                delay(if (isReduceMotionEnabled()) 100L else 450L)
            }
            if (round.winnerIds.isNotEmpty()) feedback.win(settings.value)
            _gameState.update {
                it.copy(
                    phase = GamePhase.RESULT_READY,
                    confettiToken = if (round.winnerIds.isNotEmpty()) it.confettiToken + 1 else it.confettiToken
                )
            }
        }
    }

    /** 참여 중인 모든 이름이 똑같이 지나간다. */
    private suspend fun cycleNames(names: List<String>) {
        val reduced = isReduceMotionEnabled()
        val steps = if (reduced) 4 else 18
        val average = (if (reduced) 350f else 1800f) / steps
        var last = -1
        for (step in 0 until steps) {
            var next = Random.nextInt(names.size)
            if (next == last) next = (next + 1) % names.size
            last = next
            _gameState.update { it.copy(drawDisplayName = names[next]) }
            feedback.tick(settings.value)
            delay((average * (0.55f + 0.9f * step / steps)).toLong())
        }
    }

    private fun readyRound(): ActiveRound? =
        _gameState.value.takeIf { it.phase == GamePhase.RESULT_READY }?.round

    // ---- 결과 카드 ----

    private fun useItem(type: ItemType, change: suspend (ActiveRound) -> ActiveRound?, after: (ActiveRound) -> Unit) {
        val round = readyRound() ?: return
        val userId = round.singleWinnerId ?: return
        work {
            val updated = change(round) ?: return@work
            if (repository.useItem(userId, type, updated)) after(updated) else notice(R.string.notice_not_enough_coins)
        }
    }

    fun usePassItem() = useItem(
        ItemType.PASS,
        change = { round ->
            decideRound(round.mode, round.excludedIds + round.winnerIds, avoidRespin = false)
        },
        after = ::animate
    )

    fun useDoubleItem() = useItem(
        ItemType.DOUBLE,
        change = { round -> round.copy(doubled = true).takeIf { !round.doubled } },
        after = { updated -> _gameState.update { it.copy(round = updated) } }
    )

    fun selectTargetPlayer(targetId: Long) = useItem(
        ItemType.TARGET,
        change = { round -> round.copy(winnerIds = listOf(targetId), victimId = null) },
        after = { updated ->
            _gameState.update {
                it.copy(round = updated, showTargetPicker = false, confettiToken = it.confettiToken + 1)
            }
        }
    )

    fun showTargetPicker(show: Boolean) = _gameState.update { it.copy(showTargetPicker = show) }

    fun selectVictim(playerId: Long) {
        val round = readyRound()?.copy(victimId = playerId) ?: return
        work {
            repository.beginRound(round)
            _gameState.update { it.copy(round = round) }
        }
    }

    /** 거부한 사람은 점수와 코인 대신 벌칙을 받는다. */
    fun refuse(playerIds: Set<Long>) {
        if (readyRound() == null) return
        work {
            val updated = repository.refuse(playerIds) ?: return@work
            _gameState.update { it.copy(round = updated, showTargetPicker = false) }
        }
    }

    fun confirmRound() {
        if (readyRound() == null) return
        work {
            repository.confirmRound()
            resetRoundState()
            val s = repository.settingsOnce()
            val rounds = repository.roundCount()
            if (!s.endDismissed && GameRules.isEndReached(s, repository.playersOnce(), rounds)) {
                _openAward.trySend(Unit)
            }
        }
    }

    private fun resetRoundState() {
        cornerPresses.clear()
        _gameState.update {
            it.copy(phase = GamePhase.IDLE, round = null, drawDisplayName = "", showTargetPicker = false)
        }
    }

    // ---- 상점, 쉬기, 설정, 종료 ----

    fun buyItem(playerId: Long, itemType: ItemType) = work {
        if (!repository.purchaseItem(playerId, itemType)) notice(R.string.notice_not_enough_coins)
    }

    fun setResting(playerId: Long, resting: Boolean) = work {
        if (!repository.setResting(playerId, resting)) notice(R.string.notice_need_two_players)
    }

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.updateSettings(change) }
    }

    fun continueAfterEnd(onComplete: () -> Unit) = work {
        repository.updateSettings { it.copy(endDismissed = true) }
        onComplete()
    }

    fun restartWithSamePlayers(onComplete: () -> Unit) = work {
        repository.restartWithSamePlayers()
        resetRoundState()
        onComplete()
    }

    fun resetEntireGame(onComplete: () -> Unit) = work {
        repository.resetGame()
        resetRoundState()
        onComplete()
    }

    fun consumeNotice() = _gameState.update { it.copy(userNotice = null) }

    private fun notice(@StringRes id: Int, vararg args: Any) =
        _gameState.update { it.copy(userNotice = getApplication<Application>().getString(id, *args)) }

    override fun onCleared() = feedback.release()

    companion object {
        /** "한 번 더"만 있으면 라운드가 끝나지 않으므로 다른 칸이 하나는 있어야 한다. */
        fun isPlayable(slices: List<RouletteSlice>): Boolean =
            slices.size >= SpinEngine.MIN_SLICES && slices.any { it.type != SliceType.RESPIN }

        private fun initialPlayerDrafts(count: Int): List<PlayerDraft> =
            List(count) { PlayerDraft(it, "", DefaultData.playerColorForSeat(it), newDraftId()) }

        private var lastDraftId = 0L

        private fun newDraftId(): Long = ++lastDraftId

        private fun <T> List<T>.moved(from: Int, to: Int): List<T> =
            if (from !in indices || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }

        /** 조건에 맞는 항목을 빼내고, 원래 자리와 함께 돌려준다. */
        private fun <T> MutableStateFlow<List<T>>.takeOut(matches: (T) -> Boolean): List<IndexedValue<T>> {
            val removed = value.withIndex().filter { matches(it.value) }
            value = value.filterNot(matches)
            return removed
        }

        private fun <T> List<T>.putBack(removed: List<IndexedValue<T>>): List<T> = toMutableList().apply {
            removed.forEach { add(it.index.coerceAtMost(size), it.value) }
        }
    }
}
