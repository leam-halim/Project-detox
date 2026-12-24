package com.projectdetox.app.ui.animation

import androidx.compose.animation.core.FastOutSlowInEasing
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

private const val DEFAULT_DURATION_MS = 450
private const val STAGGER_MS = 70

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
            easing = FastOutSlowInEasing,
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
            durationMillis = 550,
            delayMillis = index * STAGGER_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "bar",
    )
    return progress
}

@Composable
fun Modifier.staggeredFadeIn(index: Int): Modifier {
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = DEFAULT_DURATION_MS,
            delayMillis = index * STAGGER_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "stagger",
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 32f
    }
}
