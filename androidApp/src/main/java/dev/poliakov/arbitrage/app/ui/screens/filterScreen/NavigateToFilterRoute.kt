package dev.poliakov.arbitrage.app.ui.screens.filterScreen

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable

const val filterRoute = "filter_route"

fun NavController.navigateToFilterScreen(navOptions: NavOptions? = null) {
    this.navigate(filterRoute, navOptions)
}

fun NavGraphBuilder.filterScreen(
) {
    composable(
        route = filterRoute,
    ) {
        FilterRoute()
    }
}
