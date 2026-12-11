package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.ui.components.InputValidator
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class StrategyOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val returnPct: Double,
    val riskText: String,
    val isTrader: Boolean,
    val allocations: List<Pair<String, Double>>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen() {
    var selectedOption by remember { mutableStateOf<StrategyOption?>(null) }
    var amountInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var successText by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val cashBalance = PortfolioRepository.cashBalance

    val traders = remember {
        listOf(
            StrategyOption("t_alex", "Álex Morales", "Cripto Macro", 48.6, "Riesgo 6/10", true, listOf("bitcoin" to 0.6, "ethereum" to 0.4)),
            StrategyOption("t_marta", "Marta Vega", "Tech e IA", 34.2, "Riesgo 4/10", true, listOf("NVDA" to 0.5, "AAPL" to 0.5)),
            StrategyOption("t_carlos", "Carlos Ruiz", "Altcoins Top", 61.4, "Riesgo 8/10", true, listOf("solana" to 0.5, "ripple" to 0.3, "cardano" to 0.2))
        )
    }

    val portfolios = remember {
        listOf(
            StrategyOption("p_crypto", "Líderes Cripto", "BTC 50% • ETH 30% • SOL 20%", 54.8, "Medio-Alto", false, listOf("bitcoin" to 0.5, "ethereum" to 0.3, "solana" to 0.2)),
            StrategyOption("p_tech", "Gigantes Tech e IA", "NVDA 45% • AAPL 35% • TSLA 20%", 38.5, "Moderado", false, listOf("NVDA" to 0.45, "AAPL" to 0.35, "TSLA" to 0.2)),
            StrategyOption("p_mix", "Equilibrio Global", "AAPL 50% • BTC 30% • ETH 20%", 31.4, "Controlado", false, listOf("AAPL" to 0.5, "bitcoin" to 0.3, "ethereum" to 0.2))
        )
    }

    Scaffold(
        containerColor = NexusBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null, tint = NexusBackground, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Descubrir", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Saldo: $${String.format(Locale.getDefault(), "%,.2f", cashBalance)}", fontSize = 12.sp, color = NexusGreen)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexusBackground, titleContentColor = NexusTextPrimary)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            item {
                Text("TRADERS DESTACADOS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(traders, key = { it.id }) { trader ->
                        val isCopied = PortfolioRepository.copiedStrategies.any { it.id == trader.id }
                        TraderCard(trader, isCopied) { amountInput = ""; errorMsg = ""; selectedOption = trader }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("CARTERAS TEMÁTICAS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
            }

            items(portfolios, key = { it.id }) { portfolio ->
                ThemePortfolioCard(portfolio) { amountInput = ""; errorMsg = ""; selectedOption = portfolio }
            }
        }
    }

    selectedOption?.let { option ->
        AlertDialog(
            onDismissRequest = { if (!isLoading) selectedOption = null },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(if (option.isTrader) "Copiar a ${option.title}" else option.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Saldo disponible: $${String.format(Locale.getDefault(), "%,.2f", cashBalance)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NexusGreen)
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = InputValidator.sanitizeUsd(it); errorMsg = "" },
                        label = { Text("Importe a invertir (USD)") },
                        placeholder = { Text("Mínimo $10.00") },
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(20.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = nexusTextFieldColors(NexusGreen)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("50", "100", "250", "500").forEach { preset ->
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { amountInput = preset; errorMsg = "" },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, NexusGreen.copy(alpha = 0.35f)),
                                color = NexusBackground
                            ) {
                                Text("$$preset", modifier = Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NexusGreen)
                            }
                        }
                    }
                    if (errorMsg.isNotEmpty()) Text(errorMsg, color = NexusRed, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val usd = amountInput.toDoubleOrNull() ?: 0.0
                        when {
                            usd < 10.0 -> errorMsg = "La inversión mínima es de $10.00 USD."
                            usd > cashBalance -> errorMsg = "Saldo insuficiente en tu portafolio."
                            else -> {
                                isLoading = true
                                coroutineScope.launch {
                                    val ok = PortfolioRepository.investInStrategy(option.id, option.title, option.isTrader, usd, option.allocations)
                                    isLoading = false
                                    if (ok) {
                                        selectedOption = null
                                        successText = "Invertiste $${String.format(Locale.getDefault(), "%,.2f", usd)} en ${option.title}."
                                        delay(1800)
                                        successText = null
                                    } else {
                                        errorMsg = "No se pudo completar la orden."
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexusGreen, contentColor = NexusBackground)
                ) {
                    Text(if (option.isTrader) "Confirmar Copia" else "Invertir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!isLoading) selectedOption = null }) { Text("Cancelar", color = NexusTextSecondary) }
            }
        )
    }

    successText?.let { msg ->
        AlertDialog(
            onDismissRequest = { successText = null },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexusGreen, modifier = Modifier.size(54.dp))
                    Text("¡Listo en tu Portafolio!", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NexusGreen)
                    Text(msg, textAlign = TextAlign.Center, fontSize = 13.sp, color = NexusTextSecondary)
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun TraderCard(trader: StrategyOption, isCopied: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(210.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (isCopied) NexusBlue else NexusOutline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = NexusSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Text(trader.title.take(2).uppercase(), fontWeight = FontWeight.Bold, color = NexusBlue, fontSize = 14.sp)
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(trader.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, color = NexusTextPrimary)
                        Icon(Icons.Default.Verified, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(14.dp))
                    }
                    Text(trader.subtitle, fontSize = 12.sp, color = NexusTextSecondary)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("+${trader.returnPct}% 1A", color = NexusGreen, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Surface(shape = RoundedCornerShape(6.dp), color = NexusBackground) {
                    Text(trader.riskText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp, color = NexusTextSecondary)
                }
            }
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(38.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isCopied) NexusBlue else NexusGreen.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isCopied) NexusBlue else Color.Transparent)
            ) {
                Text(if (isCopied) "Copiando • Añadir" else "Copiar Trader", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (isCopied) Color.White else NexusGreen)
            }
        }
    }
}

@Composable
private fun ThemePortfolioCard(portfolio: StrategyOption, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = NexusSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(portfolio.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NexusTextPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(portfolio.subtitle, fontSize = 12.sp, color = NexusTextSecondary)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = NexusGreen.copy(alpha = 0.14f)) {
                    Text("+${portfolio.returnPct}%", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = NexusGreen, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NexusGreen.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent)
            ) {
                Text("Invertir en ${portfolio.title}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NexusGreen)
            }
        }
    }
}