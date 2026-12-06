package com.autrix.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.autrix.core.design.AutrixDock
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixMotion
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.CockpitBackground
import com.autrix.core.design.DockItem
import com.autrix.core.design.StatusChip
import com.autrix.core.model.AutrixModule
import com.autrix.core.model.DrivingMode
import com.autrix.feature.apps.AppsScreen
import com.autrix.feature.home.HomeScreen
import com.autrix.feature.module.ModuleScreen
import com.autrix.navigation.AppsRoute
import com.autrix.navigation.HomeRoute
import com.autrix.navigation.ModuleRoute

private const val HOME = "HOME"
private const val APPS = "APPS"

private val LandscapeDock = listOf(
    DockItem(HOME, "Home", AutrixIcons.Home),
    DockItem(AutrixModule.NAV.name, "Nav", AutrixIcons.Nav),
    DockItem(AutrixModule.MEDIA.name, "Media", AutrixIcons.Media),
    DockItem(AutrixModule.VEHICLE.name, "Vehicle", AutrixIcons.Vehicle),
    DockItem(AutrixModule.INTELLIGENCE.name, "Assistant", AutrixIcons.Assistant),
    DockItem(AutrixModule.WEATHER.name, "Weather", AutrixIcons.Weather),
    DockItem(APPS, "Apps", AutrixIcons.Apps),
    DockItem(AutrixModule.SYSTEMS.name, "Systems", AutrixIcons.Systems),
)

