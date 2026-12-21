package app.ruhepol.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import app.ruhepol.ui.screens.CalendarScreen
import app.ruhepol.ui.screens.DayScreen
import app.ruhepol.ui.screens.EntryScreen
import app.ruhepol.ui.screens.ExportScreen
import app.ruhepol.ui.screens.InsightsScreen
import app.ruhepol.ui.screens.LockScreen
import app.ruhepol.ui.screens.MedicationsScreen
import app.ruhepol.ui.screens.OnboardingScreen
import app.ruhepol.ui.screens.PrivacyScreen
import app.ruhepol.ui.screens.SettingsScreen
import app.ruhepol.ui.screens.TodayScreen
import app.ruhepol.ui.theme.LocalReduceMotion

object Routes {
    const val TODAY = "today"
    const val CALENDAR = "calendar"
    const val INSIGHTS = "insights"
    const val SETTINGS = "settings"
    const val ENTRY = "entry?id={id}&date={date}&mood={mood}&voice={voice}&head={head}"
    const val DAY = "day/{date}"
    const val PRIVACY = "privacy"
    const val MEDS = "meds"
    const val EXPORT = "export"
    const val CUSTOMIZE = "customize"
    const val SYNC = "sync"
    const val TUTORIAL = "tutorial"
    const val SETTINGS_SECTION = "settings/{section}"
    fun settings(section: String) = "settings/$section"
    fun entry(id: Long = 0, date: String = "", mood: Int = 0, voice: Boolean = false, head: Boolean = false) =
        "entry?id=$id&date=$date&mood=$mood&voice=$voice&head=$head"
    fun day(date: String) = "day/$date"
}

@Composable
fun RuhepolRoot(vm: AppViewModel, settings: AppSettings, locked: Boolean, onUnlock: () -> Unit, openEntryRequest: Int) {
    if (!settings.onboarded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 640.dp)) { OnboardingScreen(vm, settings) } }
        return
    }
    if (locked) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Box(Modifier.widthIn(max = 640.dp)) { LockScreen(onUnlock) } }
        return
    }
    // Kurze Einführung einmal nach dem Einrichten (und einmal nach diesem Update)
    if (!settings.tutorialSeen) {
        app.ruhepol.ui.screens.TutorialScreen(settings.theme == app.ruhepol.data.ThemeMode.CAT, { vm.updateSettings { it.copy(theme = app.ruhepol.data.ThemeMode.CAT) } }) { vm.updateSettings { it.copy(tutorialSeen = true) } }
        return
    }

    val nav = rememberNavController()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val meds by vm.meds.collectAsStateWithLifecycle()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val reduceMotion = LocalReduceMotion.current
    val dur = if (reduceMotion) 0 else 220

    LaunchedEffect(openEntryRequest) { if (openEntryRequest > 0) nav.navigate(Routes.entry()) }

    val snackbar = androidx.compose.runtime.remember { androidx.compose.material3.SnackbarHostState() }
    val deletedMsg = stringResource(R.string.entry_deleted)
    val undoLabel = stringResource(R.string.undo)
    LaunchedEffect(Unit) {
        vm.deletedEvents.collect {
            val r = snackbar.showSnackbar(deletedMsg, actionLabel = undoLabel, withDismissAction = true,
                duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undoDelete()
        }
    }

    data class Tab(val route: String, val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)
    val tabs = listOf(
        Tab(Routes.TODAY, R.string.tab_today, Icons.Outlined.WbTwilight),
        Tab(Routes.CALENDAR, R.string.tab_calendar, Icons.Outlined.CalendarMonth),
        Tab(Routes.SETTINGS, R.string.tab_settings, Icons.Outlined.Settings),
    )
    val showBar = tabs.any { it.route == route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
        bottomBar = {
            if (showBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = {
                            nav.navigate(t.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        icon = { Icon(t.icon, null) },
                        label = { Text(stringResource(t.label)) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                    )
                }
            }
        },
    ) { pad ->
        // Auf Tablets und im Querformat bleibt der Inhalt mittig und angenehm schmal.
        Box(Modifier.fillMaxSize().padding(bottom = if (showBar) pad.calculateBottomPadding() else 0.dp), contentAlignment = Alignment.TopCenter) {
            NavHost(
                nav, startDestination = Routes.TODAY,
                modifier = Modifier.fillMaxHeight().widthIn(max = 720.dp),
                enterTransition = { if (dur == 0) EnterTransition.None else fadeIn(tween(dur)) },
                exitTransition = { if (dur == 0) ExitTransition.None else fadeOut(tween(dur)) },
            ) {
                composable(Routes.TODAY) { TodayScreen(entries, settings, nav) }
                composable(Routes.CALENDAR) { CalendarScreen(entries, nav) }
                composable(Routes.INSIGHTS) { InsightsScreen(entries) { nav.popBackStack() } }
                composable(Routes.SETTINGS) { SettingsScreen(vm, settings, nav) }
                composable(Routes.SETTINGS_SECTION, arguments = listOf(navArgument("section") { type = NavType.StringType })) { b ->
                    SettingsScreen(vm, settings, nav, b.arguments?.getString("section"))
                }
                composable(
                    Routes.ENTRY,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("date") { type = NavType.StringType; defaultValue = "" },
                        navArgument("mood") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("voice") { type = NavType.BoolType; defaultValue = false },
                        navArgument("head") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { b ->
                    val a = b.arguments!!
                    EntryScreen(
                        vm = vm, entries = entries, meds = meds, settings = settings,
                        id = a.getLong("id"), date = a.getString("date").orEmpty(), mood = a.getInt("mood"),
                        startVoice = a.getBoolean("voice"), focusHeadache = a.getBoolean("head"),
                        onDone = { nav.popBackStack() },
                        onEditMeds = { nav.navigate(Routes.MEDS) },
                    )
                }
                composable(Routes.DAY, arguments = listOf(navArgument("date") { type = NavType.StringType })) { b ->
                    DayScreen(b.arguments!!.getString("date")!!, entries, vm, nav)
                }
                composable(Routes.PRIVACY) { PrivacyScreen { nav.popBackStack() } }
                composable(Routes.MEDS) { MedicationsScreen(meds, vm) { nav.popBackStack() } }
                composable(Routes.CUSTOMIZE) { app.ruhepol.ui.screens.CustomizeScreen(vm, settings, onMeds = { nav.navigate(Routes.MEDS) }) { nav.popBackStack() } }
                composable(Routes.TUTORIAL) { app.ruhepol.ui.screens.TutorialScreen(settings.theme == app.ruhepol.data.ThemeMode.CAT, { vm.updateSettings { it.copy(theme = app.ruhepol.data.ThemeMode.CAT) } }) { nav.popBackStack() } }
                composable(Routes.SYNC) { app.ruhepol.ui.screens.SyncScreen(vm) { nav.popBackStack() } }
                composable(Routes.EXPORT) { ExportScreen(vm, entries) { nav.popBackStack() } }
            }
        }
    }
}

