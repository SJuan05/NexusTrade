package com.example.proyectonexustrade.blockchain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.web3j.abi.FunctionEncoder
import org.web3j.abi.FunctionReturnDecoder
import org.web3j.abi.TypeReference
import org.web3j.abi.datatypes.Address
import org.web3j.abi.datatypes.Function
import org.web3j.abi.datatypes.generated.Uint256
import org.web3j.protocol.Web3j
import org.web3j.protocol.core.DefaultBlockParameterName
import org.web3j.protocol.core.methods.request.Transaction
import org.web3j.protocol.http.HttpService
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

class NxtBlockchainService {

    private val web3j: Web3j by lazy {
        Web3j.build(HttpService(NxtConfig.SEPOLIA_RPC_URL))
    }

    suspend fun getOnChainNxtBalance(walletAddress: String): Result<BigDecimal> =
        withContext(Dispatchers.IO) {
            try {
                val cleanAddress = walletAddress.trim()
                if (!cleanAddress.startsWith("0x") || cleanAddress.length != 42) {
                    return@withContext Result.failure(
                        IllegalArgumentException("La dirección debe empezar por 0x y tener 42 caracteres")
                    )
                }

                val function = Function(
                    "balanceOf",
                    listOf(Address(cleanAddress)),
                    listOf(object : TypeReference<Uint256>() {})
                )
                val encodedFunction = FunctionEncoder.encode(function)

                val response = web3j.ethCall(
                    Transaction.createEthCallTransaction(
                        cleanAddress,
                        NxtConfig.CONTRACT_ADDRESS,
                        encodedFunction
                    ),
                    DefaultBlockParameterName.LATEST
                ).send()

                if (response.hasError()) {
                    return@withContext Result.failure(Exception(response.error.message))
                }

                val decoded = FunctionReturnDecoder.decode(
                    response.value,
                    function.outputParameters
                )

                val rawBalance = if (decoded.isNotEmpty()) {
                    decoded[0].value as BigInteger
                } else {
                    BigInteger.ZERO
                }

                val divisor = BigDecimal.TEN.pow(NxtConfig.DECIMALS)
                val readableBalance = BigDecimal(rawBalance)
                    .divide(divisor, 4, RoundingMode.HALF_UP)

                Result.success(readableBalance)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}