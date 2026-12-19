package org.kashi.ghumoo.presentation.navigation

sealed class Screen(val route: String) {
    object Search : Screen("search")
    object Loading : Screen("loading")
    object Map : Screen("map")
    object SavedLists : Screen("saved_lists")
}
