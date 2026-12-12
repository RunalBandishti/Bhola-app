package com.ola.companion.ui.ridehistory

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ola.companion.data.model.ScooterPosition
import com.ola.companion.ui.common.ExpressiveCard
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun RideLocationCard(
    location: RideLocationState,
    showMap: Boolean,
    onShowMapChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ExpressiveCard(Modifier.fillMaxWidth(), containerColor = colors.surfaceContainerLow) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Last reported location", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = onRefresh, enabled = location != RideLocationState.Loading) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh scooter location")
            }
        }

        when (location) {
            RideLocationState.Loading -> Text(
                "Loading scooter location…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            is RideLocationState.Unavailable -> Text(
                location.message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            is RideLocationState.Available -> ScooterPositionContent(location.position, showMap, onShowMapChange)
        }
    }
}

@Composable
private fun ScooterPositionContent(position: ScooterPosition, showMap: Boolean, onShowMapChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var launchFailed by remember(position) { mutableStateOf(false) }
    val locale = Locale.getDefault()
    val coordinates = String.format(locale, "%.5f · %.5f", position.latitude, position.longitude)
    val statusTime = position.statusUpdatedAt?.let {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(ZoneId.systemDefault())
            .format(it)
    }
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectionContainer { Text(coordinates, style = MaterialTheme.typography.titleMedium) }
        Text(
            statusTime?.let { "Scooter status updated $it" } ?: "Status update time unavailable",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )

        if (showMap) {
            RideTileMap(position, Modifier.fillMaxWidth())
        } else {
            Text(
                "Showing the map shares the surrounding area with the map provider.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { onShowMapChange(!showMap) }) {
                Text(if (showMap) "Hide map" else "Show map")
            }
            TextButton(onClick = { launchFailed = !openScooterInMaps(context, position) }) {
                Text("Open in maps")
            }
        }
        if (launchFailed) {
            Text("No app could open the map.", style = MaterialTheme.typography.bodySmall, color = colors.error)
        }
    }
}

private fun openScooterInMaps(context: Context, position: ScooterPosition): Boolean {
    val lat = position.latitude
    val lon = position.longitude
    val label = Uri.encode("$lat,$lon (Scooter)")
    return launchRideMapLink(context, Uri.parse("geo:0,0?q=$label")) || launchRideMapLink(
        context,
        Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=16/$lat/$lon"),
    )
}

internal fun launchRideMapLink(context: Context, uri: Uri): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
