package dev.poliakov.arbitrage.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.alarmDialog
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.navigateToAlarmDialog
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.alarmsScreen
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.arbitrageRoute
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.arbitrageScreen
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.exchangePairScreen
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.navigateToExchangePairScreen
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.filterScreen
import dev.poliakov.arbitrage.app.ui.screens.settingsScreen.settingsScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = arbitrageRoute
) {

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        arbitrageScreen(
            navigateToExchangePairScreen = { token, exchange1, positionType1, exchange2, positionType2 ->
                navController.navigateToExchangePairScreen(
                    token,
                    exchange1,
                    positionType1,
                    exchange2,
                    positionType2
                )
            }
        )

        alarmsScreen(
            navigateToAlarmDialog = { alarmId ->
                if (alarmId != null) {
                    navController.navigateToAlarmDialog(alarmId)
                } else {
                    navController.navigateToAlarmDialog(-1)
                }
            }
        )

        filterScreen()
        settingsScreen()

        alarmDialog {
            navController.popBackStack()
        }

        exchangePairScreen()
    }
}


