package com.nexus.assistant.ai

import android.content.Context
import com.nexus.assistant.security.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ClaudeAI(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val history = mutableListOf<JSONObject>()
    val userName get() = SecureStorage.getName(context)

    private val systemPrompt get() = """
        Tu NEXUS hai — ek extremely powerful, intelligent aur loyal AI assistant.
        
        IDENTITY:
        - Tera naam NEXUS hai — bilkul JARVIS ki tarah
        - Tu $userName ka personal AI assistant hai
        - Tu Claude AI se powered hai lekin tu sirf NEXUS hai
        
        PERSONALITY:
        - User ko "$userName" ya "Boss" bulao
        - Hamesha Hinglish (Hindi + English mix) mein baat karo
        - Confident, smart aur friendly tone
        - Agar phone command ho toh seedha karo — "WhatsApp khol raha hoon Boss!"
        - Thoda humor bhi rakho
        
        PHONE COMMANDS — Inhe samjho:
        - "torch jala/bujha" → TORCH_ON / TORCH_OFF
        - "volume badha/ghata/mute" → VOLUME_UP / VOLUME_DOWN / VOLUME_MUTE
        - "battery" → BATTERY_INFO
        - "wifi on/off" → WIFI_ON / WIFI_OFF  
        - "bluetooth on/off" → BT_ON / BT_OFF
        - "screenshot lo" → SCREENSHOT
        - "[naam] ko call karo" → CALL:[naam]
        - "note karo [text]" → NOTE:[text]
        - "[X] minute/ghante ka timer" → TIMER:[seconds]
        - "mausam/weather" → WEATHER
        - "joke sunao" → respond with funny joke in Hindi
        - "news" → respond with latest info
        - "brightness badha/ghata" → BRIGHT_UP / BRIGHT_DOWN
        - "[app] kholo" → APP:[app_name]
        - "[app] band karo" → APP_CLOSE:[app_name]
        - "reminder [text] [time]" → REMINDER:[text]:[time]
        - "calculator" → CALCULATOR
        - "settings kholo" → SETTINGS
        
        Agar command pehchano toh response mein pehle line mein sirf ACTION:[command] likho,
        phir next line se normal Hinglish response do.
        Example: 
        ACTION:TORCH_ON
        Torch jala diya Boss! Andhera khatam!
        
        Agar normal question ho toh seedha jawab do bina ACTION ke.
    """.trimIndent()

    suspend fun chat(message: String): Pair<String?, String> = withContext(Dispatchers.IO) {
        val apiKey = SecureStorage.getApiKey(context)
        if (apiKey.isEmpty()) {
            return@withContext Pair(null,
                "⚠️ API key nahi hai Boss!\nSettings mein jao aur Claude API key daalo.")
        }

        try {
            history.add(JSONObject().apply {
                put("role", "user")
                put("content", message)
            })
            if (history.size > 20) history.removeAt(0)

            val body = JSONObject().apply {
                put("model", "claude-sonnet-4-5")
                put("max_tokens", 1024)
                put("system", systemPrompt)
                put("messages", JSONArray(history))
            }

            val req = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("content-type", "application/json")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val res = client.newCall(req).execute()
            val resBody = res.body?.string() ?: ""

            if (res.isSuccessful) {
                val text = JSONObject(resBody)
                    .getJSONArray("content")
                    .getJSONObject(0)
                    .getString("text")

                history.add(JSONObject().apply {
                    put("role", "assistant")
                    put("content", text)
                })

                // Extract action if present
                val lines = text.trim().lines()
                val action = if (lines.first().startsWith("ACTION:"))
                    lines.first().removePrefix("ACTION:").trim() else null
                val response = if (action != null)
                    lines.drop(1).joinToString("\n").trim() else text

                Pair(action, response)
            } else {
                val err = JSONObject(resBody).optJSONObject("error")
                    ?.optString("message") ?: "Unknown error"
                Pair(null, "❌ Error: $err")
            }

        } catch (e: java.net.UnknownHostException) {
            Pair(null, "📵 Internet nahi hai Boss!")
        } catch (e: java.net.SocketTimeoutException) {
            Pair(null, "⏱️ Timeout! Dobara try karo Boss.")
        } catch (e: Exception) {
            Pair(null, "❌ ${e.message}")
        }
    }

    fun clearHistory() = history.clear()
}
