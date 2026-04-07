package com.nexus.assistant.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object SecureStorage {
    private const val PREFS = "nexus_vault"

    private fun prefs(context: Context) = try {
        val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(context, PREFS, key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    } catch (e: Exception) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    fun saveApiKey(ctx: Context, key: String) = prefs(ctx).edit().putString("api_key", key).apply()
    fun getApiKey(ctx: Context) = prefs(ctx).getString("api_key", "") ?: ""
    fun hasApiKey(ctx: Context) = getApiKey(ctx).isNotEmpty()

    fun saveName(ctx: Context, name: String) = prefs(ctx).edit().putString("user_name", name).apply()
    fun getName(ctx: Context) = prefs(ctx).getString("user_name", "Boss") ?: "Boss"

    fun savePin(ctx: Context, pin: String) = prefs(ctx).edit().putString("pin", pin).apply()
    fun checkPin(ctx: Context, pin: String) = prefs(ctx).getString("pin", "") == pin
    fun hasPin(ctx: Context) = prefs(ctx).getString("pin", "")?.isNotEmpty() == true

    fun setLock(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("lock", on).apply()
    fun isLocked(ctx: Context) = prefs(ctx).getBoolean("lock", false)

    fun setBio(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("bio", on).apply()
    fun isBio(ctx: Context) = prefs(ctx).getBoolean("bio", false)

    fun setVoiceWake(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("voice_wake", on).apply()
    fun isVoiceWake(ctx: Context) = prefs(ctx).getBoolean("voice_wake", true)

    fun setTtsSpeed(ctx: Context, speed: Float) = prefs(ctx).edit().putFloat("tts_speed", speed).apply()
    fun getTtsSpeed(ctx: Context) = prefs(ctx).getFloat("tts_speed", 1.0f)

    fun clearAll(ctx: Context) = prefs(ctx).edit().clear().apply()
}
