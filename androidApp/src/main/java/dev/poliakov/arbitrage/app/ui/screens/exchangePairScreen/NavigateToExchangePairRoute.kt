package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable

const val exchangePairRouteBase = "exchange_pair_route"
const val exchangePairRoute =
    "$exchangePairRouteBase/{token}/{exchangeNameOne}/{positionTypeOne}/{exchangeNameTwo}/{positionTypeTwo}"

fun NavController.navigateToExchangePairScreen(
    token: String,
    exchangeNameOne: String,
    positionTypeOne: String,
    exchangeNameTwo: String,
    positionTypeTwo: String,
    navOptions: NavOptions? = null
) {
    val route =
        "$exchangePairRouteBase/$token/$exchangeNameOne/$positionTypeOne/$exchangeNameTwo/$positionTypeTwo"
    this.navigate(route, navOptions)
}

fun NavGraphBuilder.exchangePairScreen() {
    composable(
        route = exchangePairRoute
    ) { backStackEntry ->
        val args = backStackEntry.arguments!!

        val token = args.getString("token") ?: ""
        val exchangeNameOne = args.getString("exchangeNameOne") ?: ""
        val positionTypeOne = args.getString("positionTypeOne") ?: ""
        val exchangeNameTwo = args.getString("exchangeNameTwo") ?: ""
        val positionTypeTwo = args.getString("positionTypeTwo") ?: ""

        ExchangePairRoute(
            token = token,
            exchangeNameOne = exchangeNameOne,
            positionTypeOne = positionTypeOne,
            exchangeNameTwo = exchangeNameTwo,
            positionTypeTwo = positionTypeTwo
        )
    }
}
