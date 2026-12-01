package io.appfactory.stitchtally.ui.screens.stash

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.components.ProPreviewGateCard
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsUiState
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle
import java.util.Locale

@Composable
fun YarnStashScreen(
    state: AtelierSettingsUiState,
    onAddSkein: (String, String, String, YarnWeightCategory, String, Double, Int, Long?) -> Unit,
    onAdjustSkein: (YarnSkein, Double) -> Unit,
    onDeleteSkein: (Long) -> Unit,
    onExportPdfCard: () -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedWeight by remember { mutableStateOf<YarnWeightCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered =
        if (selectedWeight == null) {
            state.yarnStash
        } else {
            state.yarnStash.filter { it.weightCategory == selectedWeight }
        }
    val totalMeters = filtered.sumOf { it.remainingMeters }
    val totalYards = filtered.sumOf { it.remainingYards }
    val totalSkeins = filtered.sumOf { it.remainingSkeins }
    val isMetric = state.preferences.preferredUnit == MeasurementUnit.METRIC_CM

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("stash_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "stash_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Yarn Stash",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ProBadgePill()
                }
                if (state.tier == AppTier.PRO) {
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("btn_add_yarn_skein"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Yarn", maxLines = 1)
                    }
                }
            }
        }

        if (state.tier != AppTier.PRO) {
            item(key = "stash_pro_gate") {
                ProPreviewGateCard(
                    title = "Offline Yarn Stash & Dye-Lot Vault",
                    description =
                        "Track every skein, dye lot, fiber weight, remaining yardage, " +
                            "and project allocation 100% offline.",
                    highlights =
                        listOf(
                            "Filter inventory by yarn weight (Lace to Super Bulky)",
                            "Tap -0.5 / +0.5 skein buttons as you knit or crochet",
                            "Export Printable Project Card PDF & full JSON backups",
                        ),
                    onEnableProPreview = onEnableProPreview,
                )
            }
        } else {
            item(key = "stash_summary") {
                StashSummaryCard(
                    totalSkeins = totalSkeins,
                    totalDistanceLabel = if (isMetric) "$totalMeters m" else "$totalYards yd",
                    onExportPdfCard = onExportPdfCard,
                )
            }
            item(key = "stash_weight_filter") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedWeight == null,
                        onClick = { selectedWeight = null },
                        label = { Text("All Weights", maxLines = 1) },
                    )
                    YarnWeightCategory.entries.forEach { weight ->
                        FilterChip(
                            selected = selectedWeight == weight,
                            onClick = { selectedWeight = weight },
                            label = { Text(weight.name.lowercase().replaceFirstChar(Char::uppercase), maxLines = 1) },
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item(key = "stash_empty") {
                    Text(
                        text = "No skeins in this filter yet. Tap Add Yarn to log your first dye lot.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(items = filtered, key = { "skein_${it.id}" }) { skein ->
                    val projectTitle = state.projects.firstOrNull { it.id == skein.allocatedProjectId }?.title
                    YarnSkeinCard(
                        skein = skein,
                        allocatedProjectTitle = projectTitle,
                        isMetric = isMetric,
                        onAdjust = { delta -> onAdjustSkein(skein, delta) },
                        onDelete = { onDeleteSkein(skein.id) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddYarnSkeinDialog(
            activeProjectId = state.projects.firstOrNull()?.id,
            onDismiss = { showAddDialog = false },
            onAdd = onAddSkein,
        )
    }
}

@Composable
private fun StashSummaryCard(
    totalSkeins: Double,
    totalDistanceLabel: String,
    onExportPdfCard: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.US, "%.1f skeins · %s", totalSkeins, totalDistanceLabel),
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("stash_total_summary"),
                )
                Text(
                    text = "Offline Atelier Inventory",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            OutlinedButton(onClick = onExportPdfCard, modifier = Modifier.testTag("btn_export_pdf_card")) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF Card", maxLines = 1)
            }
        }
    }
}

@Composable
private fun YarnSkeinCard(
    skein: YarnSkein,
    allocatedProjectTitle: String?,
    isMetric: Boolean,
    onAdjust: (Double) -> Unit,
    onDelete: () -> Unit,
) {
    val lengthText = if (isMetric) "${skein.remainingMeters} m" else "${skein.remainingYards} yd"
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("yarn_skein_card_${skein.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${skein.brandName} · ${skein.colorway}",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${skein.weightCategory.label} · ${skein.fiberContent}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = lengthText,
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            val metaLine =
                buildString {
                    if (skein.dyeLot.isNotBlank()) append("Dye Lot ${skein.dyeLot}")
                    if (allocatedProjectTitle != null) {
                        if (isNotEmpty()) append(" · ")
                        append("Allocated: $allocatedProjectTitle")
                    }
                }
            if (metaLine.isNotBlank()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text =
                        String.format(
                            Locale.US,
                            "%.1f / %.1f skeins left",
                            skein.remainingSkeins,
                            skein.totalSkeins,
                        ),
                    style = MaterialTheme.typography.labelMedium,
                )
                Row {
                    IconButton(onClick = { onAdjust(-0.5) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Use half skein")
                    }
                    IconButton(onClick = { onAdjust(0.5) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add half skein")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete yarn skein")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddYarnSkeinDialog(
    activeProjectId: Long?,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, YarnWeightCategory, String, Double, Int, Long?) -> Unit,
) {
    var brand by remember { mutableStateOf("") }
    var colorway by remember { mutableStateOf("") }
    var dyeLot by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf(YarnWeightCategory.DK) }
    var fiber by remember { mutableStateOf("100% Merino Wool") }
    var skeins by remember { mutableStateOf("3") }
    var meters by remember { mutableStateOf("220") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Yarn to Stash") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Yarn Brand") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_yarn_brand"),
                )
                OutlinedTextField(
                    value = colorway,
                    onValueChange = { colorway = it },
                    label = { Text("Colorway") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_yarn_colorway"),
                )
                OutlinedTextField(
                    value = dyeLot,
                    onValueChange = { dyeLot = it },
                    label = { Text("Dye Lot #") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YarnWeightCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = weight == cat,
                            onClick = { weight = cat },
                            label = { Text(cat.name.lowercase().replaceFirstChar(Char::uppercase), maxLines = 1) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = skeins,
                        onValueChange = { skeins = it },
                        label = { Text("Skeins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = meters,
                        onValueChange = { meters = it.filter(Char::isDigit) },
                        label = { Text("Meters / skein") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = fiber,
                    onValueChange = { fiber = it },
                    label = { Text("Fiber Content") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        brand,
                        colorway,
                        dyeLot,
                        weight,
                        fiber,
                        skeins.toDoubleOrNull() ?: 2.0,
                        meters.toIntOrNull() ?: 220,
                        activeProjectId,
                    )
                    onDismiss()
                },
                enabled = brand.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_add_yarn"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
