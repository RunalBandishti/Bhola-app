package com.ola.companion.ui.garage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fence
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.bouncyClickable

data class Feature(val title: String, val subtitle: String, val path: String, val icon: ImageVector)

private val FEATURES = listOf(
    Feature("Rider profile", "Account & tenant", "thor/v1/consumer/2w/user?response_type=all", Icons.Rounded.Person),
    Feature("Orders & vehicles", "Scooters & BESS", "v2/users/orders/info", Icons.Rounded.ReceiptLong),
    Feature("Riders & access", "Primary & guest", "/v1/profiles", Icons.Rounded.Group),
    Feature("Vehicle info", "VIN, reg & OS", "thor/v1/vehicle/info", Icons.Rounded.TwoWheeler),
    Feature("Live statistics", "SoC, range, lock", "api/config/v2/poll/vehicle/statistics", Icons.Rounded.Insights),
    Feature("Drive modes", "Custom DIY mode", "/v1/custom-drive-mode", Icons.Rounded.Tune),
    Feature("Achievements", "Riding milestones", "v1/ride-stats/achievements", Icons.Rounded.EmojiEvents),
    Feature("Energy insights", "Wh/km stats", "thor-stc/v1/users/vehicles/batteryConsumptionStatistics", Icons.Rounded.Bolt),
    Feature("Tech packs", "Active add-ons", "v1/feature-pack/categories", Icons.Rounded.AutoAwesome),
    Feature("Maps settings", "Location sharing", "thor-stc/v1/users/profiles/channel/settings/MAPS_SETTINGS_ENABLE", Icons.Rounded.Map),
    Feature("Ride restrictions", "Geo & time fence", "thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS", Icons.Rounded.Fence),
    Feature("Vehicle location", "Last GPS ping", "/v1/vehicles/location", Icons.Rounded.MyLocation),
)

@Composable
fun GarageScreen(repo: OlaRepository, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var open by remember { mutableStateOf<Feature?>(null) }
    val selected = open

    if (selected == null) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.surface)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .bouncyClickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
                        }
                        Column {
                            Text("Live account endpoints", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            Text("Garage", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                        }
                    }
                    Pill("${FEATURES.size} Live", cs.onPrimaryContainer, cs.primaryContainer)
                }
            }

            items(FEATURES.chunked(2)) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { f ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(cs.surfaceContainer)
                                .bouncyClickable { open = f }
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(f.icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(f.title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, fontWeight = FontWeight.Bold)
                                Text(f.subtitle, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        FeatureDetail(repo, selected, onBack = { open = null })
    }
}

@Composable
private fun FeatureDetail(repo: OlaRepository, feature: Feature, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var state by remember { mutableStateOf<Result<String>?>(null) }
    LaunchedEffect(feature.path) { state = repo.rawGet(feature.path) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .bouncyClickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
                }
                Column {
                    Text(feature.title, style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                    Text(feature.path, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                }
            }
        }
        when (val s = state) {
            null -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = cs.primary, strokeWidth = 3.dp)
                }
            }
            is Result.Err -> item {
                ExpressiveCard(Modifier.fillMaxWidth(), containerColor = cs.errorContainer) {
                    Text("Couldn't load", style = MaterialTheme.typography.titleMedium, color = cs.onErrorContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(s.message, style = MaterialTheme.typography.bodyMedium, color = cs.onErrorContainer)
                }
            }
            is Result.Ok -> jsonCards(this, runCatching { JsonParser.parseString(s.value) }.getOrNull())
        }
    }
}

private fun jsonCards(scope: androidx.compose.foundation.lazy.LazyListScope, root: JsonElement?) {
    when {
        root == null -> scope.item { Text("Empty or non-JSON response", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        root.isJsonObject -> {
            val obj = root.asJsonObject
            val data = obj.get("data") ?: obj.get("result")
            if (data != null && (data.isJsonObject || data.isJsonArray)) jsonCards(scope, data)
            else scope.item { ExpressiveCard(Modifier.fillMaxWidth()) { KeyValues(obj) } }
        }
        root.isJsonArray -> {
            val arr = root.asJsonArray
            if (arr.size() == 0) scope.item { Text("No items.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            scope.items(arr.toList()) { el ->
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    if (el.isJsonObject) KeyValues(el.asJsonObject)
                    else Text(el.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        else -> scope.item { ExpressiveCard(Modifier.fillMaxWidth()) { Text(root.toString(), color = MaterialTheme.colorScheme.onSurface) } }
    }
}

@Composable
private fun KeyValues(obj: JsonObject) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        obj.entrySet().take(40).forEach { (k, v) ->
            val value = when {
                v.isJsonNull -> "—"
                v.isJsonArray -> "[${(v as JsonArray).size()} items]"
                v.isJsonObject -> "{…}"
                else -> v.asString
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(k.replace('_', ' '), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                Text(value, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
            }
        }
    }
}
