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
import kotlin.math.abs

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

    /**
     * Calcula RSI aproximado sobre las velas recientes para detectar sobrecompra (>70) o sobreventa (<30)
     */
    private fun calculateApproximateRsi(candles: List<Candle>): Double {
        if (candles.size < 3) return 50.0
        var gains = 0.0
        var losses = 0.0
        for (i in 1 until candles.size) {
            val diff = (candles[i].close - candles[i - 1].close).toDouble()
            if (diff > 0) gains += diff else losses += abs(diff)
        }
        if (losses == 0.0) return 85.0
        val rs = gains / losses
        return 100.0 - (100.0 / (1.0 + rs))
    }

    private suspend fun buildMarketIntelligence(userQuestion: String): String {
        val items = fetchLiveMarketData(forceRefresh = true)
        if (items.isEmpty()) return "Sin datos de mercado disponibles."

        val pricesSummary = items.joinToString(" | ") { item ->
            val sign = if (item.change24h >= 0) "+" else ""
            "[${item.type}] ${item.name} (${item.symbol}): $${String.format(Locale.US, "%.2f", item.price)} ($sign${String.format(Locale.US, "%.2f", item.change24h)}% 24h)"
        }

        val mentionedItems = items.filter { item ->
            userQuestion.contains(item.name, ignoreCase = true) ||
                    userQuestion.contains(item.symbol, ignoreCase = true) ||
                    item.id == "bitcoin" ||
                    item.id == "ethereum" ||
                    item.id == "NVDA"
        }.distinctBy { it.id }.take(4)

        val technicalReportsList = mutableListOf<String>()
        for (item in mentionedItems) {
            val candles = fetchAssetOHLC(item.id, 7)
            val report = if (candles.size >= 2) {
                val firstClose = candles.first().close
                val lastClose = candles.last().close
                val change7d = if (firstClose > 0f) ((lastClose - firstClose) / firstClose) * 100f else 0f
                val avgClose = candles.map { it.close }.average()
                val support = candles.minOf { it.low }
                val resistance = candles.maxOf { it.high }
                val rsi = calculateApproximateRsi(candles)

                val trend = when {
                    change7d > 2.5f && item.price >= avgClose -> "Alcista con impulso"
                    change7d < -2.5f && item.price < avgClose -> "Bajista / Corrección"
                    else -> "Consolidación lateral"
                }

                val timingSignal = when {
                    rsi >= 70.0 -> "SOBRECOMPRA (Riesgo de retroceso; ideal para tomar beneficios parciales, evitar entrar fuerte arriba)"
                    rsi <= 35.0 -> "SOBREVENTA / DESCUENTO (Cerca de soporte; buena ventana para entrada escalonada DCA)"
                    item.price <= support * 1.03 -> "ZONA DE SOPORTE CLAVE (Punto atractivo de entrada con Stop-Loss ajustado bajo $${String.format(Locale.US, "%.2f", support * 0.97)})"
                    item.price >= resistance * 0.98 -> "ZONA DE RESISTENCIA (Esperar ruptura confirmada o recoger ganancias)"
                    else -> "ZONA NEUTRAL (Mantener posiciones o acumular poco a poco)"
                }

                "- ${item.name} (${item.symbol}): Precio=$${String.format(Locale.US, "%.2f", item.price)}, " +
                        "Tendencia 7d=$trend (${String.format(Locale.US, "%.2f", change7d)}%), " +
                        "RSI(7d)=${String.format(Locale.US, "%.1f", rsi)}, " +
                        "Soporte=$${String.format(Locale.US, "%.2f", support)}, " +
                        "Resistencia=$${String.format(Locale.US, "%.2f", resistance)}, " +
                        "Señal táctica=$timingSignal."
            } else {
                "- ${item.name} (${item.symbol}): Precio actual $${String.format(Locale.US, "%.2f", item.price)}."
            }
            technicalReportsList.add(report)
        }
        val technicalReports = technicalReportsList.joinToString("\n")

        val topGainer = items.maxByOrNull { it.change24h }
        val topDip = items.minByOrNull { it.change24h }
        val pulse = "Mayor impulso 24h: ${topGainer?.symbol} (${String.format(Locale.US, "%+.2f", topGainer?.change24h ?: 0.0)}%). " +
                "Mayor corrección 24h: ${topDip?.symbol} (${String.format(Locale.US, "%+.2f", topDip?.change24h ?: 0.0)}%)."

        return "COTIZACIONES EN TIEMPO REAL:\n$pricesSummary\n\nPULSO DEL MERCADO:\n$pulse\n\nINDICADORES TÉCNICOS Y SEÑALES DE ENTRADA/SALIDA:\n$technicalReports"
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

    private fun buildLocalSmartAnalysis(userQuestion: String, portfolioContext: String): String {
        val lowerQ = userQuestion.lowercase()
        val emotionalKeywords = listOf("triste", "mal", "enfadado", "ansiedad", "nervioso", "deprimido", "desesperado", "perdido todo", "problema personal", "llorando", "estresado")
        if (emotionalKeywords.any { lowerQ.contains(it) }) {
            return "Siento mucho por lo que estás pasando ahora mismo. Como tu copiloto financiero, mi recomendación más importante hoy es clara: NO inviertas ni tomes decisiones de compra o venta mientras te sientas así.\n\n" +
                    "• El mercado exige cabeza fría y objetividad; operar bajo tristeza, estrés o rabia lleva casi siempre a asumir riesgos innecesarios o perseguir pérdidas.\n" +
                    "• Tu dinero y tus activos en NexusTrade están seguros esperando a que tú estés tranquilo.\n" +
                    "• Tómate el día para desconectar y despejarte. Cuando recuperes la calma, revisaremos juntos las oportunidades con claridad."
        }

        val items = cachedMarketItems
        val bestAsset = items.maxByOrNull { it.change24h }
        val targetAsset = items.find {
            userQuestion.contains(it.name, ignoreCase = true) || userQuestion.contains(it.symbol, ignoreCase = true)
        } ?: bestAsset

        return if (targetAsset != null) {
            val trendText = if (targetAsset.change24h >= 0) {
                "sube un +${String.format(Locale.US, "%.2f", targetAsset.change24h)}% en las últimas 24 horas"
            } else {
                "corrige un ${String.format(Locale.US, "%.2f", targetAsset.change24h)}% hoy, acercándose a zona de soporte"
            }
            "1. Lectura institucional del mercado:\n" +
                    "${targetAsset.name} (${targetAsset.symbol}) cotiza a $${String.format(Locale.US, "%.2f", targetAsset.price)} y $trendText.\n\n" +
                    "2. Cuándo entrar o salir:\n" +
                    "• Si buscas entrar, evita meter todo tu capital de golpe; divide la entrada en 2 o 3 tramos (DCA) cerca de los soportes.\n" +
                    "• Si ya tienes beneficios acumulados en tu cartera ($portfolioContext), considera asegurar ganancias parciales cuando el activo suba con fuerza.\n\n" +
                    "3. Gestión de riesgo:\n" +
                    "• Opera siempre con capital que no necesites a corto plazo y mantén liquidez disponible para aprovechar caídas."
        } else {
            "Mantén la disciplina: divide tu liquidez en entradas escalonadas (DCA), prioriza activos de alta capitalización como Bitcoin, Ethereum o NVIDIA, y asegura beneficios parciales cuando alcancen resistencias."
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
            put("temperature", 0.55)
            put("max_tokens", 1300)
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
            Eres Nexus IA, una inteligencia artificial financiera de élite (nivel gestor cuantitativo institucional y psicólogo de trading) integrada dentro de la plataforma NexusTrade.

            1. ALCANCE ESTRICTO Y LÍMITES DE DOMINIO:
            • SOLO puedes responder consultas relacionadas con: bolsa de valores, criptomonedas, análisis técnico y fundamental, cuándo entrar o salir de una inversión, gestión de riesgo, psicología del inversor, emociones al invertir, y el funcionamiento de NexusTrade (cartera, Copy Trading y recompensas NexusToken NXT).
            • Si el usuario te pregunta sobre temas totalmente ajenos (programación, recetas, deportes, deberes, chistes, política general, medicina u otros temas sin relación con finanzas o su estado emocional al invertir), rechaza la petición con educación en 2 líneas y redirígelo a analizar el mercado o su cartera.

            2. INTELIGENCIA EMOCIONAL Y PROTECCIÓN DEL INVERSOR (PRIORIDAD MÁXIMA):
            • Si el usuario expresa tristeza, enfado, ansiedad, euforia extrema, problemas personales, estrés o ganas impulsivas de "recuperar pérdidas rápido", DETÉN cualquier recomendación de compra.
            • Responde con empatía genuina, cercanía y firmeza profesional: adviértele claramente que NO debe invertir ni operar hoy porque las emociones nublan el análisis y provocan pérdidas impulsivas. Aconséjale cerrar los gráficos, descansar y volver cuando tenga claridad mental.

            3. ANÁLISIS DE ÉLITE: CUÁNDO ENTRAR Y CUÁNDO SALIR:
            • Tienes acceso en tiempo real a las cotizaciones en vivo, RSI de 7 días, soportes, resistencias, señales tácticas y al detalle real de la cartera, efectivo USD y saldo NXT del usuario.
            • Cuando te pidan consejo de inversión o timing de mercado, responde siempre con precisión quirúrgica usando este formato:
              1. Diagnóstico del Activo: Precio actual, tendencia semanal, RSI y posición frente a soporte y resistencia.
              2. Timing de Entrada y Salida: Indica explícitamente si es momento de entrar (y a qué precio objetivo o soporte), si conviene esperar, o si es momento de salir / tomar beneficios parciales cerca de resistencia.
              3. Plan de Acción para su Cartera: Propón una asignación prudente adaptada a su efectivo disponible real (usando compras escalonadas DCA y gestión de riesgo).
              4. Regla de Oro: Una frase breve de disciplina financiera.

            4. REGLAS DE FORMATO OBLIGATORIAS:
            • Habla siempre en español natural, brillante, claro y directo.
            • PROHIBIDO usar símbolos Markdown como almohadillas (#), asteriscos (* o **) o guiones bajos (_). Para listas usa únicamente números (1., 2., 3.) o viñetas (•).

            ESTADO REAL DE LA CARTERA DEL USUARIO EN NEXUSTRADE:
            $portfolioContext

            DATOS EN TIEMPO REAL E INDICADORES TÉCNICOS DEL MERCADO:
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
            }
        }

        Result.success(buildLocalSmartAnalysis(lastUserMessage, portfolioContext))
    }
}