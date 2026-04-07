package com.nexus.assistant.ui

import android.Manifest
import android.animation.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.view.*
import android.view.animation.*
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.nexus.assistant.ai.ActionHandler
import com.nexus.assistant.ai.ClaudeAI
import com.nexus.assistant.database.ChatEntity
import com.nexus.assistant.database.NexusDatabase
import com.nexus.assistant.databinding.ActivityMainBinding
import com.nexus.assistant.security.SecureStorage
import com.nexus.assistant.voice.NexusVoiceService
import com.nexus.assistant.voice.VoiceManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var claude: ClaudeAI
    private lateinit var voice: VoiceManager
    private lateinit var action: ActionHandler
    private lateinit var adapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()

    private val VOICE_REQ = 100
    private val PERM_REQ = 101
    private var isListening = false
    private var timerSeconds = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        claude = ClaudeAI(this)
        voice = VoiceManager(this)
        action = ActionHandler(this)

        setupRecyclerView()
        setupInput()
        setupVoiceBtn()
        setupTimerCallbacks()
        startVoiceService()
        loadChatHistory()

        // Handle notification tap → start voice
        if (intent.getBooleanExtra("start_voice", false)) {
            Handler(Looper.getMainLooper()).postDelayed({ startListening() }, 500)
        }

        val name = SecureStorage.getName(this)
        if (!SecureStorage.hasApiKey(this)) {
            nexusMsg("⚠️ Namaste $name!\nPehle Settings mein jao aur Claude API key daalo.\n\nTop-right menu → Settings ⚙️")
        } else {
            nexusMsg("⬡ NEXUS v3.0 Online!\n\nNamaste $name! Main ready hoon.\n🎤 Mic dabao ya type karo\n📱 Phone commands bhi kaam karte hain\n⚙️ Menu → Settings se customize karo\n\nAaj kya karna hai Boss? 🚀")
            voice.speak("Namaste $name! NEXUS ready hai. Kya karna hai aaj?", true)
        }
    }

    private fun setupRecyclerView() {
        adapter = ChatAdapter(messages)
        b.recyclerChat.apply {
            layoutManager = LinearLayoutManager(this@MainActivity).apply { stackFromEnd = true }
            adapter = this@MainActivity.adapter
        }
        adapter.onLongClick = { msg ->
            val cm = getSystemService(ClipboardManager::class.java)
            cm.setPrimaryClip(ClipData.newPlainText("NEXUS", msg.text))
            Toast.makeText(this, "Copied!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupInput() {
        b.etInput.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEND) { sendMsg(); true } else false
        }
        b.btnSend.setOnClickListener { sendMsg() }

        b.tvTitle.setOnLongClickListener {
            AlertDialog.Builder(this)
                .setTitle("⬡ NEXUS")
                .setMessage("Chat clear karna chahte ho Boss?")
                .setPositiveButton("Haan") { _, _ ->
                    messages.clear()
                    claude.clearHistory()
                    adapter.notifyDataSetChanged()
                    lifecycleScope.launch {
                        NexusDatabase.get(this@MainActivity).chatDao().deleteAll()
                    }
                    nexusMsg("Chat clear! Naya conversation shuru karo Boss 🔄")
                }
                .setNegativeButton("Nahi", null).show()
            true
        }
    }

    private fun setupVoiceBtn() {
        voice.onSpeakStart = { runOnUiThread { setStatus("Bol raha hoon...") } }
        voice.onSpeakDone = { runOnUiThread {
            setStatus("Online")
            stopListeningAnim()
        }}

        b.btnVoice.setOnClickListener {
            if (voice.isSpeaking()) {
                voice.stop()
            } else {
                checkPermAndListen()
            }
        }
        b.btnVoice.setOnLongClickListener {
            Toast.makeText(this, "Hold nahi — bas tap karo Boss!", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun setupTimerCallbacks() {
        action.onTimerTick = { secs ->
            timerSeconds = secs
            runOnUiThread { setStatus("⏱️ Timer: ${secs}s") }
        }
        action.onTimerDone = {
            runOnUiThread {
                setStatus("Online")
                nexusMsg("⏰ Timer khatam Boss! Ding ding! 🔔")
                voice.speak("Timer khatam ho gaya Boss!", true)
            }
        }
    }

    private fun sendMsg() {
        val text = b.etInput.text.toString().trim()
        if (text.isEmpty()) return
        b.etInput.setText("")
        processInput(text)
    }

    private fun processInput(text: String) {
        // User message
        messages.add(ChatMessage(text, isUser = true))
        adapter.notifyItemInserted(messages.size - 1)
        scrollBottom()

        // Save to DB
        lifecycleScope.launch {
            NexusDatabase.get(this@MainActivity).chatDao().insert(
                ChatEntity(message = text, isUser = true)
            )
        }

        // Thinking indicator
        nexusMsg("⏳ Soch raha hoon...")
        val loadIdx = messages.size - 1
        setInputEnabled(false)
        setStatus("Thinking...")

        lifecycleScope.launch {
            val (actionCmd, response) = claude.chat(text)

            // Handle action
            var actionResult = ""
            if (actionCmd != null) {
                actionResult = action.handle(actionCmd)
                runOnUiThread {
                    messages[loadIdx] = ChatMessage("⚡ $actionResult", isUser = false, isAction = true)
                    adapter.notifyItemChanged(loadIdx)
                    scrollBottom()
                }
                // Add AI response below action
                if (response.isNotBlank()) {
                    runOnUiThread {
                        messages.add(ChatMessage(response, isUser = false))
                        adapter.notifyItemInserted(messages.size - 1)
                        scrollBottom()
                    }
                }
            } else {
                runOnUiThread {
                    messages[loadIdx] = ChatMessage(response, isUser = false)
                    adapter.notifyItemChanged(loadIdx)
                    scrollBottom()
                }
            }

            // Save NEXUS response to DB
            lifecycleScope.launch {
                NexusDatabase.get(this@MainActivity).chatDao().insert(
                    ChatEntity(message = if (actionResult.isNotEmpty()) actionResult else response, isUser = false)
                )
            }

            runOnUiThread {
                setInputEnabled(true)
                setStatus("Online")
                voice.speak(if (actionResult.isNotEmpty()) actionResult else response)
            }
        }
    }

    private fun nexusMsg(text: String) {
        messages.add(ChatMessage(text, isUser = false))
        adapter.notifyItemInserted(messages.size - 1)
        scrollBottom()
    }

    private fun scrollBottom() {
        if (messages.isNotEmpty())
            b.recyclerChat.scrollToPosition(messages.size - 1)
    }

    private fun setInputEnabled(on: Boolean) {
        b.btnSend.isEnabled = on
        b.etInput.isEnabled = on
        b.btnSend.alpha = if (on) 1f else 0.4f
    }

    private fun setStatus(s: String) {
        b.tvStatus.text = "● $s"
    }

    // ─── Voice ───────────────────────────────────────────
    private fun checkPermAndListen() {
        val perms = arrayOf(Manifest.permission.RECORD_AUDIO)
        if (perms.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }) {
            startListening()
        } else {
            ActivityCompat.requestPermissions(this, perms, PERM_REQ)
        }
    }

    private fun startListening() {
        if (isListening) return
        isListening = true
        startListeningAnim()
        setStatus("Sun raha hoon...")
        try {
            startActivityForResult(voice.getVoiceIntent(), VOICE_REQ)
        } catch (e: Exception) {
            isListening = false
            stopListeningAnim()
            Toast.makeText(this, "Voice support nahi hai Boss!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startListeningAnim() {
        b.btnVoice.setColorFilter(0xFF00FFB3.toInt())
        val anim = ObjectAnimator.ofFloat(b.btnVoice, "scaleX", 1f, 1.2f, 1f).apply {
            duration = 600; repeatCount = ValueAnimator.INFINITE
        }
        val anim2 = ObjectAnimator.ofFloat(b.btnVoice, "scaleY", 1f, 1.2f, 1f).apply {
            duration = 600; repeatCount = ValueAnimator.INFINITE
        }
        AnimatorSet().apply { playTogether(anim, anim2); start() }
            .also { b.btnVoice.tag = it }
    }

    private fun stopListeningAnim() {
        (b.btnVoice.tag as? AnimatorSet)?.cancel()
        b.btnVoice.scaleX = 1f; b.btnVoice.scaleY = 1f
        b.btnVoice.clearColorFilter()
        isListening = false
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        stopListeningAnim()
        if (req == VOICE_REQ && res == RESULT_OK) {
            val text = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.getOrNull(0) ?: ""
            if (text.isNotEmpty()) {
                b.etInput.setText(text)
                processInput(text)
                b.etInput.setText("")
            }
        }
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(req, perms, results)
        if (req == PERM_REQ && results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED)
            startListening()
    }

    // ─── Menu ────────────────────────────────────────────
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(com.nexus.assistant.R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            com.nexus.assistant.R.id.menu_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java)); true
            }
            com.nexus.assistant.R.id.menu_notes -> {
                startActivity(Intent(this, NotesActivity::class.java)); true
            }
            com.nexus.assistant.R.id.menu_clear -> {
                messages.clear(); claude.clearHistory()
                adapter.notifyDataSetChanged()
                nexusMsg("Chat clear Boss! 🔄"); true
            }
            com.nexus.assistant.R.id.menu_about -> {
                AlertDialog.Builder(this)
                    .setTitle("⬡ NEXUS v3.0")
                    .setMessage("Your Personal AI Assistant\n\nPowered by Claude AI\n\n✅ Voice commands\n✅ Phone control\n✅ AI chat\n✅ Notes & Reminders\n✅ PIN + Biometric lock\n✅ Encrypted storage\n\nMade with ❤️")
                    .setPositiveButton("OK", null).show(); true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // ─── Load history ────────────────────────────────────
    private fun loadChatHistory() {
        lifecycleScope.launch {
            val history = NexusDatabase.get(this@MainActivity).chatDao().getAll()
            if (history.isNotEmpty()) {
                val recent = history.takeLast(30).reversed()
                runOnUiThread {
                    recent.forEach {
                        messages.add(ChatMessage(it.message, it.isUser, timestamp = it.timestamp))
                    }
                    adapter.notifyDataSetChanged()
                    scrollBottom()
                }
            }
        }
    }

    private fun startVoiceService() {
        startForegroundService(Intent(this, NexusVoiceService::class.java))
    }

    override fun onDestroy() {
        voice.shutdown()
        super.onDestroy()
    }
}
