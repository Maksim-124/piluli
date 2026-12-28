package ru.piluli.app.ui

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import ru.piluli.app.ui.updates.UpdatesScreen

internal val updatePrivacyText: Int? = ru.piluli.app.R.string.privacy_github

internal fun updateAction(nav: NavHostController): () -> Unit = {
    nav.navigate("updates") { launchSingleTop = true }
}

internal fun NavGraphBuilder.updateRoute(nav: NavHostController) {
    composable("updates") { UpdatesScreen(onBack = { nav.popBackStack() }) }
}
