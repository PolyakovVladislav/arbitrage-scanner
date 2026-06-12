package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

const val exchangePairRouteBase = "exchange_pair_route"
const val exchangePairRoute =
    "$exchangePairRouteBase/{token}/{exchangeNameOne}/{positionTypeOne}/{exchangeNameTwo}/{positionTypeTwo}"

private data class ExchangePairNavArgs(
    val token: String,
    val exchangeNameOne: String,
    val positionTypeOne: String,
    val exchangeNameTwo: String,
    val positionTypeTwo: String
)

private object ExchangePairNavArgsHolder {
    var latest: ExchangePairNavArgs? = null
}

fun NavController.navigateToExchangePairScreen(
    token: String,
    exchangeNameOne: String,
    positionTypeOne: String,
    exchangeNameTwo: String,
    positionTypeTwo: String,
    navOptions: NavOptions? = null
) {
    ExchangePairNavArgsHolder.latest = ExchangePairNavArgs(
        token = token,
        exchangeNameOne = exchangeNameOne,
        positionTypeOne = positionTypeOne,
        exchangeNameTwo = exchangeNameTwo,
        positionTypeTwo = positionTypeTwo
    )
    val route =
        "$exchangePairRouteBase/$token/$exchangeNameOne/$positionTypeOne/$exchangeNameTwo/$positionTypeTwo"
    this.navigate(route, navOptions)
}

fun NavGraphBuilder.exchangePairScreen() {
    composable(
        route = exchangePairRoute,
        arguments = listOf(
            navArgument("token") { type = NavType.StringType },
            navArgument("exchangeNameOne") { type = NavType.StringType },
            navArgument("positionTypeOne") { type = NavType.StringType },
            navArgument("exchangeNameTwo") { type = NavType.StringType },
            navArgument("positionTypeTwo") { type = NavType.StringType }
        )
    ) {
        val args = ExchangePairNavArgsHolder.latest ?: return@composable

        ExchangePairRoute(
            token = args.token,
            exchangeNameOne = args.exchangeNameOne,
            positionTypeOne = args.positionTypeOne,
            exchangeNameTwo = args.exchangeNameTwo,
            positionTypeTwo = args.positionTypeTwo
        )
    }
}
