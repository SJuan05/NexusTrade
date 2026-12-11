package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.data.api.TradingApiRepository
import com.example.proyectonexustrade.model.MarketItem
import com.example.proyectonexustrade.ui.components.InputValidator
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategyDetailScreen(strategyId: String, onBack: () -> Unit) {
    val metadata = PortfolioRepository.strategyCatalog[strategyId]
    val activeStrategy = PortfolioRepository.copiedStrategies.find { it.id == strategyId }
    val cashBalance = PortfolioRepository.cashBalance

    var liveMarket by remember { mutableStateOf<List<MarketItem>>(emptyList()) }
    var showAddFundsDialog by remember { mutableStateOf(false) }
    var showCloseConfirmDialog by remember { mutableStateOf(false) }
    var addAmountInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val allocationColors = listOf(NexusBlue, NexusGreen, Color(0xFFA855F7), Color(0xFFF59E0B))

    LaunchedEffect(strategyId) {
        liveMarket = TradingApiRepository.fetchLiveMarketData()
        PortfolioRepository.syncLivePrices(forceRefresh = false)
        while (true) {
            delay(15_000)
            val fresh = TradingApiRepository.fetchLiveMarketData(forceRefresh = true)
            if (fresh.isNotEmpty()) liveMarket = fresh
            PortfolioRepository.syncLivePrices(forceRefresh = false)
        }
    }

    Scaffold(
        containerColor = NexusBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(NexusBlue, NexusGreen))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (metadata?.isTrader == true) Icons.Default.Verified else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NexusBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(metadata?.name ?: activeStrategy?.name ?: "Estrategia", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(if (metadata?.isTrader == true) "Copy Trading Activo" else "Cartera Temática", fontSize = 12.sp, color = NexusBlue, fontWeight = FontWeight.Medium)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexusBackground, titleContentColor = NexusTextPrimary)
            )
        }
    ) { innerPadding ->
        if (metadata == null || activeStrategy == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Esta estrategia ya no está activa en tu portafolio.", textAlign = TextAlign.Center, color = NexusTextSecondary)
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = NexusBlue)) { Text("Volver al Portafolio") }
                }
            }
            return@Scaffold
        }

        val isUp = activeStrategy.profitLoss >= 0
        val pnlColor = if (isUp) NexusGreen else NexusRed

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NexusBlue.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(NexusSurfaceVariant, NexusSurface)))
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("VALOR ACTUAL DE LA COPIA", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
                                Surface(shape = RoundedCornerShape(8.dp), color = pnlColor.copy(alpha = 0.15f)) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown, null, tint = pnlColor, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "${if (isUp) "+" else ""}$${String.format(Locale.getDefault(), "%.2f", activeStrategy.profitLoss)} (${String.format(Locale.getDefault(), "%.2f", activeStrategy.profitLossPct)}%)",
                                            color = pnlColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("$${String.format(Locale.getDefault(), "%,.2f", activeStrategy.currentValueUsd)}", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = NexusTextPrimary)
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = NexusOutline.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Capital Inicial", fontSize = 11.sp, color = NexusTextSecondary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("$${String.format(Locale.getDefault(), "%,.2f", activeStrategy.investedUsd)}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Rentabilidad 1A", fontSize = 11.sp, color = NexusTextSecondary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("+${metadata.annualReturnPct}%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NexusGreen)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Perfil Riesgo", fontSize = 11.sp, color = NexusTextSecondary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(metadata.riskText, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NexusBlue)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { addAmountInput = ""; errorMsg = ""; showAddFundsDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NexusGreen, contentColor = NexusBackground)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Añadir Fondos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    OutlinedButton(
                        onClick = { showCloseConfirmDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NexusRed.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = NexusRed.copy(alpha = 0.08f), contentColor = NexusRed)
                    ) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (metadata.isTrader) "Dejar de Copiar" else "Cerrar Cartera", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Rendimiento Histórico (12M)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                            Surface(shape = RoundedCornerShape(8.dp), color = NexusGreen.copy(alpha = 0.15f)) {
                                Text("+${metadata.annualReturnPct}% anual", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), color = NexusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                            val factors = listOf(0.18f, 0.24f, 0.21f, 0.35f, 0.42f, 0.39f, 0.56f, 0.63f, 0.60f, 0.78f, 0.85f, 0.94f)
                            val stepX = size.width / (factors.size - 1)
                            val path = Path()
                            val fillPath = Path()
                            factors.forEachIndexed { idx, factor ->
                                val x = idx * stepX
                                val y = size.height * (1f - factor)
                                if (idx == 0) {
                                    path.moveTo(x, y)
                                    fillPath.moveTo(x, size.height)
                                    fillPath.lineTo(x, y)
                                } else {
                                    path.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                            }
                            fillPath.lineTo(size.width, size.height)
                            fillPath.close()
                            drawPath(fillPath, Brush.verticalGradient(listOf(NexusGreen.copy(alpha = 0.25f), Color.Transparent)))
                            drawPath(path, NexusGreen, style = Stroke(width = 4f, cap = StrokeCap.Round))
                            drawCircle(NexusGreen, 7f, Offset(size.width, size.height * (1f - factors.last())))
                        }

                        Text(metadata.description, fontSize = 13.sp, color = NexusTextSecondary, lineHeight = 19.sp)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("COMPOSICIÓN DE TU INVERSIÓN", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = NexusTextSecondary)
                    Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape)) {
                        metadata.allocations.forEachIndexed { idx, (_, weight) ->
                            Box(modifier = Modifier.fillMaxHeight().weight(weight.toFloat()).background(allocationColors[idx % allocationColors.size]))
                        }
                    }
                }
            }

            items(metadata.allocations) { (symbol, weight) ->
                val idx = metadata.allocations.indexOfFirst { it.first == symbol }
                val dotColor = allocationColors[idx % allocationColors.size]
                val marketItem = liveMarket.find { it.symbol.equals(symbol, ignoreCase = true) }
                val allocatedUsd = activeStrategy.currentValueUsd * weight

                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                            Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(dotColor.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                Text(symbol.take(3), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = dotColor)
                            }
                            Column {
                                Text(marketItem?.name ?: symbol, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                                Text("Peso: ${(weight * 100).toInt()}% • Vivo: $${String.format(Locale.getDefault(), "%,.2f", marketItem?.price ?: 0.0)}", fontSize = 12.sp, color = NexusTextSecondary)
                            }
                        }
                        Text("$${String.format(Locale.getDefault(), "%,.2f", allocatedUsd)}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Default.Shield, null, tint = NexusBlue, modifier = Modifier.size(16.dp))
                    Text("Rebalanceo automático sincronizado con tu cuenta NexusTrade.", fontSize = 12.sp, color = NexusTextSecondary)
                }
            }
        }
    }

    if (showAddFundsDialog && metadata != null) {
        AlertDialog(
            onDismissRequest = { if (!isProcessing) showAddFundsDialog = false },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Añadir fondos a ${metadata.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Efectivo disponible: $${String.format(Locale.getDefault(), "%,.2f", cashBalance)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NexusGreen)
                    OutlinedTextField(
                        value = addAmountInput,
                        onValueChange = { addAmountInput = InputValidator.sanitizeUsd(it); errorMsg = "" },
                        label = { Text("Importe adicional (USD)") },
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
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { addAmountInput = preset; errorMsg = "" },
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
                        val usd = addAmountInput.toDoubleOrNull() ?: 0.0
                        when {
                            usd < 10.0 -> errorMsg = "El importe adicional mínimo es de $10.00 USD."
                            usd > cashBalance -> errorMsg = "Saldo insuficiente en tu cuenta."
                            else -> {
                                isProcessing = true
                                coroutineScope.launch {
                                    val ok = PortfolioRepository.investInStrategy(metadata.id, metadata.name, metadata.isTrader, usd, metadata.allocations)
                                    isProcessing = false
                                    if (ok) {
                                        showAddFundsDialog = false
                                        feedbackBanner = "Has añadido $${String.format(Locale.getDefault(), "%,.2f", usd)} a ${metadata.name}."
                                        delay(1600)
                                        feedbackBanner = null
                                    } else {
                                        errorMsg = "No se pudo añadir el capital."
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexusGreen, contentColor = NexusBackground)
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!isProcessing) showAddFundsDialog = false }) { Text("Cancelar", color = NexusTextSecondary) }
            }
        )
    }

    if (showCloseConfirmDialog && metadata != null && activeStrategy != null) {
        AlertDialog(
            onDismissRequest = { if (!isProcessing) showCloseConfirmDialog = false },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(if (metadata.isTrader) "¿Dejar de copiar a ${metadata.name}?" else "¿Cerrar cartera ${metadata.name}?", fontWeight = FontWeight.Bold) },
            text = { Text("Se liquidará tu posición actual y se abonarán $${String.format(Locale.getDefault(), "%,.2f", activeStrategy.currentValueUsd)} directamente en tu Efectivo Disponible.", color = NexusTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        isProcessing = true
                        coroutineScope.launch {
                            val closed = PortfolioRepository.closeStrategy(strategyId)
                            isProcessing = false
                            showCloseConfirmDialog = false
                            if (closed) onBack()
                        }
                    },
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexusRed, contentColor = Color.White)
                ) {
                    Text("Confirmar Cierre", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!isProcessing) showCloseConfirmDialog = false }) { Text("Mantener", color = NexusTextSecondary) }
            }
        )
    }

    feedbackBanner?.let { msg ->
        AlertDialog(
            onDismissRequest = { feedbackBanner = null },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.CheckCircle, null, tint = NexusGreen, modifier = Modifier.size(54.dp))
                    Text("¡Capital Actualizado!", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NexusGreen)
                    Text(msg, textAlign = TextAlign.Center, fontSize = 13.sp, color = NexusTextSecondary)
                }
            },
            confirmButton = {}
        )
    }
}