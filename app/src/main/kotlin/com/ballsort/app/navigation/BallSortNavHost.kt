package com.ballsort.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ballsort.feature.game.GameScreen
import com.ballsort.feature.menu.MenuScreen

@Composable
fun BallSortNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "menu"
    ) {
        composable(route = "menu") {
            MenuScreen(
                onStartLevel = { level ->
                    navController.navigate("game/$level") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = "game/{level}",
            arguments = listOf(navArgument("level") { type = NavType.IntType })
        ) {
            GameScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
