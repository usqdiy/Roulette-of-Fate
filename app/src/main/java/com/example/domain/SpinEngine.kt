package com.example.domain

import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SpinMode
import kotlin.random.Random

data class SpinInput(
    val players: List<Player>,
    val slices: List<RouletteSlice>,
    val mode: SpinMode = SpinMode.NORMAL,
    val trickTargetPlayerId: Long? = null,
    val excludedPlayerIds: Set<Long> = emptySet(),
    val currentRotationDegrees: Double = 0.0
)

data class SpinResult(
    val sliceIndex: Int,
    val winnerPlayerId: Long?,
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
        val sliceIndex = random.nextInt(sliceCount)
        val winnerId = chooseWinner(input)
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
            winnerPlayerId = winnerId,
            targetStopAngleDegrees = stopAngle.toFloat(),
            sliceSweepDegrees = sweep.toFloat()
        )
    }

    private fun chooseWinner(input: SpinInput): Long? {
        if (input.players.isEmpty()) return null

        val baseCandidates = input.players.filter { it.id !in input.excludedPlayerIds }
        if (baseCandidates.isEmpty()) return null

        return when (input.mode) {
            SpinMode.NORMAL -> {
                baseCandidates[random.nextInt(baseCandidates.size)].id
            }
            SpinMode.DEALER -> {
                val firstSeatId = input.players.minByOrNull { it.seatIndex }?.id
                val dealerCandidates = if (firstSeatId != null) {
                    baseCandidates.filter { it.id != firstSeatId }
                } else {
                    baseCandidates
                }
                if (dealerCandidates.isEmpty()) {
                    null
                } else {
                    dealerCandidates[random.nextInt(dealerCandidates.size)].id
                }
            }
            SpinMode.TRICK -> {
                val targetId = input.trickTargetPlayerId
                val targetCandidate = if (targetId != null) {
                    baseCandidates.firstOrNull { it.id == targetId }
                } else {
                    null
                }
                targetCandidate?.id ?: baseCandidates[random.nextInt(baseCandidates.size)].id
            }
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
