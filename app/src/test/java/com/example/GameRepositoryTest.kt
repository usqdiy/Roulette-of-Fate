package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FateRouletteDatabase
import com.example.data.repository.GameRepository
import com.example.domain.GameRules
import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Penalty
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.util.DefaultData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class GameRepositoryTest {
    private lateinit var db: FateRouletteDatabase
    private lateinit var repo: GameRepository

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), FateRouletteDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = GameRepository(db)
        repo.startNewGame(
            listOf("가", "나", "다").mapIndexed { i, n -> Player(seatIndex = i, name = n, colorHex = 1L) },
            DefaultData.defaultSlices()
        )
    }

    @After
    fun tearDown() = db.close()

    private fun slice(type: SliceType, score: Int = 30, coins: Int = 10) =
        RouletteSlice(orderIndex = 0, label = "칸", score = score, coins = coins, colorHex = DefaultData.sliceColors[0], type = type)

    private suspend fun ids() = repo.playersOnce().map { it.id }

    @Test
    fun confirmingTwice_paysOnlyOnce() = runBlocking {
        val id = ids().first()
        repo.beginRound(ActiveRound(slice(SliceType.NORMAL), listOf(id)))
        assertTrue(repo.confirmRound())
        assertFalse(repo.confirmRound())
        assertEquals(30, repo.playersOnce().first().score)
        assertEquals(10, repo.playersOnce().first().coins)
        assertEquals(1, repo.roundRecords.first().size)
    }

    @Test
    fun interruptedRound_isRestoredExactly() = runBlocking {
        val (a, b) = ids()
        val round = ActiveRound(
            slice(SliceType.STEAL), listOf(a), excludedIds = setOf(b), doubled = true, victimId = b, stopAngle = 1234.5f
        )
        repo.beginRound(round)
        assertEquals(round, GameRepository(db).activeRound())
    }

    @Test
    fun steal_movesDoubledScoreBetweenPlayers() = runBlocking {
        val (a, b) = ids()
        repo.beginRound(ActiveRound(slice(SliceType.STEAL, score = -25), listOf(a), doubled = true, victimId = b))
        repo.confirmRound()
        assertEquals(listOf(50, -50, 0), repo.playersOnce().map { it.score })
        assertEquals("나", repo.roundRecords.first().single().victimName)
    }

    @Test
    fun allSlice_paysEveryoneAndBlankPaysNobody() = runBlocking {
        repo.beginRound(ActiveRound(slice(SliceType.ALL), ids()))
        repo.confirmRound()
        repo.beginRound(ActiveRound(slice(SliceType.BLANK), emptyList()))
        repo.confirmRound()
        assertEquals(listOf(30, 30, 30), repo.playersOnce().map { it.score })
        assertEquals(0, repo.roundRecords.first().first().finalScore)
    }

    @Test
    fun item_needsCoinsAndNeverGoesNegative() = runBlocking {
        val id = ids().first()
        val round = ActiveRound(slice(SliceType.NORMAL, coins = 25), listOf(id))
        repo.beginRound(round)
        assertFalse(repo.useItem(id, ItemType.DOUBLE, round.copy(doubled = true)))
        assertFalse(repo.activeRound()!!.doubled)
        repo.confirmRound()
        repo.beginRound(round)
        assertTrue(repo.useItem(id, ItemType.DOUBLE, round.copy(doubled = true)))
        assertEquals(5, repo.playersOnce().first().coins)
        assertTrue(repo.activeRound()!!.doubled)
    }

    @Test
    fun resting_keepsAtLeastTwoPlaying() = runBlocking {
        val (a, b) = ids()
        assertTrue(repo.setResting(a, true))
        assertFalse(repo.setResting(b, true))
        assertTrue(repo.setResting(a, false))
    }

    @Test
    fun renamingPlayers_keepsIdsAndScores() = runBlocking {
        val before = ids()
        repo.beginRound(ActiveRound(slice(SliceType.NORMAL), listOf(before[0])))
        repo.confirmRound()
        repo.updatePlayersKeepProgress(listOf("새이름", "나").map { Player(seatIndex = 0, name = it, colorHex = 1L) })
        assertEquals(before.take(2), ids())
        assertEquals("새이름" to 30, repo.playersOnce().first().let { it.name to it.score })
    }

    @Test
    fun sets_saveOverwriteLoadDelete_withoutTouchingCurrentWheel() = runBlocking {
        repo.saveSet("우리 세트", List(3) { slice(SliceType.NORMAL) })
        repo.saveSet("우리 세트", List(5) { slice(SliceType.TWO) })
        val set = repo.savedSets.first().single()
        assertEquals(5, set.slices.size)
        assertEquals(SliceType.TWO, set.slices.first().type)
        repo.deleteSet(set.id)
        assertTrue(repo.savedSets.first().isEmpty())
        assertEquals(8, repo.slicesOnce().size)
    }

    @Test
    fun restart_keepsPlayersAndWheelOnly() = runBlocking {
        repo.beginRound(ActiveRound(slice(SliceType.NORMAL), listOf(ids()[0])))
        repo.confirmRound()
        repo.beginRound(ActiveRound(slice(SliceType.NORMAL), listOf(ids()[0])))
        repo.restartWithSamePlayers()
        assertNull(repo.activeRound())
        assertEquals(0, repo.roundCount())
        assertEquals(listOf("가" to 0, "나" to 0, "다" to 0), repo.playersOnce().map { it.name to it.score })
        assertEquals(8, repo.slicesOnce().size)
    }

    @Test
    fun endCondition_followsSwitches() = runBlocking {
        val players = repo.playersOnce().mapIndexed { i, p -> p.copy(score = i * 100) }
        val on = AppSettings(endEnabled = true, endByScore = true, endScore = 200, endByRounds = false, endRounds = 5)
        assertTrue(GameRules.isEndReached(on, players, 1))
        assertFalse(GameRules.isEndReached(on.copy(endEnabled = false), players, 1))
        assertFalse(GameRules.isEndReached(on.copy(endScore = 201), players, 9))
        assertTrue(GameRules.isEndReached(on.copy(endScore = 201, endByRounds = true), players, 5))
    }

    @Test
    fun ranking_sharesPlaceOnTies() {
        val players = listOf(10, 30, 30, 5).mapIndexed { i, s -> Player(i + 1L, i, "$i", 1L, score = s) }
        assertEquals(listOf(1, 1, 3, 4), GameRules.ranked(players).map { it.first })
    }

    @Test
    fun refusing_givesAPenaltyInsteadOfReward_andCannotBeRepeated() = runBlocking {
        val id = ids().first()
        repo.updatePenalties(listOf(Penalty("춤추기", "1분 동안")))
        repo.beginRound(ActiveRound(slice(SliceType.NORMAL), listOf(id)))
        val refused = repo.refuse(setOf(id))!!
        assertEquals(Penalty("춤추기", "1분 동안"), refused.penalty)
        assertEquals(refused, GameRepository(db).activeRound())
        assertNull(repo.refuse(setOf(id)))
        assertTrue(repo.confirmRound())
        assertEquals(0 to 0, repo.playersOnce().first().let { it.score to it.coins })
        val record = repo.roundRecords.first().single()
        assertEquals("가" to "춤추기", record.refusedNames to record.penaltyName)
        assertEquals(0, record.finalScore)
    }

    @Test
    fun refusing_inAGroup_onlyAffectsThoseWhoRefuse() = runBlocking {
        repo.beginRound(ActiveRound(slice(SliceType.ALL), ids()))
        repo.refuse(setOf(ids()[1]))
        repo.confirmRound()
        assertEquals(listOf(30, 0, 30), repo.playersOnce().map { it.score })
    }

    @Test
    fun refusingASteal_takesNothingFromTheVictim() = runBlocking {
        val (a, b) = ids()
        repo.beginRound(ActiveRound(slice(SliceType.STEAL), listOf(a), victimId = b))
        repo.refuse(setOf(a))
        repo.confirmRound()
        assertEquals(listOf(0, 0, 0), repo.playersOnce().map { it.score })
    }

    @Test
    fun onlyWinnersCanRefuse_andSomePenaltyAlwaysExists() = runBlocking {
        val (a, b) = ids()
        repo.beginRound(ActiveRound(slice(SliceType.NORMAL), listOf(a)))
        assertNull(repo.refuse(setOf(b)))
        assertTrue(repo.penalties.first().isNotEmpty())
        assertTrue(repo.refuse(setOf(a))!!.penalty!!.name.isNotBlank())
    }

    @Test
    fun longDescription_survivesSavingAndRecovery() = runBlocking {
        val long = "아주 긴 설명입니다.\n".repeat(5000)
        repo.updateSlices(List(2) { slice(SliceType.NORMAL).copy(detail = long) })
        assertEquals(long, repo.slicesOnce().first().detail)
        repo.beginRound(ActiveRound(repo.slicesOnce().first(), listOf(ids()[0])))
        assertEquals(long, repo.activeRound()!!.slice.detail)
    }
}
