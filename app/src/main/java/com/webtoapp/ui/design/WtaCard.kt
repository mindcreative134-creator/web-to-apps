package com.webtoapp.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webtoapp.ui.theme.LocalIsDarkTheme

enum class WtaCardTone {

    Surface,

    Elevated,

    Highlighted,

    Critical
}

@Composable
fun WtaCard(
    modifier: Modifier = Modifier,
    tone: WtaCardTone = WtaCardTone.Surface,
    contentPadding: PaddingValues = PaddingValues(WtaSpacing.Large),
    shape: Shape = RoundedCornerShape(WtaRadius.Card),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spec = resolveTone(tone)
    val colors = CardDefaults.cardColors(
        containerColor = spec.container,
        contentColor = spec.content
    )
    val elevation = CardDefaults.cardElevation(defaultElevation = spec.elevation)
    val resolvedBorder = border ?: spec.border

    if (resolvedBorder != null) {
        OutlinedCard(
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = resolvedBorder,
            elevation = elevation
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun WtaCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: WtaCardTone = WtaCardTone.Surface,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(WtaSpacing.Large),
    shape: Shape = RoundedCornerShape(WtaRadius.Card),
    border: BorderStroke? = null,
    pressScale: Float? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spec = resolveTone(tone)
    val hapticClick = rememberHapticClick(onClick)
    val colors = CardDefaults.cardColors(
        containerColor = spec.container,
        contentColor = spec.content
    )
    val elevation = CardDefaults.cardElevation(
        defaultElevation = spec.elevation,
        pressedElevation = spec.elevation,
        focusedElevation = spec.elevation,
        hoveredElevation = if (spec.elevation > 0.dp) spec.elevation + 1.dp else 1.dp
    )
    val resolvedBorder = border ?: spec.border
    val interactionSource = remember { MutableInteractionSource() }
    val cardModifier = modifier.wtaPressScale(
        interactionSource,
        pressedScale = pressScale ?: 0.98f,
        enabled = enabled
    )

    if (resolvedBorder != null) {
        OutlinedCard(
            onClick = hapticClick,
            modifier = cardModifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            border = resolvedBorder,
            elevation = elevation,
            interactionSource = interactionSource,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            onClick = hapticClick,
            modifier = cardModifier,
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            interactionSource = interactionSource,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

private data class WtaCardSpec(
    val container: Color,
    val content: Color,
    val border: BorderStroke?,
    val elevation: Dp
)

@Composable
private fun resolveTone(tone: WtaCardTone): WtaCardSpec {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val surfaceRim = Brush.linearGradient(
        colors = listOf(
            colors.primary.copy(alpha = if (isDark) 0.28f else 0.16f),
            colors.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f),
            colors.secondary.copy(alpha = if (isDark) 0.18f else 0.10f)
        )
    )
    return when (tone) {
        WtaCardTone.Surface -> WtaCardSpec(
            container = if (isDark) colors.surfaceContainer else colors.surfaceContainerLowest,
            content = colors.onSurface,
            border = BorderStroke(1.dp, surfaceRim),
            elevation = if (isDark) WtaElevation.Level1 else WtaElevation.Level1
        )
        WtaCardTone.Elevated -> WtaCardSpec(
            container = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLow,
            content = colors.onSurface,
            border = BorderStroke(
                1.dp,
                colors.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.50f)
            ),
            elevation = WtaElevation.Level2
        )
        WtaCardTone.Highlighted -> WtaCardSpec(
            container = colors.primaryContainer,
            content = colors.onPrimaryContainer,
            border = BorderStroke(
                1.dp,
                colors.primary.copy(alpha = if (isDark) 0.36f else 0.22f)
            ),
            elevation = WtaElevation.Level1
        )
        WtaCardTone.Critical -> WtaCardSpec(
            container = colors.errorContainer,
            content = colors.onErrorContainer,
            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.30f)),
            elevation = WtaElevation.Level0
        )
    }
}
