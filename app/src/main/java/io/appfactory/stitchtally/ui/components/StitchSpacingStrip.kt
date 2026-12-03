package io.appfactory.stitchtally.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.domain.engine.StitchSlotKind

/**
 * Visualizes balanced Bresenham stitch distribution as a row of knitted wool beads,
 * highlighting increase/decrease points in madder-rose against plain linen stitches.
 */
@Composable
fun StitchSpacingStrip(slots: List<StitchSlotKind>, modifier: Modifier = Modifier) {
    if (slots.isEmpty()) return
    val baseColor = MaterialTheme.colorScheme.outlineVariant
    val actionColor = MaterialTheme.colorScheme.primary
    val threadColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        val midY = size.height / 2f
        drawLine(
            color = threadColor,
            start = Offset(8.dp.toPx(), midY),
            end = Offset(size.width - 8.dp.toPx(), midY),
            strokeWidth = 2.dp.toPx(),
        )
        val count = slots.size
        val usableWidth = (size.width - 20.dp.toPx()).coerceAtLeast(1f)
        val step = if (count > 1) usableWidth / (count - 1) else 0f
        val isRtl = layoutDirection == LayoutDirection.Rtl
        slots.forEachIndexed { idx, kind ->
            val offset = 10.dp.toPx() + (idx * step)
            val x = if (isRtl) size.width - offset else offset
            val isAction = kind == StitchSlotKind.ACTION
            drawCircle(
                color = if (isAction) actionColor else baseColor,
                radius = if (isAction) 5.5.dp.toPx() else 3.2.dp.toPx(),
                center = Offset(x, midY),
            )
        }
    }
}
