package com.matthew.sportiliapp

import android.os.Build
import android.util.Log
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import com.matthew.sportiliapp.ui.theme.DumbbellIcon
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import com.matthew.sportiliapp.avvisi.AlertsFeedUiState
import com.matthew.sportiliapp.avvisi.AlertsFeedViewModel
import com.matthew.sportiliapp.avvisi.AlertsFeedViewModelFactory
import com.matthew.sportiliapp.avvisi.AlertsSeenStore
import com.matthew.sportiliapp.avvisi.AvvisiScreen
import com.matthew.sportiliapp.avvisi.unreadAlertCount
import com.matthew.sportiliapp.newadmin.di.ManualInjection
import com.matthew.sportiliapp.ui.theme.sportiliStatusColors
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.LocalContext
import com.matthew.sportiliapp.model.SchedaViewModel
import com.matthew.sportiliapp.model.SchedaViewModelFactory
import com.matthew.sportiliapp.model.Esercizio
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.Utente
import com.matthew.sportiliapp.scheda.ExerciseDetailActions
import com.matthew.sportiliapp.scheda.EsercizioScreen
import com.matthew.sportiliapp.scheda.GiornoScreen
import com.matthew.sportiliapp.scheda.SchedaScreen
import com.matthew.sportiliapp.update.UpdateNoticeHost


@Composable
fun ContentScreen(navController: NavHostController) {
    val workoutViewModel: SchedaViewModel = viewModel(
        factory = SchedaViewModelFactory(LocalContext.current.applicationContext)
    )

    val context = LocalContext.current
    // Shared with the Avvisi tab so the badge and the list use one listener.
    val alertsViewModel: AlertsFeedViewModel = viewModel(
        factory = AlertsFeedViewModelFactory(ManualInjection.getAlertsUseCase)
    )
    val alertsState by alertsViewModel.uiState.collectAsState()
    var seenAlertIds by remember { mutableStateOf(AlertsSeenStore.seenIds(context)) }
    val unreadAlerts = (alertsState as? AlertsFeedUiState.Success)
        ?.let { unreadAlertCount(it.alerts, seenAlertIds) } ?: 0

    Box(Modifier.fillMaxSize()) {
    ContentNavigation(
        workoutViewModel,
        overview = { SchedaScreen(navController = it, viewModel = workoutViewModel) },
        alerts = {
            AvvisiScreen(
                viewModel = alertsViewModel,
                onAlertsShown = { seenAlertIds = AlertsSeenStore.markSeen(context, it) }
            )
        },
        settings = {
            val name by workoutViewModel.name.observeAsState()
            val workout by workoutViewModel.scheda.observeAsState()
            var reporting by remember { mutableStateOf(false) }
            ImpostazioniScreen(
                navController,
                userName = name,
                userCode = workoutViewModel.getCurrentUserCode(),
                workoutUntil = workout?.let { com.matthew.sportiliapp.scheda.workoutProgress(it) }?.end
                    ?.let { java.text.SimpleDateFormat("d MMM", java.util.Locale.ITALIAN).format(it) },
                onReportProblem = { reporting = true }
            )
            if (reporting) com.matthew.sportiliapp.scheda.ReportProblemFlow(workoutViewModel) { reporting = false }
        },
        unreadAlerts = unreadAlerts
    )
    // Floats above the navigation bar; never blocks the app.
    UpdateNoticeHost(Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = 96.dp))
    }
}

