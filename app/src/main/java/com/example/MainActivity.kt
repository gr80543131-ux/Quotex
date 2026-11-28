package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.SignalViewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.StrategyScreen
import com.example.ui.theme.SignalPulseTheme

const val ROUTE_SCANNER = "scanner"
const val ROUTE_HISTORY = "history"
const val ROUTE_STRATEGY = "strategy"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val NAV_DESTINATIONS =
  listOf(
    NavDestinationItem(
      route = ROUTE_SCANNER,
      labelRes = R.string.nav_scanner,
      selectedIcon = Icons.Rounded.Radar,
      unselectedIcon = Icons.Outlined.Radar,
      testTag = "nav_scanner",
    ),
    NavDestinationItem(
      route = ROUTE_HISTORY,
      labelRes = R.string.nav_history,
      selectedIcon = Icons.Rounded.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_history",
    ),
    NavDestinationItem(
      route = ROUTE_STRATEGY,
      labelRes = R.string.nav_strategy,
      selectedIcon = Icons.Rounded.Tune,
      unselectedIcon = Icons.Outlined.Tune,
      testTag = "nav_strategy",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { SignalPulseApp() }
  }
}

@Composable
fun SignalPulseApp(viewModel: SignalViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  SignalPulseTheme(themeMode = uiState.settings.themeMode) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateTo: (String) -> Unit = { route ->
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!useNavRail) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              NAV_DESTINATIONS.forEach { dest ->
                val selected =
                  currentDestination?.hierarchy?.any { it.route == dest.route } == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTo(dest.route) },
                  modifier = Modifier.testTag(dest.testTag),
                  icon = {
                    NavDestinationIcon(
                      dest = dest,
                      selected = selected,
                      historyCount = uiState.history.size,
                    )
                  },
                  label = { Text(stringResource(dest.labelRes)) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavRail) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              NAV_DESTINATIONS.forEach { dest ->
                val selected =
                  currentDestination?.hierarchy?.any { it.route == dest.route } == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTo(dest.route) },
                  modifier = Modifier.testTag(dest.testTag),
                  icon = {
                    NavDestinationIcon(
                      dest = dest,
                      selected = selected,
                      historyCount = uiState.history.size,
                    )
                  },
                  label = { Text(stringResource(dest.labelRes)) },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            NavHost(navController = navController, startDestination = ROUTE_SCANNER) {
              composable(ROUTE_SCANNER) {
                ScannerScreen(
                  uiState = uiState,
                  onSelectPair = viewModel::selectPair,
                  onScanMarket = viewModel::scanMarket,
                  onInspectCandle = viewModel::setInspectedCandle,
                )
              }
              composable(ROUTE_HISTORY) {
                HistoryScreen(
                  uiState = uiState,
                  onSelectFilter = viewModel::setHistoryFilter,
                  onDeleteSignal = viewModel::deleteSignal,
                  onClearHistory = viewModel::clearHistory,
                )
              }
              composable(ROUTE_STRATEGY) {
                StrategyScreen(
                  uiState = uiState,
                  onSelectTiePolicy = viewModel::setTiePolicy,
                  onSetPayoutPercent = viewModel::setPayoutPercent,
                  onSetThemeMode = viewModel::setThemeMode,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NavDestinationIcon(
  dest: NavDestinationItem,
  selected: Boolean,
  historyCount: Int,
) {
  val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
  val label = stringResource(dest.labelRes)
  if (dest.route == ROUTE_HISTORY && historyCount > 0) {
    BadgedBox(
      badge = { Badge { Text(if (historyCount > 99) "99+" else "$historyCount") } }
    ) {
      Icon(imageVector = icon, contentDescription = label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = label)
  }
}
