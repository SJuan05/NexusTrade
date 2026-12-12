package com.example.proyectonexustrade.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.proyectonexustrade.blockchain.NxtConfig
import com.example.proyectonexustrade.data.api.TradingApiRepository
import com.example.proyectonexustrade.model.Asset
import com.example.proyectonexustrade.model.MarketItem
import java.util.Locale

data class CopiedStrategy(
    val id: String,
    val name: String,
    val isTrader: Boolean,
    val investedUsd: Double,
    val currentValueUsd: Double,
    val symbols: String
) {
    val profitLoss: Double get() = currentValueUsd - investedUsd
    val profitLossPct: Double get() = if (investedUsd > 0) (profitLoss / investedUsd) * 100.0 else 0.0
}

data class StrategyMetadata(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val riskText: String,
    val annualReturnPct: Double,
    val isTrader: Boolean,
    val allocations: List<Pair<String, Double>>
)

object PortfolioRepository {

    var cashBalance by mutableDoubleStateOf(0.0)
        private set

    var isSyncing by mutableStateOf(false)
        private set

    val assets = mutableStateListOf<Asset>()
    val copiedStrategies = mutableStateListOf<CopiedStrategy>()

    val isVipActive: Boolean
        get() = assets.any { it.symbol == NxtConfig.VIP_BADGE_SYMBOL }

    val currentNxtExchangeRate: Double
        get() = if (isVipActive) NxtConfig.VIP_EXCHANGE_RATE_USD else NxtConfig.BASE_EXCHANGE_RATE_USD

    val strategyCatalog: Map<String, StrategyMetadata> = mapOf(
        "t_alex" to StrategyMetadata(
            id = "t_alex",
            name = "Álex Morales",
            subtitle = "Cripto Macro",
            description = "Estrategia enfocada en los ciclos de liquidez de Bitcoin y Ethereum con gestión activa de volatilidad.",
            riskText = "Riesgo 6/10",
            annualReturnPct = 48.6,
            isTrader = true,
            allocations = listOf("BTC" to 0.6, "ETH" to 0.4)
        ),
        "t_marta" to StrategyMetadata(
            id = "t_marta",
            name = "Marta Vega",
            subtitle = "Tech e IA",
            description = "Inversión concentrada en líderes de semiconductores, inteligencia artificial y hardware de consumo.",
            riskText = "Riesgo 4/10",
            annualReturnPct = 34.2,
            isTrader = true,
            allocations = listOf("NVDA" to 0.5, "AAPL" to 0.5)
        ),
        "t_carlos" to StrategyMetadata(
            id = "t_carlos",
            name = "Carlos Ruiz",
            subtitle = "Altcoins Top",
            description = "Cartera dinámica orientada a redes Layer-1 de alto crecimiento y alta beta frente al mercado cripto.",
            riskText = "Riesgo 8/10",
            annualReturnPct = 61.4,
            isTrader = true,
            allocations = listOf("SOL" to 0.5, "XRP" to 0.3, "ADA" to 0.2)
        ),
        "p_crypto" to StrategyMetadata(
            id = "p_crypto",
            name = "Líderes Cripto",
            subtitle = "BTC 50% • ETH 30% • SOL 20%",
            description = "Exposición diversificada a las tres principales redes blockchain por capitalización y adopción institucional.",
            riskText = "Medio-Alto",
            annualReturnPct = 54.8,
            isTrader = false,
            allocations = listOf("BTC" to 0.5, "ETH" to 0.3, "SOL" to 0.2)
        ),
        "p_tech" to StrategyMetadata(
            id = "p_tech",
            name = "Gigantes Tech e IA",
            subtitle = "NVDA 45% • AAPL 35% • TSLA 20%",
            description = "Selección temática de las tecnológicas estadounidenses con mayor impacto en IA y movilidad eléctrica.",
            riskText = "Moderado",
            annualReturnPct = 38.5,
            isTrader = false,
            allocations = listOf("NVDA" to 0.45, "AAPL" to 0.35, "TSLA" to 0.2)
        ),
        "p_mix" to StrategyMetadata(
            id = "p_mix",
            name = "Equilibrio Global",
            subtitle = "AAPL 50% • BTC 30% • ETH 20%",
            description = "Combinación híbrida que equilibra la estabilidad de renta variable tecnológica con el potencial cripto.",
            riskText = "Controlado",
            annualReturnPct = 31.4,
            isTrader = false,
            allocations = listOf("AAPL" to 0.5, "BTC" to 0.3, "ETH" to 0.2)
        )
    )

