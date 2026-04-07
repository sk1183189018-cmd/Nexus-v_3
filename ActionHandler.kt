package com.nexus.assistant.ai

import android.content.Context
import com.nexus.assistant.database.NexusDatabase
import com.nexus.assistant.database.NoteEntity
import com.nexus.assistant.phone.PhoneController

class ActionHandler(private val context: Context) {

    private val phone = PhoneController(context)
    var onTimerTick: ((Long) -> Unit)? = null
    var onTimerDone: (() -> Unit)? = null

    suspend fun handle(action: String): String {
        val parts = action.split(":")
        val cmd = parts[0].uppercase()
        val arg1 = parts.getOrNull(1) ?: ""
        val arg2 = parts.getOrNull(2) ?: ""

        return when (cmd) {
            // Torch
            "TORCH_ON"    -> phone.torchOn()
            "TORCH_OFF"   -> phone.torchOff()
            "TORCH_TOGGLE"-> phone.toggleTorch()

            // Volume
            "VOLUME_UP"   -> phone.volumeUp()
            "VOLUME_DOWN" -> phone.volumeDown()
            "VOLUME_MUTE" -> phone.volumeMute()
            "VOLUME_UNMUTE"-> phone.volumeUnmute()

            // Battery
            "BATTERY_INFO"-> phone.getBattery()

            // Connectivity
            "WIFI_ON", "WIFI_OFF", "WIFI_TOGGLE" -> phone.openWifiSettings()
            "BT_ON", "BT_OFF", "BT_TOGGLE"       -> phone.openBtSettings()

            // Call
            "CALL"        -> phone.makeCall(arg1)

            // Apps
            "APP"         -> phone.openApp(arg1)
            "APP_CLOSE"   -> "📱 $arg1 band karne ke liye manually close karo Boss."

            // Timer
            "TIMER"       -> {
                val seconds = arg1.toLongOrNull() ?: 60L
                phone.setTimer(seconds,
                    onTick = { onTimerTick?.invoke(it) },
                    onFinish = { onTimerDone?.invoke() }
                )
            }

            // Note
            "NOTE"        -> {
                val db = NexusDatabase.get(context)
                db.noteDao().insert(NoteEntity(
                    title = "NEXUS Note",
                    content = arg1
                ))
                "📝 Note save kar liya Boss: \"$arg1\""
            }

            // Reminder
            "REMINDER"    -> {
                val minutes = arg2.toLongOrNull() ?: 30L
                phone.setReminder(arg1, minutes)
            }

            // Weather
            "WEATHER"     -> phone.openWeather()

            // Settings
            "SETTINGS"    -> phone.openSettings()

            // Calculator
            "CALCULATOR"  -> phone.openCalculator()

            // Screenshot
            "SCREENSHOT"  -> "📸 Screenshot ke liye power + volume down dabao Boss!"

            // Brightness
            "BRIGHT_UP", "BRIGHT_DOWN" -> {
                val intent = android.content.Intent(
                    android.provider.Settings.ACTION_DISPLAY_SETTINGS).apply {
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "☀️ Display settings khol diye Boss!"
            }

            else -> "⚙️ Kaam ho raha hai Boss..."
        }
    }
}
