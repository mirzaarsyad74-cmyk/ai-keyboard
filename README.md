# Ai Keyboard ✨

A modern, privacy-first, Google Gboard & iOS-inspired Android AI keyboard featuring **direct Google Gemini AI integration**, **18 selectable offline multi-language dictionaries**, **automatic GitHub Release updates**, **Floating Mode + 150% manual resize**, **14 Unicode fancy fonts**, and a complete **Emoji / Kaomoji / Emoji Art studio**.

[![Android CI](https://github.com/mirzaarsyad74-cmyk/ai-keyboard/actions/workflows/android.yml/badge.svg)](https://github.com/mirzaarsyad74-cmyk/ai-keyboard/actions/workflows/android.yml)

---

## Key Features

### 1. Direct Google Gemini AI (Proofread, Tone, Translate & Summarize)
- Connects directly to **Google Gemini** using your own Google AI Studio API key (encrypted locally via Android Keystore / `EncryptedSharedPreferences`), with optional OpenRouter fallback.
- Automatic live model discovery (`generateContent` text models) and graceful model fallback so rewrites keep working across model updates.
- Built-in **Quick Tone Strip** (`Professional`, `Friendly`, `Casual`, `Concise`, `Expand`, `Fix Grammar`) + custom AI prompts directly inside the keyboard toolbar.
- Optional **Google Drive Backup & Restore** (`ai-keyboard-backup.json`) for themes, preferences, custom tones, and learned personal words.

### 2. Multi-Dictionary & 18 Selectable Languages
- **Built-in 100k+ English dictionary + bigram predictions offline.**
- **18 selectable & downloadable offline 40k FrequencyWords packs** directly in **Settings -> Typing -> Languages & Dictionaries** (plus an in-keyboard Language Switcher & Globe key):
  - 🇺🇸 English (`QWERTY`)
  - 🇲🇾 Bahasa Melayu (`QWERTY`)
  - 🇮🇩 Bahasa Indonesia (`QWERTY`)
  - 🇪🇸 Español (`QWERTY`)
  - 🇫🇷 Français (`AZERTY`)
  - 🇩🇪 Deutsch (`QWERTZ`)
  - 🇵🇹 Português (`QWERTY`)
  - 🇮🇹 Italiano (`QWERTY`)
  - 🇳🇱 Nederlands (`QWERTY`)
  - 🇹🇷 Türkçe (`QWERTY`)
  - 🇻🇳 Tiếng Việt (`QWERTY`)
  - 🇵🇭 Filipino (`QWERTY`)
  - 🇸🇦 العربية (`Arabic script`)
  - 🇷🇺 Русский (`Cyrillic script`)
  - 🇨🇳 中文 Pinyin (`QWERTY`)
  - 🇯🇵 日本語 (`QWERTY`)
  - 🇰🇷 한국어 (`QWERTY`)
  - 🇮🇳 हिन्दी (`QWERTY`)
- **Bilingual Suggestions**: Type across enabled languages without manually switching every sentence, plus **Update Downloaded Packs** in one tap.

### 3. Complete Emoji, Kaomoji & Emoji Art Studio + Fancy Fonts
- Full categorized Emoji picker (Smileys, Gestures, Hearts, Animals, Food, Travel, Activities, Objects, Symbols, and **150+ Country Flags**), built-in **Kaomoji** expressions, and **Emoji Art** templates.
- **14 Live Fancy Font Styles** (`Normal`, `𝐁𝐨𝐥𝐝`, `𝐼𝑡𝑎𝑙𝑖𝑐`, `𝓢𝓬𝓻𝓲𝓹𝓽`, `𝔉𝔯𝔞𝔨𝔱𝔲𝔯`, `𝔻𝕠𝕦𝕓𝕝𝕖`, `𝙼𝚘𝚗𝚘`, `Ｆｕｌｌｗｉｄｔｈ`, `Ⓑⓤⓑⓑⓛⓔ`, `🅢🅠🅤🅐🅡🅔`, `Sᴍᴀʟʟ Cᴀᴘs`, `uʍop ǝpısdn`, and more) transformed on-device as you type.

### 4. Gboard + iOS Styling, Floating Mode, 150% Resize & 28 Quick Settings
- **19 Themes**: Gboard Material You Dynamic (`Android 12+`), Google Light/Dark, **iOS Light / iOS Dark**, OLED Pitch Black, Pastel, Accent, and Neon themes with optional key borders & key preview popups.
- **Floating Keyboard & 75%–150% Manual Resize**: Drag floating position smoothly anywhere on screen or scale keyboard height up to `150%`.
- **28-Tile Quick Settings Grid**: One-handed mode (Left/Right/Off), Split fold layout, Number row, Key borders, Key popup, Auto-caps, Auto-correct, Double-space period, Next-word prediction, Glide/Swipe typing, Backspace swipe word delete, Bilingual mode, Haptics, Sound, Incognito mode, Voice typing, Text Editing D-pad, Clipboard history, Personal dictionary, and more.

### 5. Automatic GitHub Release Popup Updater
- Automatically checks [`mirzaarsyad74-cmyk/ai-keyboard` Releases](https://github.com/mirzaarsyad74-cmyk/ai-keyboard/releases) when opening the **Ai Keyboard** companion app.
- Shows a popup dialog with release notes, downloads the latest `.apk` with live progress, and opens Android's package installer directly.

---

## Installation

1. Download the latest `Ai-Keyboard-v*.apk` from [**GitHub Releases**](https://github.com/mirzaarsyad74-cmyk/ai-keyboard/releases).
2. Install the APK on Android 11+ (`minSdk 30`).
3. Open **Ai Keyboard** -> tap **Enable in System Settings** -> **Select Ai Keyboard**.
4. *(Optional)* Paste your **Google AI Studio Gemini API Key** to enable AI rewrite, grammar fix, and translate tools.
5. *(Optional)* Go to **Typing -> Languages & Dictionaries** to enable & download extra offline language packs.

---

## Building Locally

### Requirements
- JDK 17+
- Android SDK (compileSdk 36, minSdk 30, targetSdk 36)

### Run Tests, Lint & Build APK
```bash
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Tech Stack
- **Language:** Kotlin 2.x, Coroutines & Flows
- **UI:** Jetpack Compose (Companion Settings App) + Custom Canvas/Views (`ImeInsetsHost`, `KeyboardGridView`, `KeyView`, `EmojiPickerPanel`, `FancyFontPanel`, `QuickSettingsPanel`)
- **Architecture:** MVI (`KeyboardState`, `KeyboardAction`, `KeyboardViewModel`)
- **Storage & Networking:** Room, DataStore Preferences, EncryptedSharedPreferences, Ktor Client (OkHttp), Kotlinx Serialization
- **Testing:** JUnit 4, Robolectric 4.x, Jetpack Compose UI Testing
