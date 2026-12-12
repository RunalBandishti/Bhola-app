package com.ola.companion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ola.companion.data.Graph
import com.ola.companion.data.OlaRepository
import com.ola.companion.notify.ScooterAlerts
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.energy.EnergyScreen
import com.ola.companion.ui.explorer.ApiExplorerScreen
import com.ola.companion.ui.garage.GarageScreen
import com.ola.companion.ui.home.HomeScreen
import com.ola.companion.ui.home.HomeViewModel
import com.ola.companion.ui.login.LoginScreen
import com.ola.companion.ui.login.VehicleSelectionScreen
import com.ola.companion.ui.ridehistory.RidesScreen
import com.ola.companion.ui.ridehistory.RidesViewModel
import com.ola.companion.ui.security.SecurityConsoleScreen
import com.ola.companion.ui.settings.SettingsScreen
import com.ola.companion.ui.theme.ColorSeed
import com.ola.companion.ui.theme.OlaCompanionTheme
import com.ola.companion.ui.theme.OlaMotion
import com.ola.companion.ui.theme.ThemeMode
import com.ola.companion.ui.tweaks.TweaksScreen
import com.ola.companion.widget.ScooterWidgetProvider
import com.ola.companion.widget.WidgetSnapshot

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Home", Icons.Rounded.Home),
    Tab("energy", "Energy", Icons.Rounded.Bolt),
    Tab("rides", "Rides", Icons.Rounded.Timeline),
    Tab("tweaks", "Tweaks", Icons.Rounded.Tune),
    Tab("profile", "Profile", Icons.Rounded.Person),
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository: OlaRepository = Graph.repository(this)
        val store = Graph.tokenStore(this)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                1001,
            )
        }

        setContent {
            var themeMode by remember { mutableStateOf(ThemeMode.from(store.themeMode)) }
            var colorSeed by remember { mutableStateOf(ColorSeed.from(store.colorSeed)) }
            val isDark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                )
            }

            OlaCompanionTheme(mode = themeMode, seed = colorSeed) {
                var vehicleScreenVersion by rememberSaveable { mutableIntStateOf(0) }
                var start by rememberSaveable {
                    mutableStateOf(when {
                        !store.isLoggedIn() -> "login"
                        repository.activeVehicleId == null -> "chooseVehicle"
                        else -> "home"
                    })
                }
                val nav = key(vehicleScreenVersion) { rememberNavController() }
                val vehicleScope = remember(vehicleScreenVersion) {
                    object : ViewModelStoreOwner {
                        override val viewModelStore = ViewModelStore()
                    }
                }
                DisposableEffect(vehicleScope) {
                    onDispose { vehicleScope.viewModelStore.clear() }
                }
                val homeFactory = remember(repository) { factory { HomeViewModel(repository, applicationContext) } }
                val ridesFactory = remember(repository) { factory { RidesViewModel(repository) } }
                val homeVm: HomeViewModel = viewModel(viewModelStoreOwner = vehicleScope, factory = homeFactory)
                val homeState by homeVm.state.collectAsStateWithLifecycle()
                val snackbars = remember(vehicleScope) { SnackbarHostState() }
                val backStack by nav.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                val showsScooterStatus = currentRoute == "home" || currentRoute == "energy"

                LifecycleResumeEffect(homeVm, showsScooterStatus) {
                    if (showsScooterStatus && store.isLoggedIn()) homeVm.refresh()
                    onPauseOrDispose { }
                }
                LaunchedEffect(homeState.commandMessage, snackbars) {
                    val message = homeState.commandMessage ?: return@LaunchedEffect
                    snackbars.showSnackbar(message)
                    homeVm.dismissCommandMessage(message)
                }

                fun resetVehicleScreens(route: String) {
                    start = route
                    vehicleScreenVersion++
                    ScooterAlerts.onVehicleSelectionChanged(applicationContext)
                    WidgetSnapshot.clear(applicationContext)
                    ScooterWidgetProvider.refresh(applicationContext)
                }

                fun signOut() {
                    repository.signOut()
                    resetVehicleScreens("login")
                }

                // A token refresh that failed irrecoverably clears the session on a
                // background thread; route back to sign-in when that happens.
                LaunchedEffect(store) {
                    store.forcedLogout.collect {
                        repository.signOut()
                        resetVehicleScreens("login")
                    }
                }
                val showBar = currentRoute in TABS.map { it.route }
                val showLockFab = homeState.locked != null && showsScooterStatus

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        NavHost(
                            navController = nav,
                            startDestination = start,
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = { fadeIn(tween(240)) + scaleIn(tween(260), initialScale = 0.97f) },
                            exitTransition = { fadeOut(tween(180)) },
                            popEnterTransition = { fadeIn(tween(240)) },
                            popExitTransition = { fadeOut(tween(180)) },
                        ) {
                            composable("login") {
                                LoginScreen(repo = repository, onContinue = { resetVehicleScreens("home") })
                            }
                            composable("chooseVehicle") {
                                VehicleSelectionScreen(
                                    repo = repository,
                                    onVehicleSelected = { resetVehicleScreens("home") },
                                    onNoVehicles = { resetVehicleScreens("home") },
                                    autoSelectSingle = true,
                                    onSignOut = ::signOut,
                                )
                            }
                            composable("switchVehicle") {
                                VehicleSelectionScreen(
                                    repo = repository,
                                    onVehicleSelected = { resetVehicleScreens("home") },
                                    onBack = { nav.popBackStack() },
                                )
                            }
                            composable("home") { HomeScreen(viewModel = homeVm) }
                            composable("energy") { EnergyScreen(homeVm) }
                            composable("rides") { RidesScreen(viewModel(viewModelStoreOwner = vehicleScope, factory = ridesFactory)) }
                            composable("tweaks") { TweaksScreen() }
                            composable("profile") {
                                SettingsScreen(
                                    store = store,
                                    themeMode = themeMode,
                                    onThemeChange = { themeMode = it; store.themeMode = it.name },
                                    colorSeed = colorSeed,
                                    onSeedChange = { colorSeed = it; store.colorSeed = it.name },
                                    onOpenGarage = { nav.navigate("garage") },
                                    onOpenExplorer = if (BuildConfig.API_EXPLORER) ({ nav.navigate("explorer") }) else null,
                                    onOpenSecurity = { nav.navigate("security") },
                                    onSwitchVehicle = if (!homeState.busyCommand) ({ nav.navigate("switchVehicle") }) else null,
                                    onSignOut = if (!homeState.busyCommand) ({ signOut() }) else null,
                                    onSessionImported = { resetVehicleScreens("chooseVehicle") },
                                )
                            }
                            composable(
                                "security",
                                enterTransition = { slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(260)) },
                                popExitTransition = { slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(200)) },
                            ) { SecurityConsoleScreen(onBack = { nav.popBackStack() }) }
                            composable(
                                "explorer",
                                enterTransition = { slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(260)) },
                                popExitTransition = { slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(200)) },
                            ) { ApiExplorerScreen(repo = repository, onBack = { nav.popBackStack() }) }
                            composable(
                                "garage",
                                enterTransition = { slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(260)) },
                                popExitTransition = { slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(200)) },
                            ) { GarageScreen(repo = repository, onBack = { nav.popBackStack() }) }
                        }

                        if (showBar) {
                            ExpressiveFloatingNavDock(
                                nav = nav,
                                currentRoute = currentRoute,
                                showFab = showLockFab,
                                locked = homeState.locked == true,
                                canToggleLock = homeState.canToggleLock,
                                onToggleLock = homeVm::toggleLock,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                        SnackbarHost(
                            hostState = snackbars,
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 85.dp),
                        )

                        if (homeState.confirmUnlock) {
                            AlertDialog(
                                onDismissRequest = { homeVm.dismissUnlockConfirm() },
                                icon = { Icon(Icons.Rounded.LockOpen, contentDescription = null) },
                                title = { Text("Unlock scooter?") },
                                text = {
                                    Text(
                                        "This unlocks your scooter remotely. Anyone nearby could then switch it " +
                                            "on, so unlock only when you're with it.",
                                    )
                                },
                                confirmButton = {
                                    TextButton(onClick = { homeVm.confirmUnlock() }) { Text("Unlock") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { homeVm.dismissUnlockConfirm() }) { Text("Cancel") }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    private inline fun <reified T : ViewModel> factory(crossinline create: () -> T): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V = create() as V
        }
}

@Composable
private fun ExpressiveFloatingNavDock(
    nav: NavHostController,
    currentRoute: String?,
    showFab: Boolean,
    locked: Boolean,
    canToggleLock: Boolean,
    onToggleLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Material 3 Expressive Floating Pill Toolbar
        Row(
            modifier = Modifier
                .weight(1f)
                .height(66.dp)
                .shadow(elevation = 14.dp, shape = CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(cs.surfaceContainerHigh.copy(alpha = 0.96f))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEach { tab ->
                val selected = tab.route == currentRoute
                val pillBg by animateColorAsState(
                    targetValue = if (selected) cs.secondaryContainer else Color.Transparent,
                    animationSpec = OlaMotion.effectsTween(260),
                    label = "tabBg",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) cs.primary else cs.onSurfaceVariant,
                    animationSpec = OlaMotion.effectsTween(260),
                    label = "tabTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(pillBg)
                        .bouncyClickable(pressedScale = 0.92f) {
                            if (!selected) {
                                nav.navigate(tab.route) {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp),
                    )
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        // Detached Shape-Morphing Lock/Unlock FAB (Squircle ↔ Circle)
        AnimatedVisibility(
            visible = showFab,
            enter = scaleIn(OlaMotion.spatialSpring()) + fadeIn(tween(200)),
            exit = scaleOut(tween(160)) + fadeOut(tween(140)),
        ) {
            val fabRadius by animateDpAsState(
                targetValue = if (locked) 22.dp else 31.dp,
                animationSpec = OlaMotion.spatialSpring(),
                label = "fabRadius",
            )
            val fabBg by animateColorAsState(
                targetValue = if (locked) cs.primary else cs.tertiaryContainer,
                animationSpec = OlaMotion.effectsTween(280),
                label = "fabBg",
            )
            val fabFg by animateColorAsState(
                targetValue = if (locked) cs.onPrimary else cs.onTertiaryContainer,
                animationSpec = OlaMotion.effectsTween(280),
                label = "fabFg",
            )
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(fabRadius))
                    .clip(RoundedCornerShape(fabRadius))
                    .background(fabBg)
                    .bouncyClickable(enabled = canToggleLock, pressedScale = 0.88f, onClick = onToggleLock),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (locked) "Unlock scooter" else "Lock scooter",
                    tint = fabFg,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
