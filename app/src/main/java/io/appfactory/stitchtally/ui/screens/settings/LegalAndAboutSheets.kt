package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.BuildConfig
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.findActivity

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(type: LegalDocumentType, onDismiss: () -> Unit, onShowStatus: (String) -> Unit = {}) {
    val context = LocalContext.current
    var linkError by rememberSaveable(type) { mutableStateOf<String?>(null) }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(type.titleRes)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = buildLegalDocumentBody(type),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (type == LegalDocumentType.PRIVACY_POLICY) {
                    OutlinedButton(
                        onClick = {
                            linkError = null
                            StudioHubLinks.openExternalUrl(
                                context = context,
                                url = StudioHubLinks.PRIVACY_POLICY_URL,
                                onErrorStatus = { msg ->
                                    linkError = msg
                                    onShowStatus(msg)
                                },
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("btn_legal_privacy_web"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.legal_open_privacy_web))
                    }
                }
                linkError?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("legal_link_error"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_legal_dialog")) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmLogout, modifier = Modifier.testTag("btn_confirm_logout")) {
                Text(stringResource(R.string.settings_log_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepOneDialog(onDismiss: () -> Unit, onContinue: () -> Unit, onShowStatus: (String) -> Unit = {}) {
    val context = LocalContext.current
    var linkError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_step1_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_step1_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = {
                        linkError = null
                        StudioHubLinks.openExternalUrl(
                            context = context,
                            url = StudioHubLinks.DELETE_ACCOUNT_URL,
                            onErrorStatus = { msg ->
                                linkError = msg
                                onShowStatus(msg)
                            },
                        )
                    },
                    modifier = Modifier.testTag("btn_dialog_delete_account_web"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.dialog_delete_web_link))
                }
                linkError?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("delete_link_error"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onContinue, modifier = Modifier.testTag("btn_delete_step1_continue")) {
                Text(stringResource(R.string.action_continue), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_delete_keep_account)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepTwoDialog(onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_step2_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_delete_step2_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step2_confirm"),
            ) {
                Text(stringResource(R.string.dialog_delete_permanently), color = MaterialTheme.colorScheme.onError)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ReauthForDeleteDialog(
    method: AuthMethod,
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onReauthGoogle: (Activity?) -> Unit,
    onReauthEmail: (String) -> Unit,
) {
    val activity = LocalContext.current.findActivity()
    var password by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = errorMessage ?: stringResource(R.string.dialog_reauth_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (method != AuthMethod.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.field_current_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_reauth_password"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (method == AuthMethod.GOOGLE) {
                        onReauthGoogle(activity)
                    } else {
                        onReauthEmail(password)
                    }
                },
                enabled = !isBusy && (method == AuthMethod.GOOGLE || password.length >= 6),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_confirm_reauth_delete"),
            ) {
                val actionRes =
                    if (method == AuthMethod.GOOGLE) {
                        R.string.dialog_reauth_google
                    } else {
                        R.string.dialog_reauth_email
                    }
                Text(stringResource(actionRes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_cache_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_clear_cache")) {
                Text(stringResource(R.string.settings_clear_cache))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun buildLegalDocumentBody(type: LegalDocumentType): String = when (type) {
    LegalDocumentType.PRIVACY_POLICY ->
        stringResource(if (DistributionInfo.IS_FOSS) R.string.legal_privacy_foss else R.string.legal_privacy_play)
    LegalDocumentType.TERMS_OF_SERVICE -> stringResource(R.string.legal_terms)
    LegalDocumentType.OPEN_SOURCE_LICENSES ->
        stringResource(
            R.string.legal_licenses,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
            DistributionInfo.CHANNEL,
        )
}
