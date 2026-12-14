package com.example.proyectonexustrade.blockchain

object NxtConfig {
    const val TOKEN_NAME = "NexusToken"
    const val TOKEN_SYMBOL = "NXT"
    const val DECIMALS = 18 // Cámbialo a 0 si en los detalles de tu token en MetaMask pone 0 decimales

    // Pega aquí los 42 caracteres de la "Dirección del contrato del token" que te sale en MetaMask
    const val CONTRACT_ADDRESS = "0xcDA3Ae545B42eC749bD2e158314BcFA125426918"
    const val ETHERSCAN_CONTRACT_URL = "https://sepolia.etherscan.io/address/$CONTRACT_ADDRESS"
    const val SEPOLIA_RPC_URL = "https://ethereum-sepolia-rpc.publicnode.com"

    // Economía proporcional al volumen operado
    const val USD_VOLUME_PER_NXT = 100.0        // Cada $100 USD operados = 1 NXT
    const val BASE_EXCHANGE_RATE_USD = 0.50     // Valor estándar: 1 NXT = $0.50 USD
    const val VIP_EXCHANGE_RATE_USD = 0.60      // Ventaja VIP (+20%): 1 NXT = $0.60 USD

    const val WELCOME_BONUS_NXT = 25.0          // Bono inicial de bienvenida ($12.50 equiv.)
    const val VIP_PASS_COST_NXT = 100.0         // Coste para desbloquear el Pase VIP
    const val VIP_THRESHOLD_NXT = 100.0         // Umbral para ser miembro VIP
    const val VIP_REWARD_MULTIPLIER = 1.5       // Ventaja VIP: +50% más NXT por cada operación
    const val VIP_COPY_PROFIT_BONUS = 0.005     // Ventaja VIP: +0.5% extra al cerrar estrategias en positivo
    const val VIP_BADGE_SYMBOL = "VIP:NXT"
}