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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.components.ProPreviewGateCard
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsUiState
import io.appfactory.stitchtally.ui.screens.settings.NewYarnSkeinDraft
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle

@Composable
fun YarnStashScreen(
    state: AtelierSettingsUiState,
    onAddSkein: (NewYarnSkeinDraft) -> Unit,
    onMutateSkein: (YarnSkein, Double, Boolean) -> Unit,
    onExportPdfCard: () -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedWeight by rememberSaveable { mutableStateOf<YarnWeightCategory?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteSkein by remember { mutableStateOf<YarnSkein?>(null) }

    val filtered =
        if (selectedWeight == null) state.yarnStash else state.yarnStash.filter { it.weightCategory == selectedWeight }
    val isMetric = state.preferences.preferredUnit == MeasurementUnit.METRIC_CM
    val totalLabel =
        if (isMetric) {
            stringResource(R.string.stash_unit_meters, filtered.sumOf { it.remainingMeters })
        } else {
            stringResource(R.string.stash_unit_yards, filtered.sumOf { it.remainingYards })
        }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("stash_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        stashListContent(
            state = state,
            filtered = filtered,
            params =
            StashListParams(
                selectedWeight = selectedWeight,
                isMetric = isMetric,
                totalLabel = totalLabel,
                onSelectWeight = { selectedWeight = it },
                onAddClick = { showAddDialog = true },
                onExportPdfCard = onExportPdfCard,
                onEnableProPreview = onEnableProPreview,
                onMutate = { skein, delta, delete ->
                    if (delete) pendingDeleteSkein = skein else onMutateSkein(skein, delta, false)
                },
            ),
        )
    }

    YarnStashDialogs(
        state = state,
        showAddDialog = showAddDialog,
        pendingDeleteSkein = pendingDeleteSkein,
        onDismissAdd = { showAddDialog = false },
        onAddSkein = onAddSkein,
        onDismissDelete = { pendingDeleteSkein = null },
        onConfirmDelete = { target ->
            onMutateSkein(target, 0.0, true)
            pendingDeleteSkein = null
        },
    )
}

@Composable
private fun YarnStashDialogs(
    state: AtelierSettingsUiState,
    showAddDialog: Boolean,
    pendingDeleteSkein: YarnSkein?,
    onDismissAdd: () -> Unit,
    onAddSkein: (NewYarnSkeinDraft) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: (YarnSkein) -> Unit,
) {
    if (showAddDialog && state.tier == AppTier.PRO) {
        val activeProjId =
            state.projects.firstOrNull { it.id == state.preferences.activeProjectId }?.id
                ?: state.projects.firstOrNull()?.id
        AddYarnSkeinDialog(activeProjectId = activeProjId, onDismiss = onDismissAdd, onAdd = onAddSkein)
    }
    pendingDeleteSkein?.let { target ->
        DeleteSkeinConfirmDialog(
            skein = target,
            onDismiss = onDismissDelete,
            onConfirm = { onConfirmDelete(target) },
        )
    }
}

private data class StashListParams(
    val selectedWeight: YarnWeightCategory?,
    val isMetric: Boolean,
    val totalLabel: String,
    val onSelectWeight: (YarnWeightCategory?) -> Unit,
    val onAddClick: () -> Unit,
    val onExportPdfCard: () -> Unit,
    val onEnableProPreview: () -> Unit,
    val onMutate: (YarnSkein, Double, Boolean) -> Unit,
)

