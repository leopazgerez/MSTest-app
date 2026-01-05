package com.lpg.mstest.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.lpg.mstest.presentation.benchmark.BenchmarkScreen
import com.lpg.mstest.presentation.results.ResultsScreen

@Composable
fun AppNavigation(
    navController: NavHostController
) {
    NavHost(
        navController = navController,
        startDestination = NavigationRoute.Benchmark.route
    ) {
        composable(NavigationRoute.Benchmark.route) {
            BenchmarkScreen(
                onNavigateToResults = {
                    navController.navigate(NavigationRoute.Results.route)
                }
            )
        }

        composable(NavigationRoute.Results.route) {
            ResultsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
