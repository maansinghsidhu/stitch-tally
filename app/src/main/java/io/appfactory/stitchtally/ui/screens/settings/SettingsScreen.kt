package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.BuildConfig
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.DistributionInfo

@Composable
fun SettingsScreen(
    state: AtelierSettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onPreferenceAction: (SettingsPreferenceAction) -> Unit,
    onAuthAction: (AuthAction) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (Uri) -> Unit,
    onExportPdf: () -> Unit,
    onClearCache: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var devExpanded by rememberSaveable { mutableStateOf(false) }

    val jsonPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(onImportJson)
        }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        settingsSections(
            state = state,
            context = context,
            devExpanded = devExpanded,
            onToggleDevExpanded = { devExpanded = !devExpanded },
            onToggleProPreview = onToggleProPreview,
            onPreferenceAction = onPreferenceAction,
            onAuthAction = onAuthAction,
            onOpenAuth = onOpenAuth,
            onOpenSubscription = onOpenSubscription,
            onExportJson = onExportJson,
            onLaunchJsonPicker = { jsonPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
            onExportPdf = onExportPdf,
            onOpenLegal = onOpenLegal,
            onRequestLogout = { showLogoutConfirm = true },
            onRequestDeleteAccount = { deleteStep = 1 },
            onRequestClearCache = { showClearCacheConfirm = true },
        )
    }

    SettingsDialogsHost(
        state = state,
        showLogoutConfirm = showLogoutConfirm,
        deleteStep = deleteStep,
        showClearCacheConfirm = showClearCacheConfirm,
        onDismissLogout = { showLogoutConfirm = false },
        onConfirmLogout = {
            showLogoutConfirm = false
            onAuthAction(AuthAction.SignOut)
        },
        onSetDeleteStep = { deleteStep = it },
        onConfirmDelete = {
            deleteStep = 0
            onAuthAction(AuthAction.RequestDeleteAccount)
        },
        onAuthAction = onAuthAction,
        onDismissClearCache = { showClearCacheConfirm = false },
        onConfirmClearCache = {
            showClearCacheConfirm = false
            onClearCache()
        },
    )
}

@Suppress("LongParameterList")
private fun LazyListScope.settingsSections(
    state: AtelierSettingsUiState,
    context: Context,
    devExpanded: Boolean,
    onToggleDevExpanded: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onPreferenceAction: (SettingsPreferenceAction) -> Unit,
    onAuthAction: (AuthAction) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onExportJson: () -> Unit,
    onLaunchJsonPicker: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onRequestClearCache: () -> Unit,
) {
    item(key = "settings_title") {
        Text(
            text = "Atelier Settings",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    item(key = "account_sync_card") {
        AccountAndSyncCard(
            state = state,
            onOpenAuth = onOpenAuth,
            onSyncNow = { onAuthAction(AuthAction.SyncCloudNow) },
            onRestoreCloud = { onAuthAction(AuthAction.RestoreCloudBackup(context)) },
            onRequestLogout = onRequestLogout,
            onRequestDeleteAccount = onRequestDeleteAccount,
        )
    }
    item(key = "plan_card") {
        SubscriptionSummaryCard(tier = state.tier, onOpenSubscription = onOpenSubscription)
    }
    item(key = "craft_controls_card") {
        CraftControlsCard(state = state, onAction = onPreferenceAction)
    }
    item(key = "appearance_card") {
        AppearanceCard(state = state, onAction = onPreferenceAction)
    }
    item(key = "data_privacy_card") {
        DataAndPrivacyCard(
            isPro = state.tier == AppTier.PRO,
            onExportJson = onExportJson,
            onImportJson = onLaunchJsonPicker,
            onExportPdf = onExportPdf,
            onRequestClearCache = onRequestClearCache,
            onOpenLegal = onOpenLegal,
        )
    }
    item(key = "about_growth_card") {
        AboutAndGrowthCard(
            context = context,
            onOpenLicenses = { onOpenLegal(LegalDocumentType.OPEN_SOURCE_LICENSES) },
        )
    }
    item(key = "developer_preview_section") {
        CollapsibleDeveloperSection(
            expanded = devExpanded,
            isPro = state.tier == AppTier.PRO,
            onToggleExpanded = onToggleDevExpanded,
            onToggleProPreview = onToggleProPreview,
        )
    }
}

@Composable
private fun SettingsDialogsHost(
    state: AtelierSettingsUiState,
    showLogoutConfirm: Boolean,
    deleteStep: Int,
    showClearCacheConfirm: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDelete: () -> Unit,
    onAuthAction: (AuthAction) -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
) {
    if (showLogoutConfirm) {
        LogoutConfirmDialog(onDismiss = onDismissLogout, onConfirmLogout = onConfirmLogout)
    }
    if (deleteStep == 1) {
        DeleteAccountStepOneDialog(
            onDismiss = { onSetDeleteStep(0) },
            onContinue = { onSetDeleteStep(2) },
        )
    }
    if (deleteStep == 2) {
        DeleteAccountStepTwoDialog(
            onDismiss = { onSetDeleteStep(0) },
            onConfirmDelete = onConfirmDelete,
        )
    }
    state.authFlags.pendingReauthMethod?.let { method ->
        ReauthForDeleteDialog(
            method = method,
            isBusy = state.authFlags.isBusy,
            errorMessage = state.authFlags.errorMessage,
            onDismiss = { onAuthAction(AuthAction.DismissReauth) },
            onReauthGoogle = { act: Activity? -> onAuthAction(AuthAction.ReauthAndDelete(activity = act)) },
            onReauthEmail = { pw -> onAuthAction(AuthAction.ReauthAndDelete(activity = null, password = pw)) },
        )
    }
    if (showClearCacheConfirm) {
        ClearCacheConfirmDialog(onDismiss = onDismissClearCache, onConfirm = onConfirmClearCache)
    }
}

@Composable
private fun CraftControlsCard(state: AtelierSettingsUiState, onAction: (SettingsPreferenceAction) -> Unit) {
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
                onCheckedChange = { onAction(SettingsPreferenceAction.SetKeepAwake(it)) },
                tag = "switch_keep_awake",
            )
            ToggleRow(
                title = "Volume-Key Hands-Free Counting",
                subtitle = "Volume Up (+1 row) & Volume Down (-1 row) on Counter tab",
                checked = state.preferences.volumeKeyCounting,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetVolumeKeys(it)) },
                tag = "switch_volume_keys",
            )
            ToggleRow(
                title = "Soft Haptic Clicks",
                subtitle = "Tactile click on each row tap & milestone alert",
                checked = state.preferences.hapticsEnabled,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetHaptics(it)) },
                tag = "switch_haptics",
            )
            Text("Measurement Units", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MeasurementUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = state.preferences.preferredUnit == unit,
                        onClick = { onAction(SettingsPreferenceAction.SetUnit(unit)) },
                        label = { Text(unit.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceCard(state: AtelierSettingsUiState, onAction: (SettingsPreferenceAction) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemePreference.entries.forEach { theme ->
                    FilterChip(
                        selected = state.preferences.themePreference == theme,
                        onClick = { onAction(SettingsPreferenceAction.SetTheme(theme)) },
                        label = { Text(theme.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("chip_theme_${theme.name.lowercase()}"),
                    )
                }
            }
            ToggleRow(
                title = "Material You Dynamic Color",
                subtitle = "Blend with wallpaper palette (off uses Merino Atelier signature palette)",
                checked = state.preferences.useDynamicColor,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetDynamicColor(it)) },
                tag = "switch_dynamic_color",
            )
        }
    }
}

