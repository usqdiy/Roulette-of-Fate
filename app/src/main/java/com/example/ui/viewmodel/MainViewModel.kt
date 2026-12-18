package com.example.ui.viewmodel

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FateRouletteDatabase
import com.example.data.repository.GameRepository
import com.example.domain.SpinEngine
import com.example.domain.SpinInput
import com.example.domain.SpinResult
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.RoundRecord
import com.example.domain.model.SpinMode
import com.example.util.ArcadeFeedback
import com.example.util.DefaultData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SetupFlowMode {
    NEW_GAME,
    EDIT_PLAYERS,
    EDIT_SLICES
}

enum class GamePhase {
    IDLE,
    SPINNING_WHEEL,
    DRAWING_NAME,
    RESULT_READY,
    ROUND_ENDED_NO_WINNER
}

data class PlayerDraft(
    val seatIndex: Int,
    val name: String,
    val colorHex: Long
)

data class SpinGameState(
    val phase: GamePhase = GamePhase.IDLE,
    val wheelTargetRotationDeg: Float = 0f,
    val wheelStartRotationDeg: Float = 0f,
    val wheelAnimationDurationMs: Int = 5000,
    val spinSequenceToken: Int = 0,
    val selectedSlice: RouletteSlice? = null,
    val currentWinnerId: Long? = null,
    val drawDisplayName: String = "",
    val doubledThisRound: Boolean = false,
    val confettiToken: Int = 0,
    val showTargetPicker: Boolean = false,
    val userNotice: String? = null
) {
    val isBusy: Boolean
        get() = phase == GamePhase.SPINNING_WHEEL || phase == GamePhase.DRAWING_NAME
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = FateRouletteDatabase.getInstance(application)
    private val repository = GameRepository(database.dao())
    private val spinEngine = SpinEngine()
    val feedback = ArcadeFeedback(application)

    val players: StateFlow<List<Player>> = repository.players
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val slices: StateFlow<List<RouletteSlice>> = repository.slices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roundRecords: StateFlow<List<RoundRecord>> = repository.roundRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _setupFlowMode = MutableStateFlow(SetupFlowMode.NEW_GAME)
    val setupFlowMode: StateFlow<SetupFlowMode> = _setupFlowMode.asStateFlow()

    private val _playerDrafts = MutableStateFlow<List<PlayerDraft>>(initialPlayerDrafts(4))
    val playerDrafts: StateFlow<List<PlayerDraft>> = _playerDrafts.asStateFlow()

    private val _sliceDrafts = MutableStateFlow<List<RouletteSlice>>(DefaultData.defaultSlices())
    val sliceDrafts: StateFlow<List<RouletteSlice>> = _sliceDrafts.asStateFlow()

    private val _gameState = MutableStateFlow(SpinGameState())
    val gameState: StateFlow<SpinGameState> = _gameState.asStateFlow()

    // Volatile, per-round hidden trigger state — never persisted, never exposed to UI or records.
    private var leftCornerPressed = false
    private var rightCornerPressed = false
    private var leftCornerLastDownMs = 0L
    private var rightCornerLastDownMs = 0L
    private var leftCornerConsumed = false
    private var rightCornerConsumed = false

    private var activeRoundMode: SpinMode = SpinMode.NORMAL
    private var excludedPlayerIdsForRound: Set<Long> = emptySet()
    private var lastWheelRotationDeg: Float = 0f
    private var pendingSpinResult: SpinResult? = null

    fun isReduceMotionEnabled(): Boolean {
        return try {
            val scale = Settings.Global.getFloat(
                getApplication<Application>().contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0f
        } catch (_: Throwable) {
            false
        }
    }

    // ---- Setup flow ----

    fun beginNewGameSetup() {
        _setupFlowMode.value = SetupFlowMode.NEW_GAME
        _playerDrafts.value = initialPlayerDrafts(4)
        _sliceDrafts.value = DefaultData.defaultSlices()
    }

    fun beginEditPlayersSetup() {
        _setupFlowMode.value = SetupFlowMode.EDIT_PLAYERS
        val current = players.value
        _playerDrafts.value = if (current.isNotEmpty()) {
            current.mapIndexed { idx, p ->
                PlayerDraft(seatIndex = idx, name = p.name, colorHex = p.colorHex)
            }
        } else {
            initialPlayerDrafts(4)
        }
    }

    fun beginEditSlicesSetup() {
        _setupFlowMode.value = SetupFlowMode.EDIT_SLICES
        val current = slices.value
        _sliceDrafts.value = if (current.isNotEmpty()) current else DefaultData.defaultSlices()
    }

    fun setPlayerCount(targetCount: Int) {
        val clamped = targetCount.coerceIn(SpinEngine.MIN_PLAYERS, SpinEngine.MAX_PLAYERS)
        _playerDrafts.update { list ->
            when {
                clamped > list.size -> {
                    list + (list.size until clamped).map { idx ->
                        PlayerDraft(
                            seatIndex = idx,
                            name = "",
                            colorHex = DefaultData.playerColorForSeat(idx)
                        )
                    }
                }
                clamped < list.size -> list.take(clamped)
                else -> list
            }
        }
    }

    fun updatePlayerDraftName(seatIndex: Int, name: String) {
        val sanitized = name.take(16)
        _playerDrafts.update { list ->
            list.map { if (it.seatIndex == seatIndex) it.copy(name = sanitized) else it }
        }
    }

    fun findDuplicatePlayerName(drafts: List<PlayerDraft>): String? {
        val resolvedNames = drafts.mapIndexed { idx, d ->
            d.name.trim().ifEmpty { "플레이어 ${idx + 1}" }
        }
        val seen = mutableSetOf<String>()
        for (name in resolvedNames) {
            if (!seen.add(name)) return name
        }
        return null
    }

    fun commitPlayerDrafts(onComplete: () -> Unit) {
        val drafts = _playerDrafts.value
        if (findDuplicatePlayerName(drafts) != null) return

        val resolvedPlayers = drafts.mapIndexed { idx, d ->
            Player(
                seatIndex = idx,
                name = d.name.trim().ifEmpty { "플레이어 ${idx + 1}" },
                colorHex = d.colorHex
            )
        }

        if (_setupFlowMode.value == SetupFlowMode.EDIT_PLAYERS) {
            viewModelScope.launch {
                repository.updatePlayersKeepProgress(resolvedPlayers)
                onComplete()
            }
        } else {
            onComplete()
        }
    }

    fun addSliceDraft(label: String, score: Int, coins: Int) {
        _sliceDrafts.update { list ->
            if (list.size >= SpinEngine.MAX_SLICES) return@update list
            val nextIdx = list.size
            list + RouletteSlice(
                orderIndex = nextIdx,
                label = label.trim().take(30),
                score = score.coerceIn(-999, 999),
                coins = coins.coerceIn(0, 999),
                colorHex = DefaultData.sliceColorForIndex(nextIdx)
            )
        }
    }

    fun updateSliceDraft(index: Int, label: String, score: Int, coins: Int) {
        _sliceDrafts.update { list ->
            list.mapIndexed { i, slice ->
                if (i == index) {
                    slice.copy(
                        label = label.trim().take(30),
                        score = score.coerceIn(-999, 999),
                        coins = coins.coerceIn(0, 999)
                    )
                } else slice
            }
        }
    }

    fun removeSliceDraft(index: Int) {
        _sliceDrafts.update { list ->
            if (list.size <= SpinEngine.MIN_SLICES) return@update list
            list.filterIndexed { i, _ -> i != index }.reindexSlices()
        }
    }

    fun moveSliceDraftUp(index: Int) {
        if (index <= 0) return
        _sliceDrafts.update { list ->
            val mutable = list.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index - 1, item)
            mutable.reindexSlices()
        }
    }

    fun moveSliceDraftDown(index: Int) {
        _sliceDrafts.update { list ->
            if (index >= list.lastIndex) return@update list
            val mutable = list.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index + 1, item)
            mutable.reindexSlices()
        }
    }

    fun appendBulkSlices(newSlices: List<RouletteSlice>) {
        if (newSlices.isEmpty()) return
        _sliceDrafts.update { list ->
            val remaining = (SpinEngine.MAX_SLICES - list.size).coerceAtLeast(0)
            (list + newSlices.take(remaining)).reindexSlices()
        }
    }

    fun resetSlicesToDefault() {
        _sliceDrafts.value = DefaultData.defaultSlices()
    }

    fun saveSetupAndStart(onComplete: () -> Unit) {
        val currentSlices = _sliceDrafts.value
        if (currentSlices.size < SpinEngine.MIN_SLICES) return

        viewModelScope.launch {
            if (_setupFlowMode.value == SetupFlowMode.EDIT_SLICES) {
                repository.updateSlices(currentSlices)
            } else {
                val drafts = _playerDrafts.value
                val resolvedPlayers = drafts.mapIndexed { idx, d ->
                    Player(
                        seatIndex = idx,
                        name = d.name.trim().ifEmpty { "플레이어 ${idx + 1}" },
                        colorHex = d.colorHex
                    )
                }
                repository.startNewGame(resolvedPlayers, currentSlices)
                resetRoundTransientState()
            }
            onComplete()
        }
    }

    // ---- Silent corner trigger handlers (zero UI feedback) ----

    fun onLeftCornerDown() {
        leftCornerPressed = true
        leftCornerConsumed = false
        leftCornerLastDownMs = System.currentTimeMillis()
    }

    fun onLeftCornerUp() {
        leftCornerPressed = false
    }

    fun onRightCornerDown() {
        rightCornerPressed = true
        rightCornerConsumed = false
        rightCornerLastDownMs = System.currentTimeMillis()
    }

    fun onRightCornerUp() {
        rightCornerPressed = false
    }

    private fun consumeArmedSpinMode(): SpinMode {
        val now = System.currentTimeMillis()
        val dealerArmed = (!leftCornerConsumed && leftCornerPressed) ||
            (leftCornerLastDownMs > 0L && !leftCornerConsumed && (now - leftCornerLastDownMs) in 0L..2000L)
        val trickArmed = (!rightCornerConsumed && rightCornerPressed) ||
            (rightCornerLastDownMs > 0L && !rightCornerConsumed && (now - rightCornerLastDownMs) in 0L..2000L)

        // Consume immediately so next round automatically reverts to NORMAL
        leftCornerLastDownMs = 0L
        rightCornerLastDownMs = 0L
        if (leftCornerPressed) leftCornerConsumed = true
        if (rightCornerPressed) rightCornerConsumed = true

        return when {
            trickArmed -> SpinMode.TRICK // B takes priority when both detected
            dealerArmed -> SpinMode.DEALER
            else -> SpinMode.NORMAL
        }
    }

    // ---- Game spin flow ----

    fun startSpinFromButton() {
        if (_gameState.value.phase != GamePhase.IDLE) return
        val currentPlayers = players.value
        val currentSlices = slices.value
        if (currentPlayers.isEmpty() || currentSlices.size < SpinEngine.MIN_SLICES) return

        activeRoundMode = consumeArmedSpinMode()
        excludedPlayerIdsForRound = emptySet()
        launchSpin(currentPlayers, currentSlices, resetDouble = true)
    }

    private fun launchSpin(
        currentPlayers: List<Player>,
        currentSlices: List<RouletteSlice>,
        resetDouble: Boolean
    ) {
        val result = spinEngine.spin(
            SpinInput(
                players = currentPlayers,
                slices = currentSlices,
                mode = activeRoundMode,
                trickTargetPlayerId = settings.value.trickTargetPlayerId,
                excludedPlayerIds = excludedPlayerIdsForRound,
                currentRotationDegrees = lastWheelRotationDeg.toDouble()
            )
        )
        pendingSpinResult = result
        val targetSlice = currentSlices[result.sliceIndex]
        val startRot = lastWheelRotationDeg
        val durationMs = if (isReduceMotionEnabled()) 280 else 4900

        _gameState.update { state ->
            state.copy(
                phase = GamePhase.SPINNING_WHEEL,
                wheelStartRotationDeg = startRot,
                wheelTargetRotationDeg = result.targetStopAngleDegrees,
                wheelAnimationDurationMs = durationMs,
                spinSequenceToken = state.spinSequenceToken + 1,
                selectedSlice = targetSlice,
                currentWinnerId = null,
                drawDisplayName = "",
                doubledThisRound = if (resetDouble) false else state.doubledThisRound,
                showTargetPicker = false
            )
        }
    }

    fun onWheelSliceTick() {
        val s = settings.value
        feedback.vibrateTick(s.vibrationEnabled)
        viewModelScope.launch {
            feedback.playSliceTick(s.soundEnabled)
        }
    }

    fun onWheelSpinFinished(finalRotationDeg: Float) {
        if (_gameState.value.phase != GamePhase.SPINNING_WHEEL) return
        lastWheelRotationDeg = finalRotationDeg
        val spinResult = pendingSpinResult ?: return
        val currentPlayers = players.value
        if (currentPlayers.isEmpty()) return

        _gameState.update { it.copy(phase = GamePhase.DRAWING_NAME) }

        viewModelScope.launch {
            val allNames = currentPlayers.map { it.name } // Always cycle ALL names including seat 1
            val reduceMotion = isReduceMotionEnabled()
            val totalDurationMs = if (reduceMotion) 350L else 2000L
            val stepCount = if (reduceMotion) 4 else 18
            val s = settings.value

            for (step in 0 until stepCount) {
                val randomName = allNames[(step + (Math.random() * allNames.size).toInt()) % allNames.size]
                _gameState.update { it.copy(drawDisplayName = randomName) }
                feedback.vibrateTick(s.vibrationEnabled)
                launch { feedback.playDrawTick(s.soundEnabled) }
                // Gradually slow down the name cycling
                val fraction = step.toFloat() / stepCount.toFloat()
                val delayMs = (totalDurationMs / stepCount) * (0.55f + fraction * 0.9f)
                delay(delayMs.toLong().coerceAtLeast(35L))
            }

            val winnerId = spinResult.winnerPlayerId
            if (winnerId == null) {
                _gameState.update {
                    it.copy(
                        phase = GamePhase.ROUND_ENDED_NO_WINNER,
                        currentWinnerId = null,
                        drawDisplayName = ""
                    )
                }
            } else {
                val winnerName = currentPlayers.firstOrNull { it.id == winnerId }?.name.orEmpty()
                feedback.vibrateWin(s.vibrationEnabled)
                launch { feedback.playWinChime(s.soundEnabled) }
                _gameState.update {
                    it.copy(
                        phase = GamePhase.RESULT_READY,
                        currentWinnerId = winnerId,
                        drawDisplayName = winnerName,
                        confettiToken = it.confettiToken + 1
                    )
                }
            }
        }
    }

    // ---- Result card & item actions ----

    fun usePassItem() {
        val state = _gameState.value
        val winnerId = state.currentWinnerId ?: return
        if (state.phase != GamePhase.RESULT_READY) return

        viewModelScope.launch {
            val ok = repository.consumeOrBuyItem(winnerId, ItemType.PASS)
            if (!ok) {
                showNotice("코인이 부족합니다")
                return@launch
            }
            excludedPlayerIdsForRound = excludedPlayerIdsForRound + winnerId
            val currentPlayers = players.value
            val currentSlices = slices.value
            if (currentSlices.size < SpinEngine.MIN_SLICES) return@launch

            // Re-spin using the same activeRoundMode so DEALER continues excluding seat 1
            launchSpin(currentPlayers, currentSlices, resetDouble = true)
        }
    }

    fun openTargetPicker() {
        val state = _gameState.value
        val winnerId = state.currentWinnerId ?: return
        if (state.phase != GamePhase.RESULT_READY) return
        val winner = players.value.firstOrNull { it.id == winnerId } ?: return
        val hasOthers = players.value.any { it.id != winnerId }
        if (!hasOthers) {
            showNotice("지목할 다른 참가자가 없습니다")
            return
        }
        val canAfford = winner.targetCount > 0 || winner.coins >= settings.value.targetPrice
        if (!canAfford) {
            showNotice("코인이 부족합니다")
            return
        }
        _gameState.update { it.copy(showTargetPicker = true) }
    }

    fun dismissTargetPicker() {
        _gameState.update { it.copy(showTargetPicker = false) }
    }

    fun selectTargetPlayer(targetPlayerId: Long) {
        val state = _gameState.value
        val currentWinnerId = state.currentWinnerId ?: return
        if (targetPlayerId == currentWinnerId) return

        viewModelScope.launch {
            val ok = repository.consumeOrBuyItem(currentWinnerId, ItemType.TARGET)
            if (!ok) {
                showNotice("코인이 부족합니다")
                _gameState.update { it.copy(showTargetPicker = false) }
                return@launch
            }
            val newWinner = players.value.firstOrNull { it.id == targetPlayerId }
            _gameState.update {
                it.copy(
                    currentWinnerId = targetPlayerId,
                    drawDisplayName = newWinner?.name.orEmpty(),
                    showTargetPicker = false,
                    confettiToken = it.confettiToken + 1
                )
            }
        }
    }

    fun useDoubleItem() {
        val state = _gameState.value
        val winnerId = state.currentWinnerId ?: return
        if (state.phase != GamePhase.RESULT_READY || state.doubledThisRound) return

        viewModelScope.launch {
            val ok = repository.consumeOrBuyItem(winnerId, ItemType.DOUBLE)
            if (!ok) {
                showNotice("코인이 부족합니다")
                return@launch
            }
            _gameState.update { it.copy(doubledThisRound = true) }
        }
    }

    fun confirmCurrentRound() {
        val state = _gameState.value
        val slice = state.selectedSlice ?: run {
            resetRoundTransientState()
            return
        }
        if (state.phase != GamePhase.RESULT_READY && state.phase != GamePhase.ROUND_ENDED_NO_WINNER) {
            return
        }

        val winnerId = if (state.phase == GamePhase.RESULT_READY) state.currentWinnerId else null
        val finalScore = if (state.doubledThisRound) slice.score * 2 else slice.score
        val finalCoins = slice.coins

        viewModelScope.launch {
            repository.confirmRound(
                winnerPlayerId = winnerId,
                sliceLabel = slice.label,
                finalScore = finalScore,
                finalCoins = finalCoins,
                doubled = state.doubledThisRound
            )
            resetRoundTransientState()
        }
    }

    private fun resetRoundTransientState() {
        activeRoundMode = SpinMode.NORMAL
        excludedPlayerIdsForRound = emptySet()
        pendingSpinResult = null
        _gameState.update {
            it.copy(
                phase = GamePhase.IDLE,
                selectedSlice = null,
                currentWinnerId = null,
                drawDisplayName = "",
                doubledThisRound = false,
                showTargetPicker = false
            )
        }
    }

    // ---- Shop, Settings, Rankings, Hidden Target ----

    fun buyItemForPlayer(playerId: Long, itemType: ItemType, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.purchaseItem(playerId, itemType)
            onResult(ok)
        }
    }

    fun saveSettings(
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        passPrice: Int,
        targetPrice: Int,
        doublePrice: Int
    ) {
        viewModelScope.launch {
            repository.saveSettings(
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                passPrice = passPrice,
                targetPrice = targetPrice,
                doublePrice = doublePrice
            )
        }
    }

    fun setTrickTargetPlayer(playerId: Long?) {
        viewModelScope.launch {
            repository.setTrickTarget(playerId)
        }
    }

    fun resetEntireGame(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.resetGame()
            lastWheelRotationDeg = 0f
            resetRoundTransientState()
            onComplete()
        }
    }

    fun consumeNotice() {
        _gameState.update { it.copy(userNotice = null) }
    }

    private fun showNotice(message: String) {
        _gameState.update { it.copy(userNotice = message) }
    }

    private fun List<RouletteSlice>.reindexSlices(): List<RouletteSlice> =
        mapIndexed { index, slice ->
            slice.copy(
                orderIndex = index,
                colorHex = DefaultData.sliceColorForIndex(index)
            )
        }

    companion object {
        private fun initialPlayerDrafts(count: Int): List<PlayerDraft> =
            (0 until count).map { idx ->
                PlayerDraft(
                    seatIndex = idx,
                    name = "",
                    colorHex = DefaultData.playerColorForSeat(idx)
                )
            }
    }
}
