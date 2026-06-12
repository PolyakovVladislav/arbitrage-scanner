package dev.poliakov.arbitrage.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.poliakov.arbitrage.R
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.arbitrageRoute
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.navigateToFilterScreen
import dev.poliakov.arbitrage.app.ui.screens.settingsScreen.navigateToSettingsScreen
import dev.poliakov.arbitrage.app.ui.views.Icon
import dev.poliakov.arbitrage.app.ui.views.Toolbar
import dev.poliakov.arbitrage.ui.theme.AbitrageTheme

@Composable
fun App() {
    AbitrageTheme {
        val navController = rememberNavController()

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination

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
                                painter = painterResource(R.drawable.outline_filter_alt_24),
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
                    .consumeWindowInsets(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                    ),
            ) {
                AppNavHost(navController)
            }
        }
    }
}


