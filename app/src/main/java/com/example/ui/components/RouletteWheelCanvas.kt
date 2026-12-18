package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.SpinEngine
import com.example.domain.model.RouletteSlice
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightSurfaceHigh
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SpinDecelerateEasing = CubicBezierEasing(0.10f, 0.90f, 0.16f, 1.0f)

/**
 * 룰렛 판. 판은 한 번만 그리고 회전은 그래픽 레이어가 맡으므로 칸이 100개여도 부드럽게 돈다.
 * [spinning]이 아닐 때는 멈춘 각도만 보여 주어, 화면을 다시 열어도 저절로 돌지 않는다.
 */
@Composable
fun RouletteWheelBoard(
    slices: List<RouletteSlice>,
    startRotationDeg: Float,
    targetRotationDeg: Float,
    durationMs: Int,
    spinning: Boolean,
    spinSequenceToken: Int,
    onPointerSliceChanged: (Int) -> Unit,
    onSliceBoundaryCrossed: () -> Unit,
    onSpinComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelRotation = remember { Animatable(if (spinning) startRotationDeg else targetRotationDeg) }
    val pointerBounce = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val sliceColors = remember(slices) {
        slices.map { Color(it.colorHex) }
    }
    val sliceTextColors = remember(sliceColors) {
        sliceColors.map { color ->
            if (color.luminance() > 0.42f) Color(0xFF0C1226) else Color(0xFFFFFFFF)
        }
    }
    val wheelFont = LocalContext.current.let { context ->
        remember(context) {
            runCatching { ResourcesCompat.getFont(context, R.font.do_hyeon) }.getOrNull() ?: android.graphics.Typeface.DEFAULT_BOLD
        }
    }
    val paintText = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.RIGHT
            typeface = wheelFont
        }
    }
    val paintNumber = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = wheelFont
        }
    }

    LaunchedEffect(spinSequenceToken, spinning, slices.size) {
        if (slices.isEmpty()) return@LaunchedEffect
        if (!spinning) {
            wheelRotation.snapTo(targetRotationDeg)
            onPointerSliceChanged(SpinEngine.sliceIndexAtRotation(targetRotationDeg, slices.size))
            return@LaunchedEffect
        }

        wheelRotation.snapTo(startRotationDeg)
        var lastIndex = SpinEngine.sliceIndexAtRotation(startRotationDeg, slices.size)
        wheelRotation.animateTo(targetRotationDeg, tween(durationMs, easing = SpinDecelerateEasing)) {
            val index = SpinEngine.sliceIndexAtRotation(value, slices.size)
            if (index != lastIndex) {
                lastIndex = index
                onPointerSliceChanged(index)
                onSliceBoundaryCrossed()
                scope.launch {
                    pointerBounce.snapTo(-14f)
                    pointerBounce.animateTo(
                        0f,
                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh)
                    )
                }
            }
        }
        onSpinComplete()
    }

    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow & rotating roulette wheel
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, start = 10.dp, end = 10.dp, bottom = 10.dp)
        ) {
            if (slices.isEmpty()) return@Canvas

            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Ambient outer rim glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF8B5CF6).copy(alpha = 0.25f), Color.Transparent),
                    center = center,
                    radius = radius * 1.06f
                ),
                radius = radius * 1.06f,
                center = center
            )

            // Outer bezel ring
            drawCircle(
                color = MidnightSurfaceHigh,
                radius = radius * 0.99f,
                center = center
            )
            drawCircle(
                color = MidnightOutline,
                radius = radius * 0.99f,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

        }

        // 회전하는 판
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, start = 10.dp, end = 10.dp, bottom = 10.dp)
                .graphicsLayer { rotationZ = wheelRotation.value }
        ) {
            if (slices.isEmpty()) return@Canvas

            val center = Offset(size.width / 2f, size.height / 2f)
            val wheelDiameter = size.minDimension * 0.96f
            val wheelRadius = wheelDiameter / 2f
            val topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius)
            val arcSize = Size(wheelDiameter, wheelDiameter)
            val sliceCount = slices.size
            val sweepAngle = 360f / sliceCount
            val showLabels = sliceCount <= 16

            run {
                for (i in 0 until sliceCount) {
                    val startAngle = -90f + i * sweepAngle
                    drawArc(
                        color = sliceColors[i],
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize
                    )
                }

                // Crisp divider lines between slices
                val dividerStroke = when {
                    sliceCount <= 16 -> 2.dp.toPx()
                    sliceCount <= 48 -> 1.1.dp.toPx()
                    else -> 0.7.dp.toPx()
                }
                for (i in 0 until sliceCount) {
                    val angleRad = ((-90f + i * sweepAngle) * PI / 180.0)
                    val endX = center.x + (wheelRadius * cos(angleRad)).toFloat()
                    val endY = center.y + (wheelRadius * sin(angleRad)).toFloat()
                    drawLine(
                        color = MidnightBg.copy(alpha = if (sliceCount > 48) 0.55f else 0.85f),
                        start = center,
                        end = Offset(endX, endY),
                        strokeWidth = dividerStroke
                    )
                }

                // Slice labels or numbers
                if (showLabels) {
                    val maxChars = when {
                        sliceCount <= 4 -> 14
                        sliceCount <= 8 -> 11
                        sliceCount <= 12 -> 8
                        else -> 6
                    }
                    val textSizePx = when {
                        sliceCount <= 4 -> (wheelRadius * 0.145f)
                        sliceCount <= 8 -> (wheelRadius * 0.115f)
                        sliceCount <= 12 -> (wheelRadius * 0.095f)
                        else -> (wheelRadius * 0.078f)
                    }
                    paintText.textSize = textSizePx
                    val textRadius = wheelRadius * 0.87f

                    for (i in 0 until sliceCount) {
                        val midAngleDeg = -90f + i * sweepAngle + sweepAngle / 2f
                        val label = slices[i].label.let {
                            if (it.length > maxChars) it.take(maxChars - 1) + "…" else it
                        }
                        paintText.color = android.graphics.Color.argb(
                            (sliceTextColors[i].alpha * 255).toInt(),
                            (sliceTextColors[i].red * 255).toInt(),
                            (sliceTextColors[i].green * 255).toInt(),
                            (sliceTextColors[i].blue * 255).toInt()
                        )
                        withTransform({
                            rotate(degrees = midAngleDeg, pivot = center)
                        }) {
                            drawContext.canvas.nativeCanvas.drawText(
                                label,
                                center.x + textRadius,
                                center.y + textSizePx * 0.34f,
                                paintText
                            )
                        }
                    }
                } else {
                    // > 16 slices: draw crisp numbers only (step if > 60 so 100 slices stay legible & smooth)
                    val labelStep = when {
                        sliceCount <= 36 -> 1
                        sliceCount <= 60 -> 2
                        else -> 5
                    }
                    val numberSizePx = when {
                        sliceCount <= 28 -> wheelRadius * 0.075f
                        sliceCount <= 48 -> wheelRadius * 0.064f
                        else -> wheelRadius * 0.056f
                    }
                    paintNumber.textSize = numberSizePx
                    val numberRadius = wheelRadius * 0.85f

                    for (i in 0 until sliceCount) {
                        if (sliceCount > 36 && i % labelStep != 0 && i != 0) continue
                        val midAngleDeg = -90f + i * sweepAngle + sweepAngle / 2f
                        paintNumber.color = android.graphics.Color.argb(
                            (sliceTextColors[i].alpha * 255).toInt(),
                            (sliceTextColors[i].red * 255).toInt(),
                            (sliceTextColors[i].green * 255).toInt(),
                            (sliceTextColors[i].blue * 255).toInt()
                        )
                        withTransform({
                            rotate(degrees = midAngleDeg, pivot = center)
                            translate(left = center.x + numberRadius, top = center.y)
                            rotate(degrees = 90f, pivot = Offset.Zero)
                        }) {
                            drawContext.canvas.nativeCanvas.drawText(
                                (i + 1).toString(),
                                0f,
                                numberSizePx * 0.35f,
                                paintNumber
                            )
                        }
                    }
                }

                // Decorative arcade pegs on outer rim
                val pegCount = minOf(sliceCount, 36)
                val pegSweep = 360f / pegCount
                for (i in 0 until pegCount) {
                    val pegRad = ((-90f + i * pegSweep) * PI / 180.0)
                    val px = center.x + ((wheelRadius + 3.dp.toPx()) * cos(pegRad)).toFloat()
                    val py = center.y + ((wheelRadius + 3.dp.toPx()) * sin(pegRad)).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) ArcadeLime else Color.White.copy(alpha = 0.7f),
                        radius = 2.2.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

        }

        // 가운데 장식
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, start = 10.dp, end = 10.dp, bottom = 10.dp)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val wheelRadius = size.minDimension * 0.48f

            // Inner wheel rim ring
            drawCircle(
                color = MidnightBg,
                radius = wheelRadius * 0.23f,
                center = center
            )
            // Center hub glossy cap
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF334173), Color(0xFF141C38)),
                    center = Offset(center.x - 6.dp.toPx(), center.y - 6.dp.toPx()),
                    radius = wheelRadius * 0.22f
                ),
                radius = wheelRadius * 0.19f,
                center = center
            )
            drawCircle(
                color = ArcadeLime,
                radius = wheelRadius * 0.19f,
                center = center,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color.White,
                radius = wheelRadius * 0.065f,
                center = center
            )
        }

        // Fixed top pointer with crisp bounce animation
        Canvas(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = 40.dp, height = 42.dp)
        ) {
            val pivot = Offset(size.width / 2f, 6.dp.toPx())
            rotate(degrees = pointerBounce.value, pivot = pivot) {
                val path = Path().apply {
                    moveTo(size.width * 0.18f, 4.dp.toPx())
                    lineTo(size.width * 0.82f, 4.dp.toPx())
                    lineTo(size.width * 0.50f, size.height - 2.dp.toPx())
                    close()
                }
                // Drop shadow
                drawPath(
                    path = Path().apply {
                        moveTo(size.width * 0.18f, 6.dp.toPx())
                        lineTo(size.width * 0.82f, 6.dp.toPx())
                        lineTo(size.width * 0.50f, size.height)
                        close()
                    },
                    color = Color.Black.copy(alpha = 0.45f)
                )
                drawPath(path = path, color = ArcadeLime)
                drawPath(
                    path = path,
                    color = MidnightBg,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = MidnightBg,
                    radius = 4.dp.toPx(),
                    center = Offset(size.width / 2f, 11.dp.toPx())
                )
            }
        }
    }
}
