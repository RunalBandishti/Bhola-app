package com.ola.companion.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ola.companion.R
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.ScooterStatus
import com.ola.companion.ui.common.ConnectedButtonGroup
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.ExpressiveReveal
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.common.LivePulseDot
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.WavyCircularGauge
import com.ola.companion.ui.common.WavyLinearProgress
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.theme.DriveMode
import com.ola.companion.ui.theme.LocalOlaExtendedColors
import com.ola.companion.ui.theme.OlaMotion
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val status = state.status
    val cs = MaterialTheme.colorScheme
    var selectedMode by remember { mutableStateOf<DriveMode?>(null) }
    val mode = selectedMode ?: DriveMode.from(status?.vehicleMode)

    var showLiveBanner by remember { mutableStateOf(false) }
    var findingPulse by remember { mutableStateOf(false) }
    var trunkFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(findingPulse) {
        if (findingPulse) {
            delay(2800)
            findingPulse = false
        }
    }

    val charging = status?.chargingStatus?.let {
        it.contains("CHARGING", true) && !it.contains("NOT", true)
    } ?: false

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
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        state.info?.vehicleName ?: "Your Ola",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onSurface,
                    )
                }
                val online = status?.connected == true
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        text = if (online) "LIVE" else "OFFLINE",
                        fg = if (online) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        bg = if (online) cs.primaryContainer else cs.surfaceContainerHigh,
                        leadingDot = online,
                        modifier = Modifier.bouncyClickable { showLiveBanner = !showLiveBanner },
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .bouncyClickable { viewModel.refresh() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = cs.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Android 16 style expandable Live Update pill banner
        item {
            AnimatedVisibility(
                visible = showLiveBanner,
                enter = expandVertically(OlaMotion.spatialSpring()) + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                ExpressiveCard(
                    containerColor = cs.surfaceContainerHighest,
                    cornerRadius = 26.dp,
                    padding = 16.dp,
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LivePulseDot(cs.primary)
                            Text(
                                if (charging) "LIVE UPDATE · CHARGING" else "LIVE TELEMETRY",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                            )
                        }
                        Text(
                            status?.timeTo80Charge?.takeIf { it.isNotBlank() } ?: "Cap ${state.chargeLimit}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${state.info?.vehicleName ?: "Ola S1"} · ${status?.socPercent ?: 0}% → ${state.chargeLimit}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    WavyLinearProgress(
                        fraction = (status?.socPercent ?: 0) / 100f,
                        active = charging,
                    )
                }
            }
        }

        item {
            ExpressiveReveal(delayIndex = 0) {
                HeroCockpitCard(
                    status = status,
                    info = state.info,
                    mode = mode,
                    chargeLimit = state.chargeLimit,
                    charging = charging,
                    findingPulse = findingPulse,
                )
            }
        }

        item {
            ExpressiveReveal(delayIndex = 1) {
                QuickControlsBento(
                    status = status,
                    charging = charging,
                    busy = state.busyCommand,
                    trunkOpen = trunkFeedback || status?.trunkStatus.equals("OPEN", true),
                    finding = findingPulse,
                    onToggleLock = viewModel::toggleLock,
                    onToggleTrunk = { trunkFeedback = !trunkFeedback },
                    onFind = { findingPulse = true },
                )
            }
        }

        item {
            ExpressiveReveal(delayIndex = 2) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    EyebrowRow(
                        left = "Ride mode",
                        right = "Top ${mode.topSpeedLabel} · Regen ${mode.regenLabel}",
                    )
                    Spacer(Modifier.height(12.dp))
                    ConnectedButtonGroup(
                        items = DriveMode.entries,
                        selected = mode,
                        labelOf = { it.label },
                        onSelect = { m ->
                            selectedMode = m
                            viewModel.setDriveMode(m.label)
                        },
                        activeContainerOf = { m ->
                            when (m) {
                                DriveMode.SPORT -> Color(0xFFF59E0B)
                                DriveMode.HYPER -> Color(0xFFFF5C72)
                                else -> cs.primary
                            }
                        },
                        activeContentOf = { m ->
                            when (m) {
                                DriveMode.SPORT -> Color(0xFF261400)
                                DriveMode.HYPER -> Color(0xFF36000A)
                                else -> cs.onPrimary
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                        Text(
                            "HYPER requires at least 20% charge.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            ExpressiveReveal(delayIndex = 3) {
                TelemetryChipRow(status, state.info)
            }
        }

        if (state.noVehicle) {
            item {
                ExpressiveCard(Modifier.fillMaxWidth(), containerColor = cs.surfaceContainerHigh) {
                    EyebrowRow(left = "Signed in")
                    Spacer(Modifier.height(6.dp))
                    Text("No scooter on this account", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Login works and the token is live, but this account has no vehicle linked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        state.error?.let {
            item {
                ExpressiveCard(
                    Modifier.fillMaxWidth(),
                    containerColor = cs.errorContainer,
                    cornerRadius = 20.dp,
                    padding = 14.dp,
                ) {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onErrorContainer)
                }
            }
        }
    }
}

@Composable
private fun HeroCockpitCard(
    status: ScooterStatus?,
    info: ScooterInfo?,
    mode: DriveMode,
    chargeLimit: Int,
    charging: Boolean,
    findingPulse: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalOlaExtendedColors.current
    val dark = ext.isDark

    val targetStart = when (mode) {
        DriveMode.SPORT -> if (dark) mode.darkGradient.first else mode.lightGradient.first
        DriveMode.HYPER -> if (dark) mode.darkGradient.first else mode.lightGradient.first
        else -> ext.heroStart
    }
    val targetEnd = when (mode) {
        DriveMode.SPORT -> if (dark) mode.darkGradient.second else mode.lightGradient.second
        DriveMode.HYPER -> if (dark) mode.darkGradient.second else mode.lightGradient.second
        else -> ext.heroEnd
    }
    val gradStart by animateColorAsState(targetStart, OlaMotion.effectsTween(460), label = "hg1")
    val gradEnd by animateColorAsState(targetEnd, OlaMotion.effectsTween(460), label = "hg2")

    val onHero = when {
        dark && (mode == DriveMode.SPORT || mode == DriveMode.HYPER) -> Color(0xFFFFF1E6)
        !dark && mode == DriveMode.SPORT -> Color(0xFF361900)
        !dark && mode == DriveMode.HYPER -> Color(0xFF3F0610)
        else -> cs.onPrimaryContainer
    }
    val gaugeAccent = when (mode) {
        DriveMode.SPORT -> Color(0xFFFFD27D)
        DriveMode.HYPER -> Color(0xFFFF9AA8)
        else -> cs.primary
    }
    val statPillBg = if (dark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.5f)

    val inf = rememberInfiniteTransition(label = "heroMotion")
    val hoverY by inf.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(tween(2300), RepeatMode.Reverse),
        label = "hoverY",
    )
    val sonar by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "sonar",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val unlocked = status?.lockStatus.equals("UNLOCKED", true)
                    Icon(
                        if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = onHero,
                        modifier = Modifier.size(16.dp),
                    )
                    val lockTxt = if (unlocked) "Unlocked" else "Secured"
                    val connTxt = if (status?.connected == true) "Connected" else "Offline"
                    Text(
                        "$lockTxt · $connTxt",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onHero.copy(alpha = 0.88f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF0D1613),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val modeRange = when (mode) {
                DriveMode.ECO -> status?.range?.rangeEcoAi
                DriveMode.SPORT -> status?.range?.rangeSportAi
                DriveMode.HYPER -> status?.range?.rangeHyperAi
                DriveMode.NORMAL -> status?.range?.rangeAi
            }?.toDoubleOrNull()?.toInt()
                ?: status?.range?.primary
                ?: status?.homeRange?.toDoubleOrNull()?.toInt()

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                WavyCircularGauge(
                    fraction = (status?.socPercent ?: 0) / 100f,
                    accent = gaugeAccent,
                    label = if (charging) "CHARGING" else "BATTERY",
                    charging = charging,
                    diameter = 152.dp,
                    textColor = onHero,
                )
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroStatTile("True range", modeRange?.let { "$it km" } ?: "— km", statPillBg, onHero, Modifier.weight(1f))
                    HeroStatTile("Charge cap", "to $chargeLimit%", statPillBg, onHero, Modifier.weight(1f))
                    HeroStatTile("Odometer", status?.odo?.odoInKm?.let { "${it.toInt()} km" } ?: "— km", statPillBg, onHero, Modifier.weight(1f))
                }
            }

            status?.location?.takeIf { it.isNotBlank() }?.let { loc ->
                Spacer(Modifier.height(14.dp))
                MiniHeroBadge(Icons.Rounded.MyLocation, loc.take(22))
            }
        }
    }
}