private fun androidx.compose.foundation.lazy.LazyListScope.stashListContent(
    state: AtelierSettingsUiState,
    filtered: List<YarnSkein>,
    params: StashListParams,
) {
    item(key = "stash_header") {
        StashHeaderRow(isPro = state.tier == AppTier.PRO, onAddClick = params.onAddClick)
    }
    if (state.tier != AppTier.PRO) {
        item(key = "stash_pro_gate") {
            ProPreviewGateCard(
                title = stringResource(R.string.stash_gate_title),
                description = stringResource(R.string.stash_gate_desc),
                highlights =
                listOf(
                    stringResource(R.string.stash_gate_h1),
                    stringResource(R.string.stash_gate_h2),
                    stringResource(R.string.stash_gate_h3),
                ),
                onEnableProPreview = params.onEnableProPreview,
            )
        }
    } else {
        item(key = "stash_summary") {
            StashSummaryCard(
                totalSkeins = filtered.sumOf { it.remainingSkeins },
                totalDistanceLabel = params.totalLabel,
                onExportPdfCard = params.onExportPdfCard,
            )
        }
        item(key = "stash_weight_filter") {
            StashWeightFilterRow(selected = params.selectedWeight, onSelect = params.onSelectWeight)
        }
        if (filtered.isEmpty()) {
            item(key = "stash_empty") {
                Text(
                    text = stringResource(R.string.stash_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(items = filtered, key = { "skein_${it.id}" }) { skein ->
                YarnSkeinCard(
                    skein = skein,
                    allocatedProjectTitle = state.projects.firstOrNull { it.id == skein.allocatedProjectId }?.title,
                    isMetric = params.isMetric,
                    onMutate = { delta, delete -> params.onMutate(skein, delta, delete) },
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteSkeinConfirmDialog(skein: YarnSkein, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_remove_skein_title)) },
        text = {
            Text(
                stringResource(R.string.dialog_remove_skein_body, skein.brandName, skein.colorway),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_delete_skein")) {
                Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun StashHeaderRow(isPro: Boolean, onAddClick: () -> Unit) {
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
                text = stringResource(R.string.stash_title),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ProBadgePill()
        }
        if (isPro) {
            OutlinedButton(onClick = onAddClick, modifier = Modifier.testTag("btn_add_yarn_skein")) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.stash_add_yarn), maxLines = 1)
            }
        }
    }
}

@Composable
private fun StashWeightFilterRow(selected: YarnWeightCategory?, onSelect: (YarnWeightCategory?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.stash_all_weights), maxLines = 1) },
            modifier = Modifier.testTag("chip_stash_weight_all"),
        )
        YarnWeightCategory.entries.forEach { weight ->
            FilterChip(
                selected = selected == weight,
                onClick = { onSelect(weight) },
                label = { Text(stringResource(weight.shortLabelRes), maxLines = 1) },
                modifier = Modifier.testTag("chip_stash_weight_${weight.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun StashSummaryCard(totalSkeins: Double, totalDistanceLabel: String, onExportPdfCard: () -> Unit) {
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
                    text = stringResource(R.string.stash_total_summary, totalSkeins, totalDistanceLabel),
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("stash_total_summary"),
                )
                Text(
                    text = stringResource(R.string.stash_inventory_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            OutlinedButton(onClick = onExportPdfCard, modifier = Modifier.testTag("btn_export_pdf_card")) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.stash_pdf_card), maxLines = 1)
            }
        }
    }
}

@Composable
private fun YarnSkeinCard(
    skein: YarnSkein,
    allocatedProjectTitle: String?,
    isMetric: Boolean,
    onMutate: (Double, Boolean) -> Unit,
) {
    val lengthText =
        if (isMetric) {
            stringResource(R.string.stash_unit_meters, skein.remainingMeters)
        } else {
            stringResource(R.string.stash_unit_yards, skein.remainingYards)
        }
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
                        text = "${stringResource(skein.weightCategory.labelRes)} · ${skein.fiberContent}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(text = lengthText, style = TabularMetricStyle, color = MaterialTheme.colorScheme.primary)
            }
            SkeinMetaAndActions(
                skein = skein,
                allocatedProjectTitle = allocatedProjectTitle,
                onMutate = onMutate,
            )
        }
    }
}

