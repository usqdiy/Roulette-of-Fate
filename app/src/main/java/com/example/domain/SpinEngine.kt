package com.example.domain

import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.domain.model.SpinMode
import kotlin.random.Random

data class SpinInput(
    /** 이번 라운드에 참여하는 사람. 쉬는 사람은 넣지 않는다. */
    val players: List<Player>,
    val slices: List<RouletteSlice>,
    val mode: SpinMode = SpinMode.NORMAL,
    val protectedPlayerId: Long? = null,
    val trickTargetPlayerId: Long? = null,
    val excludedPlayerIds: Set<Long> = emptySet(),
    /** "한 번 더" 칸이 연달아 나오지 않게 한다. */
    val avoidRespin: Boolean = false,
    val currentRotationDegrees: Double = 0.0
)

data class SpinResult(
    val sliceIndex: Int,
    val winnerPlayerIds: List<Long>,
    val targetStopAngleDegrees: Float,
    val sliceSweepDegrees: Float
)

/**
 * Pure Kotlin spin engine decoupled from Android & UI.
 *
 * Wheel coordinate convention:
 * - Unrotated wheel (0 deg): slice i spans [i * sweep, (i + 1) * sweep) clockwise from top (12 o'clock).
 * - Rotating the wheel clockwise by R degrees puts local angle ((-R) mod 360) directly under the top pointer.
 */
class SpinEngine(
    private val random: Random = Random.Default
) {
    fun spin(input: SpinInput): SpinResult {
        require(input.slices.isNotEmpty()) { "Slices must not be empty" }

        val sliceCount = input.slices.size
        val eligible = input.players.filter { it.id !in input.excludedPlayerIds }
        val candidates = if (input.mode == SpinMode.DEALER) {
            eligible.filter { it.id != input.protectedPlayerId }
        } else {
            eligible
        }
        val trickTarget = if (input.mode == SpinMode.TRICK) {
            eligible.firstOrNull { it.id == input.trickTargetPlayerId }
        } else {
            null
        }
        val protecting = candidates.size < eligible.size

        val sliceIndex = chooseSlice(input, candidates.size, protecting, trickTarget != null)
        val winnerIds = chooseWinners(input.slices[sliceIndex].type, eligible, candidates, trickTarget)
        val sweep = 360.0 / sliceCount.toDouble()

        // Land strictly inside the slice [0.18, 0.82] so pointer never rests on a boundary even at 100 slices.
        val innerRatio = 0.18 + random.nextDouble() * 0.64
        val localTargetDeg = sliceIndex * sweep + innerRatio * sweep
        val desiredMod = normalizeDegrees(360.0 - normalizeDegrees(localTargetDeg))

        val currentMod = normalizeDegrees(input.currentRotationDegrees)
        val deltaToTarget = normalizeDegrees(desiredMod - currentMod)
        val fullTurns = 6 + random.nextInt(3) // 6..8 full clockwise turns

        val stopAngle = input.currentRotationDegrees + fullTurns * 360.0 + deltaToTarget

        return SpinResult(
            sliceIndex = sliceIndex,
            winnerPlayerIds = winnerIds,
            targetStopAngleDegrees = stopAngle.toFloat(),
            sliceSweepDegrees = sweep.toFloat()
        )
    }

    /** 일반 추첨에서는 모든 칸이 같은 확률이다. */
    private fun chooseSlice(
        input: SpinInput,
        candidateCount: Int,
        protecting: Boolean,
        targeting: Boolean
    ): Int {
        val allowed = input.slices.indices.filter { i ->
            when (input.slices[i].type) {
                SliceType.RESPIN -> !input.avoidRespin
                SliceType.ALL -> !protecting && !targeting
                SliceType.TWO -> !targeting && !(protecting && candidateCount < 2)
                SliceType.BLANK -> !targeting
                SliceType.NORMAL, SliceType.STEAL -> true
            }
        }
        val pool = allowed.ifEmpty { input.slices.indices.toList() }
        return pool[random.nextInt(pool.size)]
    }

    private fun chooseWinners(
        type: SliceType,
        eligible: List<Player>,
        candidates: List<Player>,
        trickTarget: Player?
    ): List<Long> = when (type) {
        SliceType.BLANK, SliceType.RESPIN -> emptyList()
        SliceType.ALL -> eligible.map { it.id }
        SliceType.TWO -> {
            val shuffled = candidates.shuffled(random)
            val ordered = if (trickTarget != null) {
                listOf(trickTarget) + shuffled.filter { it.id != trickTarget.id }
            } else {
                shuffled
            }
            ordered.take(2).map { it.id }
        }
        SliceType.NORMAL, SliceType.STEAL -> {
            val winner = trickTarget ?: candidates.randomOrNull(random)
            listOfNotNull(winner?.id)
        }
    }

    companion object {
        const val MAX_SLICES = 100
        const val MIN_SLICES = 2
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 20

        fun normalizeDegrees(degrees: Double): Double {
            val mod = degrees % 360.0
            return if (mod < 0.0) mod + 360.0 else mod
        }

        fun sliceIndexAtRotation(rotationDegrees: Double, sliceCount: Int): Int {
            if (sliceCount <= 0) return 0
            val sweep = 360.0 / sliceCount.toDouble()
            val localAngle = normalizeDegrees(-rotationDegrees)
            return (localAngle / sweep).toInt().coerceIn(0, sliceCount - 1)
        }

        fun sliceIndexAtRotation(rotationDegrees: Float, sliceCount: Int): Int =
            sliceIndexAtRotation(rotationDegrees.toDouble(), sliceCount)
    }
}
