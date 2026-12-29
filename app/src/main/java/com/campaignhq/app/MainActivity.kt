package com.campaignhq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.campaignhq.app.ui.screens.CampaignerRegistrationScreen
import com.campaignhq.app.ui.screens.HomeScreen
import com.campaignhq.app.ui.screens.SpeechScreen
import com.campaignhq.app.ui.screens.SyncScreen
import com.campaignhq.app.ui.screens.SyncedDataScreen
import com.campaignhq.app.ui.screens.SupporterRegistrationScreen
import com.campaignhq.app.ui.theme.CampaignHQTheme

sealed class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Home : Destination("home", "Home", Icons.Filled.Home)
    object Campaigner : Destination("campaigner", "Campaigner", Icons.Filled.PersonAdd)
    object Supporter : Destination("supporter", "Supporters", Icons.Filled.Group)
    object Speech : Destination("speech", "Speech", Icons.Filled.Mic)
    object Sync : Destination("sync", "Sync", Icons.Filled.Sync)
}

private val bottomItems = listOf(
    Destination.Home, Destination.Campaigner, Destination.Supporter, Destination.Speech, Destination.Sync
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as CampaignHQApp).repository

        setContent {
            CampaignHQTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navController = rememberNavController()

                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                val backStackEntry by navController.currentBackStackEntryAsState()
                                val currentDestination = backStackEntry?.destination
                                bottomItems.forEach { item ->
                                    NavigationBarItem(
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Destination.Home.route,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(Destination.Home.route) {
                                HomeScreen(repository = repository, onNavigate = { route -> navController.navigate(route) })
                            }
                            composable(Destination.Campaigner.route) {
                                CampaignerRegistrationScreen(repository = repository)
                            }
                            composable(Destination.Supporter.route) {
                                SupporterRegistrationScreen(repository = repository)
                            }
                            composable(Destination.Speech.route) {
                                SpeechScreen()
                            }
                            composable(Destination.Sync.route) {
                                SyncScreen(repository = repository, onNavigate = { route -> navController.navigate(route) })
                            }
                            composable("synced-data") {
                                SyncedDataScreen(repository = repository)
                            }
                        }
                    }
                }
            }
        }
    }
}
