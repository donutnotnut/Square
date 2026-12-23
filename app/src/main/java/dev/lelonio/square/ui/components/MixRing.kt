package dev.lelonio.square.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

/** How far the mix ring and its glow reach outside the button they go round. */
val MIX_RING_ROOM = 8.dp

/**
 * The lit ring Spotify's Mix puts round its Play button: a sweep of the
 * accent turning slowly round the edge. Nothing at all when [on] is false.
 */
@Composable
fun Modifier.mixRing(
    on: Boolean,
    /**
     * The ring's light: the accent of whatever it is on, which is the
     * playlist's on its page and the song's in the player, rather than
     * Spotify's own green, which belongs to neither.
     */
    color: Color = dev.lelonio.square.ui.theme.Accent,
): Modifier {
    if (!on) return this
    val accent = color
    val turn = rememberInfiniteTransition(label = "mixRing")
    val angle = turn.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4_000, easing = LinearEasing)),
        label = "mixRingAngle",
    )
    return this.drawWithCache {
        val stroke = 3.dp.toPx()
        val inset = -stroke * 1.4f
        val glowOutset = 6.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val dim = accent.copy(alpha = 0.15f).toArgb()
        val glowColor = accent.copy(alpha = 0.22f)
        val matrix = android.graphics.Matrix()
        val shader = android.graphics.SweepGradient(
            cx, cy, intArrayOf(dim, accent.toArgb(), dim), null,
        )
        val brush = androidx.compose.ui.graphics.ShaderBrush(shader)
        val ringTopLeft = Offset(inset, inset)
        val ringSize = Size(size.width - 2 * inset, size.height - 2 * inset)
        val glowTopLeft = Offset(-glowOutset, -glowOutset)
        val glowSize = Size(size.width + 2 * glowOutset, size.height + 2 * glowOutset)
        val corner = CornerRadius(size.height)
        val ringStyle = Stroke(stroke)
        onDrawBehind {
            drawRoundRect(
                color = glowColor,
                topLeft = glowTopLeft,
                size = glowSize,
                cornerRadius = corner,
            )
            matrix.setRotate(angle.value, cx, cy)
            shader.setLocalMatrix(matrix)
            drawRoundRect(
                brush = brush,
                topLeft = ringTopLeft,
                size = ringSize,
                cornerRadius = corner,
                style = ringStyle,
            )
        }
    }
}
