package dev.lelonio.square.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.bold.Check
import dev.lelonio.square.ui.theme.Expressive
import dev.lelonio.square.ui.theme.ExpressiveMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Material 3 Expressive Switch:
 * 52×32dp pill track, 2dp outline when off, vivid primary when on, and a
 * springy morphing thumb (16dp -> 24dp with checkmark, 28dp while pressed).
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = Expressive
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.primary else palette.surfaceContainerHighest,
        animationSpec = tween(220),
        label = "expSwitchTrack",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) Color.Transparent else palette.outline,
        animationSpec = tween(220),
        label = "expSwitchBorder",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) palette.onPrimary else palette.outline,
        animationSpec = tween(220),
        label = "expSwitchThumb",
    )
    val thumbSize by animateDpAsState(
        targetValue = when {
            pressed -> 28.dp
            checked -> 24.dp
            else -> 16.dp
        },
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "expSwitchThumbSize",
    )
    // Center x offset inside 52dp track: 16dp when off, 36dp when on.
    val thumbOffset by animateDpAsState(
        targetValue = (if (checked) 36.dp else 16.dp) - thumbSize / 2,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "expSwitchThumbX",
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(if (checked) 0.dp else 2.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    PhosphorIcons.Bold.Check,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Material 3 Expressive thick-track slider with a vertical pill handle and
 * clean track separation gap.
 */
@Composable
fun ExpressiveThickSlider(
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = Expressive
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    val handleHeight by animateDpAsState(
        targetValue = if (dragging) 34.dp else 28.dp,
        animationSpec = ExpressiveMotion.fastSpatialSpring(),
        label = "expSliderHandleH",
    )
    val handleWidth by animateDpAsState(
        targetValue = if (dragging) 5.5.dp else 4.dp,
        animationSpec = ExpressiveMotion.fastSpatialSpring(),
        label = "expSliderHandleW",
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    fun toValue(x: Float): Float {
        val raw = (x / widthPx).coerceIn(0f, 1f)
        val frac = if (isLtr) raw else 1f - raw
        return (valueRange.start + frac * span).coerceIn(valueRange.start, valueRange.endInclusive)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange, isLtr) {
                detectTapGestures { offset ->
                    latestOnChange(toValue(offset.x))
                    latestOnFinished()
                }
            }
            .pointerInput(valueRange, isLtr) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        latestOnChange(toValue(offset.x))
                    },
                    onDragEnd = {
                        dragging = false
                        latestOnFinished()
                    },
                    onDragCancel = {
                        dragging = false
                        latestOnFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestOnChange(toValue(change.position.x))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val activeColor = palette.primary
        val inactiveColor = palette.secondaryContainer.copy(alpha = if (palette.dark) 0.72f else 0.90f)
        val stopDotColor = palette.primary.copy(alpha = 0.55f)

        Canvas(Modifier.fillMaxWidth().height(36.dp)) {
            val frac = ((latestValue() - valueRange.start) / span).coerceIn(0f, 1f)
            val cy = size.height / 2f
            val hW = handleWidth.toPx()
            val hH = handleHeight.toPx()
            val gap = 6.dp.toPx()
            val activeH = 12.dp.toPx()
            val inactiveH = 8.dp.toPx()
            val thumbX = (if (isLtr) frac else 1f - frac) * (size.width - hW) + hW / 2f

            // Active track
            val activeEnd = (thumbX - hW / 2f - gap).coerceAtLeast(0f)
            if (isLtr && activeEnd > 2f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - activeH / 2f),
                    size = Size(activeEnd, activeH),
                    cornerRadius = CornerRadius(activeH / 2f, activeH / 2f),
                )
            } else if (!isLtr) {
                val start = (thumbX + hW / 2f + gap).coerceAtMost(size.width)
                if (size.width - start > 2f) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(start, cy - activeH / 2f),
                        size = Size(size.width - start, activeH),
                        cornerRadius = CornerRadius(activeH / 2f, activeH / 2f),
                    )
                }
            }

            // Inactive track
            if (isLtr) {
                val start = (thumbX + hW / 2f + gap).coerceAtMost(size.width)
                val len = (size.width - start).coerceAtLeast(0f)
                if (len > 2f) {
                    drawRoundRect(
                        color = inactiveColor,
                        topLeft = Offset(start, cy - inactiveH / 2f),
                        size = Size(len, inactiveH),
                        cornerRadius = CornerRadius(inactiveH / 2f, inactiveH / 2f),
                    )
                    // Expressive end-stop indicator dot
                    drawCircle(
                        color = stopDotColor,
                        radius = 2.dp.toPx(),
                        center = Offset(size.width - inactiveH / 2f, cy),
                    )
                }
            } else {
                val end = (thumbX - hW / 2f - gap).coerceAtLeast(0f)
                if (end > 2f) {
                    drawRoundRect(
                        color = inactiveColor,
                        topLeft = Offset(0f, cy - inactiveH / 2f),
                        size = Size(end, inactiveH),
                        cornerRadius = CornerRadius(inactiveH / 2f, inactiveH / 2f),
                    )
                }
            }

            // Vertical pill thumb handle
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbX - hW / 2f, cy - hH / 2f),
                size = Size(hW, hH),
                cornerRadius = CornerRadius(hW / 2f, hW / 2f),
            )
        }
    }
}

/**
 * Signature Material 3 Expressive animated wavy seekbar for Now Playing.
 *
 * The played segment flows as a gentle sinusoidal wave while [playing] is true
 * and flattens smoothly into a rounded track when paused or while scrubbing.
 */