/** The production shell and routes; local QA supplies content and in-memory writes. */
@Composable
internal fun ContentNavigation(
    workoutViewModel: SchedaViewModel,
    overview: @Composable (NavHostController) -> Unit,
    alerts: @Composable () -> Unit,
    settings: @Composable () -> Unit,
    exerciseActions: ExerciseDetailActions? = null,
    unreadAlerts: Int = 0
) {
    val navController2 = rememberNavController()
    val context = LocalContext.current
    val request by MainActivity.widgetRequest.collectAsState()
    val workout by workoutViewModel.scheda.observeAsState()
    val loading by workoutViewModel.isLoading.observeAsState(true)
    var unavailable by remember { mutableStateOf(false) }
    LaunchedEffect(request, workout, loading) {
        val link = request ?: return@LaunchedEffect
        if (loading) return@LaunchedEffect
        MainActivity.widgetRequest.value = null
        if (link.session == com.matthew.sportiliapp.nativefeatures.WorkoutSurface.session(context) && link.day != null && workout?.giorni?.containsKey(link.day) == true) {
            navController2.navigate("giorno/${android.net.Uri.encode(link.day)}") { launchSingleTop = true }
        } else { navController2.navigate("scheda") { launchSingleTop = true }; unavailable = true }
    }
    if (unavailable) androidx.compose.material3.AlertDialog(onDismissRequest = { unavailable = false }, title = { Text("Giorno non disponibile") }, text = { Text("Scegli un giorno dalla scheda aggiornata.") }, confirmButton = { androidx.compose.material3.TextButton(onClick = { unavailable = false }) { Text("Torna alla scheda") } })
    Scaffold(
        bottomBar = { ContentBottomNavigation(navController2, unreadAlerts) },
        content = { padding ->
            // NavHost per la navigazione tra le schede
            NavHost(
                navController = navController2,
                startDestination = "scheda",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                composable("scheda") {
                    overview(navController2)
                }
                composable("avvisi") {
                    alerts()
                }
                composable(
                    "impostazioni",
//                    enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
//                    exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
                ) {
                    settings()
                }
                composable(
                    "giorno/{giornoId}",
                    enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
                ) { backStackEntry ->
                    val giornoId = backStackEntry.arguments?.getString("giornoId") ?: return@composable
                    GiornoScreen(navController = navController2, giornoId = giornoId, viewModel = workoutViewModel)
                }
                composable(
                    "esercizio/{giornoId}/{gruppoMuscolareId}/{esercizioId}",
                    enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
                ) { backStackEntry ->
                    val giornoId = backStackEntry.arguments?.getString("giornoId") ?: return@composable
                    val gruppoMuscolareId = backStackEntry.arguments?.getString("gruppoMuscolareId") ?: return@composable
                    val esercizioId = backStackEntry.arguments?.getString("esercizioId") ?: return@composable

                    EsercizioScreen(
                        navController = navController2,
                        giornoId = giornoId,
                        gruppoMuscolareId = gruppoMuscolareId,
                        esercizioId = esercizioId,
                        viewModel = workoutViewModel,
                        actions = exerciseActions,
                    )
                }
            }

        }
    )
}


data class BottomNavItem(val title: String, val icon: ImageVector, val route: String)

/** Detail routes belong to Scheda; match route segments rather than arbitrary prefixes. */
internal fun bottomNavigationRoute(currentRoute: String?): String? =
    when (currentRoute?.substringBefore('/')) {
        "scheda", "giorno", "esercizio" -> "scheda"
        "avvisi" -> "avvisi"
        "impostazioni" -> "impostazioni"
        else -> null
    }

@Composable
internal fun ContentBottomNavigation(navController: NavHostController, unreadAlerts: Int = 0) {
    val items = listOf(
        BottomNavItem("Scheda", DumbbellIcon, "scheda"),
        BottomNavItem("Avvisi", Icons.Filled.Notifications, "avvisi"),
        BottomNavItem("Impostazioni", Icons.Filled.Settings, "impostazioni")
    )
    val entry by navController.currentBackStackEntryAsState()
    NavigationBar {
        items.forEach { item ->
            NavigationBarItem(
                icon = {
                    if (item.route == "avvisi" && unreadAlerts > 0) {
                        BadgedBox(badge = {
                            Badge { Text(if (unreadAlerts > 9) "9+" else "$unreadAlerts") }
                        }) { Icon(item.icon, contentDescription = null) }
                    } else {
                        Icon(item.icon, contentDescription = null)
                    }
                },
                modifier = if (item.route == "avvisi" && unreadAlerts > 0) {
                    Modifier.semantics {
                        stateDescription = if (unreadAlerts == 1) "1 avviso nuovo" else "$unreadAlerts avvisi nuovi"
                    }
                } else Modifier,
                label = { Text(item.title, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) },
                selected = bottomNavigationRoute(entry?.destination?.route) == item.route,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.sportiliStatusColors.onWarningContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.sportiliStatusColors.warningContainer
                ),
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        restoreState = true
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
