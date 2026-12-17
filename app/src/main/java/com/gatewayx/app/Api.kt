package com.gatewayx.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : Exception(message)

object Api {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private suspend fun send(
        method: String,
        path: String,
        body: JSONObject? = null,
        headers: Map<String, String> = emptyMap()
    ): String = withContext(Dispatchers.IO) {
        val reqBody = when {
            body != null -> body.toString().toRequestBody(jsonType)
            method == "POST" || method == "PUT" -> "".toRequestBody(jsonType)
            else -> null
        }
        val builder = Request.Builder().url(Config.SERVER_URL + path).method(method, reqBody)
        headers.forEach { (k, v) -> builder.header(k, v) }
        http.newCall(builder.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, errorOf(text))
            text
        }
    }

    private fun errorOf(text: String): String = try {
        val j = JSONObject(text)
        when (val d = j.opt("detail")) {
            is String -> d
            is JSONObject -> d.optString("error", "Error")
            else -> j.optString("error", text.take(200))
        }
    } catch (e: Exception) {
        text.take(200)
    }

    private fun bearer(token: String) = mapOf("Authorization" to "Bearer $token")
    private fun apiKey(key: String) = mapOf("X-Api-Key" to key)
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun signup(username: String, email: String, password: String): JSONObject =
        JSONObject(send("POST", "/auth/signup", JSONObject()
            .put("username", username).put("email", email)
            .put("password", password).put("bank_name", "")))

    suspend fun login(username: String, password: String): JSONObject =
        JSONObject(send("POST", "/auth/login", JSONObject()
            .put("username", username).put("password", password)))

    suspend fun setBank(token: String, bank: String): JSONObject =
        JSONObject(send("PUT", "/auth/bank", JSONObject().put("bank_name", bank), bearer(token)))

    suspend fun createKey(token: String): String =
        JSONObject(send("POST", "/auth/api-key", headers = bearer(token))).getString("api_key")

    suspend fun revokeKey(token: String) {
        send("POST", "/auth/api-key/revoke", headers = bearer(token))
    }

    suspend fun heartbeat(key: String) {
        send("POST", "/app/heartbeat", JSONObject(), apiKey(key))
    }

    suspend fun sendSms(key: String, body: String) {
        send("POST", "/app/sms", JSONObject().put("body", body), apiKey(key))
    }

    suspend fun orders(key: String): JSONObject =
        JSONObject(send("GET", "/orders", headers = apiKey(key)))

    suspend fun createOrder(key: String, amount: Double): JSONObject =
        JSONObject(send("POST", "/orders", JSONObject().put("amount", amount), apiKey(key)))

    suspend fun lookup(key: String, utr: String): JSONObject =
        JSONObject(send("GET", "/server?utr=${enc(utr)}", headers = apiKey(key)))

    suspend fun verify(key: String, utr: String): JSONObject =
        JSONObject(send("GET", "/verify?utr=${enc(utr)}", headers = apiKey(key)))

    suspend fun payments(key: String): JSONArray =
        JSONArray(send("GET", "/payments", headers = apiKey(key)))
}
