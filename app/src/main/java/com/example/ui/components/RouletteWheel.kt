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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.SpinEngine
import com.example.domain.model.RouletteSlice
import com.example.ui.theme.Ink
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private val SpinEasing = CubicBezierEasing(0.10f, 0.90f, 0.16f, 1.0f)

/**
 * 돌아가는 룰렛과 바늘. 판은 한 번만 그리고 회전은 그래픽 레이어가 맡아 칸이 100개여도 부드럽다.
 * [spinning]이 아닐 때는 멈춘 각도만 보여 주므로 화면을 다시 열어도 저절로 돌지 않는다.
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
    val rotation = remember { Animatable(if (spinning) startRotationDeg else targetRotationDeg) }
    val pointerTilt = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(spinSequenceToken, spinning, slices.size) {
        if (slices.isEmpty()) return@LaunchedEffect
        if (!spinning) {
            rotation.snapTo(targetRotationDeg)
            onPointerSliceChanged(SpinEngine.sliceIndexAtRotation(targetRotationDeg, slices.size))
            return@LaunchedEffect
        }
        rotation.snapTo(startRotationDeg)
        var last = SpinEngine.sliceIndexAtRotation(startRotationDeg, slices.size)
        rotation.animateTo(targetRotationDeg, tween(durationMs, easing = SpinEasing)) {
            val index = SpinEngine.sliceIndexAtRotation(value, slices.size)
            if (index != last) {
                last = index
                onPointerSliceChanged(index)
                onSliceBoundaryCrossed()
                scope.launch {
                    pointerTilt.snapTo(-16f)
                    pointerTilt.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh))
                }
            }
        }
        onSpinComplete()
    }

    Box(modifier.aspectRatio(1f)) {
        WheelFace(
            slices,
            Modifier
                .fillMaxSize()
                .padding(top = 30.dp, start = 15.dp, end = 15.dp)
                .graphicsLayer { rotationZ = rotation.value }
        )
        Pointer(
            Modifier
                .align(Alignment.TopCenter)
                .size(34.dp, 46.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.2f)
                    rotationZ = pointerTilt.value
                }
        )
    }
}

@Composable
private fun Pointer(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onBackground
    val edge = MaterialTheme.colorScheme.background
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.16f)
            lineTo(size.width * 0.84f, size.height * 0.16f)
            lineTo(size.width * 0.5f, size.height * 0.88f)
            close()
        }
        drawPath(path, edge, style = Stroke(13.dp.toPx(), join = StrokeJoin.Round))
        drawPath(path, color, style = Stroke(5.dp.toPx(), join = StrokeJoin.Round))
        drawPath(path, color)
    }
}

/** 평평한 룰렛 판. 홈 화면의 큰 그림으로도 쓴다. */
@Composable
fun WheelFace(slices: List<RouletteSlice>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val gap = MaterialTheme.colorScheme.background
    val paint = remember(context) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = runCatching { ResourcesCompat.getFont(context, R.font.pretendard_extrabold) }.getOrNull()
                ?: android.graphics.Typeface.DEFAULT_BOLD
            color = Ink.toArgb()
        }
    }
    Canvas(modifier) {
        if (slices.isEmpty()) return@Canvas
        val count = slices.size
        val sweep = 360f / count
        val radius = size.minDimension / 2f
        val hub = radius * 0.2f
        val numbersOnly = count > 16

        slices.forEachIndexed { i, slice ->
            drawArc(
                Color(slice.colorHex), -90f + i * sweep, sweep, useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
            )
        }
        val stroke = (if (count <= 16) 4.dp else if (count <= 48) 2.dp else 1.dp).toPx()
        for (i in 0 until count) {
            rotate(i * sweep) { drawLine(gap, center, Offset(center.x, center.y - radius - 1f), stroke) }
        }

        // 칸의 폭과 길이 안에서 가장 크게 들어가는 글자 크기를 고른다.
        val labelSize = if (numbersOnly) {
            min(radius * 0.085f, (2 * PI * radius * 0.86 / count).toFloat() * 0.9f).coerceAtLeast(radius * 0.052f)
        } else {
            min(radius * 0.125f, 2f * radius * 0.5f * sin(Math.toRadians(min(sweep, 90f) / 2.0)).toFloat() * 0.62f)
        }
        paint.textSize = labelSize
        paint.textAlign = if (numbersOnly) android.graphics.Paint.Align.CENTER else android.graphics.Paint.Align.RIGHT
        val step = if (count <= 36) 1 else if (count <= 60) 2 else 5
        val room = radius * 0.93f - hub - 14.dp.toPx()
        slices.forEachIndexed { i, slice ->
            val middle = i * sweep + sweep / 2f
            if (numbersOnly) {
                if (i % step != 0) return@forEachIndexed
                rotate(middle) {
                    drawContext.canvas.nativeCanvas.drawText("${i + 1}", center.x, center.y - radius * 0.86f, paint)
                }
            } else {
                // 긴 이름은 먼저 글자를 줄이고, 그래도 넘치면 말줄임한다.
                val width = paint.measureText(slice.label.take(60))
                paint.textSize = labelSize * (room / width.coerceAtLeast(1f)).coerceIn(0.7f, 1f)
                rotate(middle - 90f) {
                    drawContext.canvas.nativeCanvas.drawText(
                        fit(slice.label, paint, room), center.x + radius * 0.93f, center.y + paint.textSize * 0.35f, paint
                    )
                }
                paint.textSize = labelSize
            }
        }
        drawCircle(gap, hub + 5.dp.toPx())
        drawCircle(Ink, hub)
        drawCircle(Color.White, hub * 0.3f)
    }
}

private fun fit(label: String, paint: android.graphics.Paint, room: Float): String {
    if (label.length <= 40 && paint.measureText(label) <= room) return label
    val fits = paint.breakText(label, true, room - paint.measureText("…"), null)
    return label.take(fits).trimEnd() + "…"
}

/** 글자 없이 색만 보이는 작은 룰렛 */
@Composable
fun MiniWheelFace(slices: List<RouletteSlice>, modifier: Modifier = Modifier) {
    val gap = MaterialTheme.colorScheme.surface
    Canvas(modifier) {
        val sweep = 360f / slices.size
        slices.forEachIndexed { i, slice -> drawArc(Color(slice.colorHex), -90f + i * sweep, sweep, useCenter = true) }
        drawCircle(gap, size.minDimension * 0.16f)
    }
}
