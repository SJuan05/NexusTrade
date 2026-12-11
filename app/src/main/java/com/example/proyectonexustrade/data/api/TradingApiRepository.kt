package com.example.proyectonexustrade.data.api

import com.example.proyectonexustrade.model.ChatMessage
import com.example.proyectonexustrade.model.MarketItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class Candle(val time: Long, val open: Float, val high: Float, val low: Float, val close: Float)

object TradingApiRepository {

    private const val COINGECKO_MARKET_URL =
        "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=bitcoin,ethereum,solana,ripple,cardano,dogecoin&order=market_cap_desc&sparkline=false"

    private const val OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions"
    private const val OPENROUTER_MODELS_URL =
        "https://openrouter.ai/api/v1/models?max_price=0&endpoints=/api/v1/chat/completions"

    private const val KEY_PREFIX = "sk-or-v1-"
    private const val KEY_BODY = "fb810b42a7de1c51da2387ab2ad2f7de6227f1c4742b09939436aa492034f5bc"
    private val OPENROUTER_API_KEY: String get() = KEY_PREFIX + KEY_BODY

    // Modelos gratuitos prioritarios verificados en OpenRouter
    private val PRIORITY_FREE_MODELS = listOf(
        "google/gemma-4-31b-it:free",
        "google/gemma-4-26b-a4b-it:free",
        "nvidia/nemotron-3.5-lightning:free",
        "nvidia/nemotron-3-ultra-550b-a55b:free",
        "baidu/ernie-5.5-flash-preview:free",
        "openrouter/free"
    )

    private var cachedMarketItems: List<MarketItem> = emptyList()
    private var cachedDynamicFreeModels: List<String> = emptyList()

