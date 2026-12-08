package com.autrix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.autrix.core.design.rememberPressScale
import com.autrix.core.model.Reading
import com.autrix.motion.LocalMotion
import kotlin.math.roundToInt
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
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
import com.autrix.core.design.introReveal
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

    // Start-up sequence once per launch, then the cockpit's panels glide in one after another.
    var introDone by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val reveal = remember { androidx.compose.animation.core.Animatable(if (introDone) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(introDone, reduce) {
        if (reduce) reveal.snapTo(1f)
        else if (introDone) reveal.animateTo(1f, androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.LinearEasing))
    }

    AutrixTheme(night = night, reduceMotion = reduce, accent = prefs.accent) {
      CompositionLocalProvider(com.autrix.core.design.LocalIntroReveal provides { reveal.value }) {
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
            CockpitBackground(backdrop = prefs.backdrop)
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                val landscape = maxWidth > maxHeight
                val compact = maxHeight < 560.dp || maxWidth < 600.dp
                val short = maxHeight < 420.dp
                val narrow = maxWidth < 480.dp || short
                HideStatusBar(short)
                val dockItems = if (landscape) LandscapeDock else PortraitDock
                CompositionLocalProvider(com.autrix.core.design.LocalShortScreen provides short) {
                Column(Modifier.fillMaxSize()) {
                    TopStatusBar(
                        modifier = Modifier.introReveal(0),
                        onOpenUpdates = { nav.openKey(AutrixModule.SYSTEMS.name) },
                        short = short,
                        night = night,
                        driving = prefs.drivingMode == DrivingMode.DRIVING,
                        compact = compact,
                        narrow = narrow,
                        onToggleTheme = { vm.toggleTheme(night) },
                        onToggleDriving = vm::toggleDrivingMode,
                        onOpenConnect = { nav.openKey(AutrixModule.CONNECT.name) },
                        showTape = landscape && !compact,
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
                            iconsOnly = short,
                            modifier = Modifier
                                .introReveal(4)
                                .widthIn(max = 960.dp)
                                .fillMaxWidth()
                                .padding(horizontal = if (short) 16.dp else 24.dp, vertical = if (short) 4.dp else if (compact) 6.dp else 12.dp)
                                .height(if (short) 62.dp else if (compact) 64.dp else 84.dp),
                        )
                    }
                }
                }
            }
            if (!introDone && !reduce) com.autrix.core.design.StartupIntro(onFinished = { introDone = true })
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
private fun TopStatusBar(modifier: Modifier = Modifier, onOpenUpdates: () -> Unit = {}, short: Boolean, night: Boolean, driving: Boolean, compact: Boolean, narrow: Boolean, showTape: Boolean, onToggleTheme: () -> Unit, onToggleDriving: () -> Unit, onOpenConnect: () -> Unit) {
    val c = AutrixTheme.colors
    Row(
        // Narrow screens (phones, small portrait head units) keep the clock and drop the extras.
        modifier.fillMaxWidth().height(if (short) 56.dp else if (compact) 64.dp else 80.dp).padding(horizontal = if (narrow) 16.dp else 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (narrow) 10.dp else 16.dp),
    ) {
        Column {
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
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (showTape) LiveHeadingTape(Modifier.width(360.dp).height(52.dp))
        }
        if (!narrow) LiveStatusIcons(onOpenConnect)
        val update by com.autrix.update.LocalUpdates.current.state.collectAsStateWithLifecycle()
        if (update is com.autrix.update.UpdateState.Available) {
            StatusChip(
                iconOnly = narrow,
                text = "Update",
                icon = AutrixIcons.Download,
                color = c.accent,
                onClick = onOpenUpdates,
            )
        }
        StatusChip(
            iconOnly = narrow,
            text = if (driving) "Driving" else "Parked",
            icon = if (driving) AutrixIcons.Steering else AutrixIcons.Parked,
            color = if (driving) c.accent else c.positive,
            onClick = onToggleDriving,
        )
        StatusClock(compact)
        if (!narrow) {
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val scale = rememberPressScale(interaction, 0.92f)
            Box(
                Modifier
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(c.panelStrong)
                    .border(1.dp, c.line, CircleShape)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = if (night) "Switch to Day flight" else "Switch to Night flight", onClick = onToggleTheme)
                    .semantics { contentDescription = if (night) "Night flight theme" else "Day flight theme" },
                contentAlignment = Alignment.Center,
            ) {
                AutrixIcon(if (night) AutrixIcons.Moon else AutrixIcons.Sun, null, c.accent, size = 22.dp)
            }
        }
    }
}

