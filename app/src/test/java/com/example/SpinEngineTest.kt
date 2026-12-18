package com.example

import com.example.domain.BulkSliceParser
import com.example.domain.SpinEngine
import com.example.domain.SpinInput
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SpinMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SpinEngineTest {

    private fun makePlayers(count: Int): List<Player> =
        (0 until count).map { i ->
            Player(
                id = (i + 1).toLong(),
                seatIndex = i,
                name = "플레이어 ${i + 1}",
                colorHex = 0xFFFFFFFF
            )
        }

    private fun makeSlices(count: Int): List<RouletteSlice> =
        (0 until count).map { i ->
            RouletteSlice(
                id = (i + 1).toLong(),
                orderIndex = i,
                label = "칸 ${i + 1}",
                score = i * 10,
                coins = 10,
                colorHex = 0xFFFFFFFF
            )
        }

    @Test
    fun dealerMode_excludesFirstPlayerAcross1000Spins() {
        val engine = SpinEngine(Random(42))
        val players = makePlayers(5)
        val slices = makeSlices(8)
        val firstPlayerId = players.first().id
        val winners = mutableMapOf<Long, Int>()

        repeat(1000) {
            val result = engine.spin(
                SpinInput(
                    players = players,
                    slices = slices,
                    mode = SpinMode.DEALER
                )
            )
            val id = result.winnerPlayerId!!
            winners[id] = (winners[id] ?: 0) + 1
        }

        assertEquals(0, winners[firstPlayerId] ?: 0)
        // All other players should have won at least once in 1,000 spins
        players.drop(1).forEach { p ->
            assertTrue("Expected player ${p.id} to win at least once", (winners[p.id] ?: 0) > 0)
        }
    }

    @Test
    fun trickMode_alwaysSelectsConfiguredTarget() {
        val engine = SpinEngine(Random(123))
        val players = makePlayers(6)
        val slices = makeSlices(8)
        val targetId = players[3].id

        repeat(200) {
            val result = engine.spin(
                SpinInput(
                    players = players,
                    slices = slices,
                    mode = SpinMode.TRICK,
                    trickTargetPlayerId = targetId
                )
            )
            assertEquals(targetId, result.winnerPlayerId)
        }
    }

    @Test
    fun trickMode_fallsBackToNormalWhenTargetMissingOrExcluded() {
        val engine = SpinEngine(Random(7))
        val players = makePlayers(4)
        val slices = makeSlices(8)
        val targetId = players[2].id

        // Target excluded via PASS
        val winnersWhenExcluded = mutableSetOf<Long>()
        repeat(200) {
            val result = engine.spin(
                SpinInput(
                    players = players,
                    slices = slices,
                    mode = SpinMode.TRICK,
                    trickTargetPlayerId = targetId,
                    excludedPlayerIds = setOf(targetId)
                )
            )
            val id = result.winnerPlayerId!!
            assertTrue(id != targetId)
            winnersWhenExcluded.add(id)
        }
        assertEquals(3, winnersWhenExcluded.size)

        // Target null
        val winnersWhenNull = mutableSetOf<Long>()
        repeat(200) {
            val result = engine.spin(
                SpinInput(
                    players = players,
                    slices = slices,
                    mode = SpinMode.TRICK,
                    trickTargetPlayerId = null
                )
            )
            winnersWhenNull.add(result.winnerPlayerId!!)
        }
        assertEquals(4, winnersWhenNull.size)
    }

    @Test
    fun normalMode_allowsEveryPlayerToWin() {
        val engine = SpinEngine(Random(99))
        val players = makePlayers(6)
        val slices = makeSlices(8)
        val seenWinners = mutableSetOf<Long>()

        repeat(1000) {
            val result = engine.spin(
                SpinInput(
                    players = players,
                    slices = slices,
                    mode = SpinMode.NORMAL
                )
            )
            seenWinners.add(result.winnerPlayerId!!)
        }

        assertEquals(players.map { it.id }.toSet(), seenWinners)
    }

    @Test
    fun pointerMatchesTargetSlice_for2_8_and_100Slices() {
        val engine = SpinEngine(Random(2026))
        val players = makePlayers(4)

        for (sliceCount in listOf(2, 8, 100)) {
            val slices = makeSlices(sliceCount)
            var currentAngle = 0.0
            repeat(300) {
                val result = engine.spin(
                    SpinInput(
                        players = players,
                        slices = slices,
                        mode = SpinMode.NORMAL,
                        currentRotationDegrees = currentAngle
                    )
                )
                val pointerIndex = SpinEngine.sliceIndexAtRotation(
                    result.targetStopAngleDegrees,
                    sliceCount
                )
                assertEquals(
                    "Pointer mismatch for sliceCount=$sliceCount at stopAngle=${result.targetStopAngleDegrees}",
                    result.sliceIndex,
                    pointerIndex
                )

                // Verify wheel stops strictly away from boundaries
                val sweep = 360.0 / sliceCount
                val localAngle = SpinEngine.normalizeDegrees(-result.targetStopAngleDegrees.toDouble())
                val offsetInSlice = localAngle - result.sliceIndex * sweep
                assertTrue(
                    "Stop too close to start boundary for $sliceCount slices: offset=$offsetInSlice sweep=$sweep",
                    offsetInSlice >= sweep * 0.15
                )
                assertTrue(
                    "Stop too close to end boundary for $sliceCount slices: offset=$offsetInSlice sweep=$sweep",
                    offsetInSlice <= sweep * 0.85
                )

                currentAngle = result.targetStopAngleDegrees.toDouble()
            }
        }
    }

    @Test
    fun dealerMode_withPassExclusions_returnsNullWhenOnlyFirstPlayerLeft() {
        val engine = SpinEngine(Random(11))
        val players = makePlayers(3)
        val slices = makeSlices(4)

        val result = engine.spin(
            SpinInput(
                players = players,
                slices = slices,
                mode = SpinMode.DEALER,
                excludedPlayerIds = setOf(2L, 3L)
            )
        )
        assertNull(result.winnerPlayerId)
    }

    @Test
    fun bulkSliceParser_parsesValidAndSkipsInvalidLines() {
        val input = """
            커피 쏘기,-30,10
            노래 한 곡,50,20

            잘못된형식,10
            범위초과,1500,10
            코인음수,10,-5
            간식 당첨,20,30
        """.trimIndent()

        val result = BulkSliceParser.parse(input, availableSlots = 10)
        assertEquals(3, result.slices.size)
        assertEquals(3, result.skippedLineCount)
        assertEquals("커피 쏘기", result.slices[0].label)
        assertEquals(-30, result.slices[0].score)
        assertEquals(10, result.slices[0].coins)
    }
}
