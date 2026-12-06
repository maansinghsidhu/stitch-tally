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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.BuildConfig
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.platform.AppLocaleManager
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.findActivity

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
    onShowStatus: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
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
            onOpenLanguagePicker = { showLanguageDialog = true },
            onExportJson = onExportJson,
            onLaunchJsonPicker = { jsonPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
            onExportPdf = onExportPdf,
            onOpenLegal = onOpenLegal,
            onShowStatus = onShowStatus,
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
        showLanguageDialog = showLanguageDialog,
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
        onDismissLanguage = { showLanguageDialog = false },
        onShowStatus = onShowStatus,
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
    onOpenLanguagePicker: () -> Unit,
    onExportJson: () -> Unit,
    onLaunchJsonPicker: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onShowStatus: (String) -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onRequestClearCache: () -> Unit,
) {
    item(key = "settings_title") {
        Text(
            text = stringResource(R.string.settings_title),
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
            onShowStatus = onShowStatus,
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
    item(key = "language_card") {
        LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
    }
    item(key = "data_privacy_card") {
        DataAndPrivacyCard(
            isPro = state.tier == AppTier.PRO,
            onExportJson = onExportJson,
            onImportJson = onLaunchJsonPicker,
            onExportPdf = onExportPdf,
            onRequestClearCache = onRequestClearCache,
            onOpenLegal = onOpenLegal,
            onShowStatus = onShowStatus,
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
    showLanguageDialog: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onConfirmDelete: () -> Unit,
    onAuthAction: (AuthAction) -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
    onShowStatus: (String) -> Unit,
) {
    if (showLogoutConfirm) {
        LogoutConfirmDialog(onDismiss = onDismissLogout, onConfirmLogout = onConfirmLogout)
    }
    if (deleteStep == 1) {
        DeleteAccountStepOneDialog(
            onDismiss = { onSetDeleteStep(0) },
            onContinue = { onSetDeleteStep(2) },
            onShowStatus = onShowStatus,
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
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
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
            Text(stringResource(R.string.settings_craft_controls_title), style = MaterialTheme.typography.titleLarge)
            ToggleRow(
                title = stringResource(R.string.settings_keep_awake_title),
                subtitle = stringResource(R.string.settings_keep_awake_sub),
                checked = state.preferences.keepScreenAwake,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetKeepAwake(it)) },
                tag = "switch_keep_awake",
            )
            ToggleRow(
                title = stringResource(R.string.settings_volume_keys_title),
                subtitle = stringResource(R.string.settings_volume_keys_sub),
                checked = state.preferences.volumeKeyCounting,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetVolumeKeys(it)) },
                tag = "switch_volume_keys",
            )
            ToggleRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_sub),
                checked = state.preferences.hapticsEnabled,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetHaptics(it)) },
                tag = "switch_haptics",
            )
            Text(stringResource(R.string.settings_measurement_units), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MeasurementUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = state.preferences.preferredUnit == unit,
                        onClick = { onAction(SettingsPreferenceAction.SetUnit(unit)) },
                        label = { Text(stringResource(unit.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("chip_unit_${unit.name.lowercase()}"),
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
            Text(stringResource(R.string.settings_appearance_title), style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemePreference.entries.forEach { theme ->
                    FilterChip(
                        selected = state.preferences.themePreference == theme,
                        onClick = { onAction(SettingsPreferenceAction.SetTheme(theme)) },
                        label = {
                            Text(
                                text = stringResource(theme.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("chip_theme_${theme.name.lowercase()}"),
                    )
                }
            }
            ToggleRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_sub),
                checked = state.preferences.useDynamicColor,
                onCheckedChange = { onAction(SettingsPreferenceAction.SetDynamicColor(it)) },
                tag = "switch_dynamic_color",
            )
        }
    }
}

@Composable
private fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Card(
        onClick = onOpenLanguagePicker,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("card_language_picker"),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    val itemTag = if (tag.isEmpty()) "lang_option_system" else "lang_option_$tag"
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(itemTag)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_cancel_language"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun DataAndPrivacyCard(
    isPro: Boolean,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportPdf: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onShowStatus: (String) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.settings_data_privacy_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportJson,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_export_json"),
                ) {
                    Text(stringResource(R.string.settings_export_json), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onImportJson,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_import_json"),
                ) {
                    Text(stringResource(R.string.settings_import_json), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportPdf,
                    enabled = isPro,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_export_pdf_settings"),
                ) {
                    Text(stringResource(R.string.settings_pdf_card_pro), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onRequestClearCache,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_clear_cache"),
                ) {
                    Text(stringResource(R.string.settings_clear_cache), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            DataAndPrivacyLegalLinks(onOpenLegal = onOpenLegal, onShowStatus = onShowStatus)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataAndPrivacyLegalLinks(onOpenLegal: (LegalDocumentType) -> Unit, onShowStatus: (String) -> Unit) {
    val context = LocalContext.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = { onOpenLegal(LegalDocumentType.PRIVACY_POLICY) },
            modifier = Modifier.testTag("btn_privacy_policy"),
        ) {
            Text(stringResource(R.string.sub_privacy_policy), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(
            onClick = { onOpenLegal(LegalDocumentType.TERMS_OF_SERVICE) },
            modifier = Modifier.testTag("btn_terms_of_service"),
        ) {
            Text(
                stringResource(R.string.sub_terms_of_service),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = {
                StudioHubLinks.openExternalUrl(
                    context = context,
                    url = StudioHubLinks.PRIVACY_POLICY_URL,
                    onErrorStatus = onShowStatus,
                )
            },
            modifier = Modifier.testTag("btn_settings_privacy_web"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(R.string.legal_open_privacy_web),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { launchRateApp(context) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_rate_app"),
                ) {
                    Icon(Icons.Rounded.StarRate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_rate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { launchShareApp(context) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_share_app"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_share), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { launchFeedback(context) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("btn_send_feedback"),
                ) {
                    Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_feedback), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                    stringResource(
                        R.string.settings_version_channel,
                        BuildConfig.VERSION_NAME,
                        DistributionInfo.CHANNEL,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_open_licenses")) {
                    Text(stringResource(R.string.settings_licenses), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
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
                    Text(
                        stringResource(R.string.settings_dev_preview_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.settings_dev_collapse_cd else R.string.settings_dev_expand_cd,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                ToggleRow(
                    title = stringResource(R.string.settings_pro_preview_title),
                    subtitle = stringResource(R.string.settings_pro_preview_sub),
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
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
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
    val localized = AppLocaleManager.wrapContext(context)
    val shareText = localized.getString(R.string.share_app_text)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            putExtra(Intent.EXTRA_SUBJECT, localized.getString(R.string.share_app_subject))
        }
    runCatching {
        context.startActivity(Intent.createChooser(intent, localized.getString(R.string.share_app_chooser)))
    }
}

private fun launchFeedback(context: Context) {
    val uri = Uri.parse("https://github.com/maansinghsidhu/stitch-tally/issues")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}
