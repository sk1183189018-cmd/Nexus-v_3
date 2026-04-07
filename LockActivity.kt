package com.nexus.assistant.security

import android.content.Intent
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.nexus.assistant.databinding.ActivityLockBinding
import com.nexus.assistant.ui.MainActivity

class LockActivity : AppCompatActivity() {

    private lateinit var b: ActivityLockBinding
    private var pin = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLockBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.tvWelcome.text = "Welcome back, ${SecureStorage.getName(this)}!"

        val btns = listOf(b.btn1,b.btn2,b.btn3,b.btn4,b.btn5,b.btn6,b.btn7,b.btn8,b.btn9,b.btn0)
        btns.forEachIndexed { i, btn ->
            val digit = if (i == 9) "0" else (i + 1).toString()
            btn.setOnClickListener { addPin(digit) }
        }
        b.btnDel.setOnClickListener {
            if (pin.isNotEmpty()) { pin = pin.dropLast(1); updateDots() }
        }
        b.btnBio.setOnClickListener { showBiometric() }

        if (SecureStorage.isBio(this)) showBiometric()
    }

    private fun addPin(d: String) {
        if (pin.length >= 6) return
        pin += d; updateDots()
        if (pin.length == 6) checkPin()
    }

    private fun updateDots() {
        listOf(b.dot1,b.dot2,b.dot3,b.dot4,b.dot5,b.dot6)
            .forEachIndexed { i, v -> v.alpha = if (i < pin.length) 1f else 0.25f }
    }

    private fun checkPin() {
        if (SecureStorage.checkPin(this, pin)) {
            unlock()
        } else {
            pin = ""; updateDots()
            b.tvWelcome.text = "❌ Galat PIN!"
            vibrate()
            android.os.Handler(mainLooper).postDelayed({
                b.tvWelcome.text = "PIN daalo Boss"
            }, 1500)
        }
    }

    private fun showBiometric() {
        val bm = BiometricManager.from(this)
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            != BiometricManager.BIOMETRIC_SUCCESS) return

        BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) = unlock()
            }
        ).authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("⬡ NEXUS")
                .setSubtitle("Fingerprint se unlock karo")
                .setNegativeButtonText("PIN use karo")
                .build()
        )
    }

    private fun unlock() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun vibrate() {
        getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    override fun onBackPressed() { finishAffinity() }
}
