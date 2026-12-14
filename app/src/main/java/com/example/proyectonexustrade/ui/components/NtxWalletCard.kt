package com.example.proyectonexustrade.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.blockchain.NxtConfig
import com.example.proyectonexustrade.blockchain.NxtRepository
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Locale

@Composable
fun NxtWalletCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val userNxtBalance = PortfolioRepository.getOwnedUnits(NxtConfig.TOKEN_SYMBOL)
    val isVip = PortfolioRepository.isVipActive
    val currentRate = PortfolioRepository.currentNxtExchangeRate
    val usdEquivalent = userNxtBalance * currentRate

    var showRedeemDialog by remember { mutableStateOf(false) }
    var showBuyNxtDialog by remember { mutableStateOf(false) }
    var showVipPerksDialog by remember { mutableStateOf(false) }
    var showWalletDialog by remember { mutableStateOf(false) }

    var amountInput by remember { mutableStateOf("") }
    var walletInput by remember { mutableStateOf("") }
    var linkedWalletAddress by remember { mutableStateOf<String?>(null) }
    var onChainBalance by remember { mutableStateOf<BigDecimal?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val summary = NxtRepository.getNxtSummary()
        linkedWalletAddress = summary.linkedWalletAddress
        onChainBalance = summary.onChainNxtBalance
        if (!summary.linkedWalletAddress.isNullOrBlank()) {
            walletInput = summary.linkedWalletAddress
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (isVip) NexusGreen.copy(alpha = 0.65f) else NexusBlue.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(NexusSurfaceVariant, NexusSurface)))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Cabecera con acceso directo a Ventajas VIP y Contrato ERC-20
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stars,
                            contentDescription = null,
                            tint = NexusGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "NexusToken (NXT)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = { showVipPerksDialog = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = NexusGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ventajas VIP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NexusGreen)
                        }

                        TextButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(NxtConfig.ETHERSCAN_CONTRACT_URL)
                                )
                                context.startActivity(intent)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("ERC-20", fontSize = 11.sp, color = NexusBlue)
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = NexusBlue,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Saldo del usuario y equivalencia retirable en USD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${String.format(Locale.getDefault(), "%,.2f", userNxtBalance)} NXT",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NexusGreen
                        )
                        Text(
                            text = "Retirable a USD: $${String.format(Locale.getDefault(), "%,.2f", usdEquivalent)} ($${String.format(Locale.getDefault(), "%.2f", currentRate)}/NXT)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        onClick = { showVipPerksDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isVip) NexusGreen.copy(alpha = 0.18f) else NexusBlue.copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isVip) Icons.Default.Verified else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isVip) NexusGreen else NexusBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isVip) "VIP ACTIVO" else "VER VIP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isVip) NexusGreen else NexusBlue
                            )
                        }
                    }
                }

                // Fila 1: Pasar NXT -> Efectivo USD y Comprar USD -> NXT
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            amountInput = if (userNxtBalance > 0) String.format(Locale.US, "%.2f", userNxtBalance) else ""
                            showRedeemDialog = true
                        },
                        enabled = !isProcessing && userNxtBalance > 0.0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexusGreen,
                            contentColor = NexusBackground
                        )
                    ) {
                        Icon(Icons.Default.CurrencyExchange, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pasar a USD", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            amountInput = "25.00"
                            showBuyNxtDialog = true
                        },
                        enabled = !isProcessing && PortfolioRepository.cashBalance > 0.0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NexusBlue)
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Comprar NXT", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NexusBlue)
                    }
                }

                // Fila 2: Botón Pase VIP (100 NXT) o resumen de estado VIP
                if (!isVip) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isProcessing = true
                                feedbackMessage = null
                                PortfolioRepository.activateVipPassWithNxt()
                                    .onSuccess { msg -> feedbackMessage = msg }
                                    .onFailure { err -> feedbackMessage = err.message }
                                isProcessing = false
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NexusGreen.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Desbloquear Pase VIP (100 NXT)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NexusGreen
                        )
                    }
                } else {
                    Surface(
                        onClick = { showVipPerksDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        color = NexusGreen.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Membresía VIP activa: +50% recompensas NXT • Canje a $0.60/NXT • +0.5% extra en Copy Trading (Pulsa para ver detalles)",
                            modifier = Modifier.padding(10.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = NexusGreen
                        )
                    }
                }

                // Fila 3: Vincular Wallet MetaMask (Ethereum Sepolia -> tabla user_wallets)
                OutlinedButton(
                    onClick = { showWalletDialog = true },
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NexusBlue.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = NexusBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val walletLabel = if (!linkedWalletAddress.isNullOrBlank()) {
                        val shortAddr = "${linkedWalletAddress!!.take(6)}...${linkedWalletAddress!!.takeLast(4)}"
                        val chainText = onChainBalance?.let { " • ${it.toPlainString()} NXT On-Chain" } ?: ""
                        "MetaMask: $shortAddr$chainText"
                    } else {
                        "Vincular Wallet MetaMask (Sepolia)"
                    }
                    Text(
                        text = walletLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NexusBlue
                    )
                }

                feedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = NexusGreen
                    )
                }
            }
        }
    }

    // Diálogo 0: Panel detallado de Ventajas del Pase VIP
    if (showVipPerksDialog) {
        AlertDialog(
            onDismissRequest = { showVipPerksDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = NexusGreen)
                    Text("Ventajas del Pase VIP NXT", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isVip) {
                            "Tu cuenta disfruta de forma permanente de todas estas ventajas:"
                        } else {
                            "Acumula 100 NXT operando (o cómpralos con USD) para desbloquear estas 3 ventajas permanentes:"
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    VipPerkItem(
                        title = "1. +50% en Recompensas de Trading",
                        description = "Ganas 1.5 NXT por cada $100 USD operados en compras, ventas o carteras (en lugar de 1 NXT).",
                        isUnlocked = isVip
                    )
                    VipPerkItem(
                        title = "2. Tipo de Cambio Preferente (+20%)",
                        description = "Al pasar tus NXT a efectivo USD para invertir o retirar, cada NXT vale $0.60 USD en lugar de $0.50 USD.",
                        isUnlocked = isVip
                    )
                    VipPerkItem(
                        title = "3. Bono Extra en Copy Trading (+0.5%)",
                        description = "Al cerrar cualquier trader copiado o cartera temática con beneficios, recibes un +0.5% adicional en efectivo.",
                        isUnlocked = isVip
                    )
                }
            },
            confirmButton = {
                if (!isVip && userNxtBalance >= NxtConfig.VIP_PASS_COST_NXT) {
                    Button(
                        onClick = {
                            showVipPerksDialog = false
                            scope.launch {
                                isProcessing = true
                                PortfolioRepository.activateVipPassWithNxt()
                                    .onSuccess { msg -> feedbackMessage = msg }
                                    .onFailure { err -> feedbackMessage = err.message }
                                isProcessing = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NexusGreen, contentColor = NexusBackground)
                    ) {
                        Text("Activar Ahora (100 NXT)", fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = { showVipPerksDialog = false }) {
                        Text("Entendido")
                    }
                }
            },
            dismissButton = {
                if (!isVip && userNxtBalance >= NxtConfig.VIP_PASS_COST_NXT) {
                    TextButton(onClick = { showVipPerksDialog = false }) {
                        Text("Cerrar")
                    }
                }
            }
        )
    }

    // Diálogo 1: Convertir NXT -> Efectivo USD
    if (showRedeemDialog) {
        val parsedNxt = amountInput.toDoubleOrNull() ?: 0.0
        val usdPreview = parsedNxt * currentRate

        AlertDialog(
            onDismissRequest = { showRedeemDialog = false },
            title = { Text("Pasar NXT a Efectivo USD", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Disponibles: ${String.format(Locale.getDefault(), "%,.2f", userNxtBalance)} NXT",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Cantidad de NXT a convertir") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Recibirás $${String.format(Locale.getDefault(), "%,.2f", usdPreview)} USD en tu Efectivo Disponible. Podrás retirarlo con el botón 'Retirar' o invertirlo.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NexusGreen
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            showRedeemDialog = false
                            PortfolioRepository.redeemNxtForCash(parsedNxt)
                                .onSuccess { usdGained ->
                                    feedbackMessage = "¡Convertidos! +$${String.format(Locale.getDefault(), "%.2f", usdGained)} USD añadidos a tu efectivo disponible."
                                }
                                .onFailure { err ->
                                    feedbackMessage = err.message
                                }
                            isProcessing = false
                        }
                    },
                    enabled = parsedNxt > 0.0 && parsedNxt <= userNxtBalance + 0.0001
                ) {
                    Text("Pasar a USD")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRedeemDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo 2: Comprar NXT usando efectivo USD
    if (showBuyNxtDialog) {
        val parsedUsd = amountInput.toDoubleOrNull() ?: 0.0
        val nxtPreview = parsedUsd / NxtConfig.BASE_EXCHANGE_RATE_USD

        AlertDialog(
            onDismissRequest = { showBuyNxtDialog = false },
            title = { Text("Comprar NexusToken (NXT)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Efectivo disponible: $${String.format(Locale.getDefault(), "%,.2f", PortfolioRepository.cashBalance)} USD",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Importe en USD a invertir") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Recibirás ${String.format(Locale.getDefault(), "%,.2f", nxtPreview)} NXT (a $0.50/NXT).",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = NexusBlue
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            showBuyNxtDialog = false
                            PortfolioRepository.buyNxtWithCash(parsedUsd)
                                .onSuccess { nxtBought ->
                                    feedbackMessage = "¡Has adquirido +${String.format(Locale.getDefault(), "%.2f", nxtBought)} NXT!"
                                }
                                .onFailure { err ->
                                    feedbackMessage = err.message
                                }
                            isProcessing = false
                        }
                    },
                    enabled = parsedUsd > 0.0 && parsedUsd <= PortfolioRepository.cashBalance + 0.0001
                ) {
                    Text("Comprar NXT")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBuyNxtDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo 3: Vincular dirección pública de MetaMask (Ethereum Sepolia)
    if (showWalletDialog) {
        AlertDialog(
            onDismissRequest = { showWalletDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = NexusBlue)
                    Text("Vincular Wallet MetaMask", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Introduce tu dirección pública de Ethereum Sepolia (0x...) para sincronizarla con tu perfil y consultar tu saldo ERC-20 en tiempo real:",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = walletInput,
                        onValueChange = { walletInput = it },
                        label = { Text("Dirección 0x... (42 caracteres)") },
                        placeholder = { Text("0x...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!linkedWalletAddress.isNullOrBlank()) {
                        Text(
                            text = "Saldo On-Chain verificado: ${onChainBalance?.toPlainString() ?: "0"} NXT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NexusGreen
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            showWalletDialog = false
                            NxtRepository.linkAndVerifyMetaMask(walletInput)
                                .onSuccess { balance ->
                                    linkedWalletAddress = walletInput.trim()
                                    onChainBalance = balance
                                    feedbackMessage = "Wallet vinculada en Supabase • Saldo Sepolia: ${balance.toPlainString()} NXT"
                                }
                                .onFailure { err ->
                                    feedbackMessage = err.message
                                }
                            isProcessing = false
                        }
                    },
                    enabled = walletInput.trim().startsWith("0x") && walletInput.trim().length == 42,
                    colors = ButtonDefaults.buttonColors(containerColor = NexusBlue, contentColor = Color.White)
                ) {
                    Text("Guardar y Verificar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWalletDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun VipPerkItem(
    title: String,
    description: String,
    isUnlocked: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isUnlocked) NexusGreen.copy(alpha = 0.2f) else NexusBlue.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isUnlocked) Icons.Default.CheckCircle else Icons.Default.Stars,
                contentDescription = null,
                tint = if (isUnlocked) NexusGreen else NexusBlue,
                modifier = Modifier.size(14.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}