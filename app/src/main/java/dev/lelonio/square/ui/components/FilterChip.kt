package dev.lelonio.square.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lelonio.square.ui.glass.AnchorStretchSettings
import dev.lelonio.square.ui.glass.LiquidButton
import dev.lelonio.square.ui.glass.backdrop.Backdrop
import dev.lelonio.square.ui.theme.lightPage

/**
 * One of a row of filters: liquid_glass_widgets' GlassChip, MIT.
 *
 *   lib/widgets/interactive/glass_chip.dart
 *   https://github.com/sdegenaar/liquid_glass_widgets (commit 5911897)
 *
 * A capsule of glass pressed as a GlassButton, but gently: a fixed 3 %
 * growth, a third of the lean, and a light under the finger that covers 0.8
 * of its short side. The label is 14 sp at medium weight in 90 % of the
 * page's ink, and the chosen chip is filled with that ink at 10 % (30 % on a
 * dark page); the light is tinted the same way.
 */
@Composable
fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    /** Upstream's leading `icon`, 16 across and 6 from the label. */
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    /** Upstream's `labelColor` and `iconColor`: the page's ink unless given. */
    ink: Color = Color.Unspecified,
) {
    if (dev.lelonio.square.ui.theme.isExpressiveUi()) {
        val palette = dev.lelonio.square.ui.theme.Expressive
        val corner by animateDpAsState(
            targetValue = if (selected) 18.dp else 10.dp,
            animationSpec = dev.lelonio.square.ui.theme.ExpressiveMotion.spatialSpring(),
            label = "expChipCorner",
        )
        val container by animateColorAsState(
            targetValue = if (selected) palette.secondaryContainer else palette.surfaceContainerHigh.copy(alpha = if (palette.dark) 0.88f else 0.94f),
            animationSpec = tween(220),
            label = "expChipBg",
        )
        val labelColor by animateColorAsState(
            targetValue = if (selected) palette.onSecondaryContainer else palette.onSurfaceVariant,
            animationSpec = tween(220),
            label = "expChipInk",
        )
        val shape = RoundedCornerShape(corner)
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .arrives("chip")
                .then(modifier)
                .height(36.dp)
                .clip(shape)
                .background(container, shape)
                .then(
                    if (!selected) Modifier.border(0.8.dp, palette.outlineVariant.copy(alpha = 0.55f), shape)
                    else Modifier
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
        ) {
            if (icon != null) {
                androidx.compose.material3.Icon(
                    icon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    val light = lightPage()
    val base = if (light) Color.Black else Color.White
    val contentColor = if (ink != Color.Unspecified) ink else base.copy(alpha = 0.9f)
    val selectedColor = base.copy(alpha = if (light) 0.1f else 0.3f)
    val glowUnselected = base.copy(alpha = if (light) 0.05f else 0.2f)

    LiquidButton(
        onClick = onClick,
        backdrop = backdrop,
        modifier = Modifier.arrives("chip").then(modifier),
        interactionScale = 1.03f,
        stretch = 0.3f,
        anchor = AnchorStretchSettings(),
        glowColor = if (selected) selectedColor else glowUnselected,
        glowRadius = 0.8f,
        // The theme's glow blur, which an explicit radius falls back to.
        glowBlurSigma = 4f,
        surfaceColor = if (selected) selectedColor else Color.Unspecified,
        contentHeight = CHIP_HEIGHT,
        contentPadding = 12.dp,
        // Glass with nothing read from behind: film, light and edge are what a
        // chip reads by, and sampling the page behind five of them is not.
        clear = true,
    ) {
        // One child, so the button's own 8 between children does not add to
        // upstream's 6 between the icon and the label.
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                androidx.compose.material3.Icon(
                    icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = androidx.compose.ui.Modifier.size(16.dp),
                )
            }
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Upstream's 8 dp of padding above and below a 14 sp line. */
private val CHIP_HEIGHT = 33.dp
