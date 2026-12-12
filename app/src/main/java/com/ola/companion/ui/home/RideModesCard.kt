package com.ola.companion.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ola.companion.ui.common.ConnectedButtonGroup
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.ExpressiveSwitch
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.theme.DriveMode
import kotlinx.coroutines.launch

/**
 * The honest "Ride modes" card:
 *  - a read-only range comparison (the app can neither set nor read the active mode);
 *  - the one real, scooter-enforced control: allow/block Sport and Hyper
 *    (RIDE_RESTRICTIONS / MODE), guarded by an app-side password.
 */
@Composable
internal fun RideModesCard(mode: DriveMode, state: HomeUiState, viewModel: HomeViewModel) {
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) { viewModel.loadModeLimits() }

    // (allowSport, allowHyper) awaiting the password, or null.
    var pendingChange by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) }
    var showSetPassword by remember { mutableStateOf(false) }
    var showRemovePassword by remember { mutableStateOf(false) }

    val limits = state.modeLimits
    val sportAllowed = limits?.allowSport ?: true
    val hyperAllowed = limits?.allowHyper ?: true

    val requestChange: (Boolean, Boolean) -> Unit = { sport, hyper ->
        if (state.hasModePassword) pendingChange = sport to hyper else viewModel.setModeLimits(sport, hyper)
    }

    ExpressiveCard(Modifier.fillMaxWidth()) {
        EyebrowRow(left = "Ride modes", right = if (state.modeLimitsBusy) "Working…" else null)
        Spacer(Modifier.height(10.dp))
        Text(
            "The drive mode is chosen on the scooter. This app can't switch it or read which one is " +
                "active — it shows the estimated range for each.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        ConnectedButtonGroup(
            items = DriveMode.entries,
            selected = mode,
            labelOf = { it.label },
            onSelect = viewModel::selectPreviewMode,
            activeContainerOf = {
                when (it) {
                    DriveMode.SPORT -> Color(0xFFF59E0B)
                    DriveMode.HYPER -> Color(0xFFFF5C72)
                    else -> colors.primary
                }
            },
            activeContentOf = {
                when (it) {
                    DriveMode.SPORT -> Color(0xFF261400)
                    DriveMode.HYPER -> Color(0xFF36000A)
                    else -> colors.onPrimary
                }
            },
            enabled = true,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Tap a mode to preview its estimated range above.",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = colors.outlineVariant)
        Spacer(Modifier.height(16.dp))

        Text("Mode limits", style = MaterialTheme.typography.titleMedium, color = colors.onSurface, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Block Sport or Hyper on the scooter itself. ECO and Normal can't be blocked.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        when {
            state.modeLimitsLoading -> Text(
                "Checking current limits…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            state.modeLimitsShared -> InfoNote(
                "Only the scooter's owner can change ride-mode limits. This scooter is shared with you.",
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SwitchRow(
                    label = "Allow Sport mode",
                    checked = sportAllowed,
                    enabled = !state.modeLimitsBusy,
                    onCheckedChange = { allow -> requestChange(allow, if (allow) hyperAllowed else false) },
                )
                if (state.hyperCapable) {
                    SwitchRow(
                        label = "Allow Hyper mode",
                        checked = hyperAllowed,
                        enabled = !state.modeLimitsBusy && sportAllowed,
                        onCheckedChange = { allow -> requestChange(if (allow) true else sportAllowed, allow) },
                    )
                }
                if (limits != null && limits.configured && !limits.pushed) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Waiting for the scooter to apply this…",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                }
            }
        }

        if (!state.modeLimitsShared) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (state.hasModePassword) {
                    "Changing these limits requires your password."
                } else {
                    "Set a password so only you can change these limits from this app."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            TextButton(
                onClick = { if (state.hasModePassword) showRemovePassword = true else showSetPassword = true },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            ) {
                Text(if (state.hasModePassword) "Remove password" else "Set a password")
            }
            Text(
                "The password protects changes made in this app only. The official Ola app can still change this.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }

    pendingChange?.let { (sport, hyper) ->
        PasswordDialog(
            title = "Confirm with your password",
            confirmLabel = "Apply",
            requireConfirmField = false,
            onDismiss = { pendingChange = null },
            onSubmit = { pw ->
                if (viewModel.verifyModePassword(pw)) {
                    viewModel.setModeLimits(sport, hyper)
                    null
                } else {
                    "Incorrect password."
                }
            },
        )
    }

    if (showSetPassword) {
        PasswordDialog(
            title = "Set a mode-lock password",
            confirmLabel = "Set",
            requireConfirmField = true,
            onDismiss = { showSetPassword = false },
            onSubmit = { pw -> viewModel.setModePassword(pw) },
        )
    }

    if (showRemovePassword) {
        PasswordDialog(
            title = "Remove the mode-lock password",
            confirmLabel = "Remove",
            requireConfirmField = false,
            onDismiss = { showRemovePassword = false },
            onSubmit = { pw -> viewModel.clearModePassword(pw) },
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ExpressiveSwitch(checked = checked, onCheckedChange = { if (enabled) onCheckedChange(it) })
    }
}

@Composable
private fun InfoNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PasswordDialog(
    title: String,
    confirmLabel: String,
    requireConfirmField: Boolean,
    onDismiss: () -> Unit,
    onSubmit: suspend (String) -> String?,
) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text(if (requireConfirmField) "New password (8–64 characters)" else "Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = !busy,
                )
                if (requireConfirmField) {
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it; error = null },
                        label = { Text("Confirm password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !busy,
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && password.isNotEmpty(),
                onClick = {
                    if (requireConfirmField && password != confirmation) {
                        error = "Passwords don't match."
                    } else {
                        busy = true
                        scope.launch {
                            error = onSubmit(password)
                            busy = false
                            if (error == null) onDismiss()
                        }
                    }
                },
            ) { Text(if (busy) "Please wait…" else confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}
