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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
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

    fun sanitizeDecimal(raw: String): String {
        val normalized = raw.replace(',', '.')
        var dotSeen = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !dotSeen) {
                    dotSeen = true
                    append(ch)
                }
            }
        }
    }

    fun formatUnits(units: Double): String {
        return String.format(Locale.US, "%.6f", units).trimEnd('0').trimEnd('.')
    }

    fun onUsdChanged(raw: String) {
        val clean = sanitizeDecimal(raw)
        usdInput = clean
        errorMessage = ""

        val usd = clean.toDoubleOrNull()
        unitsInput = if (usd != null && usd > 0 && currentPrice > 0) {
            formatUnits(usd / currentPrice)
        } else {
            ""
        }
    }

    fun onUnitsChanged(raw: String) {
        val clean = sanitizeDecimal(raw)
        unitsInput = clean
        errorMessage = ""

        val units = clean.toDoubleOrNull()
        usdInput = if (units != null && units > 0 && currentPrice > 0) {
            String.format(Locale.US, "%.2f", units * currentPrice)
        } else {
            ""
        }
    }

    suspend fun refreshAssetData(forceRefresh: Boolean = false) {
        if (forceRefresh) {
            TradingApiRepository.fetchLiveMarketData(forceRefresh = true)
        }
        val item = TradingApiRepository.fetchAssetDetails(itemId)
        if (item != null) {
            marketItem = item
            currentPrice = item.price
            if (usdInput.isNotBlank()) {
                onUsdChanged(usdInput)
            }
        }
    }

    LaunchedEffect(itemId) {
        isLoading = true
        refreshAssetData(forceRefresh = false)
        isLoading = false
    }

    LaunchedEffect(selectedTimeframe, marketItem?.id) {
        if (marketItem != null) {
            val days = when (selectedTimeframe) {
                "1D" -> 1
                "1W" -> 7
                "1M" -> 30
                else -> 90
            }
            candles = TradingApiRepository.fetchAssetOHLC(itemId, days)
        }
    }

    val touchedCandle = remember(touchX, canvasWidth, candles) {
        if (touchX <= 0f || canvasWidth <= 0f || candles.isEmpty()) {
            null
        } else {
            val candleWidth = canvasWidth / (candles.size * 1.5f)
            val spacing = candleWidth * 0.5f
            val index = (touchX / (candleWidth + spacing)).toInt().coerceIn(0, candles.lastIndex)
            candles[index]
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = marketItem?.symbol?.take(2) ?: "--",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = NexusBackground
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = marketItem?.name ?: "Cargando...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                marketItem?.let {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = NexusSurfaceVariant
                                    ) {
                                        Text(
                                            text = it.symbol,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NexusBlue
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Mercado en vivo • CoinGecko",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                refreshAssetData(forceRefresh = true)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar precio",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NexusBlue)
            }
            return@Scaffold
        }

        val currentItem = marketItem ?: return@Scaffold
        val ownedUnits = PortfolioRepository.getOwnedUnits(currentItem.symbol)
        val ownedValueUsd = ownedUnits * currentPrice
        val change24h = currentItem.change24h
        val isUp = change24h >= 0
        val changeColor = if (isUp) NexusGreen else NexusRed
        val accentColor = if (isBuyMode) NexusGreen else NexusBlue

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
        ) {
            // 1. Tarjeta Principal de Cotización
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, NexusOutline),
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
                                    text = "COTIZACIÓN ACTUAL (${currentItem.symbol})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = changeColor.copy(alpha = 0.15f)
                                ) {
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
                                            text = "${if (isUp) "+" else ""}${String.format(Locale.getDefault(), "%.2f", change24h)}% Hoy",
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
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = NexusOutline.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Tu posición en ${currentItem.symbol}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${formatUnits(ownedUnits)} ${currentItem.symbol} ($${String.format(Locale.getDefault(), "%,.2f", ownedValueUsd)})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NexusBlue
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Saldo disponible",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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

            // 2. Gráfico de Velas Japonesas
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, NexusOutline),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Gráfico de Mercado", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("1D", "1W", "1M", "3M").forEach { tf ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedTimeframe = tf },
                                        color = if (selectedTimeframe == tf) NexusBlue.copy(alpha = 0.2f) else NexusSurfaceVariant
                                    ) {
                                        Text(
                                            text = tf,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            color = if (selectedTimeframe == tf) NexusBlue else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                val gridColor = NexusOutline.copy(alpha = 0.4f)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(Unit) {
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
                                    val chartHeight = size.height

                                    fun yCoord(value: Float) = chartHeight - ((value - minVal) / range) * chartHeight

                                    for (i in 1..4) {
                                        val y = chartHeight * (i / 5f)
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1f
                                        )
                                    }

                                    val candleWidth = size.width / (candles.size * 1.5f)
                                    val spacing = candleWidth * 0.5f

                                    candles.forEachIndexed { index, candle ->
                                        val x = index * (candleWidth + spacing) + spacing
                                        val isGreen = candle.close >= candle.open
                                        val color = if (isGreen) NexusGreen else NexusRed

                                        drawLine(
                                            color = color,
                                            start = Offset(x + candleWidth / 2, yCoord(candle.high)),
                                            end = Offset(x + candleWidth / 2, yCoord(candle.low)),
                                            strokeWidth = 2f
                                        )
                                        val topY = yCoord(maxOf(candle.open, candle.close))
                                        val bottomY = yCoord(minOf(candle.open, candle.close))
                                        drawRect(
                                            color = color,
                                            topLeft = Offset(x, topY),
                                            size = Size(candleWidth, maxOf(bottomY - topY, 2f))
                                        )

                                        if (touchedCandle == candle) {
                                            drawLine(
                                                color = Color.White.copy(alpha = 0.5f),
                                                start = Offset(x + candleWidth / 2, 0f),
                                                end = Offset(x + candleWidth / 2, size.height),
                                                strokeWidth = 1f
                                            )
                                        }
                                    }
                                }

                                touchedCandle?.let { candle ->
                                    Surface(
                                        color = NexusBackground.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, NexusOutline),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text("Apertura: $${String.format(Locale.getDefault(), "%,.2f", candle.open)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Cierre: $${String.format(Locale.getDefault(), "%,.2f", candle.close)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

            // 3. Panel Directo de Operativa para esta moneda
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, NexusOutline),
                    colors = CardDefaults.cardColors(containerColor = NexusSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Operar con ${currentItem.name}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NexusSurfaceVariant, RoundedCornerShape(12.dp))
                                .padding(4.dp)
                        ) {
                            DetailTradeTab(
                                text = "COMPRAR ${currentItem.symbol}",
                                selected = isBuyMode,
                                activeColor = NexusGreen,
                                activeTextColor = NexusBackground,
                                modifier = Modifier.weight(1f),
                                onClick = { isBuyMode = true; errorMessage = "" }
                            )
                            DetailTradeTab(
                                text = "VENDER ${currentItem.symbol}",
                                selected = !isBuyMode,
                                activeColor = NexusBlue,
                                activeTextColor = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = { isBuyMode = false; errorMessage = "" }
                            )
                        }

                        OutlinedTextField(
                            value = usdInput,
                            onValueChange = { onUsdChanged(it) },
                            label = { Text("Importe en USD ($)") },
                            placeholder = { Text("0.00") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = NexusOutline,
                                focusedContainerColor = NexusBackground,
                                unfocusedContainerColor = NexusBackground
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "1 ${currentItem.symbol} = $${String.format(Locale.getDefault(), "%,.2f", currentPrice)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = unitsInput,
                            onValueChange = { onUnitsChanged(it) },
                            label = { Text("Cantidad de ${currentItem.symbol}") },
                            placeholder = { Text("0.0000") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = NexusOutline,
                                focusedContainerColor = NexusBackground,
                                unfocusedContainerColor = NexusBackground
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presets = if (isBuyMode) listOf("50", "100", "250", "MAX") else listOf("25%", "50%", "75%", "MAX")
                            presets.forEach { option ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (isBuyMode) {
                                                val amount = if (option == "MAX") cashBalance else option.toDouble()
                                                onUsdChanged(String.format(Locale.US, "%.2f", amount))
                                            } else {
                                                val pct = when (option) {
                                                    "25%" -> 0.25
                                                    "50%" -> 0.50
                                                    "75%" -> 0.75
                                                    else -> 1.0
                                                }
                                                onUnitsChanged(formatUnits(ownedUnits * pct))
                                            }
                                        },
                                    color = NexusSurfaceVariant
                                ) {
                                    Text(
                                        text = if (isBuyMode && option != "MAX") "$$option" else option,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = TextAlign.Center,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                }
                            }
                        }

                        if (errorMessage.isNotEmpty()) {
                            Text(
                                text = errorMessage,
                                color = NexusRed,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                val usd = usdInput.toDoubleOrNull() ?: 0.0
                                val units = unitsInput.toDoubleOrNull() ?: 0.0

                                if (usd <= 0 || units <= 0) {
                                    errorMessage = "Introduce un importe en USD o una cantidad válida."
                                    return@Button
                                }

                                coroutineScope.launch {
                                    if (isBuyMode) {
                                        val ok = PortfolioRepository.buyAsset(currentItem, usd)
                                        if (ok) {
                                            orderSuccess = true
                                            delay(1500)
                                            orderSuccess = false
                                            usdInput = ""
                                            unitsInput = ""
                                        } else {
                                            errorMessage = "Saldo insuficiente. Deposita fondos desde tu Portafolio."
                                        }
                                    } else {
                                        val ok = PortfolioRepository.sellAsset(currentItem, units)
                                        if (ok) {
                                            orderSuccess = true
                                            delay(1500)
                                            orderSuccess = false
                                            usdInput = ""
                                            unitsInput = ""
                                        } else {
                                            errorMessage = "No tienes suficientes ${currentItem.symbol} en tu cartera."
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = if (isBuyMode) NexusBackground else Color.White
                            )
                        ) {
                            Text(
                                text = if (isBuyMode) "Invertir en ${currentItem.symbol}" else "Vender ${currentItem.symbol}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (orderSuccess) {
        val confirmColor = if (isBuyMode) NexusGreen else NexusBlue
        AlertDialog(
            onDismissRequest = { },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = confirmColor, modifier = Modifier.size(64.dp))
                    Text("¡Orden Confirmada!", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = confirmColor)
                    Text(
                        text = "${if (isBuyMode) "Compraste" else "Vendiste"} $unitsInput ${marketItem?.symbol.orEmpty()} por $$usdInput",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { }
        )
    }
}

@Composable
private fun DetailTradeTab(
    text: String,
    selected: Boolean,
    activeColor: Color,
    activeTextColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) activeColor else Color.Transparent,
            contentColor = if (selected) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}