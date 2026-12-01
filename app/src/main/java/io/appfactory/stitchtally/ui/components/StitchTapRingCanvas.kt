package io.appfactory.stitchtally.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.ui.theme.TabularCounterStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signature Merino Wool Atelier interactive Canvas: Giant Tactile Stitch-Tap Ring.
 * Features a linen-stitched outer track, madder-rose progress arc, eucalyptus-sage bead markers
 * around the ring, spring-animated medallion press, and tabular numeric roll.
 */
@Composable
fun StitchTapRingCanvas(
    currentRow: Int,
    targetRows: Int,
    beadCount: Int,
    filledBeads: Int,
    canUndo: Boolean,
    hapticsEnabled: Boolean,
    milestoneActive: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var pulseTrigger by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pulseTrigger) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "ring_scale",
    )

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger) {
            delay(90L)
            pulseTrigger = false
        }
    }

    val rawProgress =
        if (targetRows > 0) {
            (currentRow.toFloat() / targetRows.toFloat()).coerceIn(0f, 1f)
        } else {
            ((currentRow % 20).toFloat() / 20f).coerceIn(0f, 1f)
        }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "arc_progress",
    )

    val colors = MaterialTheme.colorScheme
    val safeBeadCount = beadCount.coerceIn(4, 16)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FilledTonalIconButton(
                onClick = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrement()
                },
                enabled = currentRow > 0,
                modifier = Modifier.size(52.dp).testTag("btn_decrement_row"),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrement row by one")
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "-1",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Box(
            modifier =
                Modifier
                    .size(228.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .testTag("tap_ring_canvas")
                    .semantics {
                        contentDescription = "Tap ring to count next row. Current row $currentRow"
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        pulseTrigger = true
                        if (hapticsEnabled) {
                            val type =
                                if (milestoneActive) {
                                    HapticFeedbackType.LongPress
                                } else {
                                    HapticFeedbackType.TextHandleMove
                                }
                            haptic.performHapticFeedback(type)
                        }
                        onIncrement()
                    },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                val ringInset = 24.dp.toPx()
                val arcSize = Size(size.width - ringInset * 2, size.height - ringInset * 2)
                val topLeft = Offset(ringInset, ringInset)
                val center = Offset(size.width / 2f, size.height / 2f)
                val innerRadius = (size.minDimension / 2f) - ringInset - strokeWidth

                // Soft wool medallion center
                drawCircle(
                    color = if (milestoneActive) colors.tertiaryContainer else colors.surfaceContainerLow,
                    radius = innerRadius,
                    center = center,
                )
                // Linen stitch track
                drawArc(
                    color = colors.surfaceContainerHigh,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                // Madder-rose progress arc
                drawArc(
                    color = if (milestoneActive) colors.tertiary else colors.primary,
                    startAngle = -90f,
                    sweepAngle = (animatedProgress * 360f).coerceAtLeast(if (currentRow > 0) 6f else 0f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                // Knitted eucalyptus bead markers around outer orbit
                val beadOrbit = (size.minDimension / 2f) - 8.dp.toPx()
                for (i in 0 until safeBeadCount) {
                    val angleRad = ((-90.0 + (360.0 / safeBeadCount) * i) * PI / 180.0)
                    val bx = center.x + (beadOrbit * cos(angleRad)).toFloat()
                    val by = center.y + (beadOrbit * sin(angleRad)).toFloat()
                    val isLit = i < filledBeads
                    drawCircle(
                        color = if (isLit) colors.secondary else colors.outlineVariant,
                        radius = if (isLit) 4.5.dp.toPx() else 3.dp.toPx(),
                        center = Offset(bx, by),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ROW",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                AnimatedContent(
                    targetState = currentRow,
                    transitionSpec = {
                        val direction = if (targetState >= initialState) 1 else -1
                        (slideInVertically { it / 2 * direction } + fadeIn()) togetherWith
                            (slideOutVertically { -it / 2 * direction } + fadeOut())
                    },
                    label = "row_counter_roll",
                ) { rowNum ->
                    Text(
                        text = rowNum.toString(),
                        style = TabularCounterStyle,
                        color = colors.onSurface,
                        maxLines = 1,
                        modifier = Modifier.testTag("primary_row_value"),
                    )
                }
                val subLabel =
                    if (targetRows > 0) {
                        "of $targetRows · Tap +1"
                    } else {
                        "Tap anywhere +1"
                    }
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FilledTonalIconButton(
                onClick = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUndo()
                },
                enabled = canUndo,
                modifier = Modifier.size(52.dp).testTag("btn_undo_row"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo last row change")
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Undo",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
