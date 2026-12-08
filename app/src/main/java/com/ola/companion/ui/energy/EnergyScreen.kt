package com.ola.companion.ui.energy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ola.companion.ui.common.ConnectedButtonGroup
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.ExpressiveReveal
import com.ola.companion.ui.common.ExpressiveSplitButton
import com.ola.companion.ui.common.ExpressiveThickSlider
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.WavyCircularGauge
import com.ola.companion.ui.common.WavyLinearProgress
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.home.HomeViewModel
import com.ola.companion.ui.theme.OlaMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val soc = state.status?.socPercent ?: 0
    val charging = state.status?.chargingStatus?.let {
        it.contains("CHARGING", true) && !it.contains("NOT", true)
    } ?: false
    var showScheduleSheet by remember { mutableStateOf(false) }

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
                    Text("Battery & HyperCharger", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Text("Energy", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                }
                Pill(
                    text = if (charging) "CHARGING" else "IDLE",
                    fg = if (charging) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    bg = if (charging) cs.primaryContainer else cs.surfaceContainerHigh,
                    leadingDot = charging,
                )
            }
        }

        item {
            ExpressiveReveal(delayIndex = 0) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            EyebrowRow(left = "Live charge session")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (charging) "11.2 kW" else "0.0 kW",
                                style = MaterialTheme.typography.displayMedium,
                                color = cs.primary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (charging) {
                                    "Delivering to $soc%, cap ${state.chargeLimit}%"
                                } else {
                                    "Not charging right now · $soc% stored"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val eta = state.status?.timeTo80Charge?.takeIf { it.isNotBlank() }
                                    ?: state.status?.timeToFullCharge?.takeIf { it.isNotBlank() }
                                    ?: if (charging) "Charging" else "Standby"
                                EnergyMetaChip(Icons.Rounded.Schedule, eta)
                                EnergyMetaChip(Icons.Rounded.Bolt, "Cap ${state.chargeLimit}%")
                            }
                        }
                        WavyCircularGauge(
                            fraction = soc / 100f,
                            accent = cs.primary,
                            label = if (charging) "FAST" else "IDLE",
                            charging = charging,
                            diameter = 108.dp,
                            textColor = cs.onSurface,
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    WavyLinearProgress(fraction = soc / 100f, active = charging)
                    Spacer(Modifier.height(14.dp))

                    ExpressiveSplitButton(
                        label = if (charging) "Stop charging" else "Charging idle",
                        icon = if (charging) Icons.Rounded.StopCircle else Icons.Rounded.Bolt,
                        containerColor = if (charging) cs.primary else cs.secondaryContainer,
                        contentColor = if (charging) cs.onPrimary else cs.onSecondaryContainer,
                        onPrimaryClick = { viewModel.refresh() },
                        onMenuClick = { showScheduleSheet = true },
                    )
                }
            }
        }

        item {
            ExpressiveReveal(delayIndex = 1) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EyebrowRow(left = "Charge limit", modifier = Modifier.weight(1f))
                        Text(
                            "${state.chargeLimit}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.primary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ExpressiveThickSlider(
                        valuePercent = state.chargeLimit,
                        onValueChange = { viewModel.setChargeLimit(it) },
                    )
                    Spacer(Modifier.height(12.dp))
                    ConnectedButtonGroup(
                        items = listOf(70, 80, 90, 100),
                        selected = state.chargeLimit,
                        labelOf = { "$it%" },
                        onSelect = { viewModel.setChargeLimit(it) },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Capping between 80–90% maximizes NMC battery longevity. Saved locally on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            ExpressiveReveal(delayIndex = 2) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    EyebrowRow(
                        left = "Charge curve · power vs SoC",
                        right = "Cap ${state.chargeLimit}%",
                        rightColor = cs.tertiary,
                    )
                    Spacer(Modifier.height(14.dp))
                    ExpressiveChargeCurve(soc = soc / 100f, limit = state.chargeLimit / 100f)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Power tapers above 55% to protect cell health. The glowing dot marks your charge now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showScheduleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showScheduleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surfaceContainerLow,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("SMART CHARGING", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                Spacer(Modifier.height(4.dp))
                Text("Charge target reminders", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                Spacer(Modifier.height(12.dp))
                ExpressiveCard(Modifier.fillMaxWidth(), containerColor = cs.surfaceContainer) {
                    Text("Alert at ${state.chargeLimit}% cap", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Ola Companion alerts you on open or widget sync once the pack reaches your ${state.chargeLimit}% limit.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .bouncyClickable { showScheduleSheet = false },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Done", style = MaterialTheme.typography.titleMedium, color = cs.onPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EnergyMetaChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
    }
}

@Composable
private fun ExpressiveChargeCurve(soc: Float, limit: Float) {
    val cs = MaterialTheme.colorScheme
    val animLimit by animateFloatAsState(limit.coerceIn(0.5f, 1f), OlaMotion.fastSpatialSpring(), label = "lim")
    val animSoc by animateFloatAsState(soc.coerceIn(0f, 1f), OlaMotion.spatialSpring(), label = "soc")

    fun power(x: Float): Float =
        if (x < 0.55f) 0.52f + 0.48f * (x / 0.55f) else 1f - 0.72f * ((x - 0.55f) / 0.45f)

    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
        for (i in 1..2) {
            val y = size.height * i / 3f
            drawLine(cs.outlineVariant.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = gridDash)
        }

        val n = 72
        val topPad = 14.dp.toPx()
        val usableH = size.height - topPad - 4.dp.toPx()
        val pts = (0..n).map { i ->
            val fx = i / n.toFloat()
            Offset(fx * size.width, size.height - power(fx) * usableH)
        }

        val fill = Path().apply {
            moveTo(0f, size.height)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(
            fill,
            Brush.verticalGradient(listOf(cs.primary.copy(alpha = 0.36f), cs.primary.copy(alpha = 0.02f))),
        )

        val line = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(line, cs.primary, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))

        // Vertical dashed charge-limit line
        val lx = animLimit * size.width
        drawLine(
            color = cs.tertiary,
            start = Offset(lx, 4.dp.toPx()),
            end = Offset(lx, size.height),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
        )
        drawRoundRect(
            color = cs.tertiary,
            topLeft = Offset((lx - 14.dp.toPx()).coerceIn(0f, size.width - 28.dp.toPx()), 0f),
            size = Size(28.dp.toPx(), 10.dp.toPx()),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )

        val dot = Offset(animSoc * size.width, size.height - power(animSoc) * usableH)
        drawCircle(cs.primary.copy(alpha = 0.25f), 11.dp.toPx(), dot)
        drawCircle(cs.primary, 6.dp.toPx(), dot)
        drawCircle(Color.White, 2.8.dp.toPx(), dot)
    }
}
