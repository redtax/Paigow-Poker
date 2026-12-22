package com.niujiu.poker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.niujiu.poker.ui.CreateRoomScreen
import com.niujiu.poker.ui.GameplayScreen
import com.niujiu.poker.ui.LobbyScreen
import com.niujiu.poker.ui.NiuJiuTheme
import com.niujiu.poker.ui.RecordsScreen
import com.niujiu.poker.ui.RuleConfigScreen
import com.niujiu.poker.ui.SettlementScreen

object NavRoutes {
    const val LOBBY = "lobby"
    const val CREATE_ROOM = "create_room"
    const val RULE_CONFIG = "rule_config"
    const val GAMEPLAY = "gameplay"
    const val SETTLEMENT = "settlement"
    const val RECORDS = "records"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NiuJiuTheme {
                NiuJiuNavHost()
            }
        }
    }
}

@Composable
fun NiuJiuNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = NavRoutes.LOBBY
    ) {
        composable(NavRoutes.LOBBY) {
            LobbyScreen(
                onCreateRoom = { navController.navigate(NavRoutes.CREATE_ROOM) },
                onJoinRoom = { navController.navigate(NavRoutes.GAMEPLAY) },
                onRecords = { navController.navigate(NavRoutes.RECORDS) },
                onSettings = { }
            )
        }

        composable(NavRoutes.CREATE_ROOM) {
            CreateRoomScreen(
                onBack = { navController.popBackStack() },
                onRoomCreated = { navController.navigate(NavRoutes.RULE_CONFIG) }
            )
        }

        composable(NavRoutes.RULE_CONFIG) {
            RuleConfigScreen(
                onBack = { navController.popBackStack() },
                onConfirm = { navController.navigate(NavRoutes.GAMEPLAY) }
            )
        }

        composable(NavRoutes.GAMEPLAY) {
            GameplayScreen(
                onExit = { navController.navigate(NavRoutes.SETTLEMENT) }
            )
        }

        composable(NavRoutes.SETTLEMENT) {
            SettlementScreen(
                onPlayAgain = {
                    navController.navigate(NavRoutes.GAMEPLAY) {
                        popUpTo(NavRoutes.LOBBY) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onBackToLobby = { navController.popBackStack(NavRoutes.LOBBY, inclusive = false) }
            )
        }

        composable(NavRoutes.RECORDS) {
            RecordsScreen(
                onBack = { navController.popBackStack() },
                onOpenRecord = { navController.navigate(NavRoutes.SETTLEMENT) }
            )
        }
    }
}
