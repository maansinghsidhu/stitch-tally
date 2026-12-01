package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.components.ProBadgePill

@Composable
fun SettingsScreen(
    state: AtelierSettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleKeepAwake: (Boolean) -> Unit,
    onToggleVolumeKeys: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectUnit: (MeasurementUnit) -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onExportJson: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "settings_title") {
            Text(
                text = "Atelier Settings",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        item(key = "tier_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Pro Preview Mode", style = MaterialTheme.typography.titleMedium)
                                ProBadgePill(if (state.tier == AppTier.PRO) "PRO ACTIVE" else "FREE")
                            }
                            Text(
                                text =
                                    "Test Yarn Stash, Row Milestones, Yarn Sub, PDF Export & AI Helper " +
                                        "locally with zero billing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.tier == AppTier.PRO,
                            onCheckedChange = onToggleProPreview,
                            modifier = Modifier.testTag("pro_preview_switch"),
                        )
                    }
                }
            }
        }

        item(key = "craft_controls_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Crafting Controls", style = MaterialTheme.typography.titleLarge)
                    ToggleRow(
                        title = "Keep Screen Awake",
                        subtitle = "Prevent sleep while counting rows",
                        checked = state.preferences.keepScreenAwake,
                        onCheckedChange = onToggleKeepAwake,
                        tag = "switch_keep_awake",
                    )
                    ToggleRow(
                        title = "Volume-Key Hands-Free Counting",
                        subtitle = "Volume Up (+1 row) & Volume Down (-1 row) on Counter tab",
                        checked = state.preferences.volumeKeyCounting,
                        onCheckedChange = onToggleVolumeKeys,
                        tag = "switch_volume_keys",
                    )
                    ToggleRow(
                        title = "Soft Haptic Clicks",
                        subtitle = "Tactile click on each row tap & milestone alert",
                        checked = state.preferences.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        tag = "switch_haptics",
                    )
                    Text("Measurement Units", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MeasurementUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = state.preferences.preferredUnit == unit,
                                onClick = { onSelectUnit(unit) },
                                label = { Text(unit.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "appearance_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { theme ->
                            FilterChip(
                                selected = state.preferences.themePreference == theme,
                                onClick = { onSelectTheme(theme) },
                                label = { Text(theme.label, maxLines = 1) },
                                modifier = Modifier.testTag("chip_theme_${theme.name.lowercase()}"),
                            )
                        }
                    }
                    ToggleRow(
                        title = "Material You Dynamic Color",
                        subtitle = "Blend with wallpaper palette (off uses Merino Atelier signature palette)",
                        checked = state.preferences.useDynamicColor,
                        onCheckedChange = onToggleDynamicColor,
                        tag = "switch_dynamic_color",
                    )
                }
            }
        }

        item(key = "backup_export_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup & Printable Cards", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text =
                            "Your projects and yarn stash stay 100% on-device. " +
                                "Export anytime as JSON or a printable PDF card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportJson,
                            modifier = Modifier.weight(1f).testTag("btn_export_json"),
                        ) {
                            Text("JSON Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onExportPdf,
                            enabled = state.tier == AppTier.PRO,
                            modifier = Modifier.weight(1f).testTag("btn_export_pdf_settings"),
                        ) {
                            Text("PDF Card (Pro)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "optional_account_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Optional Profile & Privacy", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Distribution: ${DistributionInfo.CHANNEL}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    when (val acc = state.accountState) {
                        AccountState.SignedOut -> {
                            Text(
                                text = "Not signed in. Core app works 100% offline with zero trackers or ads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(onClick = { onSignIn(activity) }) {
                                val label =
                                    if (DistributionInfo.IS_FOSS) {
                                        "Enable Local Profile"
                                    } else {
                                        "Optional Google Sign-In"
                                    }
                                Text(label)
                            }
                        }
                        is AccountState.SignedIn -> {
                            Text(
                                text = "${acc.displayName} (${acc.provider})",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            OutlinedButton(onClick = onSignOut) {
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}
