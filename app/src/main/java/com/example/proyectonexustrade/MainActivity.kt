package com.example.proyectonexustrade

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.data.SupabaseRepository
import com.example.proyectonexustrade.ui.components.BottomNavBar
import com.example.proyectonexustrade.ui.navigation.Screen
import com.example.proyectonexustrade.ui.screens.*
import com.example.proyectonexustrade.ui.theme.ProyectoNexusTradeTheme
import com.example.proyectonexustrade.ui.theme.ThemeManager

private enum class SessionState {
    AUTH, KYC, MAIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDark by remember { derivedStateOf { ThemeManager.isDarkMode } }
            ProyectoNexusTradeTheme(darkTheme = isDark) {
                var sessionState by remember { mutableStateOf(SessionState.AUTH) }
                var userEmail by remember { mutableStateOf("") }

                when (sessionState) {
                    SessionState.AUTH -> {
                        AuthScreen(
                            onLoginSuccess = { email, isNewUser ->
                                userEmail = email
                                sessionState = if (isNewUser) SessionState.KYC else SessionState.MAIN
                            }
                        )
                    }

                    SessionState.KYC -> {
                        KycScreen(
                            email = userEmail,
                            onKycComplete = { sessionState = SessionState.MAIN }
                        )
                    }

                    SessionState.MAIN -> {
                        LaunchedEffect(userEmail) {
                            if (userEmail.isNotBlank()) {
                                PortfolioRepository.loadFromSupabase(userEmail)
                            }
                        }

                        val navController = rememberNavController()
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            bottomBar = { BottomNavBar(navController = navController) }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = Screen.Portfolio.route,
                                modifier = Modifier.padding(innerPadding)
                            ) {
                                composable(Screen.Portfolio.route) {
                                    PortfolioScreen(
                                        onNavigateToFunds = { isDeposit ->
                                            navController.navigate(Screen.Funds.createRoute(isDeposit))
                                        },
                                        onNavigateToTrade = {
                                            navController.navigate(Screen.Trade.createRoute())
                                        },
                                        onStrategyClick = { strategyId ->
                                            navController.navigate(Screen.StrategyDetail.createRoute(strategyId))
                                        },
                                        onAssetClick = { assetId ->
                                            navController.navigate(Screen.MarketDetail.createRoute(assetId))
                                        }
                                    )
                                }
                                composable(
                                    route = Screen.StrategyDetail.route,
                                    arguments = listOf(navArgument("strategyId") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val strategyId = backStackEntry.arguments?.getString("strategyId").orEmpty()
                                    StrategyDetailScreen(
                                        strategyId = strategyId,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(
                                    route = Screen.Funds.route,
                                    arguments = listOf(
                                        navArgument("isDeposit") {
                                            type = NavType.BoolType
                                            defaultValue = true
                                        }
                                    )
                                ) { backStackEntry ->
                                    val isDeposit = backStackEntry.arguments?.getBoolean("isDeposit") ?: true
                                    FundsScreen(
                                        initialIsDeposit = isDeposit,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(Screen.Market.route) {
                                    MarketScreen(
                                        onItemClick = { itemId ->
                                            navController.navigate(Screen.MarketDetail.createRoute(itemId))
                                        }
                                    )
                                }
                                composable(
                                    route = Screen.MarketDetail.route,
                                    arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val itemId = backStackEntry.arguments?.getString("itemId") ?: "bitcoin"
                                    MarketDetailScreen(
                                        itemId = itemId,
                                        onBack = { navController.popBackStack() },
                                        onNavigateToTrade = { selectedId, isBuy ->
                                            navController.navigate(Screen.Trade.createRoute(selectedId, isBuy))
                                        }
                                    )
                                }
                                composable(
                                    route = Screen.Trade.route,
                                    arguments = listOf(
                                        navArgument("itemId") {
                                            type = NavType.StringType
                                            defaultValue = ""
                                        },
                                        navArgument("isBuy") {
                                            type = NavType.BoolType
                                            defaultValue = true
                                        }
                                    )
                                ) { backStackEntry ->
                                    val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
                                    val isBuy = backStackEntry.arguments?.getBoolean("isBuy") ?: true
                                    TradeScreen(
                                        initialItemId = itemId,
                                        initialIsBuy = isBuy,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(Screen.AiAgent.route) {
                                    AiAgentScreen()
                                }
                                composable(Screen.Discover.route) {
                                    DiscoverScreen()
                                }
                                composable(Screen.Profile.route) {
                                    ProfileScreen(
                                        userEmail = userEmail,
                                        onLogout = {
                                            SupabaseRepository.signOut()
                                            PortfolioRepository.clear()
                                            userEmail = ""
                                            sessionState = SessionState.AUTH
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}