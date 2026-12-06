package com.webtoapp.ui.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.webtoapp.ui.theme.LocalAnimationSettings
import com.webtoapp.ui.theme.LocalIsDarkTheme

@Composable
fun WtaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val motionEnabled = LocalAnimationSettings.current.enabled && WtaMotion.motionEnabled

    val drift = if (motionEnabled) {
        val infinite = rememberInfiniteTransition(label = "studioMeshDrift")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "meshShift"
        )
        value
    } else {
        0.5f
    }

    val bg = colors.background
    val primaryGlow = colors.primary.copy(alpha = if (isDark) 0.14f else 0.08f)
    val secondaryGlow = colors.secondary.copy(alpha = if (isDark) 0.10f else 0.06f)
    val tertiaryGlow = colors.tertiary.copy(alpha = if (isDark) 0.08f else 0.045f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(SolidColor(bg))

                val topRightCenter = Offset(
                    x = size.width * (0.85f - 0.12f * drift),
                    y = size.height * (0.10f + 0.06f * drift)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = topRightCenter,
                        radius = size.maxDimension * 0.55f
                    ),
                    center = topRightCenter,
                    radius = size.maxDimension * 0.55f
                )

                val bottomLeftCenter = Offset(
                    x = size.width * (0.15f + 0.10f * drift),
                    y = size.height * (0.82f - 0.08f * drift)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = bottomLeftCenter,
                        radius = size.maxDimension * 0.50f
                    ),
                    center = bottomLeftCenter,
                    radius = size.maxDimension * 0.50f
                )

                val midCenter = Offset(
                    x = size.width * (0.50f + 0.08f * (1f - drift)),
                    y = size.height * 0.45f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiaryGlow, Color.Transparent),
                        center = midCenter,
                        radius = size.maxDimension * 0.42f
                    ),
                    center = midCenter,
                    radius = size.maxDimension * 0.42f
                )
            },
        content = content
    )
}
