package com.nexus.assistant.phone

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.CountDownTimer
import android.provider.Settings
import com.nexus.assistant.receiver.ReminderReceiver
import com.nexus.assistant.database.NexusDatabase
import com.nexus.assistant.database.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PhoneController(private val context: Context) {

    private var torchOn = false
    private var activeTimer: CountDownTimer? = null

    // ─── Torch ───────────────────────────────────────────
    fun torchOn(): String {
        return try {
            val cam = context.getSystemService(CameraManager::class.java)
            val camId = cam.cameraIdList[0]
            cam.setTorchMode(camId, true)
            torchOn = true
            "🔦 Torch jala diya Boss!"
        } catch (e: Exception) { "❌ Torch nahi jali: ${e.message}" }
    }

    fun torchOff(): String {
        return try {
            val cam = context.getSystemService(CameraManager::class.java)
            val camId = cam.cameraIdList[0]
            cam.setTorchMode(camId, false)
            torchOn = false
            "🔦 Torch bujha diya Boss!"
        } catch (e: Exception) { "❌ Torch nahi bujhi" }
    }

    fun toggleTorch() = if (torchOn) torchOff() else torchOn()

    // ─── Volume ──────────────────────────────────────────
    fun volumeUp(): String {
        val audio = context.getSystemService(AudioManager::class.java)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
        val vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        return "🔊 Volume badha diya! Ab $vol hai Boss."
    }

    fun volumeDown(): String {
        val audio = context.getSystemService(AudioManager::class.java)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        val vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        return "🔉 Volume ghata diya! Ab $vol hai Boss."
    }

    fun volumeMute(): String {
        val audio = context.getSystemService(AudioManager::class.java)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
        return "🔇 Mute kar diya Boss!"
    }

    fun volumeUnmute(): String {
        val audio = context.getSystemService(AudioManager::class.java)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
        return "🔊 Unmute kar diya Boss!"
    }

    // ─── Battery ─────────────────────────────────────────
    fun getBattery(): String {
        val bm = context.getSystemService(BatteryManager::class.java)
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val charging = bm.isCharging
        val status = if (charging) "⚡ Charging ho rahi hai" else "🔋 Charging nahi ho rahi"
        return "🔋 Battery $level% hai Boss! $status."
    }

    // ─── WiFi ────────────────────────────────────────────
    fun openWifiSettings(): String {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "📶 WiFi settings khol diye Boss!"
    }

    // ─── Bluetooth ───────────────────────────────────────
    fun openBtSettings(): String {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "🔵 Bluetooth settings khol diye Boss!"
    }

    // ─── Call ────────────────────────────────────────────
    fun makeCall(name: String): String {
        return try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            "📞 $name ko call kar raha hoon Boss!"
        } catch (e: Exception) { "❌ Call nahi ho payi Boss" }
    }

    // ─── App Launcher ────────────────────────────────────
    fun openApp(appName: String): String {
        val pm = context.packageManager
        val appMap = mapOf(
            "whatsapp" to "com.whatsapp",
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "camera" to "com.android.camera2",
            "gallery" to "com.google.android.apps.photos",
            "instagram" to "com.instagram.android",
            "facebook" to "com.facebook.katana",
            "twitter" to "com.twitter.android",
            "telegram" to "org.telegram.messenger",
            "maps" to "com.google.android.apps.maps",
            "gmail" to "com.google.android.gm",
            "calculator" to "com.android.calculator2",
            "settings" to "com.android.settings",
            "spotify" to "com.spotify.music",
            "netflix" to "com.netflix.mediaclient",
            "snapchat" to "com.snapchat.android",
            "phonepe" to "com.phonepe.app",
            "paytm" to "net.one97.paytm",
            "gpay" to "com.google.android.apps.nbu.paisa.user",
            "zomato" to "com.application.zomato",
            "swiggy" to "in.swiggy.android"
        )
        val pkg = appMap[appName.lowercase().trim()]
            ?: appMap.entries.find { appName.lowercase().contains(it.key) }?.value

        return if (pkg != null) {
            try {
                val intent = pm.getLaunchIntentForPackage(pkg)?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                if (intent != null) {
                    context.startActivity(intent)
                    "📱 $appName khol diya Boss!"
                } else "❌ $appName installed nahi hai Boss"
            } catch (e: Exception) { "❌ $appName nahi khul payi" }
        } else {
            "❓ $appName nahi jaanta Boss. Settings mein dekho."
        }
    }

    // ─── Timer ───────────────────────────────────────────
    fun setTimer(seconds: Long, onTick: (Long) -> Unit, onFinish: () -> Unit): String {
        activeTimer?.cancel()
        activeTimer = object : CountDownTimer(seconds * 1000, 1000) {
            override fun onTick(ms: Long) = onTick(ms / 1000)
            override fun onFinish() = onFinish()
        }.start()
        val min = seconds / 60
        val sec = seconds % 60
        return if (min > 0) "⏱️ ${min} minute ka timer laga diya Boss!"
        else "⏱️ ${sec} second ka timer laga diya Boss!"
    }

    // ─── Weather ─────────────────────────────────────────
    fun openWeather(): String {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://wttr.in?format=3")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "🌤️ Weather dekh raha hoon Boss!"
    }

    // ─── Settings ────────────────────────────────────────
    fun openSettings(): String {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "⚙️ Settings khol diye Boss!"
    }

    // ─── Reminder ────────────────────────────────────────
    fun setReminder(title: String, delayMinutes: Long): String {
        val triggerTime = System.currentTimeMillis() + (delayMinutes * 60 * 1000)

        CoroutineScope(Dispatchers.IO).launch {
            val db = NexusDatabase.get(context)
            val id = db.reminderDao().insert(ReminderEntity(
                title = title,
                triggerTime = triggerTime
            ))

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("id", id.toInt())
            }
            val pi = PendingIntent.getBroadcast(context, id.toInt(),
                intent, PendingIntent.FLAG_IMMUTABLE)
            val am = context.getSystemService(AlarmManager::class.java)
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi)
        }

        return "⏰ Reminder set kar diya Boss! '$title' ke liye ${delayMinutes} minute baad yaad dilaunga!"
    }

    // ─── Calculator ──────────────────────────────────────
    fun openCalculator(): String {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALCULATOR)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return try {
            context.startActivity(intent)
            "🧮 Calculator khol diya Boss!"
        } catch (e: Exception) {
            openApp("calculator")
        }
    }

    fun cancelTimer() {
        activeTimer?.cancel()
        activeTimer = null
    }
}
