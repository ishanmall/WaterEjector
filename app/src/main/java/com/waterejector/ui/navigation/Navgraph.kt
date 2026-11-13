package com.waterejector.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.waterejector.ui.screens.about.AboutScreen
import com.waterejector.ui.screens.home.HomeScreen

object Routes {
    const val HOME = "home"
    const val ABOUT = "about"
}

class Navgraph {

    @Composable
    fun Setup(
        navController: NavHostController = rememberNavController()
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME
        ) {

            composable(Routes.HOME) {
                HomeScreen(navController)
            }

            composable(Routes.ABOUT) {
                AboutScreen()
            }
        }
    }
}