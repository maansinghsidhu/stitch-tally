package io.appfactory.stitchtally.ui.screens.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.findActivity
import io.appfactory.stitchtally.ui.screens.settings.AuthAction
import io.appfactory.stitchtally.ui.screens.settings.AuthUiFlags

@Composable
fun AuthScreen(
    supportsCloudAuth: Boolean,
    authFlags: AuthUiFlags,
    onAuthAction: (AuthAction) -> Unit,
    onDismissOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current.findActivity()
    var isCreateAccount by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AuthTopBar(onClose = onDismissOffline)
            AtelierYarnCloudHero(isCreateAccount = isCreateAccount)

            if (!supportsCloudAuth || DistributionInfo.IS_FOSS) {
                FossOfflineInfoCard(onContinueOffline = onDismissOffline)
            } else {
                GoogleContinueButton(
                    isBusy = authFlags.isBusy,
                    onClick = { onAuthAction(AuthAction.SignInWithGoogle(activity)) },
                )
                OrDivider()
                AuthModeSelector(
                    isCreateAccount = isCreateAccount,
                    onSelectMode = {
                        isCreateAccount = it
                        onAuthAction(AuthAction.ClearAuthMessages)
                    },
                )
                EmailPasswordCard(
                    isCreateAccount = isCreateAccount,
                    email = email,
                    onEmailChange = { email = it },
                    authFlags = authFlags,
                    onAuthAction = onAuthAction,
                    onForgotPassword = { showResetDialog = true },
                )
                ContinueOfflineButton(onClick = onDismissOffline)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showResetDialog = false },
            onSendReset = { target ->
                onAuthAction(AuthAction.SendPasswordReset(target))
                showResetDialog = false
            },
        )
    }
}

@Composable
private fun AuthTopBar(onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(48.dp).testTag("btn_auth_close"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.auth_back_cd))
        }
        Text(
            text = stringResource(R.string.auth_top_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun AtelierYarnCloudHero(isCreateAccount: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            YarnAndNeedlesEmblem()
            Text(
                text =
                stringResource(
                    if (isCreateAccount) R.string.auth_hero_create else R.string.auth_hero_signin,
                ),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.auth_hero_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun YarnAndNeedlesEmblem() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxWidth().height(92.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 180.dp, height = 88.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = 34.dp.toPx()
            drawCircle(color = colors.primaryContainer, radius = radius, center = Offset(cx, cy))
            drawCircle(
                color = colors.primary,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5.dp.toPx()),
            )
            drawArc(
                color = colors.secondary,
                startAngle = -35f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(cx - radius * 0.72f, cy - radius * 0.72f),
                size = Size(radius * 1.44f, radius * 1.44f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
            val dx = 46.dp.toPx()
            val dy = 29.dp.toPx()
            drawLine(
                color = colors.tertiary,
                start = Offset(cx - dx, cy + dy),
                end = Offset(cx + dx, cy - dy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = colors.tertiary,
                start = Offset(cx - dx, cy - dy),
                end = Offset(cx + dx, cy + dy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = colors.tertiary, radius = 4.dp.toPx(), center = Offset(cx + dx, cy - dy))
            drawCircle(color = colors.tertiary, radius = 4.dp.toPx(), center = Offset(cx + dx, cy + dy))
        }
    }
}

@Composable
private fun GoogleContinueButton(isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_google_sign_in"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(stringResource(R.string.auth_continue_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AuthModeSelector(isCreateAccount: Boolean, onSelectMode: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilterChip(
            selected = !isCreateAccount,
            onClick = { onSelectMode(false) },
            label = {
                Text(
                    text = stringResource(R.string.auth_sign_in),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auth_mode_sign_in"),
        )
        FilterChip(
            selected = isCreateAccount,
            onClick = { onSelectMode(true) },
            label = {
                Text(
                    text = stringResource(R.string.auth_create_account),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auth_mode_sign_up"),
        )
    }
}

@Composable
private fun EmailPasswordCard(
    isCreateAccount: Boolean,
    email: String,
    onEmailChange: (String) -> Unit,
    authFlags: AuthUiFlags,
    onAuthAction: (AuthAction) -> Unit,
    onForgotPassword: () -> Unit,
) {
    var displayName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val submit = {
        if (isCreateAccount) {
            onAuthAction(AuthAction.SignUpWithEmail(email, password, displayName))
        } else {
            onAuthAction(AuthAction.SignInWithEmail(email, password))
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isCreateAccount) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(stringResource(R.string.auth_display_name)) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().testTag("input_auth_name"),
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text(stringResource(R.string.auth_email_address)) },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().testTag("input_auth_email"),
            )
            PasswordInputField(
                password = password,
                showPassword = showPassword,
                onPasswordChange = { password = it },
                onToggleVisibility = { showPassword = !showPassword },
                onDone = submit,
            )
            authFlags.errorMessage?.let { AuthFeedbackBanner(message = it, isError = true) }
            authFlags.infoMessage?.let { AuthFeedbackBanner(message = it, isError = false) }
            Button(
                onClick = submit,
                enabled = !authFlags.isBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_auth_submit_email"),
            ) {
                Text(
                    text =
                    stringResource(
                        if (isCreateAccount) R.string.auth_create_account else R.string.auth_sign_in_email,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!isCreateAccount) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onForgotPassword, modifier = Modifier.testTag("btn_forgot_password")) {
                        Text(
                            stringResource(R.string.auth_forgot_password),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordInputField(
    password: String,
    showPassword: Boolean,
    onPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_password_label)) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.testTag("btn_toggle_password_visibility"),
            ) {
                Icon(
                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription =
                    stringResource(
                        if (showPassword) R.string.auth_hide_password_cd else R.string.auth_show_password_cd,
                    ),
                )
            }
        },
        visualTransformation =
        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_password"),
    )
}

@Composable
private fun AuthFeedbackBanner(message: String, isError: Boolean) {
    Surface(
        color =
        if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().testTag("auth_feedback_banner"),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color =
            if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ContinueOfflineButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_continue_offline"),
    ) {
        Text(stringResource(R.string.auth_continue_offline), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FossOfflineInfoCard(onContinueOffline: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null)
                Text(stringResource(R.string.auth_foss_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(R.string.auth_foss_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = onContinueOffline, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.auth_return_app))
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSendReset: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.auth_reset_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_email_address)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("input_reset_email"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSendReset(resetEmail) },
                enabled = resetEmail.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_reset_password"),
            ) {
                Text(stringResource(R.string.auth_send_link))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
