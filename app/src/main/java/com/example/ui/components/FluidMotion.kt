package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

val LocalReducedMotion = staticCompositionLocalOf { false }

fun isSystemReducedMotionEnabled(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale == 0f
    } catch (_: Exception) {
        false
    }
}

object FluidMotion {
    fun <T> defaultSpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
        return if (reducedMotion) tween(durationMillis = 160)
        else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 440f,
        )
    }

    fun <T> momentumSpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
        return if (reducedMotion) tween(durationMillis = 160)
        else spring(
            dampingRatio = 0.8f,
            stiffness = 380f,
        )
    }

    /**
     * Apple's exponential momentum projection from WWDC Designing Fluid Interfaces:
     * current + (velocity / 1000) * d / (1 - d)
     */
    fun projectMomentum(velocityPxPerSec: Float, decelerationRate: Float = 0.996f): Float {
        return (velocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)
    }

    /**
     * Soft boundary rubber-banding: progressively resists overshoot past bounds.
     */
    fun rubberband(overshoot: Float, dimension: Float, constant: Float = 0.55f): Float {
        if (dimension <= 0f) return 0f
        return (overshoot * dimension * constant) / (dimension + constant * abs(overshoot))
    }
}

/**
 * Responds immediately on pointer-down (before click release), matching Apple's
 * "highlight on touch-down, not on release" rule, while remaining interruptible.
 */
fun Modifier.fluidPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 750f,
        ),
        label = "fluidPressScale",
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                waitForUpOrCancellation()
                isPressed = false
            }
        }
}

/**
 * Translucent floating material surface with bright top-edge highlight
 * for structural hierarchy without heavy opaque dividers.
 */
@Composable
fun TranslucentMaterialSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    heavy: Boolean = false,
    shadowElevation: Dp = 10.dp,
    content: @Composable () -> Unit,
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val bgAlpha = if (heavy) 0.98f else 0.96f
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = modifier,
        shape = shape,
        color = surfaceColor.copy(alpha = bgAlpha),
        tonalElevation = 0.dp,
        shadowElevation = shadowElevation,
        border = BorderStroke(1.dp, borderColor),
        content = content,
    )
}
