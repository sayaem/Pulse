package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun rememberAnimatedProgress(target: Float, durationMillis: Int = 900): Float {
    val reducedMotion = rememberReducedMotion()
    val clamped = target.coerceIn(0f, 1f)
    val animatable = remember { Animatable(if (reducedMotion) clamped else 0f) }

    LaunchedEffect(clamped, reducedMotion) {
        if (reducedMotion) {
            animatable.snapTo(clamped)
        } else {
            animatable.animateTo(
                targetValue = clamped,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
    return animatable.value
}

@Composable
fun rememberCountUpInt(target: Int, durationMillis: Int = 750): Int {
    val reducedMotion = rememberReducedMotion()
    val animated by animateIntAsState(
        targetValue = target,
        animationSpec = if (reducedMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
        },
        label = "countUpInt",
    )
    return if (reducedMotion) target else animated
}
