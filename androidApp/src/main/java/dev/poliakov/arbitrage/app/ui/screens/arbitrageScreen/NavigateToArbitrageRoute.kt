package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable

const val arbitrageRoute = "arbitrage_route"

fun NavController.navigateToArbitrageScreen(navOptions: NavOptions? = null) {
    this.navigate(arbitrageRoute, navOptions)
}

fun NavGraphBuilder.arbitrageScreen(
    navigateToExchangePairScreen: (String, String, String, String, String) -> Unit
) {
    composable(
        route = arbitrageRoute,
    ) {
        ArbitrageRoute(
            onTokenClicked = navigateToExchangePairScreen
        )
    }
}
