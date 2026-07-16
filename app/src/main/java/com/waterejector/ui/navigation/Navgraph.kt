package com.waterejector.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.waterejector.ui.screens.about.AboutScreen
import com.waterejector.ui.screens.home.HomeScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object AboutRoute
class Navgraph {
    @Composable
    fun Setup(navController: NavHostController = rememberNavController()) {
        NavHost(navController = navController, startDestination = HomeRoute) {
            composable<HomeRoute> {
                // Directly call the top-level Composable function
                HomeScreen(navController)
            }
            composable<AboutRoute> {
                AboutScreen().Content()
            }
        }
    }
}