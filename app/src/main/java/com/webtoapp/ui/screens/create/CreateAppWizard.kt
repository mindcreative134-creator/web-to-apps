package com.webtoapp.ui.screens.create

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.webtoapp.ui.components.GlassmorphicCard
import com.webtoapp.ui.components.GlassmorphicHeader
import com.webtoapp.ui.components.StepProgressIndicator

/**
 * 5-Step Interactive App Creation Wizard Container.
 */
@Composable
fun CreateAppWizard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    stepTitles: List<String> = listOf(
        "Basic Info",
        "Content Source",
        "Appearance",
        "Features & Ads",
        "Build & Export"
    ),
    finishButtonText: String = "Save & Build",
    showHeader: Boolean = true,
    step1Content: @Composable () -> Unit,
    step2Content: @Composable () -> Unit,
    step3Content: @Composable () -> Unit,
    step4Content: @Composable () -> Unit,
    step5Content: @Composable () -> Unit,
    onCreateApp: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(1) }
    val totalSteps = 5

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showHeader) {
            GlassmorphicHeader(
                title = title,
                subtitle = subtitle
            )
        }

        // Step Progress Indicator (clickable to jump directly to any step)
        GlassmorphicCard(elevation = 2.dp, cornerRadius = 18.dp) {
            StepProgressIndicator(
                currentStep = currentStep,
                totalSteps = totalSteps,
                stepTitles = stepTitles,
                onStepClick = { currentStep = it }
            )
        }

        // Step Content Area with Horizontal Transition Animation
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                if (targetState > initialState) {
                    slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn() togetherWith
                            slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut()
                } else {
                    slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn() togetherWith
                            slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut()
                }
            },
            label = "WizardStepTransition"
        ) { step ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (step) {
                    1 -> step1Content()
                    2 -> step2Content()
                    3 -> step3Content()
                    4 -> step4Content()
                    5 -> step5Content()
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Wizard Navigation Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStep > 1) {
                OutlinedButton(
                    onClick = { currentStep-- },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Previous")
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.width(16.dp))

            if (currentStep < totalSteps) {
                Button(
                    onClick = { currentStep++ },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Next Step")
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next"
                    )
                }
            } else {
                Button(
                    onClick = onCreateApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = finishButtonText
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(finishButtonText)
                }
            }
        }
    }
}