private val PortraitDock = listOf(
    DockItem(HOME, "Home", AutrixIcons.Home),
    DockItem(AutrixModule.NAV.name, "Nav", AutrixIcons.Nav),
    DockItem(AutrixModule.MEDIA.name, "Media", AutrixIcons.Media),
    DockItem(APPS, "Apps", AutrixIcons.Apps),
    DockItem(AutrixModule.SYSTEMS.name, "Systems", AutrixIcons.Systems),
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AutrixRoot(vm: RootViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val night = prefs.themeMode.resolveNight(isSystemInDarkTheme())
    val reduce = prefs.reduceMotion || rememberSystemReducedMotion()

    AutrixTheme(night = night, reduceMotion = reduce) {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val dest = entry?.destination
        val selectedKey = when {
            dest == null || dest.hasRoute<HomeRoute>() -> HOME
            dest.hasRoute<AppsRoute>() -> APPS
            dest.hasRoute<ModuleRoute>() -> entry?.toRoute<ModuleRoute>()?.module ?: HOME
            else -> HOME
        }
        BackHandler(enabled = selectedKey == HOME) { /* Launcher home: stay put. */ }

        val enter: FiniteAnimationSpec<Float> = if (reduce) snap() else AutrixMotion.glide(AutrixMotion.EMPHASIS)
        val exit: FiniteAnimationSpec<Float> = if (reduce) snap() else AutrixMotion.glide(AutrixMotion.STANDARD)

        Box(Modifier.fillMaxSize()) {
            CockpitBackground()
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                val landscape = maxWidth > maxHeight
                val compact = maxHeight < 560.dp || maxWidth < 600.dp
                val dockItems = if (landscape) LandscapeDock else PortraitDock
                Column(Modifier.fillMaxSize()) {
                    TopStatusBar(
                        night = night,
                        driving = prefs.drivingMode == DrivingMode.DRIVING,
                        compact = compact,
                        onToggleTheme = { vm.toggleTheme(night) },
                        onToggleDriving = vm::toggleDrivingMode,
                        onOpenConnect = { nav.openKey(AutrixModule.CONNECT.name) },
                    )
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        SharedTransitionLayout(Modifier.fillMaxSize()) {
                            NavHost(
                                navController = nav,
                                startDestination = HomeRoute,
                                modifier = Modifier.fillMaxSize(),
                                enterTransition = { fadeIn(enter) + scaleIn(enter, initialScale = 0.96f) },
                                exitTransition = { fadeOut(exit) + scaleOut(exit, targetScale = 0.94f) },
                                popEnterTransition = { fadeIn(enter) + scaleIn(enter, initialScale = 0.94f) },
                                popExitTransition = { fadeOut(exit) + scaleOut(exit, targetScale = 0.96f) },
                            ) {
                                composable<HomeRoute> {
                                    HomeScreen(
                                        preferences = prefs,
                                        landscape = landscape,
                                        panelScope = PanelTransitionScope(this@SharedTransitionLayout, this),
                                        onOpenModule = { nav.openKey(it.name) },
                                        onOpenApps = { nav.openKey(APPS) },
                                    )
                                }
                                composable<ModuleRoute> { backStackEntry ->
                                    val name = backStackEntry.toRoute<ModuleRoute>().module
                                    val module = AutrixModule.entries.firstOrNull { it.name == name } ?: AutrixModule.CORE
                                    ModuleScreen(
                                        module = module,
                                        preferences = prefs,
                                        vm = vm,
                                        panelScope = PanelTransitionScope(this@SharedTransitionLayout, this),
                                        onBack = { nav.openKey(HOME) },
                                        onOpenModule = { nav.openKey(it.name) },
                                    )
                                }
                                composable<AppsRoute> {
                                    AppsScreen(onBack = { nav.openKey(HOME) })
                                }
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AutrixDock(
                            items = dockItems,
                            selectedIndex = dockItems.indexOfFirst { it.key == selectedKey },
                            onSelect = { nav.openKey(it.key) },
                            compact = compact,
                            modifier = Modifier
                                .widthIn(max = 960.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = if (compact) 6.dp else 12.dp)
                                .height(if (compact) 64.dp else 84.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun NavHostController.openKey(key: String) {
    when (key) {
        HOME -> popBackStack(HomeRoute, inclusive = false)
        APPS -> navigate(AppsRoute) {
            popUpTo<HomeRoute>()
            launchSingleTop = true
        }
        else -> navigate(ModuleRoute(key)) {
            popUpTo<HomeRoute>()
            launchSingleTop = true
        }
    }
}

@Composable
private fun TopStatusBar(night: Boolean, driving: Boolean, compact: Boolean, onToggleTheme: () -> Unit, onToggleDriving: () -> Unit, onOpenConnect: () -> Unit) {
    val c = AutrixTheme.colors
    val now by rememberNow()
    val timeFormat = rememberTimeFormatter()
    Row(
        Modifier.fillMaxWidth().height(if (compact) 60.dp else 80.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    append("AUTRI")
                    withStyle(SpanStyle(color = c.accent)) { append("X") }
                },
                style = AutrixType.Wordmark,
                color = c.ink,
            )
            if (!compact) Text("Automotive Intelligence System", style = AutrixType.Caption, color = c.muted)
        }
        com.autrix.feature.connect.ConnectChip(compact = compact, onClick = onOpenConnect)
        StatusChip(
            text = if (driving) "Driving" else "Parked",
            icon = if (driving) AutrixIcons.Steering else AutrixIcons.Parked,
            color = if (driving) c.accent else c.positive,
            onClick = onToggleDriving,
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(now.format(timeFormat), style = AutrixType.Clock, color = c.ink)
            if (!compact) Text(now.format(DateFormatter), style = AutrixType.Caption, color = c.muted)
        }
        StatusChip(
            text = if (night) "Night" else "Day",
            icon = if (night) AutrixIcons.Moon else AutrixIcons.Sun,
            color = c.accent,
            onClick = onToggleTheme,
        )
        Spacer(Modifier.size(0.dp))
    }
}

@Composable
internal fun ModuleIcon(module: AutrixModule, modifier: Modifier = Modifier) {
    AutrixIcon(AutrixIcons.forModule(module.name), null, AutrixTheme.colors.accent, modifier, size = 28.dp)
}
