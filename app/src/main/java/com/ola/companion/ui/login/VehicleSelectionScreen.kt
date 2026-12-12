package com.ola.companion.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ElectricMoped
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.data.model.VehicleProfile

@Composable
fun VehicleSelectionScreen(
    repo: OlaRepository,
    onVehicleSelected: () -> Unit,
    onBack: (() -> Unit)? = null,
    onNoVehicles: (() -> Unit)? = null,
    autoSelectSingle: Boolean = false,
    onSignOut: (() -> Unit)? = null,
) {
    var profiles by remember(repo) { mutableStateOf<List<VehicleProfile>?>(null) }
    var error by remember(repo) { mutableStateOf<String?>(null) }
    var busy by remember(repo) { mutableStateOf(true) }
    var attempt by remember(repo) { mutableIntStateOf(0) }
    val continueToVehicle by rememberUpdatedState(onVehicleSelected)

    fun select(profile: VehicleProfile) {
        when (val result = repo.selectVehicle(profile)) {
            is Result.Ok -> continueToVehicle()
            is Result.Err -> error = result.message
        }
    }

    LaunchedEffect(repo, attempt, autoSelectSingle) {
        busy = true
        error = null
        profiles = null
        try {
            when (val discovery = repo.linkedVehicles()) {
                is Result.Err -> error = discovery.message
                is Result.Ok -> {
                    profiles = discovery.value
                    if (autoSelectSingle) repo.suggestedVehicle()?.let { select(it) }
                }
            }
        } finally {
            busy = false
        }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
                Text(
                    text = if (onBack == null) "Choose a scooter" else "Switch vehicle",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            val issue = error
            val vehicles = profiles
            when {
                issue != null -> {
                    Text(issue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { attempt++ }, enabled = !busy) { Text("Retry") }
                }
                vehicles == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                vehicles.isEmpty() -> {
                    Text("No scooter linked to this account.", style = MaterialTheme.typography.bodyMedium)
                    if (onNoVehicles != null) {
                        Button(onClick = onNoVehicles) { Text("Continue") }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(vehicles, key = VehicleProfile::id) { profile ->
                        val selected = profile.id == repo.activeVehicleId
                        OutlinedCard(
                            onClick = { select(profile) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ListItem(
                                headlineContent = { Text(profile.name) },
                                supportingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(profile.detail)
                                        val extras = listOfNotNull(
                                            profile.soc?.let { "$it% battery" },
                                            profile.range?.let { "$it km range" },
                                        )
                                        if (extras.isNotEmpty()) {
                                            Text(
                                                extras.joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (profile.isShared) {
                                            Text(
                                                profile.ownerName?.let { "Shared by $it" } ?: "Shared with you",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                },
                                leadingContent = { Icon(Icons.Rounded.ElectricMoped, contentDescription = null) },
                                trailingContent = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = "Selected scooter") }
                                } else null,
                            )
                        }
                    }
                }
            }

            if (onSignOut != null) TextButton(onClick = onSignOut) { Text("Sign out") }
        }
    }
}
