package com.ola.companion.ui.settings

import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ola.companion.data.Graph
import com.ola.companion.data.TokenStore
import com.ola.companion.notify.ScooterNotifier
import com.ola.companion.ui.common.ConnectedButtonGroup
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.ExpressiveReveal
import com.ola.companion.ui.common.ExpressiveSwitch
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.theme.ColorSeed
import com.ola.companion.ui.theme.OlaMotion
import com.ola.companion.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
private fun tonalFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = Color.Transparent,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
fun SettingsScreen(
    store: TokenStore,
    title: String = "Profile",
    onBack: (() -> Unit)? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeChange: ((ThemeMode) -> Unit)? = null,
    colorSeed: ColorSeed = ColorSeed.MINT,
    onSeedChange: ((ColorSeed) -> Unit)? = null,
    onOpenGarage: (() -> Unit)? = null,
    onOpenExplorer: (() -> Unit)? = null,
    onOpenSecurity: (() -> Unit)? = null,
    onSwitchVehicle: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onSessionImported: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var pasted by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var tgEnabled by remember { mutableStateOf(store.telegramEnabled) }
    var tgToken by remember { mutableStateOf(store.telegramBotToken.orEmpty()) }
    var tgChat by remember { mutableStateOf(store.telegramChatId.orEmpty()) }
    var alertsOn by remember { mutableStateOf(store.alertsEnabled) }
    var tgStatus by remember { mutableStateOf<String?>(null) }
    var idReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val logger = remember { Graph.telegramLogger(context) }

    val availableSeeds = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ColorSeed.entries else ColorSeed.entries.filter { it != ColorSeed.DYNAMIC }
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onBack != null) {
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
                    }
                    Column {
                        Text("Account, Garage & Material You", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        Text(title, style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                    }
                }
                if (!store.oemAuthToken.isNullOrBlank() || saved) {
                    Pill("TOKEN ACTIVE", cs.onPrimaryContainer, cs.primaryContainer)
                }
            }
        }

        // Rider Identity Header Card
        item {
            ExpressiveReveal(delayIndex = 0) {
                ExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = cs.primaryContainer,
                    cornerRadius = 30.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                (store.lastVehicleName?.take(2) ?: "OL").uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onPrimary,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                store.mobile?.let { "+91 $it" } ?: "Not signed in",
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onPrimaryContainer,
                            )
                            Text(
                                store.lastVehicleName ?: "No scooter selected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }
                    if (onSignOut != null) {
                        TextButton(onClick = onSignOut) { Text("Sign out") }
                    }
                }
            }
        }

        onSwitchVehicle?.let { open ->
            item {
                NavEntryRow(
                    icon = Icons.Rounded.DirectionsBike,
                    title = "Switch vehicle",
                    subtitle = "Choose a scooter linked to this account",
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    iconBg = cs.secondary,
                    iconFg = cs.onSecondary,
                    onClick = open,
                )
            }
        }

        // Garage Bento Launcher
        onOpenGarage?.let { open ->
            item {
                ExpressiveReveal(delayIndex = 1) {
                    NavEntryRow(
                        icon = Icons.Rounded.Garage,
                        title = "Garage · All 12 Live Features",
                        subtitle = "Riders, orders, drive modes, tech packs & location",
                        containerColor = cs.tertiaryContainer,
                        contentColor = cs.onTertiaryContainer,
                        iconBg = cs.tertiary,
                        iconFg = cs.onTertiary,
                        onClick = open,
                    )
                }
            }
        }

        // Appearance + Material You Dynamic Color Seed Picker
        item {
            ExpressiveReveal(delayIndex = 2) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    EyebrowRow(left = "Appearance · Material You", right = colorSeed.label)
                    Spacer(Modifier.height(12.dp))
                    ConnectedButtonGroup(
                        items = ThemeMode.entries,
                        selected = themeMode,
                        labelOf = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                        onSelect = { onThemeChange?.invoke(it) },
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Dynamic Color seed", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            availableSeeds.forEach { seed ->
                                val selected = seed == colorSeed
                                val corner by animateDpAsState(
                                    targetValue = if (selected) 10.dp else 18.dp,
                                    animationSpec = OlaMotion.spatialSpring(),
                                    label = "seedR",
                                )
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(corner))
                                        .background(seed.swatch)
                                        .then(
                                            if (selected) Modifier.border(2.5.dp, cs.onSurface, RoundedCornerShape(corner)) else Modifier,
                                        )
                                        .bouncyClickable(pressedScale = 0.88f) { onSeedChange?.invoke(seed) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (seed == ColorSeed.DYNAMIC) {
                                        Icon(Icons.Rounded.Palette, contentDescription = "Wallpaper dynamic", tint = Color.Black, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (colorSeed == ColorSeed.DYNAMIC) {
                            "Adapts automatically to your Android wallpaper via Material You."
                        } else {
                            "System follows your phone's day/night setting with ${colorSeed.label} HCT tonal surfaces."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        // Charging, Live Update & Tamper Alerts
        item {
            ExpressiveCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Live charging & tamper alerts", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Android 16 Live Update charging bar, limit cap, low battery and tamper/fall. Checked on open or widget refresh — no background polling.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    ExpressiveSwitch(
                        checked = alertsOn,
                        onCheckedChange = {
                            alertsOn = it
                            store.alertsEnabled = it
                            if (!it) ScooterNotifier.cancelChargingLive(context)
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(cs.primaryContainer)
                            .bouncyClickable {
                                ScooterNotifier.updateChargingLive(
                                    context = context,
                                    vehicleName = store.lastVehicleName ?: "Ola S1 Pro",
                                    soc = 78,
                                    chargeLimit = store.chargeLimitPercent,
                                    eta = "18m",
                                    rangeKm = 132,
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text("Preview live notification", style = MaterialTheme.typography.labelMedium, color = cs.onPrimaryContainer)
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .bouncyClickable { ScooterNotifier.cancelChargingLive(context) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text("Dismiss", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        // Developer Hub
        if (onOpenExplorer != null || onOpenSecurity != null) {
            item {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    EyebrowRow(left = "Developer & research", right = "Companion 5.4.1")
                    Spacer(Modifier.height(12.dp))
                    onOpenExplorer?.let {
                        NavEntryRow(
                            icon = Icons.Rounded.Api,
                            title = "API Explorer · 138 Endpoints",
                            subtitle = "Live Kong GET runner with token auth",
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface,
                            iconBg = cs.primaryContainer,
                            iconFg = cs.onPrimaryContainer,
                            onClick = it,
                        )
                    }
                    if (onOpenExplorer != null && onOpenSecurity != null) Spacer(Modifier.height(8.dp))
                    onOpenSecurity?.let {
                        NavEntryRow(
                            icon = Icons.Rounded.Shield,
                            title = "Security Console",
                            subtitle = "3 interactive shipped vs fixed ECU demos",
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface,
                            iconBg = cs.errorContainer,
                            iconFg = cs.onErrorContainer,
                            onClick = it,
                        )
                    }
                }
            }
        }

        // Paste OEM Token
        item {
            ExpressiveCard(Modifier.fillMaxWidth()) {
                EyebrowRow(left = "OEM auth token")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Paste oem_auth_token from a capture to enable live data.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = pasted,
                    onValueChange = { pasted = it.trim() },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    placeholder = { Text("eyJhbGciOi…", color = cs.outline, fontSize = 11.sp) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    colors = tonalFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(cs.primary)
                            .bouncyClickable {
                                if (pasted.isNotBlank()) {
                                    store.oemAuthToken = pasted
                                    saved = true
                                    onSessionImported?.invoke()
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text("Save token", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary)
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (idReset) cs.primaryContainer else cs.surfaceContainerHigh)
                            .bouncyClickable {
                                store.resetDeviceIdentity()
                                idReset = true
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            if (idReset) "New device ID set" else "Reset device ID",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (idReset) cs.onPrimaryContainer else cs.onSurface,
                        )
                    }
                }
            }
        }

        // Telegram Logs
        if (com.ola.companion.BuildConfig.TELEGRAM_FEATURE) item {
            ExpressiveCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Telegram logs", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "Mirror BASIC HTTP and alert events to a Telegram chat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    ExpressiveSwitch(
                        checked = tgEnabled,
                        onCheckedChange = {
                            tgEnabled = it
                            store.telegramEnabled = it
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = tgToken,
                    onValueChange = { tgToken = it.trim(); store.telegramBotToken = tgToken },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Bot token (123456:ABC-DEF…)", color = cs.outline, fontSize = 11.sp) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    colors = tonalFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tgChat,
                    onValueChange = { tgChat = it.trim(); store.telegramChatId = tgChat },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Chat id (e.g. 123456789)", color = cs.outline, fontSize = 11.sp) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    colors = tonalFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(cs.primary)
                            .bouncyClickable {
                                store.telegramBotToken = tgToken
                                store.telegramChatId = tgChat
                                store.telegramEnabled = true
                                tgEnabled = true
                                tgStatus = "Sending…"
                                scope.launch {
                                    val r = logger.sendNow("Companion test log — bot connected.")
                                    tgStatus = if (r.isSuccess) "Sent — check your chat" else "Failed: ${r.exceptionOrNull()?.message}"
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text("Send test", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary)
                    }
                    tgStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Text(
                "Recovered from Companion 5.4.1. Personal use only — Ola's API is undocumented and can change or revoke access without notice.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.outline,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun NavEntryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    iconBg: Color,
    iconFg: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(containerColor)
            .bouncyClickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = contentColor, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = contentColor.copy(alpha = 0.8f), maxLines = 1)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = contentColor.copy(alpha = 0.7f))
    }
}
