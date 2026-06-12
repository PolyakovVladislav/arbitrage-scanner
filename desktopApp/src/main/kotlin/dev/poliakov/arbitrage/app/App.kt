package dev.poliakov.arbitrage.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.poliakov.arbitrage.MainViewModel
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.arbitrageRoute
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.navigateToFilterScreen
import dev.poliakov.arbitrage.app.ui.screens.settingsScreen.navigateToSettingsScreen
import dev.poliakov.arbitrage.app.ui.theme.DesktopTheme
import dev.poliakov.arbitrage.app.ui.views.Icon
import dev.poliakov.arbitrage.app.ui.views.Toolbar
import org.koin.core.context.GlobalContext

@Composable
fun App() {
    val mainViewModel = remember { GlobalContext.get().get<MainViewModel>() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    LaunchedEffect(Unit) {
        mainViewModel.scheduleFetchFundingsHistory()
        mainViewModel.runExchangesFetching()
    }

    DesktopTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                Toolbar(
                    actions = {
                        val onExchangeScreen = currentDestination?.route == arbitrageRoute
                        if (onExchangeScreen) {
                            Icon(
                                modifier = Modifier
                                    .padding(end = 32.dp)
                                    .clickable { navController.navigateToFilterScreen() },
                                imageVector = Icons.Default.FilterAlt,
                                tint = Color.White
                            )
                        }

                        Icon(
                            modifier = Modifier
                                .padding(end = 32.dp)
                                .clickable { navController.navigateToSettingsScreen() },
                            imageVector = Icons.Default.Settings,
                            tint = Color.White
                        )
                    }
                )
            }
        ) { innerPadding ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AppNavHost(navController)
            }
        }
    }
}
