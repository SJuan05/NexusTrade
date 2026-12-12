package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.blockchain.NxtConfig
import com.example.proyectonexustrade.data.CopiedStrategy
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.model.Asset
import com.example.proyectonexustrade.ui.components.InputValidator
import com.example.proyectonexustrade.ui.components.NxtWalletCard
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    onNavigateToFunds: (Boolean) -> Unit,
    onNavigateToTrade: () -> Unit,
    onStrategyClick: (String) -> Unit = {},
    onAssetClick: (String) -> Unit = {}
) {
    val cashBalance = PortfolioRepository.cashBalance
    val allAssets = PortfolioRepository.assets
    val copiedStrategies = PortfolioRepository.copiedStrategies

    // Filtramos estrategias, NXT y VIP:NXT para que cada uno tenga su propia sección visual
    val directAssets = allAssets.filter {
        !it.symbol.startsWith("COPY:") &&
                !it.symbol.startsWith("PORT:") &&
                !it.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true) &&
                it.symbol != NxtConfig.VIP_BADGE_SYMBOL
    }

    LaunchedEffect(Unit) {
        while (true) {
            PortfolioRepository.syncLivePrices(forceRefresh = true)
            delay(15_000)
        }
    }

    val totalAssetsValue = allAssets.sumOf { it.totalValue }
    val totalPortfolioValue = cashBalance + totalAssetsValue
    val totalProfitLoss = allAssets.sumOf { it.profitLoss }
    val isProfitPositive = totalProfitLoss >= 0
    val cashFraction = if (totalPortfolioValue > 0.0) (cashBalance / totalPortfolioValue).toFloat().coerceIn(0f, 1f) else 1f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = NexusBackground, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Mi Portafolio", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Cotización en vivo • Sincronizado", fontSize = 12.sp, color = NexusGreen)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(NexusSurfaceVariant, NexusSurface)))
                            .padding(22.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "VALOR TOTAL DEL PORTAFOLIO",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val badgeColor = if (isProfitPositive) NexusGreen else NexusRed
                                Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.15f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isProfitPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${if (isProfitPositive) "+" else ""}$${String.format(Locale.getDefault(), "%,.2f", totalProfitLoss)}",
                                            color = badgeColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.2f", totalPortfolioValue)}",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(NexusGreen)
                            ) {
                                if (cashFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(cashFraction.coerceAtLeast(0.01f))
                                            .background(NexusBlue)
                                    )
                                }
                                if (1f - cashFraction > 0f) {
                                    Spacer(modifier = Modifier.weight((1f - cashFraction).coerceAtLeast(0.01f)))
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BalanceBreakdownItem("Efectivo Disponible", cashBalance, NexusBlue)
                                BalanceBreakdownItem("Invertido en Activos", totalAssetsValue, NexusGreen, alignEnd = true)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { onNavigateToFunds(true) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NexusGreen, contentColor = NexusBackground)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Depositar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        Button(
                            onClick = { onNavigateToFunds(false) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NexusBlue, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retirar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = onNavigateToTrade,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = NexusSurface,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Comprar o Vender Activos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            // Tarjeta de Recompensas NXT (Canje por USD y Pase VIP)
            item {
                NxtWalletCard()
            }

            if (copiedStrategies.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Traders Copiados y Carteras",
                        badgeText = "${copiedStrategies.size} ${if (copiedStrategies.size == 1) "activa" else "activas"}",
                        badgeBg = NexusBlue.copy(alpha = 0.15f),
                        badgeColor = NexusBlue
                    )
                }

                items(copiedStrategies, key = { "strategy_${it.id}" }) { strategy ->
                    CopiedStrategyCard(strategy = strategy, onClick = { onStrategyClick(strategy.id) })
                }
            }

            item {
                SectionHeader(
                    title = "Tus Activos en Cartera",
                    badgeText = "${directAssets.size} ${if (directAssets.size == 1) "activo" else "activos"}",
                    badgeBg = NexusSurfaceVariant,
                    badgeColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (directAssets.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                        colors = CardDefaults.cardColors(containerColor = NexusSurface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PieChart, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(24.dp))
                            }
                            Text("Sin activos individuales", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                text = "Compra criptomonedas o acciones directamente desde Mercados o el botón superior.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(directAssets, key = { "asset_${it.id}_${it.symbol}" }) { asset ->
                    PortfolioAssetCard(asset = asset, onClick = { onAssetClick(asset.id) })
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, badgeText: String, badgeBg: Color, badgeColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
            Text(
                text = badgeText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                fontSize = 11.sp,
                color = badgeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CopiedStrategyCard(strategy: CopiedStrategy, onClick: () -> Unit) {
    val isUp = strategy.profitLoss >= 0
    val statusColor = if (isUp) NexusGreen else NexusRed

    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NexusBlue.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(NexusBlue.copy(alpha = 0.12f), NexusSurface)))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (strategy.isTrader) Icons.Default.Verified else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NexusBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strategy.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                            Surface(shape = RoundedCornerShape(6.dp), color = NexusBlue.copy(alpha = 0.2f)) {
                                Text(
                                    text = if (strategy.isTrader) "COPY" else "CARTERA",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NexusBlue
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Inv: $${String.format(Locale.getDefault(), "%,.2f", strategy.investedUsd)} • ${strategy.symbols}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$${String.format(Locale.getDefault(), "%,.2f", strategy.currentValueUsd)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                            Text(
                                text = "${if (isUp) "+" else ""}$${String.format(Locale.getDefault(), "%.2f", strategy.profitLoss)}",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Gestionar", tint = NexusBlue)
                }
            }
        }
    }
}

@Composable
private fun BalanceBreakdownItem(label: String, amount: Double, dotColor: Color, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$${String.format(Locale.getDefault(), "%,.2f", amount)}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun PortfolioAssetCard(asset: Asset, onClick: () -> Unit) {
    val isUp = asset.profitLoss >= 0
    val statusColor = if (isUp) NexusGreen else NexusRed

    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = NexusSurface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(asset.symbol.take(2), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NexusBlue)
                }
                Column {
                    Text(asset.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        text = "${InputValidator.formatUnits(asset.amount)} ${asset.symbol} • $${String.format(Locale.getDefault(), "%,.2f", asset.currentPrice)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${String.format(Locale.getDefault(), "%,.2f", asset.totalValue)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(3.dp))
                Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                    Text(
                        text = "${if (isUp) "+" else ""}$${String.format(Locale.getDefault(), "%.2f", asset.profitLoss)}",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}