package com.example

import com.example.domain.BulkSliceParser
import com.example.domain.SpinEngine
import com.example.domain.SpinInput
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.domain.model.SpinMode
import org.junit.Assert.assertEquals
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
                    mode = SpinMode.DEALER,
                    protectedPlayerId = firstPlayerId
                )
            )
            val id = result.winnerPlayerIds.single()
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
            assertEquals(listOf(targetId), result.winnerPlayerIds)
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
            val id = result.winnerPlayerIds.single()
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
            winnersWhenNull.add(result.winnerPlayerIds.single())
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
            seenWinners.add(result.winnerPlayerIds.single())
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
                protectedPlayerId = 1L,
                excludedPlayerIds = setOf(2L, 3L)
            )
        )
        assertTrue(result.winnerPlayerIds.isEmpty())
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

    private val mixed = SliceType.entries.mapIndexed { i, type -> makeSlices(6)[i].copy(type = type) }

    private fun spinMany(input: SpinInput, times: Int = 6000) =
        SpinEngine(Random(5)).let { engine -> List(times) { engine.spin(input) } }

    @Test
    fun normalMode_landsOnEverySliceTypeEqually() {
        val counts = spinMany(SpinInput(makePlayers(4), mixed)).groupingBy { it.sliceIndex }.eachCount()
        assertEquals(6, counts.size)
        counts.values.forEach { assertTrue("uneven: $counts", it in 850..1150) }
    }

    @Test
    fun specialSlices_pickTheRightNumberOfPeople() {
        spinMany(SpinInput(makePlayers(5), mixed)).forEach { r ->
            val expected = when (mixed[r.sliceIndex].type) {
                SliceType.ALL -> 5
                SliceType.TWO -> 2
                SliceType.NORMAL, SliceType.STEAL -> 1
                SliceType.BLANK, SliceType.RESPIN -> 0
            }
            assertEquals(expected, r.winnerPlayerIds.toSet().size)
        }
    }

    @Test
    fun dealerMode_neverPicksProtectedPlayerOnAnySliceType() {
        val input = SpinInput(makePlayers(4), mixed, SpinMode.DEALER, protectedPlayerId = 3L)
        val results = spinMany(input)
        assertTrue(results.none { 3L in it.winnerPlayerIds })
        assertTrue(results.none { mixed[it.sliceIndex].type == SliceType.ALL })
    }

    @Test
    fun dealerMode_withTwoPlayers_avoidsTwoWinnerSlice() {
        val input = SpinInput(makePlayers(2), mixed, SpinMode.DEALER, protectedPlayerId = 1L)
        assertTrue(spinMany(input).none { 1L in it.winnerPlayerIds || mixed[it.sliceIndex].type == SliceType.TWO })
    }

    @Test
    fun dealerMode_whenProtectedPlayerRests_isAnOrdinarySpin() {
        val input = SpinInput(makePlayers(4).drop(1), mixed, SpinMode.DEALER, protectedPlayerId = 1L)
        assertEquals(6, spinMany(input).map { it.sliceIndex }.toSet().size)
    }

    @Test
    fun trickMode_neverLandsOnBlankAllOrTwo() {
        val input = SpinInput(makePlayers(4), mixed, SpinMode.TRICK, trickTargetPlayerId = 2L)
        spinMany(input).forEach { r ->
            val type = mixed[r.sliceIndex].type
            assertTrue(type == SliceType.RESPIN || r.winnerPlayerIds == listOf(2L))
        }
    }

    @Test
    fun avoidRespin_preventsRespinInARow() {
        val input = SpinInput(makePlayers(3), mixed, avoidRespin = true)
        assertTrue(spinMany(input).none { mixed[it.sliceIndex].type == SliceType.RESPIN })
    }

    @Test
    fun bulkParser_readsSliceTypes() {
        val r = BulkSliceParser.parse("다 같이 짠,10,10,전원\n꽝,0,0,꽝\n다시,0,0,한 번 더\n이상함,1,1,없는종류", 10)
        assertEquals(listOf(SliceType.ALL, SliceType.BLANK, SliceType.RESPIN), r.slices.map { it.type })
        assertEquals(1, r.skippedLineCount)
    }
}
