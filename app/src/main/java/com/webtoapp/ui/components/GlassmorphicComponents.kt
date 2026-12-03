package com.webtoapp.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webtoapp.ui.theme.AppColors

/**
 * Modern Glassmorphic Card Container for WebToApp UI.
 */
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 6.dp,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()

    val defaultBg = backgroundColor ?: if (isDark) {
        Color(0xEE1E1E2E)
    } else {
        Color(0xF8FFFFFF)
    }

    val border = borderColor ?: if (isDark) {
        AppColors.GlassBorderDark
    } else {
        AppColors.GlassBorderLight
    }

    val shape = RoundedCornerShape(cornerRadius)

    val cardModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x206366F1),
            spotColor = if (isDark) Color.Black.copy(alpha = 0.7f) else Color(0x306366F1)
        )
        .clip(shape)
        .background(defaultBg)
        .border(1.dp, border, shape)
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
        .padding(16.dp)

    Column(modifier = cardModifier) {
        content()
    }
}

/**
 * Modern Hero Header Container with Gradient Backing.
 */
@Composable
fun GlassmorphicHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()

    val gradient = Brush.horizontalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF1E1B4B), Color(0xFF311B92))
        } else {
            listOf(AppColors.GradientPrimaryStart, AppColors.GradientPrimaryEnd)
        }
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        icon()
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 22.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp
                        )
                    )
                }
            }
            if (action != null) {
                action()
            }
        }
    }
}

/**
 * Modern Step Progress Indicator for Multi-Step Wizards.
 */
@Composable
fun StepProgressIndicator(
    currentStep: Int,
    totalSteps: Int,
    stepTitles: List<String>,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 1..totalSteps) {
                val isCompleted = i < currentStep
                val isCurrent = i == currentStep

                val circleBg = when {
                    isCurrent || isCompleted -> AppColors.GradientPrimaryStart
                    else -> if (isDark) Color(0xFF2D2D3F) else Color(0xFFE2E8F0)
                }

                val textColor = when {
                    isCurrent || isCompleted -> Color.White
                    else -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = i == totalSteps)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(circleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompleted) "✓" else "$i",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        )
                    }

                    if (i < totalSteps) {
                        val lineBg = if (i < currentStep) AppColors.GradientPrimaryStart else if (isDark) Color(0xFF2D2D3F) else Color(0xFFE2E8F0)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(lineBg)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (currentStep in 1..stepTitles.size) {
            Text(
                text = "Step $currentStep of $totalSteps: ${stepTitles[currentStep - 1]}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp
                )
            )
        }
    }
}
