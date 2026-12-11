package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
fun TradeScreen(initialItemId: String = "", initialIsBuy: Boolean = true, onBack: () -> Unit) {
    var marketItems by remember { mutableStateOf<List<MarketItem>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<MarketItem?>(null) }
    var isBuyMode by remember { mutableStateOf(initialIsBuy) }
    var isLoading by remember { mutableStateOf(true) }
    var showAssetPicker by remember { mutableStateOf(false) }

    var usdInput by remember { mutableStateOf("") }
    var unitsInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var orderSuccess by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val cashBalance = PortfolioRepository.cashBalance

    fun onUsdChanged(raw: String) {
        val clean = InputValidator.sanitizeUsd(raw)
        usdInput = clean
        errorMessage = ""
        val usd = clean.toDoubleOrNull()
        val price = selectedItem?.price ?: 0.0
        unitsInput = if (usd != null && usd > 0 && price > 0) InputValidator.formatUnits(usd / price) else ""
    }

    fun onUnitsChanged(raw: String) {
        val clean = InputValidator.sanitizeDecimal(raw, maxDecimals = 6)
        unitsInput = clean
        errorMessage = ""
        val units = clean.toDoubleOrNull()
        val price = selectedItem?.price ?: 0.0
        usdInput = if (units != null && units > 0 && price > 0) String.format(Locale.US, "%.2f", units * price) else ""
    }

    LaunchedEffect(initialItemId) {
        isLoading = true
        val items = TradingApiRepository.fetchLiveMarketData()
        marketItems = items
        selectedItem = items.find { it.id.equals(initialItemId, ignoreCase = true) } ?: items.firstOrNull()
        isLoading = false

        while (true) {
            delay(15_000)
            val fresh = TradingApiRepository.fetchLiveMarketData(forceRefresh = true)
            if (fresh.isNotEmpty()) {
                marketItems = fresh
                selectedItem?.let { current ->
                    val updated = fresh.find { it.id == current.id }
                    if (updated != null) {
                        selectedItem = updated
                        if (usdInput.isNotBlank()) onUsdChanged(usdInput)
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = NexusBackground,
        topBar = {
            TopAppBar(
                title = { Text(if (isBuyMode) "Comprar Activo" else "Vender Activo", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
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

        val currentItem = selectedItem ?: return@Scaffold
        val ownedUnits = PortfolioRepository.getOwnedUnits(currentItem.symbol)
        val accentColor = if (isBuyMode) NexusGreen else NexusBlue

        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().background(NexusSurfaceVariant, RoundedCornerShape(14.dp)).padding(4.dp)) {
                TradeModeTab("COMPRAR", isBuyMode, NexusGreen, NexusBackground, Modifier.weight(1f)) { isBuyMode = true; errorMessage = "" }
                TradeModeTab("VENDER", !isBuyMode, NexusBlue, Color.White, Modifier.weight(1f)) { isBuyMode = false; errorMessage = "" }
            }

            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { showAssetPicker = true },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(NexusBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(currentItem.symbol.take(2), fontWeight = FontWeight.Bold, color = NexusBlue, fontSize = 15.sp)
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(currentItem.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NexusTextPrimary)
                                Surface(shape = RoundedCornerShape(6.dp), color = NexusBackground) {
                                    Text(currentItem.type, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = NexusTextSecondary)
                                }
                            }
                            Text("Precio en vivo: $${String.format(Locale.getDefault(), "%,.2f", currentItem.price)}", fontSize = 13.sp, color = NexusGreen, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Cambiar", fontSize = 12.sp, color = NexusBlue, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
                colors = CardDefaults.cardColors(containerColor = NexusSurface)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isBuyMode) "Efectivo disponible:" else "Disponible en cartera:", fontSize = 13.sp, color = NexusTextSecondary)
                        Text(
                            text = if (isBuyMode) "$${String.format(Locale.getDefault(), "%,.2f", cashBalance)}" else "${InputValidator.formatUnits(ownedUnits)} ${currentItem.symbol}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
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

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SwapVert, contentDescription = null, tint = NexusBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("1 ${currentItem.symbol} = $${String.format(Locale.getDefault(), "%,.2f", currentItem.price)}", fontSize = 12.sp, color = NexusTextSecondary)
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
                }
            }

            if (errorMessage.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(10.dp), color = NexusRed.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage, color = NexusRed, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(10.dp))
                }
            }

            Spacer(modifier = Modifier.weight(1f))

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
                            delay(1400)
                            onBack()
                        } else {
                            errorMessage = if (isBuyMode) "Saldo insuficiente en tu portafolio." else "No tienes suficientes ${currentItem.symbol}."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = if (isBuyMode) NexusBackground else Color.White)
            ) {
                Text(
                    text = if (isBuyMode) "Confirmar Compra de ${currentItem.symbol}" else "Confirmar Venta de ${currentItem.symbol}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }

    if (showAssetPicker) {
        AlertDialog(
            onDismissRequest = { showAssetPicker = false },
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Selecciona un Activo", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(marketItems, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                selectedItem = item
                                showAssetPicker = false
                                if (usdInput.isNotBlank()) onUsdChanged(usdInput) else if (unitsInput.isNotBlank()) onUnitsChanged(unitsInput)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (item.id == selectedItem?.id) NexusBlue.copy(alpha = 0.16f) else NexusBackground
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NexusTextPrimary)
                                    Text("${item.symbol} • ${item.type}", fontSize = 12.sp, color = NexusTextSecondary)
                                }
                                Text("$${String.format(Locale.getDefault(), "%,.2f", item.price)}", fontWeight = FontWeight.Bold, color = NexusGreen, fontSize = 14.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAssetPicker = false }) { Text("Cerrar", color = NexusTextSecondary) } }
        )
    }

    if (orderSuccess) {
        val confirmColor = if (isBuyMode) NexusGreen else NexusBlue
        AlertDialog(
            onDismissRequest = {},
            containerColor = NexusSurface,
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = confirmColor, modifier = Modifier.size(60.dp))
                    Text("¡Orden Ejecutada!", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = confirmColor)
                    Text("${if (isBuyMode) "Compraste" else "Vendiste"} $unitsInput ${selectedItem?.symbol.orEmpty()} por $$usdInput", textAlign = TextAlign.Center, color = NexusTextSecondary)
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun TradeModeTab(text: String, selected: Boolean, activeColor: Color, activeTextColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) activeColor else Color.Transparent, contentColor = if (selected) activeTextColor else NexusTextSecondary),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}