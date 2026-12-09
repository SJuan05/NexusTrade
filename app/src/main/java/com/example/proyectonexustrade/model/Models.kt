package com.example.proyectonexustrade.model

import kotlinx.serialization.Serializable

@Serializable
data class MarketItem(
    val id: String,
    val symbol: String,
    val name: String,
    val price: Double,
    val change24h: Double,
    val type: String // "Crypto" o "Stock"
)

@Serializable
data class Asset(
    val id: String,
    val symbol: String,
    val name: String,
    val amount: Double,
    val purchasePrice: Double,
    val currentPrice: Double
) {
    val totalValue: Double get() = amount * currentPrice
    val profitLoss: Double get() = totalValue - (amount * purchasePrice)
    val profitLossPercentage: Double get() = if (purchasePrice > 0) (profitLoss / (amount * purchasePrice)) * 100 else 0.0
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
