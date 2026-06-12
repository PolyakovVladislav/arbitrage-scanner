package dev.poliakov.arbitrage.app.ui.screens.alarmDialog

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument

const val alarmDialogRoute = "alarm_dialog_route/{id}"

fun NavController.navigateToAlarmDialog(
    id: Int,
    navOptions: NavOptions? = null
) {
    this.navigate(alarmDialogRoute.replace("{id}", id.toString()), navOptions)
}

fun NavGraphBuilder.alarmDialog(
    onDismissRequest: () -> Unit
) {
    dialog(
        route = alarmDialogRoute,
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) {
        val route = it.destination.route ?: ""
        val id = route.substringAfterLast("/").toIntOrNull() ?: -1

        AlarmDialogRoute(
            onDismissRequest = onDismissRequest,
            id = id
        )
    }
}
