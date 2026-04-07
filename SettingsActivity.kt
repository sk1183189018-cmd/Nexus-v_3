package com.nexus.assistant.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nexus.assistant.databinding.ActivitySettingsBinding
import com.nexus.assistant.security.SecureStorage

class SettingsActivity : AppCompatActivity() {
    private lateinit var b: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.etApiKey.setText(SecureStorage.getApiKey(this))
        b.etName.setText(SecureStorage.getName(this))
        b.switchLock.isChecked = SecureStorage.isLocked(this)
        b.switchBio.isChecked = SecureStorage.isBio(this)
        b.switchVoiceWake.isChecked = SecureStorage.isVoiceWake(this)
        b.sliderSpeed.value = SecureStorage.getTtsSpeed(this)

        b.tvApiLink.setOnClickListener {
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://console.anthropic.com/")))
        }

        b.btnSave.setOnClickListener {
            val key = b.etApiKey.text.toString().trim()
            val name = b.etName.text.toString().trim()
            val pin = b.etPin.text.toString().trim()

            if (key.isEmpty()) { Toast.makeText(this,"API key daalo Boss!",Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (!key.startsWith("sk-ant-")) { Toast.makeText(this,"Invalid key! sk-ant- se shuru honi chahiye",Toast.LENGTH_LONG).show(); return@setOnClickListener }

            SecureStorage.saveApiKey(this, key)
            if (name.isNotEmpty()) SecureStorage.saveName(this, name)
            if (pin.length == 6) SecureStorage.savePin(this, pin)
            SecureStorage.setLock(this, b.switchLock.isChecked)
            SecureStorage.setBio(this, b.switchBio.isChecked)
            SecureStorage.setVoiceWake(this, b.switchVoiceWake.isChecked)
            SecureStorage.setTtsSpeed(this, b.sliderSpeed.value)

            Toast.makeText(this, "✅ Settings save ho gayi Boss!", Toast.LENGTH_SHORT).show()
            finish()
        }

        b.btnBack.setOnClickListener { finish() }
    }
}