@Composable
fun ExpressiveWavySeekBar(
    progress: () -> Float,
    playing: Boolean,
    onScrubStart: () -> Unit = {},
    onScrubChange: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    marks: List<Float> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val palette = Expressive
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val latestProgress by rememberUpdatedState(progress)
    val latestOnChange by rememberUpdatedState(onScrubChange)
    val latestOnEnd by rememberUpdatedState(onScrubEnd)
    val latestOnStart by rememberUpdatedState(onScrubStart)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var scrubbing by remember { mutableStateOf(false) }

    val waveAmp by animateFloatAsState(
        targetValue = if (playing && !scrubbing) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f),
        label = "wavyAmp",
    )
    val handleHeight by animateDpAsState(
        targetValue = if (scrubbing) 28.dp else 22.dp,
        animationSpec = ExpressiveMotion.fastSpatialSpring(),
        label = "wavyHandleH",
    )
    val handleWidth by animateDpAsState(
        targetValue = if (scrubbing) 6.dp else 4.dp,
        animationSpec = ExpressiveMotion.fastSpatialSpring(),
        label = "wavyHandleW",
    )

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, scrubbing) {
        if (!playing || scrubbing) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L) {
                    val dt = ((nanos - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    // Smooth ~1.15 wavelengths/sec travel
                    phase = (phase + dt * 2f * PI.toFloat() * 1.15f) % (2f * PI.toFloat())
                }
                last = nanos
            }
        }
    }

    val wavePath = remember { Path() }
    val density = LocalDensity.current

    fun fracAt(x: Float): Float {
        val raw = (x / widthPx).coerceIn(0f, 1f)
        return if (isLtr) raw else 1f - raw
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(isLtr) {
                detectTapGestures { offset ->
                    latestOnStart()
                    latestOnChange(fracAt(offset.x))
                    latestOnEnd()
                }
            }
            .pointerInput(isLtr) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        scrubbing = true
                        latestOnStart()
                        latestOnChange(fracAt(offset.x))
                    },
                    onDragEnd = {
                        scrubbing = false
                        latestOnEnd()
                    },
                    onDragCancel = {
                        scrubbing = false
                        latestOnEnd()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestOnChange(fracAt(change.position.x))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val activeColor = palette.primary
        val inactiveColor = palette.onSurface.copy(alpha = 0.24f)
        val markColor = palette.tertiary.copy(alpha = 0.85f)
        val strokePx = with(density) { 4.dp.toPx() }
        val maxAmpPx = with(density) { 3.2.dp.toPx() }
        val wavelengthPx = with(density) { 26.dp.toPx() }

        Canvas(Modifier.fillMaxWidth().height(34.dp)) {
            val frac = latestProgress().coerceIn(0f, 1f)
            val cy = size.height / 2f
            val hW = handleWidth.toPx()
            val hH = handleHeight.toPx()
            val gap = 6.dp.toPx()
            val thumbX = (if (isLtr) frac else 1f - frac) * (size.width - hW) + hW / 2f

            // Inactive straight rounded bar
            val inactiveStart = if (isLtr) (thumbX + hW / 2f + gap).coerceAtMost(size.width) else 0f
            val inactiveEnd = if (isLtr) size.width else (thumbX - hW / 2f - gap).coerceAtLeast(0f)
            if (inactiveEnd - inactiveStart > 2f) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(inactiveStart, cy),
                    end = Offset(inactiveEnd, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            // Active sinusoidal wavy track
            val activeStart = if (isLtr) strokePx / 2f else (thumbX + hW / 2f + gap).coerceAtMost(size.width)
            val activeEnd = if (isLtr) (thumbX - hW / 2f - gap).coerceAtLeast(activeStart) else size.width - strokePx / 2f
            val activeLen = activeEnd - activeStart
            if (activeLen > 2f) {
                val amp = maxAmpPx * waveAmp
                if (amp < 0.2f) {
                    drawLine(
                        color = activeColor,
                        start = Offset(activeStart, cy),
                        end = Offset(activeEnd, cy),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                } else {
                    wavePath.reset()
                    val stepPx = 3f
                    val omega = (2f * PI.toFloat()) / wavelengthPx
                    var x = activeStart
                    var first = true
                    while (x <= activeEnd) {
                        // Soft taper near the thumb end so the wave meets the handle cleanly.
                        val distFromThumb = if (isLtr) activeEnd - x else x - activeStart
                        val taper = (distFromThumb / (wavelengthPx * 0.5f)).coerceIn(0f, 1f)
                        val y = cy + sin(x * omega - phase) * amp * taper
                        if (first) {
                            wavePath.moveTo(x, y)
                            first = false
                        } else {
                            wavePath.lineTo(x, y)
                        }
                        if (x == activeEnd) break
                        x = (x + stepPx).coerceAtMost(activeEnd)
                    }
                    drawPath(
                        path = wavePath,
                        color = activeColor,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }

            // Chorus marks below track
            if (marks.isNotEmpty()) {
                val markY = cy + 11.dp.toPx()
                val markR = 2.dp.toPx()
                for (m in marks) {
                    val mx = (if (isLtr) m else 1f - m) * size.width
                    drawCircle(markColor, markR, Offset(mx, markY))
                }
            }

            // Expressive vertical pill thumb
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbX - hW / 2f, cy - hH / 2f),
                size = Size(hW, hH),
                cornerRadius = CornerRadius(hW / 2f, hW / 2f),
            )
        }
    }
}