    suspend fun loadFromSupabase(userEmail: String) {
        isSyncing = true
        try {
            val profile = SupabaseRepository.fetchProfileByEmail(userEmail)
            if (profile != null) {
                cashBalance = profile.cashBalance
                val dbAssets = SupabaseRepository.fetchUserAssets(profile.id)
                assets.clear()
                assets.addAll(dbAssets)

                val hasNxt = assets.any { it.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true) }
                if (!hasNxt) {
                    grantDirectNxt(NxtConfig.WELCOME_BONUS_NXT)
                }

                rebuildCopiedStrategiesFromAssets()
            }
            syncLivePrices(forceRefresh = true)
        } finally {
            isSyncing = false
        }
    }

    /**
     * Calcula y entrega NXT proporcional al volumen en USD operado (1 NXT por cada $100 USD, x1.5 si es VIP)
     */
    suspend fun rewardNxtForVolume(usdVolume: Double) {
        if (usdVolume <= 0.0) return
        val baseNxt = usdVolume / NxtConfig.USD_VOLUME_PER_NXT
        val finalNxt = if (isVipActive) baseNxt * NxtConfig.VIP_REWARD_MULTIPLIER else baseNxt
        if (finalNxt > 0.0001) {
            grantDirectNxt(finalNxt)
        }
    }

    private suspend fun grantDirectNxt(nxtAmount: Double) {
        if (nxtAmount <= 0.0) return
        val userId = SupabaseRepository.currentUserId
        val rate = currentNxtExchangeRate
        val existingIndex = assets.indexOfFirst { it.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true) }

        if (existingIndex >= 0) {
            val existing = assets[existingIndex]
            val updated = existing.copy(
                amount = existing.amount + nxtAmount,
                currentPrice = rate
            )
            assets[existingIndex] = updated
            if (!userId.isNullOrBlank()) {
                SupabaseRepository.updateAsset(updated)
            }
        } else {
            val tempNxt = Asset(
                id = "nxt_token",
                symbol = NxtConfig.TOKEN_SYMBOL,
                name = NxtConfig.TOKEN_NAME,
                amount = nxtAmount,
                purchasePrice = rate,
                currentPrice = rate
            )
            val savedNxt = if (!userId.isNullOrBlank()) {
                SupabaseRepository.insertAsset(userId, tempNxt) ?: tempNxt
            } else {
                tempNxt
            }
            assets.add(savedNxt)
        }
    }

    /**
     * Convierte NXT a efectivo USD (para invertir en otros activos o retirarlo en Fondos)
     */
    suspend fun redeemNxtForCash(nxtToRedeem: Double): Result<Double> {
        if (nxtToRedeem <= 0.0) return Result.failure(Exception("Cantidad inválida"))

        val nxtIndex = assets.indexOfFirst { it.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true) }
        if (nxtIndex < 0) return Result.failure(Exception("No tienes tokens NXT disponibles"))

        val currentNxtAsset = assets[nxtIndex]
        if (nxtToRedeem > currentNxtAsset.amount + 0.0001) {
            return Result.failure(Exception("Saldo NXT insuficiente"))
        }

        val actualNxt = nxtToRedeem.coerceAtMost(currentNxtAsset.amount)
        val rate = currentNxtExchangeRate
        val usdGained = actualNxt * rate
        val userId = SupabaseRepository.currentUserId

        val remainingNxt = (currentNxtAsset.amount - actualNxt).coerceAtLeast(0.0)
        val updatedNxtAsset = currentNxtAsset.copy(
            amount = remainingNxt,
            currentPrice = rate
        )
        assets[nxtIndex] = updatedNxtAsset
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateAsset(updatedNxtAsset)
        }

        val newCashBalance = cashBalance + usdGained
        cashBalance = newCashBalance
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateCashBalance(userId, newCashBalance)
            SupabaseRepository.insertTransaction(
                userId = userId,
                symbol = NxtConfig.TOKEN_SYMBOL,
                type = "REDEEM_NXT",
                amount = actualNxt,
                priceAtExecution = rate
            )
        }

        return Result.success(usdGained)
    }

    /**
     * Compra NXT directamente usando saldo USD disponible (permite alcanzar antes los 100 NXT para el Pase VIP)
     */
    suspend fun buyNxtWithCash(usdToSpend: Double): Result<Double> {
        if (usdToSpend <= 0.0) return Result.failure(Exception("Importe inválido"))
        if (usdToSpend > cashBalance + 0.0001) {
            return Result.failure(Exception("Efectivo USD insuficiente"))
        }

        val cleanUsd = usdToSpend.coerceAtMost(cashBalance)
        val nxtPurchased = cleanUsd / NxtConfig.BASE_EXCHANGE_RATE_USD
        val newCashBalance = (cashBalance - cleanUsd).coerceAtLeast(0.0)
        cashBalance = newCashBalance

        val userId = SupabaseRepository.currentUserId
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateCashBalance(userId, newCashBalance)
            SupabaseRepository.insertTransaction(
                userId = userId,
                symbol = NxtConfig.TOKEN_SYMBOL,
                type = "BUY_NXT",
                amount = nxtPurchased,
                priceAtExecution = NxtConfig.BASE_EXCHANGE_RATE_USD
            )
        }

        grantDirectNxt(nxtPurchased)
        return Result.success(nxtPurchased)
    }

    /**
     * Gasta 100 NXT para activar el Pase VIP permanente y sus 3 ventajas
     */
    suspend fun activateVipPassWithNxt(): Result<String> {
        if (isVipActive) {
            return Result.failure(Exception("Ya tienes el Pase VIP activo"))
        }

        val nxtIndex = assets.indexOfFirst { it.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true) }
        if (nxtIndex < 0) {
            return Result.failure(Exception("Necesitas ${NxtConfig.VIP_PASS_COST_NXT.toInt()} NXT para activar el Pase VIP"))
        }

        val currentNxtAsset = assets[nxtIndex]
        if (currentNxtAsset.amount < NxtConfig.VIP_PASS_COST_NXT - 0.0001) {
            val missing = NxtConfig.VIP_PASS_COST_NXT - currentNxtAsset.amount
            return Result.failure(Exception("Te faltan ${String.format(Locale.getDefault(), "%.1f", missing)} NXT para el Pase VIP"))
        }

        val userId = SupabaseRepository.currentUserId

        val remainingNxt = (currentNxtAsset.amount - NxtConfig.VIP_PASS_COST_NXT).coerceAtLeast(0.0)
        val updatedNxtAsset = currentNxtAsset.copy(
            amount = remainingNxt,
            currentPrice = NxtConfig.VIP_EXCHANGE_RATE_USD
        )
        assets[nxtIndex] = updatedNxtAsset
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateAsset(updatedNxtAsset)
        }

        val vipBadgeAsset = Asset(
            id = "vip_nxt_pass",
            symbol = NxtConfig.VIP_BADGE_SYMBOL,
            name = "Membresía VIP NexusTrade",
            amount = 1.0,
            purchasePrice = 0.0,
            currentPrice = 0.0
        )
        val savedBadge = if (!userId.isNullOrBlank()) {
            SupabaseRepository.insertAsset(userId, vipBadgeAsset) ?: vipBadgeAsset
        } else {
            vipBadgeAsset
        }
        assets.add(savedBadge)

        if (!userId.isNullOrBlank()) {
            SupabaseRepository.insertTransaction(
                userId = userId,
                symbol = NxtConfig.TOKEN_SYMBOL,
                type = "VIP_PASS",
                amount = NxtConfig.VIP_PASS_COST_NXT,
                priceAtExecution = NxtConfig.BASE_EXCHANGE_RATE_USD
            )
        }

        return Result.success("¡Pase VIP desbloqueado! Ventajas activas en toda tu cuenta.")
    }

    private fun rebuildCopiedStrategiesFromAssets() {
        copiedStrategies.clear()
        assets.filter { it.symbol.startsWith("COPY:") || it.symbol.startsWith("PORT:") }.forEach { asset ->
            val isTrader = asset.symbol.startsWith("COPY:")
            val strategyId = asset.symbol.substringAfter(":")
            val meta = strategyCatalog[strategyId]
            val symbolsText = meta?.allocations?.joinToString(", ") { it.first } ?: "Mix"
            copiedStrategies.add(
                CopiedStrategy(
                    id = strategyId,
                    name = asset.name,
                    isTrader = isTrader,
                    investedUsd = asset.amount * asset.purchasePrice,
                    currentValueUsd = asset.totalValue,
                    symbols = symbolsText
                )
            )
        }
    }

    suspend fun syncLivePrices(forceRefresh: Boolean = true) {
        if (assets.isEmpty()) return
        val liveMarket = TradingApiRepository.fetchLiveMarketData(forceRefresh = forceRefresh)
        for (i in assets.indices) {
            val currentAsset = assets[i]

            if (currentAsset.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true)) {
                assets[i] = currentAsset.copy(currentPrice = currentNxtExchangeRate)
            } else if (currentAsset.symbol == NxtConfig.VIP_BADGE_SYMBOL) {
                assets[i] = currentAsset.copy(currentPrice = 0.0)
            } else if (currentAsset.symbol.startsWith("COPY:") || currentAsset.symbol.startsWith("PORT:")) {
                val strategyId = currentAsset.symbol.substringAfter(":")
                val weights = strategyCatalog[strategyId]?.allocations
                if (weights != null) {
                    var weightedChangePct = 0.0
                    var validWeight = 0.0
                    for ((sym, weight) in weights) {
                        val marketItem = liveMarket.find { it.symbol.equals(sym, ignoreCase = true) }
                        if (marketItem != null) {
                            weightedChangePct += (marketItem.change24h / 100.0) * weight
                            validWeight += weight
                        }
                    }
                    if (validWeight > 0.0) {
                        val normalizedChange = weightedChangePct / validWeight
                        val updatedPrice = currentAsset.purchasePrice * (1.0 + normalizedChange)
                        assets[i] = currentAsset.copy(currentPrice = updatedPrice)
                    }
                }
            } else {
                val liveItem = liveMarket.find { it.symbol.equals(currentAsset.symbol, ignoreCase = true) }
                if (liveItem != null && liveItem.price > 0) {
                    assets[i] = currentAsset.copy(currentPrice = liveItem.price)
                }
            }
        }
        rebuildCopiedStrategiesFromAssets()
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

        // Recompensa proporcional: 1 NXT por cada $100 USD operados (1.5 NXT si es VIP)
        if (!item.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true)) {
            rewardNxtForVolume(usdAmount)
        }

        return true
    }

    suspend fun sellAsset(item: MarketItem, unitsToSell: Double): Boolean {
        val existingIndex = assets.indexOfFirst { it.symbol.equals(item.symbol, ignoreCase = true) }
        if (existingIndex < 0 || unitsToSell <= 0 || item.price <= 0) return false

        val existing = assets[existingIndex]
        if (unitsToSell > existing.amount + 0.000001) return false

        val actualUnits = unitsToSell.coerceAtMost(existing.amount)
        val soldUsdVolume = actualUnits * item.price
        val newBalance = cashBalance + soldUsdVolume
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

        // Recompensa proporcional al volumen vendido en USD
        if (!item.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true)) {
            rewardNxtForVolume(soldUsdVolume)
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
        if (totalUsd <= 0 || totalUsd > cashBalance + 0.0001) return false

        val cleanUsd = totalUsd.coerceAtMost(cashBalance)
        val newBalance = (cashBalance - cleanUsd).coerceAtLeast(0.0)
        cashBalance = newBalance

        val userId = SupabaseRepository.currentUserId
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateCashBalance(userId, newBalance)
        }

        val strategySymbol = if (isTrader) "COPY:$id" else "PORT:$id"
        val existingIndex = assets.indexOfFirst { it.symbol == strategySymbol }

        if (existingIndex >= 0) {
            val existing = assets[existingIndex]
            val updatedAsset = existing.copy(
                amount = existing.amount + cleanUsd,
                purchasePrice = 1.0,
                currentPrice = existing.currentPrice
            )
            assets[existingIndex] = updatedAsset
            if (!userId.isNullOrBlank()) {
                SupabaseRepository.updateAsset(updatedAsset)
            }
        } else {
            val tempAsset = Asset(
                id = strategySymbol,
                symbol = strategySymbol,
                name = name,
                amount = cleanUsd,
                purchasePrice = 1.0,
                currentPrice = 1.0
            )
            val savedAsset = if (!userId.isNullOrBlank()) {
                SupabaseRepository.insertAsset(userId, tempAsset) ?: tempAsset
            } else {
                tempAsset
            }
            assets.add(savedAsset)
        }

        // Recompensa proporcional al capital invertido en la estrategia
        rewardNxtForVolume(cleanUsd)

        rebuildCopiedStrategiesFromAssets()
        syncLivePrices(forceRefresh = false)
        return true
    }

    suspend fun closeStrategy(strategyId: String): Boolean {
        val index = assets.indexOfFirst {
            it.symbol == "COPY:$strategyId" || it.symbol == "PORT:$strategyId"
        }
        if (index < 0) return false

        val strategyAsset = assets[index]
        val basePayoutUsd = strategyAsset.totalValue.coerceAtLeast(0.0)
        // Ventaja VIP: +0.5% extra sobre el retorno si la estrategia cierra en positivo
        val vipBonusUsd = if (isVipActive && strategyAsset.profitLoss > 0.0) {
            basePayoutUsd * NxtConfig.VIP_COPY_PROFIT_BONUS
        } else {
            0.0
        }
        val finalPayoutUsd = basePayoutUsd + vipBonusUsd

        val newBalance = cashBalance + finalPayoutUsd
        cashBalance = newBalance

        val userId = SupabaseRepository.currentUserId
        if (!userId.isNullOrBlank()) {
            SupabaseRepository.updateCashBalance(userId, newBalance)
            SupabaseRepository.deleteAsset(strategyAsset.id)
        }

        assets.removeAt(index)
        rebuildCopiedStrategiesFromAssets()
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