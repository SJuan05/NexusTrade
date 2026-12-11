package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.data.api.Candle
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
fun MarketDetailScreen(
    itemId: String,
    onBack: () -> Unit,
    onNavigateToTrade: (String, Boolean) -> Unit = { _, _ -> }
) {
    var marketItem by remember { mutableStateOf<MarketItem?>(null) }
    var currentPrice by remember { mutableDoubleStateOf(0.0) }
    var candles by remember { mutableStateOf<List<Candle>>(emptyList()) }
    var selectedTimeframe by remember { mutableStateOf("1D") }
    var isLoading by remember { mutableStateOf(true) }

    var isBuyMode by remember { mutableStateOf(true) }
    var usdInput by remember { mutableStateOf("") }
    var unitsInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var orderSuccess by remember { mutableStateOf(false) }

    var touchX by remember { mutableFloatStateOf(-1f) }
    var canvasWidth by remember { mutableFloatStateOf(0f) }

    val coroutineScope = rememberCoroutineScope()
    val cashBalance = PortfolioRepository.cashBalance

    fun onUsdChanged(raw: String) {
        val clean = InputValidator.sanitizeUsd(raw)
        usdInput = clean
        errorMessage = ""
        val usd = clean.toDoubleOrNull()
        unitsInput = if (usd != null && usd > 0 && currentPrice > 0) InputValidator.formatUnits(usd / currentPrice) else ""
    }

    fun onUnitsChanged(raw: String) {
        val clean = InputValidator.sanitizeDecimal(raw, maxDecimals = 6)
        unitsInput = clean
        errorMessage = ""
        val units = clean.toDoubleOrNull()
        usdInput = if (units != null && units > 0 && currentPrice > 0) String.format(Locale.US, "%.2f", units * currentPrice) else ""
    }

    suspend fun resolveMarketItem(targetId: String): MarketItem? {
        // 1. Si viene un UUID desde PortfolioScreen, traducirlo al símbolo del activo
        val portfolioAsset = PortfolioRepository.assets.find { it.id.equals(targetId, ignoreCase = true) }
        val lookupKey = portfolioAsset?.symbol ?: targetId

        // 2. Buscar primero en la lista viva/cacheada (instantáneo y resistente a rate limits)
        val cachedList = TradingApiRepository.fetchLiveMarketData()
        val fromList = cachedList.find {
            it.id.equals(lookupKey, ignoreCase = true) || it.symbol.equals(lookupKey, ignoreCase = true)
        }
        if (fromList != null) return fromList

        // 3. Intentar consulta directa por detalle
        return TradingApiRepository.fetchAssetDetails(lookupKey)
    }

    LaunchedEffect(itemId) {
        isLoading = true
        val initial = resolveMarketItem(itemId)
        if (initial != null) {
            marketItem = initial
            currentPrice = initial.price
        }
        isLoading = false

        while (true) {
            delay(15_000)
            TradingApiRepository.fetchLiveMarketData(forceRefresh = true)
            val updated = resolveMarketItem(itemId)
            if (updated != null) {
                marketItem = updated
                currentPrice = updated.price
                if (usdInput.isNotBlank()) onUsdChanged(usdInput)
            }
            PortfolioRepository.syncLivePrices(forceRefresh = false)
        }
    }

    LaunchedEffect(selectedTimeframe, marketItem?.id) {
        val resolvedId = marketItem?.id ?: return@LaunchedEffect
        val days = when (selectedTimeframe) { "1D" -> 1; "1W" -> 7; "1M" -> 30; else -> 90 }
        candles = TradingApiRepository.fetchAssetOHLC(resolvedId, days)
    }

    val touchedCandle = remember(touchX, canvasWidth, candles) {
        if (touchX <= 0f || canvasWidth <= 0f || candles.isEmpty()) null
        else {
            val w = canvasWidth / (candles.size * 1.5f)
            candles[(touchX / (w * 1.5f)).toInt().coerceIn(0, candles.lastIndex)]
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
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(marketItem?.symbol?.take(2) ?: "--", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = NexusBackground)
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(marketItem?.name ?: "Activo", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                marketItem?.let {
                                    Surface(shape = RoundedCornerShape(6.dp), color = NexusSurfaceVariant) {
                                        Text(it.symbol, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NexusBlue)
                                    }
                                }
                            }
                            Text("En tiempo real • CoinGecko", fontSize = 12.sp, color = NexusGreen)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexusBackground, titleContentColor = NexusTextPrimary)
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NexusBlue)
            }
            return@Scaffold
        }

        val currentItem = marketItem
        if (currentItem == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("No se pudieron cargar los datos de este activo.", color = NexusTextSecondary, textAlign = TextAlign.Center)
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = NexusBlue)) {
                        Text("Volver", color = Color.White)
                    }
                }
            }
            return@Scaffold
        }

        val ownedUnits = PortfolioRepository.getOwnedUnits(currentItem.symbol)
        val isUp = currentItem.change24h >= 0
        val changeColor = if (isUp) NexusGreen else NexusRed
        val accentColor = if (isBuyMode) NexusGreen else NexusBlue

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
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(NexusSurfaceVariant, NexusSurface)))
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "COTIZACIÓN EN VIVO (${currentItem.symbol})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = NexusTextSecondary
                                )
                                Surface(shape = RoundedCornerShape(8.dp), color = changeColor.copy(alpha = 0.15f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                            contentDescription = null,
                                            tint = changeColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${if (isUp) "+" else ""}${String.format(Locale.getDefault(), "%.2f", currentItem.change24h)}% Hoy",
                                            color = changeColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "$${String.format(Locale.getDefault(), "%,.2f", currentPrice)}",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NexusTextPrimary
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = NexusOutline.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Tu posición en ${currentItem.symbol}", fontSize = 11.sp, color = NexusTextSecondary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${InputValidator.formatUnits(ownedUnits)} ${currentItem.symbol} ($${String.format(Locale.getDefault(), "%,.2f", ownedUnits * currentPrice)})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NexusBlue
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Saldo disponible", fontSize = 11.sp, color = NexusTextSecondary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$${String.format(Locale.getDefault(), "%,.2f", cashBalance)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NexusGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth().height(275.dp),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Gráfico de Mercado", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NexusTextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("1D", "1W", "1M", "3M").forEach { tf ->
                                    Surface(
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { selectedTimeframe = tf },
                                        color = if (selectedTimeframe == tf) NexusBlue.copy(alpha = 0.2f) else NexusBackground
                                    ) {
                                        Text(
                                            text = tf,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            color = if (selectedTimeframe == tf) NexusBlue else NexusTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (candles.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = NexusBlue, modifier = Modifier.size(24.dp))
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                val gridColor = NexusOutline.copy(alpha = 0.4f)
                                Canvas(
                                    modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { touchX = it.x },
                                            onDrag = { change, _ -> touchX = change.position.x },
                                            onDragEnd = { touchX = -1f },
                                            onDragCancel = { touchX = -1f }
                                        )
                                    }
                                ) {
                                    canvasWidth = size.width
                                    val minVal = candles.minOf { it.low } * 0.99f
                                    val maxVal = candles.maxOf { it.high } * 1.01f
                                    val range = (maxVal - minVal).coerceAtLeast(0.01f)
                                    fun yCoord(v: Float) = size.height - ((v - minVal) / range) * size.height

                                    for (i in 1..4) {
                                        val y = size.height * (i / 5f)
                                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                                    }

                                    val candleW = size.width / (candles.size * 1.5f)
                                    val spacing = candleW * 0.5f
                                    candles.forEachIndexed { index, candle ->
                                        val x = index * (candleW + spacing) + spacing
                                        val color = if (candle.close >= candle.open) NexusGreen else NexusRed
                                        drawLine(color, Offset(x + candleW / 2, yCoord(candle.high)), Offset(x + candleW / 2, yCoord(candle.low)), 2f)
                                        val topY = yCoord(maxOf(candle.open, candle.close))
                                        val bottomY = yCoord(minOf(candle.open, candle.close))
                                        drawRect(color, Offset(x, topY), Size(candleW, maxOf(bottomY - topY, 2f)))
                                        if (touchedCandle == candle) {
                                            drawLine(Color.White.copy(alpha = 0.5f), Offset(x + candleW / 2, 0f), Offset(x + candleW / 2, size.height), 1f)
                                        }
                                    }
                                }

                                touchedCandle?.let { candle ->
                                    Surface(
                                        color = NexusBackground.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text("Apertura: $${String.format(Locale.getDefault(), "%,.2f", candle.open)}", fontSize = 10.sp, color = NexusTextSecondary)
                                            Text("Cierre: $${String.format(Locale.getDefault(), "%,.2f", candle.close)}", fontSize = 10.sp, color = NexusTextSecondary)
                                            Text("Máx: $${String.format(Locale.getDefault(), "%,.2f", candle.high)}", fontSize = 10.sp, color = NexusGreen)
                                            Text("Mín: $${String.format(Locale.getDefault(), "%,.2f", candle.low)}", fontSize = 10.sp, color = NexusRed)
                                        }
                                    }
                                }
                            }
                        }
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
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Operar con ${currentItem.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NexusTextPrimary)

                        Row(modifier = Modifier.fillMaxWidth().background(NexusSurfaceVariant, RoundedCornerShape(14.dp)).padding(4.dp)) {
                            DetailTradeTab("COMPRAR ${currentItem.symbol}", isBuyMode, NexusGreen, NexusBackground, Modifier.weight(1f)) { isBuyMode = true; errorMessage = "" }
                            DetailTradeTab("VENDER ${currentItem.symbol}", !isBuyMode, NexusBlue, Color.White, Modifier.weight(1f)) { isBuyMode = false; errorMessage = "" }
                        }

                        OutlinedTextField(
                            value = usdInput,
                            onValueChange = ::onUsdChanged,
                            label = { Text("Importe en USD") },
                            placeholder = { Text("0.00") },
                            leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            colors = nexusTextFieldColors(accentColor)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.SwapVert, null, tint = NexusBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("1 ${currentItem.symbol} = $${String.format(Locale.getDefault(), "%,.2f", currentPrice)}", fontSize = 12.sp, color = NexusTextSecondary)
                        }

                        OutlinedTextField(
                            value = unitsInput,
                            onValueChange = ::onUnitsChanged,
                            label = { Text("Cantidad de ${currentItem.symbol}") },
                            placeholder = { Text("0.0000") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            colors = nexusTextFieldColors(accentColor)
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val presets = if (isBuyMode) listOf("50", "100", "250", "MAX") else listOf("25%", "50%", "75%", "MAX")
                            presets.forEach { option ->
                                Surface(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                        if (isBuyMode) {
                                            val amount = if (option == "MAX") cashBalance else option.toDouble()
                                            onUsdChanged(String.format(Locale.US, "%.2f", amount))
                                        } else {
                                            val pct = when (option) { "25%" -> 0.25; "50%" -> 0.50; "75%" -> 0.75; else -> 1.0 }
                                            onUnitsChanged(InputValidator.formatUnits(ownedUnits * pct))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                    color = NexusBackground
                                ) {
                                    Text(
                                        text = if (isBuyMode && option != "MAX") "$$option" else option,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        textAlign = TextAlign.Center,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                }
                            }
                        }

                        if (errorMessage.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = NexusRed.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                                Text(errorMessage, color = NexusRed, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(10.dp))
                            }
                        }

                        Button(
                            onClick = {
                                val usd = usdInput.toDoubleOrNull() ?: 0.0
                                val units = unitsInput.toDoubleOrNull() ?: 0.0
                                if (usd < 1.0 || units <= 0.0) {
                                    errorMessage = "La orden mínima es de $1.00 USD."
                                    return@Button
                                }
                                coroutineScope.launch {
                                    val ok = if (isBuyMode) PortfolioRepository.buyAsset(currentItem, usd) else PortfolioRepository.sellAsset(currentItem, units)
                                    if (ok) {
                                        orderSuccess = true
                                        delay(1500)
                                        orderSuccess = false
                                        usdInput = ""
                                        unitsInput = ""
                                    } else {
                                        errorMessage = if (isBuyMode) "Saldo insuficiente en tu Portafolio." else "No tienes suficientes ${currentItem.symbol}."
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = if (isBuyMode) NexusBackground else Color.White)
                        ) {
                            Text(if (isBuyMode) "Invertir en ${currentItem.symbol}" else "Vender ${currentItem.symbol}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    if (orderSuccess) {
        val confirmColor = if (isBuyMode) NexusGreen else NexusBlue
        AlertDialog(
            onDismissRequest = {},
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.CheckCircle, null, tint = confirmColor, modifier = Modifier.size(60.dp))
                    Text("¡Orden Confirmada!", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = confirmColor)
                    Text("${if (isBuyMode) "Compraste" else "Vendiste"} $unitsInput ${marketItem?.symbol.orEmpty()} por $$usdInput", textAlign = TextAlign.Center, color = NexusTextSecondary)
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun DetailTradeTab(text: String, selected: Boolean, activeColor: Color, activeTextColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) activeColor else Color.Transparent, contentColor = if (selected) activeTextColor else NexusTextSecondary),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}