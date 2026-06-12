package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable

const val alarmsRoute = "alarms_route"

fun NavController.navigateToAlarmsScreen(navOptions: NavOptions? = null) {
    this.navigate(alarmsRoute, navOptions)
}

fun NavGraphBuilder.alarmsScreen(
    navigateToAlarmDialog: (Int?) -> Unit
) {
    composable(
        route = alarmsRoute,
    ) {
        AlarmsRoute(
            onAlarmClicked = navigateToAlarmDialog
        )
    }
}
