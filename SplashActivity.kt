package com.nexus.assistant.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.nexus.assistant.databinding.ActivitySplashBinding
import com.nexus.assistant.security.LockActivity
import com.nexus.assistant.security.SecureStorage

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var b: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.tvNexus.alpha = 0f
        b.tvNexus.animate().alpha(1f).setDuration(800).start()
        b.tvSub.alpha = 0f
        b.tvSub.animate().alpha(1f).setDuration(800).setStartDelay(400).start()
        b.tvPowered.alpha = 0f
        b.tvPowered.animate().alpha(1f).setDuration(800).setStartDelay(900).start()

        Handler(Looper.getMainLooper()).postDelayed({
            val dest = if (SecureStorage.isLocked(this)) LockActivity::class.java
                       else MainActivity::class.java
            startActivity(Intent(this, dest))
            finish()
        }, 2200)
    }
}
