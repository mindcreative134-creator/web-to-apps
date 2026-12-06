package com.webtoapp.ui.animation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import com.webtoapp.ui.design.WtaMotion

private const val NAV_IN_MS = 260
private const val NAV_OUT_MS = 200

val pageEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(animationSpec = WtaMotion.enterTween(NAV_IN_MS)) +
        scaleIn(
            initialScale = 0.96f,
            animationSpec = WtaMotion.enterTween(NAV_IN_MS)
        ) +
        slideInHorizontally(
            initialOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
            animationSpec = WtaMotion.enterTween(NAV_IN_MS)
        )
}

val pageExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(animationSpec = WtaMotion.exitTween(NAV_OUT_MS)) +
        scaleOut(
            targetScale = 0.98f,
            animationSpec = WtaMotion.exitTween(NAV_OUT_MS)
        ) +
        slideOutHorizontally(
            targetOffsetX = { fullWidth -> -(fullWidth * 0.05f).toInt() },
            animationSpec = WtaMotion.exitTween(NAV_OUT_MS)
        )
}

val pagePopEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(animationSpec = WtaMotion.enterTween(NAV_IN_MS)) +
        scaleIn(
            initialScale = 0.98f,
            animationSpec = WtaMotion.enterTween(NAV_IN_MS)
        ) +
        slideInHorizontally(
            initialOffsetX = { fullWidth -> -(fullWidth * 0.05f).toInt() },
            animationSpec = WtaMotion.enterTween(NAV_IN_MS)
        )
}

val pagePopExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(animationSpec = WtaMotion.exitTween(NAV_OUT_MS)) +
        scaleOut(
            targetScale = 0.96f,
            animationSpec = WtaMotion.exitTween(NAV_OUT_MS)
        ) +
        slideOutHorizontally(
            targetOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
            animationSpec = WtaMotion.exitTween(NAV_OUT_MS)
        )
}
