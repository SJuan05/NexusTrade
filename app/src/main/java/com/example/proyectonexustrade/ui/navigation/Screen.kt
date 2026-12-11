package com.example.proyectonexustrade.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Portfolio : Screen("portfolio", "Portafolio", Icons.Default.PieChart)
    object Market : Screen("market", "Mercados", Icons.Default.ShowChart)
    object AiAgent : Screen("ai_agent", "Copiloto IA", Icons.Default.AutoAwesome)
    object Discover : Screen("discover", "Descubrir", Icons.Default.Explore)
    object Profile : Screen("profile", "Perfil", Icons.Default.Person)
    object MarketDetail : Screen("market_detail/{itemId}", "Detalle", Icons.Default.ShowChart) {
        fun createRoute(itemId: String) = "market_detail/$itemId"
    }
    object StrategyDetail : Screen("strategy_detail/{strategyId}", "Estrategia", Icons.Default.Verified) {
        fun createRoute(strategyId: String) = "strategy_detail/$strategyId"
    }
    object Trade : Screen("trade?itemId={itemId}&isBuy={isBuy}", "Operar", Icons.Default.ShowChart) {
        fun createRoute(itemId: String = "", isBuy: Boolean = true) = "trade?itemId=$itemId&isBuy=$isBuy"
    }
    object Funds : Screen("funds?isDeposit={isDeposit}", "Fondos", Icons.Default.AccountBalanceWallet) {
        fun createRoute(isDeposit: Boolean = true) = "funds?isDeposit=$isDeposit"
    }
}