@Composable
private fun HeroStatPill(label: String, value: String, bg: Color, fg: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.76f))
        AnimatedContent(
            targetState = value,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "statVal",
        ) { txt ->
            Text(txt, style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HeroStatTile(label: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = value,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "statTileVal",
        ) { txt ->
            Text(txt, style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.72f), maxLines = 1)
    }
}

@Composable
private fun MiniHeroBadge(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.34f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun QuickControlsBento(
    status: ScooterStatus?,
    charging: Boolean,
    busy: Boolean,
    trunkOpen: Boolean,
    finding: Boolean,
    onToggleLock: () -> Unit,
    onToggleTrunk: () -> Unit,
    onFind: () -> Unit,
) {
    val locked = !status?.lockStatus.equals("UNLOCKED", ignoreCase = true)
    ExpressiveCard(Modifier.fillMaxWidth()) {
        EyebrowRow(
            left = "Quick controls",
            right = when {
                busy -> "Sending…"
                trunkOpen -> "Trunk open"
                locked -> "Armed"
                else -> "Ready to ride"
            },
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MorphControlTile(
                    title = if (locked) "Unlock" else "Lock",
                    subtitle = if (busy) "Sending…" else if (locked) "Tap to wake" else "Scooter unlocked",
                    icon = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    active = !locked,
                    useTertiary = false,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleLock,
                )
                MorphControlTile(
                    title = "Trunk",
                    subtitle = if (trunkOpen) "Boot unlatched" else "Tap to pop seat",
                    icon = Icons.Rounded.Luggage,
                    active = trunkOpen,
                    useTertiary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleTrunk,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MorphControlTile(
                    title = "Find",
                    subtitle = if (finding) "Horn & LEDs pulsing…" else "Horn + headlamps",
                    icon = Icons.Rounded.NotificationsActive,
                    active = finding,
                    useTertiary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onFind,
                )
                MorphControlTile(
                    title = "Charging",
                    subtitle = if (charging) "Active session" else "Idle · standby",
                    icon = Icons.Rounded.EvStation,
                    active = charging,
                    useTertiary = false,
                    modifier = Modifier.weight(1f),
                    onClick = { },
                )
            }
        }
    }
}

@Composable
private fun MorphControlTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    useTertiary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (active) 30.dp else 22.dp,
        animationSpec = OlaMotion.spatialSpring(),
        label = "tileRadius",
    )
    val iconCorner by animateDpAsState(
        targetValue = if (active) 20.dp else 13.dp,
        animationSpec = OlaMotion.spatialSpring(),
        label = "iconRadius",
    )
    val tileBg by animateColorAsState(
        targetValue = when {
            active && useTertiary -> cs.tertiaryContainer
            active -> cs.primaryContainer
            else -> cs.surfaceContainerHigh
        },
        animationSpec = OlaMotion.effectsTween(280),
        label = "tileBg",
    )
    val tileFg = when {
        active && useTertiary -> cs.onTertiaryContainer
        active -> cs.onPrimaryContainer
        else -> cs.onSurface
    }
    val iconBg = when {
        active && useTertiary -> cs.tertiary
        active -> cs.primary
        else -> cs.surfaceContainer
    }
    val iconFg = when {
        active && useTertiary -> cs.onTertiary
        active -> cs.onPrimary
        else -> cs.primary
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(tileBg)
            .bouncyClickable(pressedScale = 0.94f, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(iconCorner))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(20.dp))
            }
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (active) iconBg else cs.outline.copy(alpha = 0.5f)),
            )
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tileFg, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = tileFg.copy(alpha = 0.76f), maxLines = 1)
        }
    }
}

@Composable
private fun TelemetryChipRow(status: ScooterStatus?, info: ScooterInfo?) {
    val cs = MaterialTheme.colorScheme
    val chips = listOf(
        Icons.Rounded.VerifiedUser to (if (status?.isVehicleTampered == true) "Tamper alert!" else "Tamper guard ON"),
        Icons.Rounded.Bolt to "Regen ${status?.regenStatus?.takeIf { it.isNotBlank() } ?: "Active"}",
        Icons.Rounded.SystemUpdate to (info?.dashSoftwareVersion?.takeIf { it.isNotBlank() } ?: "MoveOS"),
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { (icon, label) ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cs.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
            }
        }
    }
}

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val part = when (hour) {
        in 5..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..20 -> "evening"
        else -> "night"
    }
    return "Good $part, welcome back"
}