@Composable
private fun DataAndPrivacyCard(
    isPro: Boolean,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportPdf: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Data & Privacy", style = MaterialTheme.typography.titleLarge)
            Text(
                text =
                "Export projects & yarn stash as portable JSON, import backups, " +
                    "or print a Pro Project Card PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f).testTag("btn_export_json"),
                ) {
                    Text("Export JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.weight(1f).testTag("btn_import_json"),
                ) {
                    Text("Import JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportPdf,
                    enabled = isPro,
                    modifier = Modifier.weight(1f).testTag("btn_export_pdf_settings"),
                ) {
                    Text("PDF Card (Pro)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onRequestClearCache,
                    modifier = Modifier.weight(1f).testTag("btn_clear_cache"),
                ) {
                    Text("Clear Cache", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onOpenLegal(LegalDocumentType.PRIVACY_POLICY) },
                    modifier = Modifier.testTag("btn_privacy_policy"),
                ) {
                    Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(
                    onClick = { onOpenLegal(LegalDocumentType.TERMS_OF_SERVICE) },
                    modifier = Modifier.testTag("btn_terms_of_service"),
                ) {
                    Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun AboutAndGrowthCard(context: Context, onOpenLicenses: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("About StitchTally", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { launchRateApp(context) },
                    modifier = Modifier.weight(1f).testTag("btn_rate_app"),
                ) {
                    Icon(Icons.Rounded.StarRate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rate", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { launchShareApp(context) },
                    modifier = Modifier.weight(1f).testTag("btn_share_app"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { launchFeedback(context) },
                    modifier = Modifier.weight(1f).testTag("btn_send_feedback"),
                ) {
                    Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Feedback", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · ${DistributionInfo.CHANNEL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_open_licenses")) {
                    Text("Licenses", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun CollapsibleDeveloperSection(
    expanded: Boolean,
    isPro: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpanded)
                    .testTag("section_developer_preview"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("Developer & Tier Preview", style = MaterialTheme.typography.titleSmall)
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription =
                    if (expanded) "Collapse preview options" else "Expand preview options",
                )
            }
            AnimatedVisibility(visible = expanded) {
                ToggleRow(
                    title = "Pro Tier Preview",
                    subtitle = "Switch between Free and Pro capabilities on this device",
                    checked = isPro,
                    onCheckedChange = onToggleProPreview,
                    tag = "pro_preview_switch",
                )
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
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

private fun launchRateApp(context: Context) {
    val uri =
        if (DistributionInfo.IS_FOSS) {
            Uri.parse("https://github.com/maansinghsidhu/stitch-tally")
        } else {
            Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
        }
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

private fun launchShareApp(context: Context) {
    val shareText =
        "Check out StitchTally — an offline knitting & crochet row counter with linked repeats, " +
            "gauge calculator, and yarn stash: https://github.com/maansinghsidhu/stitch-tally"
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            putExtra(Intent.EXTRA_SUBJECT, "StitchTally — Knitting & Crochet Row Counter")
        }
    runCatching { context.startActivity(Intent.createChooser(intent, "Share StitchTally")) }
}

private fun launchFeedback(context: Context) {
    val uri = Uri.parse("https://github.com/maansinghsidhu/stitch-tally/issues")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}
