package io.appfactory.stitchtally.ui.screens.settings

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.CloudSyncStatus
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.components.ProBadgePill
import java.util.Date

@Composable
fun AccountAndSyncCard(
    state: AtelierSettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onShowStatus: (String) -> Unit = {},
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().testTag("card_account_sync"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!state.supportsCloudAuth || DistributionInfo.IS_FOSS) {
                FossOfflineAccountContent()
            } else {
                when (val account = state.accountState) {
                    AccountState.SignedOut -> PlaySignedOutContent(onOpenAuth = onOpenAuth, onShowStatus = onShowStatus)
                    is AccountState.SignedIn ->
                        PlaySignedInContent(
                            account = account,
                            syncStatus = state.syncStatus,
                            onSyncNow = onSyncNow,
                            onRestoreCloud = onRestoreCloud,
                            onRequestLogout = onRequestLogout,
                            onRequestDeleteAccount = onRequestDeleteAccount,
                            onShowStatus = onShowStatus,
                        )
                }
            }
        }
    }
}

@Composable
private fun FossOfflineAccountContent() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text(
            text = stringResource(R.string.settings_account_foss_title),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Text(
        text = stringResource(R.string.settings_account_distribution, DistributionInfo.CHANNEL),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
    )
    Text(
        text = stringResource(R.string.settings_account_foss_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PlaySignedOutContent(onOpenAuth: () -> Unit, onShowStatus: (String) -> Unit) {
    val context = LocalContext.current
    Text(
        text = stringResource(R.string.settings_account_play_title),
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        text = stringResource(R.string.settings_account_play_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
    ) {
        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.settings_sign_in_create), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    TextButton(
        onClick = {
            StudioHubLinks.openExternalUrl(
                context = context,
                url = StudioHubLinks.DELETE_ACCOUNT_URL,
                onErrorStatus = onShowStatus,
            )
        },
        modifier = Modifier.testTag("btn_account_delete_web"),
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.dialog_delete_web_link), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaySignedInContent(
    account: AccountState.SignedIn,
    syncStatus: CloudSyncStatus,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onShowStatus: (String) -> Unit,
) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AvatarInitialsBadge(displayName = account.displayName)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = account.provider,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    SyncStatusStrip(syncStatus = syncStatus)

    PlaySyncActionButtons(
        syncStatus = syncStatus,
        onSyncNow = onSyncNow,
        onRestoreCloud = onRestoreCloud,
    )

    HorizontalDivider()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(onClick = onRequestLogout, modifier = Modifier.testTag("btn_logout")) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_log_out), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(
            onClick = onRequestDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("btn_delete_account"),
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.settings_delete_account), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    TextButton(
        onClick = {
            StudioHubLinks.openExternalUrl(
                context = context,
                url = StudioHubLinks.DELETE_ACCOUNT_URL,
                onErrorStatus = onShowStatus,
            )
        },
        modifier = Modifier.testTag("btn_account_delete_web"),
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.dialog_delete_web_link), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaySyncActionButtons(syncStatus: CloudSyncStatus, onSyncNow: () -> Unit, onRestoreCloud: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onSyncNow,
            enabled = syncStatus !is CloudSyncStatus.Syncing,
            modifier = Modifier.weight(1f).testTag("btn_sync_now"),
        ) {
            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            val syncLabelRes =
                if (syncStatus is CloudSyncStatus.Syncing) {
                    R.string.settings_sync_syncing
                } else {
                    R.string.settings_sync_now
                }
            Text(
                text = stringResource(syncLabelRes),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = syncStatus !is CloudSyncStatus.Syncing,
            modifier = Modifier.weight(1f).testTag("btn_restore_cloud"),
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AvatarInitialsBadge(displayName: String) {
    val initials =
        displayName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "ST" }
    Box(
        modifier =
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun SyncStatusStrip(syncStatus: CloudSyncStatus) {
    val context = LocalContext.current
    val label =
        when (syncStatus) {
            CloudSyncStatus.Disabled -> stringResource(R.string.settings_sync_disabled)
            CloudSyncStatus.Idle -> stringResource(R.string.settings_sync_idle)
            CloudSyncStatus.Syncing -> stringResource(R.string.settings_sync_backing_up)
            is CloudSyncStatus.Synced -> {
                val time = DateFormat.getTimeFormat(context).format(Date(syncStatus.lastSyncedEpochMs))
                val suffix = if (syncStatus.isPreview) stringResource(R.string.settings_sync_preview_suffix) else ""
                stringResource(R.string.settings_sync_last, time, syncStatus.itemCount, suffix)
            }
            is CloudSyncStatus.Error -> syncStatus.message
        }
    val container =
        if (syncStatus is CloudSyncStatus.Error) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    Surface(color = container, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color =
            if (syncStatus is CloudSyncStatus.Error) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SubscriptionSummaryCard(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(if (isPro) R.string.sub_pro_name else R.string.sub_free_name),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ProBadgePill(stringResource(if (isPro) R.string.sub_badge_pro else R.string.sub_badge_free))
            }
            Text(
                text =
                stringResource(
                    if (isPro) R.string.settings_plan_pro_desc else R.string.settings_plan_free_desc,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().testTag("btn_open_subscription"),
            ) {
                Text(stringResource(R.string.settings_manage_plan), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