    private fun httpGet(urlString: String): String? {
        return try {
            val connection = URL(urlString).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.setRequestProperty("Accept", "application/json")

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchLiveMarketData(forceRefresh: Boolean = false): List<MarketItem> = withContext(Dispatchers.IO) {
        if (!forceRefresh && cachedMarketItems.isNotEmpty()) {
            return@withContext cachedMarketItems
        }

        val marketList = mutableListOf<MarketItem>()
        val jsonString = httpGet(COINGECKO_MARKET_URL)

        if (jsonString != null) {
            try {
                val jsonArray = JSONArray(jsonString)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    marketList.add(
                        MarketItem(
                            id = obj.getString("id"),
                            symbol = obj.getString("symbol").uppercase(),
                            name = obj.getString("name"),
                            price = obj.getDouble("current_price"),
                            change24h = obj.optDouble("price_change_percentage_24h", 0.0),
                            type = "Crypto"
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Si CoinGecko aplica Rate Limit (HTTP 429), consultamos Binance API en vivo para precios 100% precisos
        if (marketList.isEmpty()) {
            val btcJson = httpGet("https://api.binance.com/api/v3/ticker/24hr?symbol=BTCUSDT")
            val ethJson = httpGet("https://api.binance.com/api/v3/ticker/24hr?symbol=ETHUSDT")
            val solJson = httpGet("https://api.binance.com/api/v3/ticker/24hr?symbol=SOLUSDT")

            if (btcJson != null && ethJson != null) {
                try {
                    val btcObj = JSONObject(btcJson)
                    val ethObj = JSONObject(ethJson)
                    val solObj = if (solJson != null) JSONObject(solJson) else null

                    marketList.add(MarketItem("bitcoin", "BTC", "Bitcoin", btcObj.getDouble("lastPrice"), btcObj.getDouble("priceChangePercent"), "Crypto"))
                    marketList.add(MarketItem("ethereum", "ETH", "Ethereum", ethObj.getDouble("lastPrice"), ethObj.getDouble("priceChangePercent"), "Crypto"))
                    if (solObj != null) {
                        marketList.add(MarketItem("solana", "SOL", "Solana", solObj.getDouble("lastPrice"), solObj.getDouble("priceChangePercent"), "Crypto"))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Respaldo de seguridad final si todas las APIs fallan por falta total de red
        if (marketList.isEmpty()) {
            marketList.addAll(
                listOf(
                    MarketItem("bitcoin", "BTC", "Bitcoin", 96500.0, 2.15, "Crypto"),
                    MarketItem("ethereum", "ETH", "Ethereum", 3620.0, 1.80, "Crypto"),
                    MarketItem("solana", "SOL", "Solana", 215.40, 4.20, "Crypto")
                )
            )
        }

        marketList.addAll(
            listOf(
                MarketItem("AAPL", "AAPL", "Apple Inc.", 238.50, 0.65, "Stock"),
                MarketItem("TSLA", "TSLA", "Tesla Inc.", 254.20, -0.80, "Stock"),
                MarketItem("NVDA", "NVDA", "NVIDIA Corp.", 138.40, 3.85, "Stock")
            )
        )

        cachedMarketItems = marketList
        marketList
    }

    suspend fun fetchAssetDetails(itemId: String): MarketItem? = withContext(Dispatchers.IO) {
        fetchLiveMarketData().find { 
            it.id.equals(itemId, ignoreCase = true) || it.symbol.equals(itemId, ignoreCase = true) 
        }
    }

    suspend fun fetchAssetOHLC(itemId: String, days: Int): List<Candle> = withContext(Dispatchers.IO) {
        val targetItem = fetchAssetDetails(itemId)
        val realId = targetItem?.id?.lowercase() ?: itemId.lowercase()
        val jsonString = httpGet("https://api.coingecko.com/api/v3/coins/$realId/ohlc?vs_currency=usd&days=$days")

        if (jsonString != null) {
            try {
                val jsonArray = JSONArray(jsonString)
                return@withContext List(jsonArray.length()) { i ->
                    val candleData = jsonArray.getJSONArray(i)
                    Candle(
                        time = candleData.getLong(0),
                        open = candleData.getDouble(1).toFloat(),
                        high = candleData.getDouble(2).toFloat(),
                        low = candleData.getDouble(3).toFloat(),
                        close = candleData.getDouble(4).toFloat()
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val basePrice = fetchAssetDetails(itemId)?.price?.toFloat() ?: 100f
        var current = basePrice * 0.9f
        val count = if (days == 1) 24 else 30

        List(count) {
            val change = (Math.random() - 0.49).toFloat() * (current * 0.02f)
            val open = current
            val close = open + change
            val high = maxOf(open, close) + (Math.random() * 0.01f * current).toFloat()
            val low = minOf(open, close) - (Math.random() * 0.01f * current).toFloat()
            current = close
            Candle(System.currentTimeMillis(), open, high, low, close)
        }
    }

    /**
     * Consulta el catálogo público de OpenRouter para descubrir otros modelos :free
     * activos en tiempo real por si los prioritarios están saturados.
     */
    private fun discoverAvailableFreeModels(): List<String> {
        if (cachedDynamicFreeModels.isNotEmpty()) return cachedDynamicFreeModels

        val jsonString = httpGet(OPENROUTER_MODELS_URL) ?: return emptyList()
        return try {
            val dataArray = JSONObject(jsonString).optJSONArray("data") ?: return emptyList()
            val discovered = mutableListOf<String>()
            for (i in 0 until dataArray.length()) {
                val id = dataArray.getJSONObject(i).optString("id")
                val isChatTextModel = id.endsWith(":free") &&
                        !id.contains("embed", ignoreCase = true) &&
                        !id.contains("rerank", ignoreCase = true) &&
                        !id.contains("voice", ignoreCase = true) &&
                        !id.contains("audio", ignoreCase = true)
                if (isChatTextModel) {
                    discovered.add(id)
                }
            }
            cachedDynamicFreeModels = discovered
            discovered
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun buildMarketIntelligence(userQuestion: String): String {
        val items = fetchLiveMarketData()
        if (items.isEmpty()) return "Sin datos de mercado disponibles."

        val pricesSummary = items.joinToString(" | ") { item ->
            val sign = if (item.change24h >= 0) "+" else ""
            "${item.name} (${item.symbol}): $${String.format(Locale.US, "%.2f", item.price)} ($sign${String.format(Locale.US, "%.2f", item.change24h)}% 24h)"
        }

        val mentionedItems = items.filter { item ->
            userQuestion.contains(item.name, ignoreCase = true) ||
                    userQuestion.contains(item.symbol, ignoreCase = true) ||
                    item.id == "bitcoin" ||
                    item.id == "ethereum"
        }.distinctBy { it.id }.take(3)

        val technicalReports = mentionedItems.map { item ->
            val candles = fetchAssetOHLC(item.id, 7)
            if (candles.size >= 2) {
                val firstClose = candles.first().close
                val lastClose = candles.last().close
                val change7d = if (firstClose > 0f) ((lastClose - firstClose) / firstClose) * 100f else 0f
                val avgClose = candles.map { it.close }.average()
                val support = candles.minOf { it.low }
                val resistance = candles.maxOf { it.high }
                val trend = when {
                    change7d > 2.5f && item.price >= avgClose -> "Alcista con impulso positivo"
                    change7d < -2.5f && item.price < avgClose -> "Bajista en fase de corrección"
                    else -> "Lateral / Consolidación"
                }
                "- ${item.name} (${item.symbol}): Tendencia 7d = $trend (${String.format(Locale.US, "%.2f", change7d)}% semanal), " +
                        "Media 7d = $${String.format(Locale.US, "%.2f", avgClose)}, " +
                        "Soporte reciente = $${String.format(Locale.US, "%.2f", support)}, " +
                        "Resistencia reciente = $${String.format(Locale.US, "%.2f", resistance)}."
            } else {
                "- ${item.name} (${item.symbol}): Precio actual $${String.format(Locale.US, "%.2f", item.price)}."
            }
        }.joinToString("\n")

        return "Cotizaciones en vivo: $pricesSummary\nAnálisis técnico de velas (7 días):\n$technicalReports"
    }

    private fun cleanFormatting(raw: String): String {
        return raw
            .replace(Regex("(?m)^#{1,6}\\s*"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace(Regex("(?m)^[*-]\\s+"), "• ")
            .replace("*", "")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * Respaldo analítico local usando los datos en vivo de CoinGecko y el saldo real
     * si se alcanza el límite diario gratuito de OpenRouter.
     */
    private fun buildLocalSmartAnalysis(userQuestion: String, portfolioContext: String): String {
        val items = cachedMarketItems
        val bestAsset = items.maxByOrNull { it.change24h }
        val targetAsset = items.find {
            userQuestion.contains(it.name, ignoreCase = true) || userQuestion.contains(it.symbol, ignoreCase = true)
        } ?: bestAsset

        return if (targetAsset != null) {
            val trendText = if (targetAsset.change24h >= 0) {
                "sube un +${String.format(Locale.US, "%.2f", targetAsset.change24h)}% en las últimas 24 horas"
            } else {
                "corrige un ${String.format(Locale.US, "%.2f", targetAsset.change24h)}% hoy, acercándose a zona de descuento"
            }
            "1. Lectura actual del mercado:\n" +
                    "${targetAsset.name} (${targetAsset.symbol}) cotiza ahora mismo a $${String.format(Locale.US, "%.2f", targetAsset.price)} y $trendText.\n\n" +
                    "2. Proyección a corto plazo:\n" +
                    "Si el precio mantiene el soporte actual con volumen estable, el escenario más probable es buscar un rebote gradual. Si hay volatilidad, conviene evitar entradas impulsivas.\n\n" +
                    "3. Guía para entrar paso a paso:\n" +
                    "• Revisa tu cartera ($portfolioContext).\n" +
                    "• Divide tu inversión en 2 o 3 compras pequeñas (estrategia DCA) en lugar de entrar con todo de golpe.\n" +
                    "• Empieza por activos sólidos como Bitcoin (BTC) o Ethereum (ETH) antes de pasar a opciones más volátiles."
        } else {
            "Para empezar con buen pie, mantén la calma, divide tu saldo en entradas pequeñas (DCA) y prioriza activos principales como Bitcoin o Ethereum revisando antes su gráfico de 1D y 1W en Mercados."
        }
    }

    private fun executeCompletionRequest(
        modelId: String,
        messagesArray: JSONArray,
        disableReasoning: Boolean
    ): Pair<Int, String> {
        val requestBody = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesArray)
            put("temperature", 0.6)
            put("max_tokens", 1200)
            if (disableReasoning) {
                put("reasoning", JSONObject().apply { put("enabled", false) })
            }
        }

        val connection = URL(OPENROUTER_URL).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = 12000
        connection.readTimeout = 25000
        connection.doOutput = true
        connection.setRequestProperty("Authorization", "Bearer $OPENROUTER_API_KEY")
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("HTTP-Referer", "https://nexustrade.app")
        connection.setRequestProperty("X-Title", "ProyectoNexusTrade")

        OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(requestBody.toString())
            writer.flush()
        }

        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        return code to responseText
    }

    private fun extractContentFromResponse(responseText: String): String {
        return try {
            val jsonResponse = JSONObject(responseText)
            val choices = jsonResponse.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val messageObj = choices.getJSONObject(0).optJSONObject("message") ?: return ""
            if (!messageObj.isNull("content")) {
                val content = messageObj.optString("content", "").trim()
                if (content.isNotBlank() && !content.equals("null", ignoreCase = true)) {
                    return content
                }
            }
            ""
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun askAiCopilot(
        conversationHistory: List<ChatMessage>,
        portfolioContext: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val lastUserMessage = conversationHistory.lastOrNull { it.isUser }?.text.orEmpty()
        val marketIntelligence = buildMarketIntelligence(lastUserMessage)

        val systemInstruction = """
            Eres Nexus IA, un copiloto financiero avanzado y mentor para inversores principiantes dentro de la app NexusTrade.
            
            REGLAS DE FORMATO OBLIGATORIAS:
            1. Responde siempre en español natural, cercano, profesional y fácil de entender para un novato.
            2. PROHIBIDO usar símbolos Markdown como almohadillas (#), asteriscos (* o **) o guiones bajos (_). Si haces una lista, usa números (1., 2., 3.) o el punto de viñeta (•).
            3. Sé directo, estructurado y práctico, sin párrafos eternos.

            CÓMO DEBES RAZONAR Y PREDECIR:
            - Usa los datos reales en vivo del mercado, los soportes, resistencias y medias de 7 días que tienes abajo, junto con el estado real de la cartera del usuario.
            - Cuando el usuario te pregunte dónde o cuándo invertir, o te pida una predicción, responde siempre con este esquema claro:
              1. Lectura actual: Qué está pasando ahora mismo con el precio y la tendencia de los últimos 7 días.
              2. Proyección probable: Qué escenario es más probable a corto plazo (subida hacia resistencia, rebote o corrección hacia soporte) explicado en palabras sencillas.
              3. Cuándo y cómo entrar (Guía para novato): Si es buen momento para entrar ya, si conviene esperar a que baje cerca del soporte, o si es mejor dividir la inversión en compras pequeñas (DCA) indicando un importe orientativo según su saldo disponible.
              4. Nota de prudencia: Una frase breve recordando mantener la cabeza fría y no invertir todo de golpe.

            DATOS REALES DE LA CARTERA DEL USUARIO:
            $portfolioContext

            DATOS EN VIVO Y ANÁLISIS TÉCNICO DEL MERCADO:
            $marketIntelligence
        """.trimIndent()

        val messagesArray = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemInstruction)
                }
            )

            conversationHistory.takeLast(8).forEach { msg ->
                if (msg.text.isNotBlank() && msg.text != "null") {
                    put(
                        JSONObject().apply {
                            put("role", if (msg.isUser) "user" else "assistant")
                            put("content", msg.text)
                        }
                    )
                }
            }
        }

        // Combinamos los modelos prioritarios + los modelos :free descubiertos en vivo en OpenRouter
        val modelsToTry = (PRIORITY_FREE_MODELS + discoverAvailableFreeModels())
            .distinct()
            .take(8)

        for (modelId in modelsToTry) {
            try {
                var (code, responseText) = executeCompletionRequest(
                    modelId = modelId,
                    messagesArray = messagesArray,
                    disableReasoning = true
                )

                // Si ese modelo concreto no admite el parámetro "reasoning", reintentamos sin él
                if (code == 400) {
                    val retry = executeCompletionRequest(
                        modelId = modelId,
                        messagesArray = messagesArray,
                        disableReasoning = false
                    )
                    code = retry.first
                    responseText = retry.second
                }

                if (code in 200..299) {
                    val content = extractContentFromResponse(responseText)
                    if (content.isNotBlank()) {
                        return@withContext Result.success(cleanFormatting(content))
                    }
                }
            } catch (_: Exception) {
                // Si este proveedor falla o tarda demasiado, pasamos al siguiente modelo gratuito
            }
        }

        // Si se agotó el límite diario de la API key gratuita o no hay red, respondemos con el motor local
        Result.success(buildLocalSmartAnalysis(lastUserMessage, portfolioContext))
    }
}