@Composable
private fun SkeinMetaAndActions(
    skein: YarnSkein,
    allocatedProjectTitle: String?,
    onMutate: (Double, Boolean) -> Unit,
) {
    val dyeLotText = if (skein.dyeLot.isNotBlank()) stringResource(R.string.stash_dye_lot, skein.dyeLot) else ""
    val allocText =
        if (allocatedProjectTitle != null) stringResource(R.string.stash_allocated, allocatedProjectTitle) else ""
    val metaLine = listOf(dyeLotText, allocText).filter { it.isNotBlank() }.joinToString(" · ")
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
            text = stringResource(R.string.stash_skeins_left, skein.remainingSkeins, skein.totalSkeins),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row {
            IconButton(
                onClick = { onMutate(-0.5, false) },
                modifier = Modifier.testTag("btn_skein_dec_${skein.id}"),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.stash_use_half_cd))
            }
            IconButton(
                onClick = { onMutate(0.5, false) },
                modifier = Modifier.testTag("btn_skein_inc_${skein.id}"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.stash_add_half_cd))
            }
            IconButton(
                onClick = { onMutate(0.0, true) },
                modifier = Modifier.testTag("btn_skein_del_${skein.id}"),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.stash_delete_skein_cd))
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AddYarnSkeinDialog(activeProjectId: Long?, onDismiss: () -> Unit, onAdd: (NewYarnSkeinDraft) -> Unit) {
    var brand by remember { mutableStateOf("") }
    var colorway by remember { mutableStateOf("") }
    var dyeLot by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf(YarnWeightCategory.DK) }
    var fiber by remember { mutableStateOf("100% Merino Wool") }
    var skeins by remember { mutableStateOf("3") }
    var meters by remember { mutableStateOf("220") }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_add_yarn_title)) },
        text = {
            AddYarnFormFields(
                brand = brand,
                colorway = colorway,
                dyeLot = dyeLot,
                weight = weight,
                fiber = fiber,
                skeins = skeins,
                meters = meters,
                onBrand = { brand = it },
                onColorway = { colorway = it },
                onDyeLot = { dyeLot = it },
                onWeight = { weight = it },
                onFiber = { fiber = it },
                onSkeins = { skeins = it },
                onMeters = { meters = it.filter(Char::isDigit) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        NewYarnSkeinDraft(
                            brandName = brand,
                            colorway = colorway,
                            dyeLot = dyeLot,
                            weight = weight,
                            fiber = fiber,
                            skeins = skeins.toDoubleOrNull() ?: 2.0,
                            metersPerSkein = meters.toIntOrNull() ?: 220,
                            allocatedProjectId = activeProjectId,
                        ),
                    )
                    onDismiss()
                },
                enabled = brand.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_add_yarn"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_delete_skein")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun AddYarnFormFields(
    brand: String,
    colorway: String,
    dyeLot: String,
    weight: YarnWeightCategory,
    fiber: String,
    skeins: String,
    meters: String,
    onBrand: (String) -> Unit,
    onColorway: (String) -> Unit,
    onDyeLot: (String) -> Unit,
    onWeight: (YarnWeightCategory) -> Unit,
    onFiber: (String) -> Unit,
    onSkeins: (String) -> Unit,
    onMeters: (String) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = brand,
            onValueChange = onBrand,
            label = { Text(stringResource(R.string.field_yarn_brand)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_yarn_brand"),
        )
        OutlinedTextField(
            value = colorway,
            onValueChange = onColorway,
            label = { Text(stringResource(R.string.field_colorway)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_yarn_colorway"),
        )
        OutlinedTextField(
            value = dyeLot,
            onValueChange = onDyeLot,
            label = { Text(stringResource(R.string.field_dye_lot)) },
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
                    onClick = { onWeight(cat) },
                    label = { Text(stringResource(cat.shortLabelRes), maxLines = 1) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = skeins,
                onValueChange = onSkeins,
                label = { Text(stringResource(R.string.field_skeins)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = meters,
                onValueChange = onMeters,
                label = { Text(stringResource(R.string.field_meters_per_skein)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = fiber,
            onValueChange = onFiber,
            label = { Text(stringResource(R.string.field_fiber_content)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
