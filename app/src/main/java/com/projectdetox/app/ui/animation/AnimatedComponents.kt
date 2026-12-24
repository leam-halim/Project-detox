package com.projectdetox.app.ui.animation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

/** One easing for the whole app. */
val AppEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private const val DEFAULT_DURATION_MS = 320
private const val STAGGER_MS = 50
private const val MAX_STAGGER_INDEX = 5
private const val RISE_DISTANCE_PX = 8f

@Composable
fun AnimatedCountText(
    count: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = tween(
            durationMillis = DEFAULT_DURATION_MS,
            easing = AppEasing,
        ),
        label = "count",
    )
    Text(
        text = animatedCount.toString(),
        modifier = modifier,
        style = style,
        color = color,
        textAlign = textAlign,
    )
}

@Composable
fun animateBarFraction(
    targetFraction: Float,
    index: Int,
): Float {
    val progress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(
            durationMillis = 400,
            delayMillis = index * STAGGER_MS,
            easing = AppEasing,
        ),
        label = "bar",
    )
    return progress
}

/** Entrance only: short fade + small rise, stagger capped so long lists don't crawl. */
@Composable
fun Modifier.staggeredFadeIn(index: Int): Modifier {
    val capped = index.coerceAtMost(MAX_STAGGER_INDEX)
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = DEFAULT_DURATION_MS,
            delayMillis = capped * STAGGER_MS,
            easing = AppEasing,
        ),
        label = "stagger",
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * RISE_DISTANCE_PX
    }
}
