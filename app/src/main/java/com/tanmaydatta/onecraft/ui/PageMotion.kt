/*
 * OneCraft — OpenTune PageMotion Transitions
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation

object PageMotion {
    fun tabTransition(
        forward: Boolean,
        reduceAnimation: Boolean
    ): ContentTransform {
        if (reduceAnimation) {
            return fadeIn(tween(90)) togetherWith fadeOut(tween(70))
        }
        val duration = 260
        val enter: EnterTransition = fadeIn(tween(duration, easing = FastOutSlowInEasing)) +
            slideInHorizontally(
                animationSpec = tween(duration, easing = FastOutSlowInEasing),
                initialOffsetX = { if (forward) it / 8 else -it / 8 }
            )
        val exit: ExitTransition = fadeOut(tween(180)) +
            slideOutHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetX = { if (forward) -it / 10 else it / 10 }
            )
        return enter togetherWith exit
    }

    fun sheetEnter(reduceAnimation: Boolean): EnterTransition {
        return if (reduceAnimation) {
            fadeIn(tween(90))
        } else {
            slideInVertically(
                animationSpec = tween(320, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 2 }
            ) + fadeIn(tween(240))
        }
    }

    fun sheetExit(reduceAnimation: Boolean): ExitTransition {
        return if (reduceAnimation) {
            fadeOut(tween(70))
        } else {
            slideOutVertically(
                animationSpec = tween(240, easing = FastOutSlowInEasing),
                targetOffsetY = { it / 2 }
            ) + fadeOut(tween(180))
        }
    }

    fun modalScaleEnter(reduceAnimation: Boolean): EnterTransition {
        return if (reduceAnimation) {
            fadeIn(tween(90))
        } else {
            fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        }
    }

    fun modalScaleExit(reduceAnimation: Boolean): ExitTransition {
        return if (reduceAnimation) {
            fadeOut(tween(70))
        } else {
            fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
        }
    }
}

@Composable
fun <T> OpenTuneAnimatedPageHost(
    targetState: T,
    orderOf: (T) -> Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val reduceAnimation = LocalReduceAnimation.current
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            val forward = orderOf(targetState) >= orderOf(initialState)
            PageMotion.tabTransition(forward = forward, reduceAnimation = reduceAnimation)
        },
        label = "opentune_page_motion"
    ) { state ->
        content(state)
    }
}

@Composable
fun OpenTuneOverlayVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceAnimation = LocalReduceAnimation.current
    AnimatedVisibility(
        visible = visible,
        enter = PageMotion.sheetEnter(reduceAnimation),
        exit = PageMotion.sheetExit(reduceAnimation),
        modifier = modifier
    ) {
        content()
    }
}
