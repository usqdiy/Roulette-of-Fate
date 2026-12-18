package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.ArcadeTeal
import com.example.ui.theme.ArcadeViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val angleRad: Float,
    val speed: Float,
    val width: Float,
    val height: Float,
    val spinSpeed: Float,
    val initialRotation: Float,
    val color: Color,
    val drift: Float
)

@Composable
fun ConfettiBurstOverlay(
    triggerToken: Int,
    reduceMotion: Boolean,
    playOnEnter: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 화면을 다시 열었을 때 지난 축하 효과가 되풀이되지 않게 한다.
    val seenToken = remember { if (playOnEnter) triggerToken - 1 else triggerToken }
    if (triggerToken == seenToken || reduceMotion) return

    val progress = remember { Animatable(0f) }
    val pieces = remember(triggerToken) {
        val rng = Random(triggerToken * 9973 + 17)
        val palette = listOf(ArcadeLime, ArcadeCoral, ArcadeViolet, ArcadeTeal, ArcadeGold, Color.White)
        List(64) {
            val angle = rng.nextDouble(-PI * 0.92, -PI * 0.08).toFloat()
            ConfettiPiece(
                angleRad = angle,
                speed = rng.nextFloat() * 0.55f + 0.35f,
                width = rng.nextFloat() * 14f + 8f,
                height = rng.nextFloat() * 8f + 5f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 900f,
                initialRotation = rng.nextFloat() * 360f,
                color = palette[rng.nextInt(palette.size)],
                drift = (rng.nextFloat() - 0.5f) * 180f
            )
        }
    }

    LaunchedEffect(triggerToken) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
        )
    }

    if (progress.value >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val origin = Offset(size.width / 2f, size.height * 0.38f)
        val maxDist = size.minDimension * 0.95f
        val gravity = size.height * 0.65f * t * t
        val alpha = (1f - ((t - 0.62f) / 0.38f).coerceIn(0f, 1f))

        for (piece in pieces) {
            val travel = maxDist * piece.speed * (1f - (1f - t) * (1f - t))
            val x = origin.x + cos(piece.angleRad) * travel + piece.drift * t
            val y = origin.y + sin(piece.angleRad) * travel + gravity
            val rot = piece.initialRotation + piece.spinSpeed * t
            rotate(degrees = rot, pivot = Offset(x, y)) {
                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x - piece.width / 2f, y - piece.height / 2f),
                    size = Size(piece.width, piece.height)
                )
            }
        }
    }
}
