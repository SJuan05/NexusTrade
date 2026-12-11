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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.data.api.TradingApiRepository
import com.example.proyectonexustrade.model.MarketItem
import com.example.proyectonexustrade.ui.components.nexusTextFieldColors
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(onItemClick: (String) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Todos") }
    var marketList by remember { mutableStateOf<List<MarketItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        marketList = TradingApiRepository.fetchLiveMarketData()
        isLoading = false
        while (true) {
            delay(15_000)
            val fresh = TradingApiRepository.fetchLiveMarketData(forceRefresh = true)
            if (fresh.isNotEmpty()) marketList = fresh
        }
    }

    val filteredItems = marketList.filter { item ->
        val matchesSearch = item.name.contains(searchQuery, ignoreCase = true) ||
                item.symbol.contains(searchQuery, ignoreCase = true)
        val matchesFilter = when (selectedFilter) {
            "Crypto" -> item.type == "Crypto"
            "Acciones" -> item.type == "Stock"
            else -> true
        }
        matchesSearch && matchesFilter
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
                            Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = NexusBackground, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Mercados", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("En tiempo real • CoinGecko API", fontSize = 12.sp, color = NexusGreen)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexusBackground, titleContentColor = NexusTextPrimary)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 40) searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Buscar por nombre o símbolo...", color = NexusTextSecondary, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NexusTextSecondary, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar", tint = NexusTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                colors = nexusTextFieldColors(NexusBlue)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Todos", "Crypto", "Acciones").forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NexusBlue.copy(alpha = 0.2f),
                            selectedLabelColor = NexusBlue,
                            containerColor = NexusSurface,
                            labelColor = NexusTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = if (selectedFilter == filter) NexusBlue else NexusOutline.copy(alpha = 0.7f),
                            enabled = true,
                            selected = selectedFilter == filter
                        )
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NexusBlue)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        MarketAssetRow(item = item, onClick = { onItemClick(item.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketAssetRow(item: MarketItem, onClick: () -> Unit) {
    val isUp = item.change24h >= 0
    val changeColor = if (isUp) NexusGreen else NexusRed

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NexusOutline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = NexusSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(NexusBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.symbol.take(2), fontWeight = FontWeight.Bold, color = NexusBlue, fontSize = 14.sp)
                }
                Column {
                    Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = NexusTextPrimary)
                    Text(
                        text = "${item.symbol} • ${if (item.type == "Stock") "Acción" else "Crypto"}",
                        color = NexusTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .width(46.dp)
                    .height(22.dp)
                    .padding(horizontal = 4.dp)
            ) {
                val points = listOf(
                    Offset(0f, size.height * (if (isUp) 0.8f else 0.2f)),
                    Offset(size.width * 0.35f, size.height * (if (isUp) 0.6f else 0.4f)),
                    Offset(size.width * 0.7f, size.height * (if (isUp) 0.4f else 0.6f)),
                    Offset(size.width, size.height * (if (isUp) 0.15f else 0.85f))
                )
                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = path,
                    color = changeColor,
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) { Text( text = "$${String.format(Locale.getDefault(), "%,.2f", item.price)}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = NexusTextPrimary
            )
                Spacer(modifier = Modifier.height(3.dp))
                Surface(shape = RoundedCornerShape(6.dp), color = changeColor.copy(alpha = 0.14f)) {
                    Text(
                        text = "${if (isUp) "+" else ""}${String.format(Locale.getDefault(), "%.2f", item.change24h)}%",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        color = changeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}