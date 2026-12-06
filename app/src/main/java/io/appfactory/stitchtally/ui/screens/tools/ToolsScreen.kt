package io.appfactory.stitchtally.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.engine.GaugeAndNeedleCalculator
import io.appfactory.stitchtally.domain.engine.GaugeCalculationResult
import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.SpacingErrorType
import io.appfactory.stitchtally.domain.engine.StitchSpacingCalculator
import io.appfactory.stitchtally.domain.engine.StitchSpacingResult
import io.appfactory.stitchtally.domain.engine.WeightHintKey
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.ui.components.ProPreviewGateCard
import io.appfactory.stitchtally.ui.components.StitchSpacingStrip
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle
import java.util.Locale

@Composable
fun ToolsScreen(
    state: ToolsUiState,
    onUpdateSpacing: (CraftType, ShapingMode, String, String) -> Unit,
    onUpdateForm: ((ToolsUiState) -> ToolsUiState) -> Unit,
    onAskAiShaping: () -> Unit,
    onAskAiYarnSub: () -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs =
        listOf(
            stringResource(R.string.tools_tab_spacing),
            stringResource(R.string.tools_tab_gauge),
            stringResource(R.string.tools_tab_ai_sub),
        )
    val hintsMap = WeightHintKey.entries.associateWith { stringResource(it.resId) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("tools_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "tools_header") {
            ToolsHeaderTabs(tabs = tabs, selectedTab = selectedTab, onSelect = { selectedTab = it })
        }
        when (selectedTab) {
            0 -> item(key = "spacing_calc_card") { SpacingCalculatorSection(state, onUpdateSpacing) }
            1 -> {
                item(key = "gauge_calc_card") { GaugeSwatchSection(state, onUpdateForm) }
                item(key = "size_chart_header") { SizeChartFilterSection(state, onUpdateForm) }
                val filteredSizes =
                    GaugeAndNeedleCalculator.filterSizes(
                        craftType = state.sizeChartCraft,
                        query = state.sizeChartQuery,
                        localizedHintProvider = { key -> hintsMap[key].orEmpty() },
                    )
                items(items = filteredSizes, key = { "size_${it.metricMm}" }) { entry ->
                    SizeChartRow(
                        metricMm = entry.metricMm,
                        usLabel =
                        if (state.sizeChartCraft == CraftType.KNITTING) entry.usKnitting else entry.usCrochet,
                        ukLabel = entry.ukSize,
                        weightHint = hintsMap[entry.weightHintKey] ?: entry.yarnWeightHint,
                    )
                }
            }
            else -> {
                item(key = "pro_ai_sub_section") {
                    if (state.tier != AppTier.PRO) {
                        ProPreviewGateCard(
                            title = stringResource(R.string.tools_pro_gate_title),
                            description = stringResource(R.string.tools_pro_gate_desc),
                            highlights =
                            listOf(
                                stringResource(R.string.tools_pro_gate_h1),
                                stringResource(R.string.tools_pro_gate_h2),
                                stringResource(R.string.tools_pro_gate_h3),
                            ),
                            onEnableProPreview = onEnableProPreview,
                        )
                    } else {
                        YarnSubAndAiSection(
                            state = state,
                            onUpdateForm = onUpdateForm,
                            onAskShaping = onAskAiShaping,
                            onAskYarnSub = onAskAiYarnSub,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsHeaderTabs(tabs: List<String>, selectedTab: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.tools_title),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { onSelect(idx) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    modifier = Modifier.testTag("tools_tab_$idx"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpacingCalculatorSection(state: ToolsUiState, onUpdate: (CraftType, ShapingMode, String, String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.tools_spacing_title), style = MaterialTheme.typography.titleLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CraftType.entries.forEach { craft ->
                    FilterChip(
                        selected = state.spacingCraft == craft,
                        onClick = { onUpdate(craft, state.spacingMode, state.spacingStitches, state.spacingChange) },
                        label = { Text(stringResource(craft.labelRes), maxLines = 1) },
                        modifier = Modifier.testTag("chip_spacing_craft_${craft.name.lowercase()}"),
                    )
                }
                ShapingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.spacingMode == mode,
                        onClick = { onUpdate(state.spacingCraft, mode, state.spacingStitches, state.spacingChange) },
                        label = { Text(stringResource(mode.labelRes), maxLines = 1) },
                        modifier = Modifier.testTag("chip_mode_${mode.name.lowercase()}"),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.spacingStitches,
                    onValueChange = {
                        onUpdate(state.spacingCraft, state.spacingMode, it.filter(Char::isDigit), state.spacingChange)
                    },
                    label = { Text(stringResource(R.string.tools_current_stitches)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_spacing_stitches"),
                )
                OutlinedTextField(
                    value = state.spacingChange,
                    onValueChange = {
                        onUpdate(state.spacingCraft, state.spacingMode, state.spacingStitches, it.filter(Char::isDigit))
                    },
                    label = { Text(stringResource(R.string.tools_stitches_delta)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_spacing_change"),
                )
            }
            SpacingResultBox(result = state.spacingResult)
        }
    }
}

@Composable
private fun SpacingResultBox(result: StitchSpacingResult) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (result.isValid) {
                Text(
                    text = stringResource(R.string.tools_stitches_arrow, result.startStitches, result.endStitches),
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = result.summaryInstruction,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("spacing_instruction_result"),
                )
                StitchSpacingStrip(slots = result.visualSlots)
            } else {
                Text(
                    text = localizedSpacingError(result),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("spacing_error_result"),
                )
            }
        }
    }
}

@Composable
private fun localizedSpacingError(result: StitchSpacingResult): String = when (result.errorType) {
    SpacingErrorType.NON_POSITIVE_START -> stringResource(R.string.spacing_err_start_min)
    SpacingErrorType.MAX_START_EXCEEDED ->
        stringResource(R.string.spacing_err_start_max, StitchSpacingCalculator.MAX_STITCH_LIMIT)
    SpacingErrorType.NON_POSITIVE_CHANGE -> stringResource(R.string.spacing_err_change_min)
    SpacingErrorType.MAX_CHANGE_EXCEEDED ->
        stringResource(R.string.spacing_err_change_max, StitchSpacingCalculator.MAX_STITCH_LIMIT)
    SpacingErrorType.EXCESSIVE_DECREASE ->
        stringResource(
            R.string.spacing_err_excess_dec,
            result.changeCount,
            result.startStitches,
            result.startStitches / 2,
        )
    SpacingErrorType.EXCESSIVE_INCREASE ->
        stringResource(R.string.spacing_err_excess_inc, result.startStitches)
    null -> result.errorMessage.orEmpty()
}

@Composable
private fun GaugeSwatchSection(state: ToolsUiState, onUpdateForm: ((ToolsUiState) -> ToolsUiState) -> Unit) {
    val unitLabel = stringResource(state.unit.shortLabelRes)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.tools_gauge_title), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.gaugeSwatchSts,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugeSwatchSts = v) } },
                    label = { Text(stringResource(R.string.tools_swatch_sts)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_swatch_sts"),
                )
                OutlinedTextField(
                    value = state.gaugeSwatchRows,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugeSwatchRows = v) } },
                    label = { Text(stringResource(R.string.tools_swatch_rows)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_swatch_rows"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.gaugeTargetW,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugeTargetW = v) } },
                    label = { Text(stringResource(R.string.tools_target_w, unitLabel)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_target_w"),
                )
                OutlinedTextField(
                    value = state.gaugeTargetL,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugeTargetL = v) } },
                    label = { Text(stringResource(R.string.tools_target_l, unitLabel)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_target_l"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.gaugeSwatchW,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugeSwatchW = v) } },
                    label = { Text(stringResource(R.string.tools_swatch_w, unitLabel)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_swatch_w"),
                )
                OutlinedTextField(
                    value = state.gaugeSwatchH,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugeSwatchH = v) } },
                    label = { Text(stringResource(R.string.tools_swatch_h, unitLabel)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_swatch_h"),
                )
                OutlinedTextField(
                    value = state.gaugePatternSts,
                    onValueChange = { v -> onUpdateForm { it.copy(gaugePatternSts = v) } },
                    label = { Text(stringResource(R.string.tools_pattern_sts)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_gauge_pattern_sts"),
                )
            }
            if (state.gaugeResult.isValid) {
                GaugeSummaryBanner(gauge = state.gaugeResult)
            }
        }
    }
}

@Composable
private fun GaugeSummaryBanner(gauge: GaugeCalculationResult) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("gauge_summary_banner"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.tools_gauge_cast_on, gauge.castOnStitches, gauge.totalRowsNeeded),
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            val metricGauge =
                stringResource(R.string.tools_gauge_per_10cm, gauge.stitchesPer10Cm, gauge.rowsPer10Cm)
            Text(
                text = metricGauge,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = stringResource(gauge.adviceType.resId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun SizeChartFilterSection(state: ToolsUiState, onUpdateForm: ((ToolsUiState) -> ToolsUiState) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.tools_size_chart_title), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CraftType.entries.forEach { craft ->
                FilterChip(
                    selected = state.sizeChartCraft == craft,
                    onClick = { onUpdateForm { it.copy(sizeChartCraft = craft) } },
                    label = { Text(stringResource(craft.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_size_craft_${craft.name.lowercase()}"),
                )
            }
        }
        OutlinedTextField(
            value = state.sizeChartQuery,
            onValueChange = { q -> onUpdateForm { it.copy(sizeChartQuery = q) } },
            label = { Text(stringResource(R.string.tools_size_chart_search)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_size_chart_search"),
        )
    }
}

@Composable
private fun SizeChartRow(metricMm: Double, usLabel: String, ukLabel: String, weightHint: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(Locale.US, "%.2f mm", metricMm).replace(".00", ".0"),
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = "$usLabel · $ukLabel",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = weightHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
