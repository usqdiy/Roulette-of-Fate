package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ArcadeCoral
import com.example.ui.theme.ArcadeLime
import com.example.ui.theme.ArcadeViolet
import com.example.ui.theme.MidnightBg

@Composable
fun MidnightArcadeBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBg)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ArcadeViolet.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.15f, h * 0.10f),
                        radius = w * 0.85f
                    ),
                    center = Offset(w * 0.15f, h * 0.10f),
                    radius = w * 0.85f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ArcadeCoral.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.35f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * 0.92f, h * 0.35f),
                    radius = w * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ArcadeLime.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.95f),
                        radius = w * 0.70f
                    ),
                    center = Offset(w * 0.50f, h * 0.95f),
                    radius = w * 0.70f
                )
            },
        content = content
    )
}