/** On short screens Android's status bar is hidden (swipe down to see it); AUTRIX shows its own clock. */
@Composable
private fun HideStatusBar(hide: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(hide) {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hide) controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            else controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        }
        onDispose { }
    }
}

// GPS and clock updates recompose only these small pieces, not the whole status bar.
@Composable
private fun LiveHeadingTape(modifier: Modifier) {
    val motion by LocalMotion.current.state.collectAsStateWithLifecycle()
    HeadingTape((motion.headingDeg as? Reading.Live)?.value, modifier)
}

@Composable
private fun LiveStatusIcons(onOpenConnect: () -> Unit) {
    val motion by LocalMotion.current.state.collectAsStateWithLifecycle()
    com.autrix.feature.connect.StatusIcons(gpsFix = motion.gpsFix, onClick = onOpenConnect)
}

@Composable
private fun StatusClock(compact: Boolean) {
    val c = AutrixTheme.colors
    val now by rememberNow()
    val timeFormat = rememberTimeFormatter()
    Column(horizontalAlignment = Alignment.End) {
        Text(now.format(timeFormat), style = AutrixType.Clock, color = c.ink)
        if (!compact) Text(now.format(DateFormatter), style = AutrixType.Caption, color = c.muted)
    }
}

/** Compass tape like an aircraft heading indicator. Real GPS heading only; dimmed with "---" when unknown. */
@Composable
private fun HeadingTape(heading: Double?, modifier: Modifier) {
    val c = AutrixTheme.colors
    val measurer = rememberTextMeasurer()
    val labelStyle = AutrixType.Readout.copy(fontSize = 12.sp, letterSpacing = 0.sp, color = c.muted)
    val h = heading ?: 0.0
    Box(
        modifier.alpha(if (heading == null) 0.45f else 1f).semantics {
            contentDescription = heading?.let { "Heading ${Math.round(it) % 360} degrees" } ?: "Heading unknown"
        },
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                // Fade the scale out at both ends instead of cutting labels in half.
                .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.horizontalGradient(0f to Color.Transparent, 0.18f to Color.Black, 0.82f to Color.Black, 1f to Color.Transparent),
                        blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                    )
                },
        ) {
            val span = 120.0 // degrees visible across the tape
            val pxPerDeg = size.width / span
            val first = (Math.floor((h - span / 2) / 5) * 5).toInt()
            for (d in first..(first + span.toInt() + 5) step 5) {
                val x = (size.width / 2 + (d - h) * pxPerDeg).toFloat()
                if (x < 0 || x > size.width) continue
                val major = d % 30 == 0
                drawLine(c.muted, Offset(x, 0f), Offset(x, if (major) 14.dp.toPx() else 7.dp.toPx()), 1.2.dp.toPx())
                if (major) {
                    val norm = ((d % 360) + 360) % 360
                    val label = when (norm) { 0 -> "N"; 90 -> "E"; 180 -> "S"; 270 -> "W"; else -> "%03d".format(norm) }
                    val m = measurer.measure(label, labelStyle)
                    drawText(m, topLeft = Offset(x - m.size.width / 2f, 20.dp.toPx()))
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .width(64.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.bgTop)
                .border(1.dp, c.accent, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(heading?.let { "%03d°".format(it.roundToInt() % 360) } ?: "---", style = AutrixType.Readout.copy(letterSpacing = 0.sp), color = c.accent)
        }
    }
}

@Composable
internal fun ModuleIcon(module: AutrixModule, modifier: Modifier = Modifier) {
    AutrixIcon(AutrixIcons.forModule(module.name), null, AutrixTheme.colors.accent, modifier, size = 28.dp)
}
