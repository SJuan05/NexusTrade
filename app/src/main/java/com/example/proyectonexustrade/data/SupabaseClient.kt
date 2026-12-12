package com.example.proyectonexustrade.data

import android.util.Log
import com.example.proyectonexustrade.model.Asset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class UserProfile(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String,
    val dob: String,
    val cashBalance: Double = 0.0
)

object SupabaseConfig {
    const val SUPABASE_URL = "https://ubbajzriadqghqpxyvld.supabase.co"
    const val SUPABASE_ANON_KEY = "sb_publishable_U5PL8QrdNIR4FTuN6uCWRQ_uVUrg_WQ"
}

object SupabaseRepository {

    private const val TAG = "SupabaseRepository"

    var currentUserToken: String? = null
    var currentUserId: String? = null

    private data class HttpResponse(val code: Int, val body: String)

    private fun sendRequest(
        endpoint: String,
        method: String,
        jsonBody: JSONObject? = null,
        useUserToken: Boolean = true,
        preferReturn: Boolean = false
    ): HttpResponse {
        val url = URL("${SupabaseConfig.SUPABASE_URL}$endpoint")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        connection.setRequestProperty("apikey", SupabaseConfig.SUPABASE_ANON_KEY)

        val token = if (useUserToken && !currentUserToken.isNullOrBlank()) {
            currentUserToken!!
        } else {
            SupabaseConfig.SUPABASE_ANON_KEY
        }
        connection.setRequestProperty("Authorization", "Bearer $token")

        if (preferReturn) {
            connection.setRequestProperty("Prefer", "return=representation")
        }

        if (jsonBody != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(jsonBody.toString())
                writer.flush()
            }
        }

        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        return HttpResponse(code, responseBody)
    }

    fun signOut() {
        currentUserToken = null
        currentUserId = null
    }

    suspend fun signUp(email: String, pass: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("email", email.trim())
                put("password", pass)
            }
            val response = sendRequest("/auth/v1/signup", "POST", body, useUserToken = false)

            if (response.code in 200..299) {
                val jsonObj = JSONObject(response.body)
                val token = jsonObj.optString("access_token")
                val userId = jsonObj.optJSONObject("user")?.optString("id") ?: jsonObj.optString("id")

                if (token.isNotBlank()) currentUserToken = token
                if (userId.isNotBlank()) currentUserId = userId

                Result.success("¡Registro completado en Supabase!")
            } else {
                val errorMsg = try {
                    JSONObject(response.body).optString("msg", "Error en el registro")
                } catch (_: Exception) {
                    "Error Auth ${response.code}"
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (_: Exception) {
            Result.failure(Exception("Error de red: No se pudo conectar con Supabase."))
        }
    }

    suspend fun signIn(email: String, pass: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("email", email.trim())
                put("password", pass)
            }
            val response = sendRequest("/auth/v1/token?grant_type=password", "POST", body, useUserToken = false)

            if (response.code in 200..299) {
                val jsonObj = JSONObject(response.body)
                val token = jsonObj.optString("access_token")
                val userId = jsonObj.optJSONObject("user")?.optString("id").orEmpty()

                if (token.isNotBlank()) currentUserToken = token
                if (userId.isNotBlank()) currentUserId = userId

                Result.success(currentUserToken.orEmpty())
            } else {
                val errorMsg = try {
                    JSONObject(response.body).optString("error_description", "Credenciales incorrectas")
                } catch (_: Exception) {
                    "Usuario o contraseña incorrecta"
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (_: Exception) {
            Result.failure(Exception("Error de red: No se pudo conectar con Supabase."))
        }
    }

    suspend fun fetchProfileByEmail(email: String): UserProfile? = withContext(Dispatchers.IO) {
        try {
            val encodedEmail = URLEncoder.encode(email.trim(), "UTF-8")
            val response = sendRequest("/rest/v1/profiles?email=eq.$encodedEmail&select=*", "GET")

            if (response.code in 200..299) {
                val jsonArray = JSONArray(response.body)
                if (jsonArray.length() > 0) {
                    val obj = jsonArray.getJSONObject(0)
                    val id = obj.optString("id")
                    if (currentUserId.isNullOrBlank() && id.isNotBlank()) {
                        currentUserId = id
                    }
                    return@withContext UserProfile(
                        id = id,
                        email = obj.optString("email"),
                        fullName = obj.optString("full_name", ""),
                        phone = obj.optString("phone", ""),
                        dob = obj.optString("date_of_birth", ""),
                        cashBalance = obj.optDouble("cash_balance", 0.0)
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error obteniendo perfil por email", e)
        }
        null
    }

    suspend fun updateProfile(email: String, fullName: String, phone: String, dob: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim()
            val encodedEmail = URLEncoder.encode(cleanEmail, "UTF-8")

            val patchBody = JSONObject().apply {
                put("full_name", fullName)
                put("phone", phone)
                put("date_of_birth", dob)
            }
            val patchRes = sendRequest(
                endpoint = "/rest/v1/profiles?email=eq.$encodedEmail",
                method = "PATCH",
                jsonBody = patchBody,
                preferReturn = true
            )
            if (patchRes.code in 200..299 && JSONArray(patchRes.body).length() > 0) {
                return@withContext Result.success("Perfil guardado con éxito")
            }

            val userId = currentUserId
            if (userId.isNullOrBlank()) {
                return@withContext Result.failure(Exception("No hay sesión activa (falta User ID). Vuelve a iniciar sesión."))
            }

            val insertBody = JSONObject().apply {
                put("id", userId)
                put("email", cleanEmail)
                put("full_name", fullName)
                put("phone", phone)
                put("date_of_birth", dob)
                put("cash_balance", 0.0)
            }
            val postRes = sendRequest(
                endpoint = "/rest/v1/profiles",
                method = "POST",
                jsonBody = insertBody,
                preferReturn = true
            )

            if (postRes.code in 200..299) {
                Result.success("Perfil creado con éxito")
            } else {
                val msg = try {
                    JSONObject(postRes.body).optString("message", postRes.body)
                } catch (_: Exception) {
                    postRes.body.ifBlank { "Error HTTP ${postRes.code}" }
                }
                Result.failure(Exception("Supabase Error (${postRes.code}): $msg"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión: ${e.localizedMessage}"))
        }
    }

    suspend fun updateCashBalance(userId: String, newBalance: Double): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("cash_balance", newBalance)
            }
            val res = sendRequest(
                endpoint = "/rest/v1/profiles?id=eq.$userId",
                method = "PATCH",
                jsonBody = body,
                preferReturn = true
            )
            res.code in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Error actualizando saldo en Supabase", e)
            false
        }
    }

    suspend fun fetchUserAssets(userId: String): List<Asset> = withContext(Dispatchers.IO) {
        try {
            val response = sendRequest("/rest/v1/assets?user_id=eq.$userId&select=*", "GET")
            if (response.code in 200..299) {
                val jsonArray = JSONArray(response.body)
                return@withContext List(jsonArray.length()) { i ->
                    val obj = jsonArray.getJSONObject(i)
                    Asset(
                        id = obj.optString("id"),
                        symbol = obj.optString("symbol"),
                        name = obj.optString("name"),
                        amount = obj.optDouble("amount"),
                        purchasePrice = obj.optDouble("purchase_price"),
                        currentPrice = obj.optDouble("current_price")
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error obteniendo assets", e)
        }
        emptyList()
    }

    suspend fun insertAsset(userId: String, asset: Asset): Asset? = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("user_id", userId)
                put("symbol", asset.symbol)
                put("name", asset.name)
                put("amount", asset.amount)
                put("purchase_price", asset.purchasePrice)
                put("current_price", asset.currentPrice)
            }
            val res = sendRequest(
                endpoint = "/rest/v1/assets",
                method = "POST",
                jsonBody = body,
                preferReturn = true
            )
            if (res.code in 200..299) {
                val array = JSONArray(res.body)
                if (array.length() > 0) {
                    val obj = array.getJSONObject(0)
                    return@withContext asset.copy(id = obj.optString("id"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error insertando activo en Supabase", e)
        }
        null
    }

    suspend fun updateAsset(asset: Asset): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("amount", asset.amount)
                put("purchase_price", asset.purchasePrice)
                put("current_price", asset.currentPrice)
            }
            val res = sendRequest(
                endpoint = "/rest/v1/assets?id=eq.${asset.id}",
                method = "PATCH",
                jsonBody = body
            )
            res.code in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Error actualizando activo en Supabase", e)
            false
        }
    }

    suspend fun deleteAsset(assetId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val res = sendRequest(
                endpoint = "/rest/v1/assets?id=eq.$assetId",
                method = "DELETE"
            )
            res.code in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Error eliminando activo en Supabase", e)
            false
        }
    }

    suspend fun insertTransaction(
        userId: String,
        symbol: String,
        type: String,
        amount: Double,
        priceAtExecution: Double
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("user_id", userId)
                put("symbol", symbol)
                put("type", type)
                put("amount", amount)
                put("price_at_execution", priceAtExecution)
            }
            val res = sendRequest(
                endpoint = "/rest/v1/transactions",
                method = "POST",
                jsonBody = body
            )
            res.code in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Error guardando transacción en Supabase", e)
            false
        }
    }

    suspend fun fetchUserTransactions(userId: String): List<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val response = sendRequest("/rest/v1/transactions?user_id=eq.$userId&select=*", "GET")
            if (response.code in 200..299) {
                val jsonArray = JSONArray(response.body)
                return@withContext List(jsonArray.length()) { i -> jsonArray.getJSONObject(i) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error obteniendo transacciones de Supabase", e)
        }
        emptyList()
    }

    // =========================================================================
    // MÉTODOS WEB3 / METAMASK PARA NEXUSTOKEN (NXT)
    // =========================================================================

    suspend fun fetchLinkedWallet(userId: String): String? = withContext(Dispatchers.IO) {
        try {
            val response = sendRequest("/rest/v1/user_wallets?user_id=eq.$userId&select=wallet_address", "GET")
            if (response.code in 200..299) {
                val array = JSONArray(response.body)
                if (array.length() > 0) {
                    return@withContext array.getJSONObject(0).optString("wallet_address").takeIf { it.isNotBlank() }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error leyendo wallet vinculada", e)
        }
        null
    }

    suspend fun saveLinkedWallet(userId: String, walletAddress: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val patchBody = JSONObject().apply {
                put("wallet_address", walletAddress)
            }
            val patchRes = sendRequest(
                endpoint = "/rest/v1/user_wallets?user_id=eq.$userId",
                method = "PATCH",
                jsonBody = patchBody,
                preferReturn = true
            )
            if (patchRes.code in 200..299 && JSONArray(patchRes.body).length() > 0) {
                return@withContext true
            }

            val insertBody = JSONObject().apply {
                put("user_id", userId)
                put("wallet_address", walletAddress)
            }
            val postRes = sendRequest(
                endpoint = "/rest/v1/user_wallets",
                method = "POST",
                jsonBody = insertBody
            )
            postRes.code in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Error guardando wallet vinculada", e)
            false
        }
    }
}