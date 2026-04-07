# ⬡ NEXUS AI Assistant v3.0
## Your Personal JARVIS — Powered by Claude AI

---

## ✨ Features (50+)

### 🎤 Voice
- Mic button dabao → Hindi/English mein bolo
- NEXUS bolke jawab deta hai
- Background notification mein "Talk" button

### 📱 Phone Commands (Ye bolke kaam karo!)
| Bolna | NEXUS kya karta hai |
|-------|---------------------|
| "Torch jala" | Flashlight on |
| "Volume badha" | Volume up |
| "Battery kitni hai" | Battery level bolta hai |
| "WhatsApp kholo" | WhatsApp open |
| "Mummy ko call karo" | Call lagate hai |
| "5 minute ka timer" | Timer set |
| "Kal 8 baje reminder" | Reminder set |
| "Note karo — meeting hai" | Note save |
| "WiFi settings" | WiFi settings |
| "Calculator kholo" | Calculator |
| "Mausam kaisa hai" | Weather page |

### 🧠 AI Chat
- Kuch bhi pucho — Claude AI se powered
- Code likhwa sakte ho
- Email draft karwa sakte ho
- Math solve karo
- Jokes sunao
- Translation karo

### 🔒 Security
- PIN Lock (6 digit)
- Fingerprint Unlock
- AES-256 Encrypted Storage
- Auto-start on boot

### 💾 Database
- Chat history save (Room DB)
- Notes save & delete
- Reminders with notifications

---

## 🚀 Setup — 3 Steps!

### Step 1 — Claude API Key
1. `console.anthropic.com` kholo
2. Sign up → API Keys → Create Key
3. Key copy karo (sk-ant-...)

### Step 2 — Android Studio
```
File → Open → NEXUS3 folder
Gradle Sync karo (internet chahiye)
```

### Step 3 — App Chalao
```
Run ▶️ → Settings screen aayegi → API key daalo → Save!
```

---

## 📁 Project Structure
```
NEXUS3/
└── app/src/main/
    ├── java/com/nexus/assistant/
    │   ├── ai/
    │   │   ├── ClaudeAI.kt        — AI brain
    │   │   └── ActionHandler.kt   — Phone commands processor
    │   ├── ui/
    │   │   ├── MainActivity.kt    — Main JARVIS screen
    │   │   ├── SplashActivity.kt  — Boot animation
    │   │   ├── SettingsActivity.kt— Settings
    │   │   ├── NotesActivity.kt   — Notes manager
    │   │   └── ChatAdapter.kt     — Chat UI
    │   ├── phone/
    │   │   └── PhoneController.kt — Phone hardware control
    │   ├── voice/
    │   │   ├── VoiceManager.kt    — TTS + STT
    │   │   └── NexusVoiceService.kt — Background service
    │   ├── security/
    │   │   ├── LockActivity.kt    — PIN + Biometric lock
    │   │   └── SecureStorage.kt   — Encrypted settings
    │   ├── database/
    │   │   └── NexusDatabase.kt   — Room DB (chats, notes, reminders)
    │   └── receiver/
    │       └── Receivers.kt       — Boot + Reminder receivers
    └── res/
        ├── layout/    — 8 XML layouts
        ├── drawable/  — 7 shape files
        ├── values/    — themes, strings
        ├── menu/      — toolbar menu
        └── xml/       — network security config
```

---

## 🔑 Commands Quick Reference
```
"Hey NEXUS, torch jala"
"Hey NEXUS, volume mute karo"
"Hey NEXUS, WhatsApp kholo"
"Hey NEXUS, 10 minute ka timer"
"Hey NEXUS, battery check karo"
"Hey NEXUS, note karo — groceries lena hai"
"Hey NEXUS, ek joke sunao"
"Hey NEXUS, Python mein hello world code likho"
"Hey NEXUS, mausam kaisa hai"
```

---

Made with ❤️ — NEXUS v3.0
