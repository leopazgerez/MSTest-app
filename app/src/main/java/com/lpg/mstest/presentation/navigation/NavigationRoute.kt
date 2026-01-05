package com.lpg.mstest.presentation.navigation

sealed class NavigationRoute(val route: String) {
    data object Benchmark : NavigationRoute("benchmark")
    data object Results : NavigationRoute("results")
}
