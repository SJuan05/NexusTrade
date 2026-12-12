package com.example.proyectonexustrade.blockchain

import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.data.SupabaseRepository
import java.math.BigDecimal

data class NxtAccountSummary(
    val internalNxtBalance: Double,
    val isVipMember: Boolean,
    val linkedWalletAddress: String?,
    val onChainNxtBalance: BigDecimal?
)

object NxtRepository {

    private val blockchainService = NxtBlockchainService()

    /**
     * Devuelve el resumen completo de NXT: saldo en la app (tabla assets) + saldo real en MetaMask (Sepolia)
     */
    suspend fun getNxtSummary(): NxtAccountSummary {
        val internalNxt = PortfolioRepository.getOwnedUnits(NxtConfig.TOKEN_SYMBOL)
        val userId = SupabaseRepository.currentUserId

        val linkedWallet = if (!userId.isNullOrBlank()) {
            SupabaseRepository.fetchLinkedWallet(userId)
        } else {
            null
        }

        val onChainBalance = if (!linkedWallet.isNullOrBlank()) {
            blockchainService.getOnChainNxtBalance(linkedWallet).getOrNull()
        } else {
            null
        }

        return NxtAccountSummary(
            internalNxtBalance = internalNxt,
            isVipMember = internalNxt >= NxtConfig.VIP_THRESHOLD_NXT,
            linkedWalletAddress = linkedWallet,
            onChainNxtBalance = onChainBalance
        )
    }

    /**
     * Vincula la dirección 0x... de MetaMask del usuario en Supabase y lee su saldo real en Sepolia
     */
    suspend fun linkAndVerifyMetaMask(walletAddress: String): Result<BigDecimal> {
        val userId = SupabaseRepository.currentUserId
            ?: return Result.failure(Exception("Debes iniciar sesión primero"))

        val cleanAddress = walletAddress.trim()
        val chainBalanceResult = blockchainService.getOnChainNxtBalance(cleanAddress)

        return chainBalanceResult.onSuccess {
            SupabaseRepository.saveLinkedWallet(userId, cleanAddress)
        }
    }
}