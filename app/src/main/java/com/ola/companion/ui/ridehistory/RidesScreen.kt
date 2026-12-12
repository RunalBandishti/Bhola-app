package com.ola.companion.ui.ridehistory

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ola.companion.data.model.RideRecord
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.ExpressiveReveal
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.ScallopedBurstShape
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.theme.OlaMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RidesScreen(viewModel: RidesViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val rides = state.rides
    val longest = rides.maxByOrNull { it.distance ?: 0.0 }
    var inspectedRide by remember { mutableStateOf<RideRecord?>(null) }
    var showScooterMap by remember { mutableStateOf(false) }

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshLocation()
        onPauseOrDispose { }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Telemetry & eco impact", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Text("Rides", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Eco, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                    Text("${rides.size} logged", style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                }
            }
        }

        item(key = "scooter-location") {
            RideLocationCard(
                location = state.location,
                showMap = showScooterMap,
                onShowMapChange = { showScooterMap = it },
                onRefresh = viewModel::refreshLocation,
            )
        }

        item {
            ExpressiveReveal(delayIndex = 0) {
                MilestoneStoryCard(longest)
            }
        }

        item {
            ExpressiveReveal(delayIndex = 1) {
                InteractiveRecentBars(rides)
            }
        }

        item {
            ExpressiveReveal(delayIndex = 2) {
                LifetimeImpactCard(state.battery?.spanKm, state.battery?.avgEfficiencyWh, rides)
            }
        }

        item {
            EyebrowRow(left = "Recent rides", right = if (rides.isNotEmpty()) "Tap for detail" else null)
        }

        if (state.loading && rides.isEmpty()) {
            item { Text("Loading rides…", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) }
        } else if (rides.isEmpty()) {
            item {
                ExpressiveCard(Modifier.fillMaxWidth(), containerColor = cs.surfaceContainerLow) {
                    Text(
                        state.error ?: "No rides recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(rides) { ride ->
                RideItemRow(ride, viewModel.label(ride)) { inspectedRide = ride }
            }
        }
    }

    inspectedRide?.let { ride ->
        ModalBottomSheet(
            onDismissRequest = { inspectedRide = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surfaceContainerLow,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(viewModel.label(ride).uppercase(), style = MaterialTheme.typography.labelSmall, color = cs.primary)
                Spacer(Modifier.height(4.dp))
                Text("Ride breakdown", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImpactMetricTile("%.1f km".format(ride.distance ?: 0.0), "Distance", Modifier.weight(1f))
                    ImpactMetricTile(ride.averageSpeed?.let { "%.0f km/h".format(it) } ?: "—", "Avg speed", Modifier.weight(1f))
                    ImpactMetricTile(ride.averageEfficiency?.let { "%.0f".format(it) } ?: "—", "Wh/km", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .bouncyClickable { inspectedRide = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Close", style = MaterialTheme.typography.titleMedium, color = cs.onPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun MilestoneStoryCard(longest: RideRecord?) {
    val cs = MaterialTheme.colorScheme
    val inf = rememberInfiniteTransition(label = "burstSpin")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing)),
        label = "spin",
    )

    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = cs.primaryContainer,
        cornerRadius = 32.dp,
        padding = 20.dp,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Pill("LONGEST RIDE", cs.onPrimary, cs.primary)
                Spacer(Modifier.height(12.dp))
                val km = longest?.distance
                if (km != null) {
                    Text(
                        "%.1f km".format(km),
                        style = MaterialTheme.typography.displayMedium,
                        color = cs.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    val sub = listOfNotNull(
                        longest.averageSpeed?.let { "avg %.0f km/h".format(it) },
                        longest.averageEfficiency?.let { "%.0f Wh/km".format(it) },
                    ).joinToString(" · ").ifBlank { "Personal best on record" }
                    Text(sub, style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer.copy(alpha = 0.84f))
                } else {
                    Text("No rides yet", style = MaterialTheme.typography.headlineMedium, color = cs.onPrimaryContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Your longest ride will appear here once you've ridden.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = spin }
                        .clip(ScallopedBurstShape)
                        .background(cs.primary),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(26.dp))
                    Text("PB", style = MaterialTheme.typography.labelSmall, color = cs.onPrimary, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun InteractiveRecentBars(rides: List<RideRecord>) {
    val cs = MaterialTheme.colorScheme
    val slice = rides.take(7)
    val values = List(7) { i -> slice.getOrNull(i)?.distance ?: 0.0 }
    val hasData = values.any { it > 0.0 }
    val peakIdx = if (hasData) values.indexOf(values.maxOrNull()).coerceAtLeast(0) else 0
    var selectedIdx by remember(rides.size) { mutableIntStateOf(peakIdx) }
    val maxVal = (values.maxOrNull() ?: 1.0).coerceAtLeast(0.1)

    ExpressiveCard(Modifier.fillMaxWidth()) {
        EyebrowRow(
            left = "Recent distances",
            right = if (hasData) "%.1f km".format(values[selectedIdx]) else "No data",
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(118.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { idx, v ->
                val isSel = hasData && idx == selectedIdx
                val barH by animateDpAsState(
                    targetValue = (if (v > 0) (v / maxVal * 84.0).toInt().coerceAtLeast(16) else 10).dp,
                    animationSpec = OlaMotion.spatialSpring(),
                    label = "barH",
                )
                val barColor by animateColorAsState(
                    targetValue = if (isSel) cs.primary else cs.surfaceContainerHighest,
                    animationSpec = OlaMotion.effectsTween(260),
                    label = "barCol",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .bouncyClickable(pressedScale = 0.92f) { if (hasData) selectedIdx = idx },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        Modifier
                            .width(26.dp)
                            .height(barH)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "R${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) cs.primary else cs.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val selectedRide = slice.getOrNull(selectedIdx)
        Text(
            if (selectedRide != null) {
                listOfNotNull(
                    selectedRide.averageSpeed?.let { "Avg %.0f km/h".format(it) },
                    selectedRide.averageEfficiency?.let { "%.0f Wh/km".format(it) },
                ).joinToString(" · ").ifBlank { "Tap any bar to inspect a ride." }
            } else {
                "No rides to chart yet."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun LifetimeImpactCard(spanKm: Double?, avgWh: Double?, rides: List<RideRecord>) {
    val cs = MaterialTheme.colorScheme
    val distance = spanKm?.takeIf { it > 0 } ?: rides.sumOf { it.distance ?: 0.0 }
    val saved = (distance * 3.0).toInt()
    val co2Kg = (distance * 0.065).toInt()

    ExpressiveCard(Modifier.fillMaxWidth()) {
        EyebrowRow(left = "Lifetime on record", right = if (rides.isNotEmpty()) "${rides.size} rides" else null)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ImpactMetricTile(if (distance > 0) "%.0f".format(distance) else "—", "Total km", Modifier.weight(1f))
            ImpactMetricTile(avgWh?.let { "%.0f".format(it) } ?: "—", "Wh/km avg", Modifier.weight(1f))
            ImpactMetricTile(if (co2Kg > 0) "$co2Kg kg" else "—", "CO₂ avoided", Modifier.weight(1f))
        }
        if (distance > 0) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cs.tertiaryContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Savings, contentDescription = null, tint = cs.onTertiaryContainer, modifier = Modifier.size(18.dp))
                    Text(
                        "~ ₹$saved saved vs petrol",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onTertiaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text("₹3/km", style = MaterialTheme.typography.labelSmall, color = cs.onTertiaryContainer.copy(alpha = 0.78f))
            }
        }
    }
}

@Composable
private fun ImpactMetricTile(value: String, label: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surfaceContainerHigh)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun RideItemRow(ride: RideRecord, label: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surfaceContainer)
            .bouncyClickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(cs.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(30.dp)) {
                val p = Path().apply {
                    moveTo(4f, size.height - 6f)
                    cubicTo(size.width * 0.35f, size.height * 0.6f, size.width * 0.4f, size.height * 0.2f, size.width - 4f, 6f)
                }
                drawPath(p, cs.primary, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(cs.tertiary, 3.dp.toPx(), Offset(4f, size.height - 6f))
                drawCircle(cs.primary, 3.2.dp.toPx(), Offset(size.width - 4f, 6f))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Text(
                listOfNotNull(
                    ride.averageSpeed?.let { "%.0f km/h avg".format(it) },
                    ride.averageEfficiency?.let { "%.0f Wh/km".format(it) },
                ).joinToString(" · ").ifBlank { "Recorded ride" },
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
        }
        Text(
            "%.1f km".format(ride.distance ?: 0.0),
            style = MaterialTheme.typography.titleLarge,
            color = cs.primary,
        )
    }
}
