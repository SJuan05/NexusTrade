package com.example.proyectonexustrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectonexustrade.blockchain.NxtConfig
import com.example.proyectonexustrade.data.PortfolioRepository
import com.example.proyectonexustrade.data.api.TradingApiRepository
import com.example.proyectonexustrade.model.ChatMessage
import com.example.proyectonexustrade.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAgentScreen() {
    var messageText by remember { mutableStateOf("") }
    var isTyping by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val chatMessages = remember {
        mutableStateListOf(
            ChatMessage(
                text = "¡Hola! Soy Nexus IA, tu estratega financiero y copiloto de inversión. Analizo en tiempo real el mercado, soportes, resistencias, RSI y el estado de tu cartera para decirte cuándo entrar, cuándo salir y proteger tu capital. ¿Qué analizamos hoy?",
                isUser = false
            )
        )
    }

    val quickPrompts = listOf(
        "¿Cuándo entrar o salir hoy?",
        "Analiza mi cartera y riesgo",
        "Predicción BTC, ETH y NVDA",
        "Estoy nervioso por el mercado"
    )

    fun buildPortfolioSummary(): String {
        val cash = String.format(Locale.US, "%.2f", PortfolioRepository.cashBalance)
        val nxtUnits = PortfolioRepository.getOwnedUnits(NxtConfig.TOKEN_SYMBOL)
        val nxtFormatted = String.format(Locale.US, "%.2f", nxtUnits)
        val vipStatus = if (PortfolioRepository.isVipActive) "Pase VIP ACTIVO" else "Cuenta Estándar"

        val realFinancialAssets = PortfolioRepository.assets.filter {
            !it.symbol.equals(NxtConfig.TOKEN_SYMBOL, ignoreCase = true) &&
                    it.symbol != NxtConfig.VIP_BADGE_SYMBOL
        }

        val nxtInfo = "Recompensas NexusToken: $nxtFormatted NXT ($vipStatus)."

        return if (realFinancialAssets.isEmpty()) {
            "Efectivo disponible: $$cash USD. $nxtInfo Actualmente no tiene acciones, criptomonedas ni estrategias compradas en cartera."
        } else {
            val detail = realFinancialAssets.joinToString(", ") {
                val pnlSign = if (it.profitLoss >= 0) "+" else ""
                "${it.name} (${it.symbol}): ${String.format(Locale.US, "%.4f", it.amount)} unidades, " +
                        "precio de compra $${String.format(Locale.US, "%.2f", it.purchasePrice)}, " +
                        "precio actual $${String.format(Locale.US, "%.2f", it.currentPrice)}, " +
                        "resultado $pnlSign$${String.format(Locale.US, "%.2f", it.profitLoss)}"
            }
            "Efectivo disponible: $$cash USD. $nxtInfo Activos invertidos en cartera: $detail."
        }
    }

    fun sendMessage(rawText: String) {
        val cleanText = rawText.trim()
        if (cleanText.isEmpty() || isTyping) return

        chatMessages.add(ChatMessage(text = cleanText, isUser = true))
        messageText = ""
        isTyping = true

        coroutineScope.launch {
            val result = TradingApiRepository.askAiCopilot(
                conversationHistory = chatMessages.toList(),
                portfolioContext = buildPortfolioSummary()
            )
            isTyping = false

            val replyText = result.getOrElse { error ->
                "No pude completar el análisis en este momento (${error.message}). Inténtalo de nuevo en unos segundos."
            }
            chatMessages.add(ChatMessage(text = replyText, isUser = false))
        }
    }

    LaunchedEffect(chatMessages.size, isTyping) {
        val totalItems = chatMessages.size + if (isTyping) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(NexusGreen, NexusBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NexusBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text("Copiloto IA", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(NexusGreen)
                                )
                                Text(
                                    text = if (isTyping) "Analizando mercado y cartera..." else "Estratega Cuantitativo • En vivo",
                                    fontSize = 12.sp,
                                    color = NexusGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HorizontalDivider(color = NexusOutline.copy(alpha = 0.5f))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(chatMessages, key = { it.id }) { message ->
                    ChatBubble(message = message)
                }

                if (isTyping) {
                    item(key = "typing_indicator") {
                        TypingBubble()
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !isTyping) { sendMessage(prompt) },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NexusOutline),
                        color = NexusSurface
                    ) {
                        Text(
                            text = prompt,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    modifier = Modifier.weight(1f),
                    enabled = !isTyping,
                    placeholder = {
                        Text(
                            text = "Consulta sobre bolsa, cripto o tu cartera...",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexusGreen,
                        unfocusedBorderColor = NexusOutline,
                        focusedContainerColor = NexusSurface,
                        unfocusedContainerColor = NexusSurface
                    )
                )

                val canSend = messageText.isNotBlank() && !isTyping
                IconButton(
                    onClick = { sendMessage(messageText) },
                    enabled = canSend,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (canSend) NexusGreen else NexusSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar",
                        tint = if (canSend) NexusBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(NexusGreen.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = NexusGreen,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
            color = NexusSurface,
            border = BorderStroke(1.dp, NexusOutline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = NexusGreen
                )
                Text(
                    text = "Evaluando indicadores técnicos y riesgo...",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!message.isUser) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(NexusGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = NexusGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            modifier = Modifier.widthIn(max = 285.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) NexusBlue else NexusSurface,
            border = if (message.isUser) null else BorderStroke(1.dp, NexusOutline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!message.isUser) {
                    Text(
                        text = "Nexus IA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NexusGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = message.text,
                    color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeText,
                    fontSize = 10.sp,
                    color = if (message.isUser) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}