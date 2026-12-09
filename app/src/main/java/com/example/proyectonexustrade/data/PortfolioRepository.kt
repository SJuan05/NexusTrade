package com.example.proyectonexustrade.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.proyectonexustrade.data.api.TradingApiRepository
import com.example.proyectonexustrade.model.Asset
import com.example.proyectonexustrade.model.MarketItem

data class CopiedStrategy(
    val id: String,
    val name: String,
    val isTrader: Boolean,
    val investedUsd: Double,
    val symbols: String
)

object PortfolioRepository {

    var cashBalance by mutableDoubleStateOf(0.0)
        private set

    var isSyncing by mutableStateOf(false)
        private set

    val assets = mutableStateListOf<Asset>()
    val copiedStrategies = mutableStateListOf<CopiedStrategy>()

    suspend fun loadFromSupabase(userEmail: String) {
        isSyncing = true
        try {
            val profile = SupabaseRepository.fetchProfileByEmail(userEmail)
            if (profile != null) {
                cashBalance = profile.cashBalance
                val dbAssets = SupabaseRepository.fetchUserAssets(profile.id)
                assets.clear()
                assets.addAll(dbAssets)
            }
            syncLivePrices(forceRefresh = true)
        } finally {
            isSyncing = false
        }
    }

    suspend fun syncLivePrices(forceRefresh: Boolean = true) {
        if (assets.isEmpty()) return
        val liveMarket = TradingApiRepository.fetchLiveMarketData(forceRefresh = forceRefresh)
        for (i in assets.indices) {
            val currentAsset = assets[i]
            val liveItem = liveMarket.find { it.symbol.equals(currentAsset.symbol, ignoreCase = true) }
            if (liveItem != null && liveItem.price > 0) {
                assets[i] = currentAsset.copy(currentPrice = liveItem.price)
            }
        }
    }

    suspend fun deposit(amount: Double): Boolean {
        if (amount <= 0) return false
        val newBalance = cashBalance + amount
        cashBalance = newBalance
        SupabaseRepository.currentUserId?.takeIf { it.isNotBlank() }?.let {
            SupabaseRepository.updateCashBalance(it, newBalance)
        }
        return true
    }

    suspend fun withdraw(amount: Double): Boolean {
        if (amount <= 0 || amount > cashBalance) return false
        val newBalance = (cashBalance - amount).coerceAtLeast(0.0)
        cashBalance = newBalance
        SupabaseRepository.currentUserId?.takeIf { it.isNotBlank() }?.let {
            SupabaseRepository.updateCashBalance(it, newBalance)
        }
        return true
    }

    suspend fun buyAsset(item: MarketItem, usdAmount: Double): Boolean {
        if (usdAmount <= 0 || usdAmount > cashBalance || item.price <= 0) return false

        val unitsToBuy = usdAmount / item.price
        val newBalance = (cashBalance - usdAmount).coerceAtLeast(0.0)
        cashBalance = newBalance

        val userId = SupabaseRepository.currentUserId
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateCashBalance(userId, newBalance)
        }

        val existingIndex = assets.indexOfFirst { it.symbol.equals(item.symbol, ignoreCase = true) }
        if (existingIndex >= 0) {
            val existing = assets[existingIndex]
            val newTotalAmount = existing.amount + unitsToBuy
            val newAvgPrice = ((existing.amount * existing.purchasePrice) + usdAmount) / newTotalAmount
            val updatedAsset = existing.copy(
                amount = newTotalAmount,
                purchasePrice = newAvgPrice,
                currentPrice = item.price
            )
            assets[existingIndex] = updatedAsset
            if (!userId.isNullOrBlank()) {
                SupabaseRepository.updateAsset(updatedAsset)
            }
        } else {
            val tempAsset = Asset(
                id = item.id,
                symbol = item.symbol,
                name = item.name,
                amount = unitsToBuy,
                purchasePrice = item.price,
                currentPrice = item.price
            )
            val savedAsset = if (!userId.isNullOrBlank()) {
                SupabaseRepository.insertAsset(userId, tempAsset) ?: tempAsset
            } else {
                tempAsset
            }
            assets.add(savedAsset)
        }
        return true
    }

    suspend fun sellAsset(item: MarketItem, unitsToSell: Double): Boolean {
        val existingIndex = assets.indexOfFirst { it.symbol.equals(item.symbol, ignoreCase = true) }
        if (existingIndex < 0 || unitsToSell <= 0 || item.price <= 0) return false

        val existing = assets[existingIndex]
        if (unitsToSell > existing.amount + 0.000001) return false

        val actualUnits = unitsToSell.coerceAtMost(existing.amount)
        val newBalance = cashBalance + (actualUnits * item.price)
        cashBalance = newBalance

        val userId = SupabaseRepository.currentUserId
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateCashBalance(userId, newBalance)
        }

        val remainingUnits = existing.amount - actualUnits
        if (remainingUnits <= 0.000001) {
            assets.removeAt(existingIndex)
            if (!userId.isNullOrBlank()) {
                SupabaseRepository.deleteAsset(existing.id)
            }
        } else {
            val updatedAsset = existing.copy(
                amount = remainingUnits,
                currentPrice = item.price
            )
            assets[existingIndex] = updatedAsset
            if (!userId.isNullOrBlank()) {
                SupabaseRepository.updateAsset(updatedAsset)
            }
        }
        return true
    }

    suspend fun investInStrategy(
        id: String,
        name: String,
        isTrader: Boolean,
        totalUsd: Double,
        allocations: List<Pair<String, Double>>
    ): Boolean {
        if (totalUsd <= 0 || totalUsd > cashBalance) return false

        val liveItems = TradingApiRepository.fetchLiveMarketData()
        val boughtSymbols = mutableListOf<String>()

        for ((marketId, weight) in allocations) {
            val item = liveItems.find {
                it.id.equals(marketId, ignoreCase = true) || it.symbol.equals(marketId, ignoreCase = true)
            }
            val partUsd = (totalUsd * weight).coerceAtMost(cashBalance)
            if (item != null && partUsd > 0.01 && buyAsset(item, partUsd)) {
                boughtSymbols.add(item.symbol)
            }
        }

        if (boughtSymbols.isEmpty()) return false

        val existingIdx = copiedStrategies.indexOfFirst { it.id == id }
        if (existingIdx >= 0) {
            val existing = copiedStrategies[existingIdx]
            copiedStrategies[existingIdx] = existing.copy(investedUsd = existing.investedUsd + totalUsd)
        } else {
            copiedStrategies.add(
                CopiedStrategy(
                    id = id,
                    name = name,
                    isTrader = isTrader,
                    investedUsd = totalUsd,
                    symbols = boughtSymbols.joinToString(", ")
                )
            )
        }
        return true
    }

    fun getOwnedUnits(symbol: String): Double {
        return assets.find { it.symbol.equals(symbol, ignoreCase = true) }?.amount ?: 0.0
    }

    fun clear() {
        cashBalance = 0.0
        assets.clear()
        copiedStrategies.clear()
    }
}