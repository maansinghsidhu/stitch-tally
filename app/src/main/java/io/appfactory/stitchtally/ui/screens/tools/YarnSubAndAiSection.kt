package io.appfactory.stitchtally.ui.screens.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.domain.ai.AiAdvisorResponse
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle

@Composable
fun YarnSubAndAiSection(
    state: ToolsUiState,
    onUpdateForm: ((ToolsUiState) -> ToolsUiState) -> Unit,
    onAskShaping: () -> Unit,
    onAskYarnSub: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        YarnSubEstimatorCard(state = state, onUpdateForm = onUpdateForm)
        AiHelperCard(
            state = state,
            onUpdateForm = onUpdateForm,
            onAskShaping = onAskShaping,
            onAskYarnSub = onAskYarnSub,
        )
    }
}

@Composable
private fun YarnSubEstimatorCard(state: ToolsUiState, onUpdateForm: ((ToolsUiState) -> ToolsUiState) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Yarn Sub & Yardage Estimator",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                ProBadgePill()
            }
            YarnWeightFilterStrip(
                label = "Pattern Weight",
                selected = state.subPatternWeight,
                onSelect = { w -> onUpdateForm { it.copy(subPatternWeight = w) } },
            )
            YarnWeightFilterStrip(
                label = "Substitute Yarn Weight",
                selected = state.subAltWeight,
                onSelect = { w -> onUpdateForm { it.copy(subAltWeight = w) } },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.subPatternSkeins,
                    onValueChange = { v -> onUpdateForm { it.copy(subPatternSkeins = v) } },
                    label = { Text("Pat Skeins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.subPatternMeters,
                    onValueChange = { v -> onUpdateForm { it.copy(subPatternMeters = v.filter(Char::isDigit)) } },
                    label = { Text("Pat m/sk") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.subAltMeters,
                    onValueChange = { v -> onUpdateForm { it.copy(subAltMeters = v.filter(Char::isDigit)) } },
                    label = { Text("Sub m/sk") },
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
}

@Composable
private fun YarnWeightFilterStrip(
    label: String,
    selected: YarnWeightCategory,
    onSelect: (YarnWeightCategory) -> Unit,
) {
    Text(label, style = MaterialTheme.typography.labelMedium)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        YarnWeightCategory.entries.forEach { weight ->
            FilterChip(
                selected = selected == weight,
                onClick = { onSelect(weight) },
                label = { Text(weight.name.lowercase().replaceFirstChar(Char::uppercase), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun AiHelperCard(
    state: ToolsUiState,
    onUpdateForm: ((ToolsUiState) -> ToolsUiState) -> Unit,
    onAskShaping: () -> Unit,
    onAskYarnSub: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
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
                onValueChange = { q -> onUpdateForm { it.copy(aiQuestion = q) } },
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
            state.aiResponse?.let { AiResponseBlock(reply = it) }
        }
    }
}

@Composable
private fun AiResponseBlock(reply: AiAdvisorResponse) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
