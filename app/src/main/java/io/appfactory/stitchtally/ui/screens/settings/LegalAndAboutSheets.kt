package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.BuildConfig
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.DistributionInfo

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(type: LegalDocumentType, onDismiss: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(type.title) },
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_legal_dialog")) {
                Text("Close")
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
        title = { Text("Log Out of Cloud Sync?") },
        text = {
            Text(
                text =
                "Your on-device projects, row counters, milestones, and yarn stash stay safe on this device. " +
                    "Cloud backup sync will pause until you sign in again.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmLogout, modifier = Modifier.testTag("btn_confirm_logout")) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepOneDialog(onDismiss: () -> Unit, onContinue: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text("Delete Cloud Account?") },
        text = {
            Text(
                text =
                "Deleting your account permanently removes your StitchTally cloud login and any synced cloud " +
                    "backups. Your local projects on this device will not be deleted.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onContinue, modifier = Modifier.testTag("btn_delete_step1_continue")) {
                Text("Continue", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Account") }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepTwoDialog(onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text("Permanent Deletion") },
        text = {
            Text(
                text =
                "This cannot be undone. All cloud backup snapshots under your account will be erased first, " +
                    "followed by your StitchTally cloud account.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step2_confirm"),
            ) {
                Text("Permanently Delete", color = MaterialTheme.colorScheme.onError)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
    val activity = LocalContext.current as? Activity
    var password by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text("Confirm Your Identity") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text =
                    errorMessage
                        ?: "For your security, verify your sign-in before deleting your cloud account.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (method != AuthMethod.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password") },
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
                Text(if (method == AuthMethod.GOOGLE) "Verify with Google" else "Verify & Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text("Clear Export Cache?") },
        text = {
            Text(
                text =
                "Removes temporary PDF project cards and JSON export files from app cache. " +
                    "Your saved projects and yarn stash are unaffected.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_clear_cache")) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun buildLegalDocumentBody(type: LegalDocumentType): String = when (type) {
    LegalDocumentType.PRIVACY_POLICY ->
        if (DistributionInfo.IS_FOSS) {
            "StitchTally FOSS Edition stores all craft projects, repeat counters, row milestones, and yarn stash " +
                "entries strictly on your device using local Room and DataStore storage.\n\n" +
                "• Zero analytics, telemetry, ads, or third-party SDKs.\n" +
                "• Exports (JSON backups and PDF Project Cards) are generated locally and shared only when you " +
                "explicitly trigger Android Share.\n" +
                "• You can delete any project or clear temporary export cache anytime in Settings."
        } else {
            "StitchTally works 100% offline with zero required account. All core row counting, calculators, " +
                "and yarn stash records live on your device.\n\n" +
                "If you choose to sign in (Google Sign-In or Email/Password):\n" +
                "• Authentication is isolated to StitchTally's dedicated Identity Platform tenant.\n" +
                "• Cloud backups are stored exclusively under your UID in StitchTally's isolated database.\n" +
                "• AI Pattern & Yarn-Sub Helper sends only your optional shaping/yarn question when tapped.\n" +
                "• You may log out or permanently delete your cloud account and cloud backups anytime from " +
                "Settings > Account."
        }
    LegalDocumentType.TERMS_OF_SERVICE ->
        "StitchTally is provided as an open-source craft companion under the Apache 2.0 License.\n\n" +
            "• Always knit or crochet and block a physical gauge swatch before starting a garment.\n" +
            "• Local JSON backups are recommended before major project edits.\n" +
            "• Optional Pro subscriptions (when enabled on Google Play) can be managed or cancelled anytime " +
            "through Google Play Subscriptions."
    LegalDocumentType.OPEN_SOURCE_LICENSES ->
        "StitchTally v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
            "Channel: ${DistributionInfo.CHANNEL}\n\n" +
            "• App Code: Apache License 2.0\n" +
            "• Lora & Nunito Fonts: SIL Open Font License 1.1\n" +
            "• AndroidX Jetpack Compose, Material 3, Room, DataStore & Glance: Apache License 2.0\n" +
            "• Kotlinx Serialization & Coroutines: Apache License 2.0"
}
