package dev.lelonio.square.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lelonio.square.R
import dev.lelonio.square.ui.theme.Expressive
import dev.lelonio.square.ui.theme.ExpressiveMotion
import dev.lelonio.square.ui.theme.isExpressiveUi

/**
 * A question with one answer that takes something away: upstream's
 * GlassActionSheet, the answer in red over the cancel button.
 *
 * Drawn for [target] while there is one, and for the last one while the
 * sheet leaves, so it slides away rather than vanishing.
 *
 * The cancel button is the one under the thumb, and the destructive answer
 * the one that has to be reached for: deleting a playlist cannot be taken
 * back.
 */
@Composable
fun <T : Any> ConfirmDialog(
    target: T?,
    title: @Composable (T) -> String,
    message: @Composable (T) -> String,
    confirmLabel: String,
    onConfirm: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    var last by remember { mutableStateOf(target) }
    if (target != null && target != last) last = target
    val shown = target ?: last
    if (isExpressiveUi()) {
        val visible = target != null
        val open = remember { MutableTransitionState(false) }
        open.targetState = visible
        val active = open.currentState || open.targetState
        val dismiss by rememberUpdatedState(onDismiss)
        val confirm by rememberUpdatedState(onConfirm)
        val currentTarget by rememberUpdatedState(target)
        val titleText = shown?.let { title(it) }.orEmpty()
        val messageText = shown?.let { message(it) }.orEmpty()
        val cancelLabel = stringResource(R.string.cancel)

        HostedSheet(active) {
            val palette = Expressive
            Box(Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visibleState = open,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.matchParentSize(),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.50f))
                            .clickable(interactionSource = null, indication = null, onClick = dismiss),
                    )
                }
                AnimatedVisibility(
                    visibleState = open,
                    enter = scaleIn(ExpressiveMotion.spatialSpring(), initialScale = 0.88f) + fadeIn(tween(180)),
                    exit = scaleOut(tween(150), targetScale = 0.92f) + fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                ) {
                    BackHandler(enabled = visible, onBack = dismiss)
                    val shape = RoundedCornerShape(28.dp)
                    Column(
                        Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .shadow(
                                elevation = 18.dp,
                                shape = shape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = if (palette.dark) 0.38f else 0.14f),
                                spotColor = Color.Black.copy(alpha = if (palette.dark) 0.44f else 0.18f),
                            )
                            .clip(shape)
                            .background(palette.surfaceContainerHigh, shape)
                            .border(
                                0.8.dp,
                                palette.outlineVariant.copy(alpha = if (palette.dark) 0.42f else 0.52f),
                                shape,
                            )
                            .clickable(interactionSource = null, indication = null) {}
                            .padding(24.dp),
                    ) {
                        if (titleText.isNotEmpty()) {
                            Text(
                                titleText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.onSurface,
                            )
                        }
                        if (messageText.isNotEmpty()) {
                            Text(
                                messageText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExpressiveDialogPill(
                                label = cancelLabel,
                                containerColor = palette.secondaryContainer,
                                contentColor = palette.onSecondaryContainer,
                                onClick = dismiss,
                                modifier = Modifier.weight(1f),
                            )
                            ExpressiveDialogPill(
                                label = confirmLabel,
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                                onClick = { currentTarget?.let(confirm) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        return
    }
    GlassActionSheet(
        visible = target != null,
        onDismiss = onDismiss,
        title = shown?.let { title(it) },
        message = shown?.let { message(it) },
    ) {
        GlassActionSheetAction(
            label = confirmLabel,
            style = GlassActionSheetStyle.Destructive,
            onClick = { target?.let(onConfirm) },
        )
    }
}

@Composable
private fun ExpressiveDialogPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = ExpressiveMotion.fastSpatialSpring(),
        label = "expDialogPillScale",
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
