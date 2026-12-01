package io.appfactory.stitchtally.ui.screens.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.domain.engine.GaugeAndNeedleCalculator
import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.components.ProPreviewGateCard
import io.appfactory.stitchtally.ui.components.StitchSpacingStrip
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle
import java.util.Locale

@Composable
fun ToolsScreen(
    state: ToolsUiState,
    onUpdateSpacing: (CraftType, ShapingMode, String, String) -> Unit,
    onUpdateGauge: (String, String, String, String, String, String, String) -> Unit,
    onUpdateSizeFilter: (CraftType, String) -> Unit,
    onUpdateYarnSub: (YarnWeightCategory, String, String, YarnWeightCategory, String, String, String) -> Unit,
    onAskAiShaping: () -> Unit,
    onAskAiYarnSub: () -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Spacing", "Gauge & Sizes", "AI & Sub")

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("tools_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "tools_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Atelier Calculators",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("tools_tab_$idx"),
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item(key = "spacing_calc_card") {
                    SpacingCalculatorSection(
                        state = state,
                        onUpdate = onUpdateSpacing,
                    )
                }
            }
            1 -> {
                item(key = "gauge_calc_card") {
                    GaugeSwatchSection(state = state, onUpdate = onUpdateGauge)
                }
                item(key = "size_chart_header") {
                    SizeChartFilterSection(state = state, onUpdate = onUpdateSizeFilter)
                }
                val filteredSizes = GaugeAndNeedleCalculator.filterSizes(state.sizeChartCraft, state.sizeChartQuery)
                items(items = filteredSizes, key = { "size_${it.metricMm}" }) { entry ->
                    SizeChartRow(
                        metricMm = entry.metricMm,
                        usLabel =
                            if (state.sizeChartCraft == CraftType.KNITTING) entry.usKnitting else entry.usCrochet,
                        ukLabel = entry.ukSize,
                        weightHint = entry.yarnWeightHint,
                    )
                }
            }
            else -> {
                item(key = "pro_ai_sub_section") {
                    if (state.tier != AppTier.PRO) {
                        ProPreviewGateCard(
                            title = "Yarn Sub & AI Pattern Helper",
                            description =
                                "Estimate exact skeins across yarn weights and translate shaping math " +
                                    "into plain instructions.",
                            highlights =
                                listOf(
                                    "Grist (m/100g) compatibility check & 10% dye-lot buffer",
                                    "AI Pattern & Yarn-Sub Helper (Gemini on Play / Offline Engine on FOSS)",
                                    "100% offline fallback with zero account required",
                                ),
                            onEnableProPreview = onEnableProPreview,
                        )
                    } else {
                        YarnSubAndAiSection(
                            state = state,
                            onUpdate = onUpdateYarnSub,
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
private fun SpacingCalculatorSection(
    state: ToolsUiState,
    onUpdate: (CraftType, ShapingMode, String, String) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Even Increase / Decrease Spacing", style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CraftType.entries.forEach { craft ->
                    FilterChip(
                        selected = state.spacingCraft == craft,
                        onClick = { onUpdate(craft, state.spacingMode, state.spacingStitches, state.spacingChange) },
                        label = { Text(craft.label, maxLines = 1) },
                    )
                }
                ShapingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.spacingMode == mode,
                        onClick = { onUpdate(state.spacingCraft, mode, state.spacingStitches, state.spacingChange) },
                        label = { Text(mode.label, maxLines = 1) },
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
                    label = { Text("Current Stitches") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_spacing_stitches"),
                )
                OutlinedTextField(
                    value = state.spacingChange,
                    onValueChange = {
                        onUpdate(state.spacingCraft, state.spacingMode, state.spacingStitches, it.filter(Char::isDigit))
                    },
                    label = { Text("Stitches +/-") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_spacing_change"),
                )
            }
            val result = state.spacingResult
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (result.isValid) {
                        Text(
                            text = "${result.startStitches} sts -> ${result.endStitches} sts",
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
                            text = result.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GaugeSwatchSection(
    state: ToolsUiState,
    onUpdate: (String, String, String, String, String, String, String) -> Unit,
) {
    val unitLabel = state.unit.shortLabel
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Gauge Swatch Calculator", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.gaugeSwatchSts,
                    onValueChange = {
                        onUpdate(
                            it,
                            state.gaugeSwatchRows,
                            state.gaugeSwatchW,
                            state.gaugeSwatchH,
                            state.gaugeTargetW,
                            state.gaugeTargetL,
                            state.gaugePatternSts,
                        )
                    },
                    label = { Text("Swatch Sts") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.gaugeSwatchRows,
                    onValueChange = {
                        onUpdate(
                            state.gaugeSwatchSts,
                            it,
                            state.gaugeSwatchW,
                            state.gaugeSwatchH,
                            state.gaugeTargetW,
                            state.gaugeTargetL,
                            state.gaugePatternSts,
                        )
                    },
                    label = { Text("Swatch Rows") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.gaugeTargetW,
                    onValueChange = {
                        onUpdate(
                            state.gaugeSwatchSts,
                            state.gaugeSwatchRows,
                            state.gaugeSwatchW,
                            state.gaugeSwatchH,
                            it,
                            state.gaugeTargetL,
                            state.gaugePatternSts,
                        )
                    },
                    label = { Text("Target W ($unitLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.gaugeTargetL,
                    onValueChange = {
                        onUpdate(
                            state.gaugeSwatchSts,
                            state.gaugeSwatchRows,
                            state.gaugeSwatchW,
                            state.gaugeSwatchH,
                            state.gaugeTargetW,
                            it,
                            state.gaugePatternSts,
                        )
                    },
                    label = { Text("Target L ($unitLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            val gauge = state.gaugeResult
            if (gauge.isValid) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Cast On ${gauge.castOnStitches} sts · Work ${gauge.totalRowsNeeded} rows",
                            style = TabularMetricStyle,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        val metricGauge =
                            String.format(
                                Locale.US,
                                "%.1f sts x %.1f rows per 10 cm",
                                gauge.stitchesPer10Cm,
                                gauge.rowsPer10Cm,
                            )
                        Text(
                            text = metricGauge,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = gauge.needleAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeChartFilterSection(
    state: ToolsUiState,
    onUpdate: (CraftType, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("US · Metric · UK Size Chart", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CraftType.entries.forEach { craft ->
                FilterChip(
                    selected = state.sizeChartCraft == craft,
                    onClick = { onUpdate(craft, state.sizeChartQuery) },
                    label = { Text(craft.label, maxLines = 1) },
                )
            }
        }
        OutlinedTextField(
            value = state.sizeChartQuery,
            onValueChange = { onUpdate(state.sizeChartCraft, it) },
            label = { Text("Search mm, US, UK, or yarn weight") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SizeChartRow(
    metricMm: Double,
    usLabel: String,
    ukLabel: String,
    weightHint: String,
) {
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
            Column(horizontalAlignment = Alignment.End) {
                Text("$usLabel · $ukLabel", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    text = weightHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun YarnSubAndAiSection(
    state: ToolsUiState,
    onUpdate: (YarnWeightCategory, String, String, YarnWeightCategory, String, String, String) -> Unit,
    onAskShaping: () -> Unit,
    onAskYarnSub: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Yarn Sub & Yardage Estimator",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    ProBadgePill()
                }
                Text("Pattern Weight", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YarnWeightCategory.entries.forEach { weight ->
                        FilterChip(
                            selected = state.subPatternWeight == weight,
                            onClick = {
                                onUpdate(
                                    weight,
                                    state.subPatternMeters,
                                    state.subPatternSkeins,
                                    state.subAltWeight,
                                    state.subAltMeters,
                                    state.subFiberNote,
                                    state.aiQuestion,
                                )
                            },
                            label = { Text(weight.name.lowercase().replaceFirstChar(Char::uppercase), maxLines = 1) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.subPatternSkeins,
                        onValueChange = {
                            onUpdate(
                                state.subPatternWeight,
                                state.subPatternMeters,
                                it,
                                state.subAltWeight,
                                state.subAltMeters,
                                state.subFiberNote,
                                state.aiQuestion,
                            )
                        },
                        label = { Text("Pattern Skeins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.subAltMeters,
                        onValueChange = {
                            onUpdate(
                                state.subPatternWeight,
                                state.subPatternMeters,
                                state.subPatternSkeins,
                                state.subAltWeight,
                                it.filter(Char::isDigit),
                                state.subFiberNote,
                                state.aiQuestion,
                            )
                        },
                        label = { Text("Sub m/skein") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                val sub = state.subResult
                if (sub.isValid) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Buy ${sub.skeinsToBuy} skeins (${sub.adjustedSubMeters} m incl. 10% buffer)",
                                style = TabularMetricStyle,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "${sub.compatibility.label} · ${sub.drapeGuidance}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = "AI Pattern & Yarn-Sub Helper",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Engine: ${state.aiEngineSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = state.aiQuestion,
                    onValueChange = {
                        onUpdate(
                            state.subPatternWeight,
                            state.subPatternMeters,
                            state.subPatternSkeins,
                            state.subAltWeight,
                            state.subAltMeters,
                            state.subFiberNote,
                            it,
                        )
                    },
                    label = { Text("Optional shaping or fiber question") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_ai_question"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAskShaping,
                        enabled = !state.aiLoading,
                        modifier = Modifier.weight(1f).testTag("btn_ai_shaping"),
                    ) {
                        Text("Explain Row", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onAskYarnSub,
                        enabled = !state.aiLoading,
                        modifier = Modifier.weight(1f).testTag("btn_ai_yarn_sub"),
                    ) {
                        Text("Advise Yarn Sub", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (state.aiLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Drafting pattern advice...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                state.aiResponse?.let { reply ->
                    HorizontalDivider()
                    Text(
                        text = reply.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("ai_advisor_headline"),
                    )
                    Text(text = reply.plainInstructions, style = MaterialTheme.typography.bodyMedium)
                    reply.tips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Source: ${reply.sourceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}
