package com.ola.companion.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import java.util.Calendar

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val status = state.status
    val cs = MaterialTheme.colorScheme
    // The scooter never reports its active drive mode, so this is the user's range
    // preview selection, defaulting to NORMAL as a neutral baseline — never a claim
    // about the live mode.
    val mode = state.previewMode ?: DriveMode.NORMAL

    var showLiveBanner by remember { mutableStateOf(false) }

    // charging_status_ex is the field the app trusts (via ScooterStatus.isCharging);
    // charging_status is not parsed by the original and its vocabulary is unknown.
    val charging = status?.isCharging == true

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
                )
            }
        }

        if (state.alarmActive) {
            item {
                ExpressiveReveal(delayIndex = 1) {
                    AlarmAlertCard(
                        fall = status?.isFallDetected == true,
                        busy = state.busyCommand,
                        onDeactivate = viewModel::deactivateAlarm,
                    )
                }
            }
        }

        item {
            ExpressiveReveal(delayIndex = 1) {
                QuickControlsBento(
                    status = status,
                    charging = charging,
                    busy = state.busyCommand,
                    canToggleLock = state.canToggleLock,
                    canCommand = state.canCommand,
                    onToggleLock = viewModel::toggleLock,
                    onOpenTrunk = viewModel::openTrunk,
                    onFind = { viewModel.findScooter(true) },
                )
            }
        }

        item {
            ExpressiveReveal(delayIndex = 2) {
                RideModesCard(mode, state, viewModel)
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
                    Text("No scooter selected", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Use Switch vehicle in Profile to check for linked scooters.",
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
                    val locked = status?.isLocked
                    Icon(
                        if (locked == false) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = onHero,
                        modifier = Modifier.size(16.dp),
                    )
                    val lockTxt = when (locked) {
                        true -> "Locked"
                        false -> "Unlocked"
                        null -> "Lock state unknown"
                    }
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
                    // Vehicle state (Parked / Riding / Vacation), not the drive mode —
                    // the scooter never reports which drive mode is active.
                    Text(
                        status?.vehicleStateLabel ?: "State unknown",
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
            }?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.toInt()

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
                    HeroStatTile("${mode.label} range", modeRange?.let { "$it km" } ?: "— km", statPillBg, onHero, Modifier.weight(1f))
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
    canToggleLock: Boolean,
    canCommand: Boolean,
    onToggleLock: () -> Unit,
    onOpenTrunk: () -> Unit,
    onFind: () -> Unit,
) {
    val locked = status?.isLocked
    val trunkOpen = status?.isTrunkOpen
    // Distinguish the real reasons a control is inactive: still loading, genuinely
    // offline, or online-but-lock-state-unknown — never claim "offline" for the others.
    val online = status?.connected == true
    val checking = busy || status == null
    ExpressiveCard(Modifier.fillMaxWidth()) {
        EyebrowRow(
            left = "Quick controls",
            right = if (busy) "Checking scooter…" else null,
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MorphControlTile(
                    title = when (locked) {
                        true -> "Unlock"
                        false -> "Lock"
                        null -> "Scooter lock"
                    },
                    subtitle = when {
                        checking -> "Checking scooter…"
                        !online -> "Scooter offline"
                        locked == null -> "Lock state unknown"
                        locked == true -> "Reported locked"
                        else -> "Reported unlocked"
                    },
                    icon = if (locked == false) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    active = locked == false,
                    useTertiary = false,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleLock.takeIf { canToggleLock },
                )
                MorphControlTile(
                    title = "Boot",
                    subtitle = when {
                        checking -> "Checking scooter…"
                        !online -> "Scooter offline"
                        trunkOpen == true -> "Reported open"
                        else -> "Tap to pop the boot"
                    },
                    icon = Icons.Rounded.Luggage,
                    active = trunkOpen == true,
                    useTertiary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTrunk.takeIf { canCommand },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MorphControlTile(
                    title = "Find",
                    subtitle = when {
                        checking -> "Checking scooter…"
                        !online -> "Scooter offline"
                        else -> "Horn + lights"
                    },
                    icon = Icons.Rounded.NotificationsActive,
                    active = false,
                    useTertiary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onFind.takeIf { canCommand },
                )
                MorphControlTile(
                    title = "Charging",
                    subtitle = if (charging) "Active session" else "Idle · standby",
                    icon = Icons.Rounded.EvStation,
                    active = charging,
                    useTertiary = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Shown only when the scooter reports a tamper or fall alarm; lets the owner silence it. */
@Composable
private fun AlarmAlertCard(fall: Boolean, busy: Boolean, onDeactivate: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    ExpressiveCard(
        Modifier.fillMaxWidth(),
        containerColor = cs.errorContainer,
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.error),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.onError, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (fall) "Fall detected" else "Tamper alert",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onErrorContainer,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "The scooter is sounding its alarm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onErrorContainer.copy(alpha = 0.82f),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(cs.error)
                .then(if (!busy) Modifier.bouncyClickable(pressedScale = 0.96f, onClick = onDeactivate) else Modifier)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (busy) "Working…" else "Deactivate alarm",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onError,
                fontWeight = FontWeight.Bold,
            )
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
    onClick: (() -> Unit)? = null,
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
            .then(if (onClick != null) Modifier.bouncyClickable(pressedScale = 0.94f, onClick = onClick) else Modifier)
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
