# Lisa AI (Moon Companion + Jarvis Assistant)

Advanced modular Android AI assistant built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **Android Keystore**, **WorkManager**, **Android Speech Recognition & Text-to-Speech**, **AccessibilityService**, and **Google Gemini REST API**.

## Modular Architecture

```
LisaAI/
├── app/                   # Jetpack Compose UI, Animated Avatar, Navigation, ViewModel, WorkManager Workers
├── core/common/           # Pure Kotlin domain models, multilingual IntentClassifier, safe CalculatorEngine
├── core/security/         # Android Keystore AES-256-GCM cipher, PBKDF2 PinHasher, DataStore SettingsRepository
├── core/database/         # Room DB (chat, memory, notes, reminders, tasks, background jobs, custom commands)
├── core/network/          # GeminiApiClient (REST + vision + model discovery + ping test) & Open-Meteo WeatherApiClient
├── core/ai/               # PersonalityPromptEngine & LisaBrain orchestrator
├── core/voice/            # LisaSpeechManager (SpeechRecognizer + TTS, HI/EN/OR, female voice selector)
└── core/accessibility/    # User-authorized LisaAccessibilityService & PhoneController (intents, media, volume)
```

## Key Features Implemented

- **3 AI Personalities**: **Moon Girlfriend** (sweet, romantic, HI/EN/OR), **Moon Assistant** (productivity, coding, notes, reminders), **Moon Jarvis** (voice phone control & authorized screen reading). Supports **both manual and automatic context switching**.
- **Google Gemini Settings**: Encrypted API key storage (Android Keystore AES-256-GCM — zero hardcoded keys), connection test with latency readout, live model listing/selection, temperature, max tokens, and custom system prompts.
- **Voice Assistant**: Real `SpeechRecognizer` + `TextToSpeech`, continuous conversation toggle, voice interruption, RMS-reactive animated avatar, Hindi/English/Odia selection, installed female voice picker, speed/pitch controls.
- **Phone Control & Screen Reading**: App launcher (installed apps), YouTube & YouTube Music search, media play/pause/next/prev, volume slider, Home/Back/Recents, scroll up/down, tap element by label, read visible screen elements — strictly via official APIs and user-authorized `AccessibilityService`.
- **16 Real AI Tools**: Coding Studio (copy/share, never auto-executes on phone), YouTube & Music, Jarvis Controller, Background AI Tasks (`WorkManager`), Notes, Reminders (scheduled notifications), Daily Tasks, Translator, Safe Scientific Calculator, Document/PDF Reader, Live Weather (`Open-Meteo`), Web Search & URLs, WhatsApp & Email Drafts (always require user approval), Calendar Event Creator, Custom Voice Commands, AI Creator Studio.
- **Memory Manager**: Persistent Room storage with search, add/edit/delete, permission toggle, clear-all confirmation, and JSON backup export/import.
- **Voice Guardian**: Salted PBKDF2-SHA256 PIN fallback + configurable security levels (`STANDARD`, `STRICT`, `PARANOID`).

## Build Requirements

- **JDK**: 17 or 21
- **Gradle**: 8.8+
- **Android SDK**: `compileSdk 35`, `minSdk 26`, `targetSdk 35`, `build-tools 35.0.0`

## Build Commands

```bash
# Run unit tests + build debug APK
gradle testDebugUnitTest assembleDebug

# Debug APK output path
app/build/outputs/apk/debug/app-debug.apk
```

## Termux Setup Notes

Run `bash build-scripts/termux-setup.sh` for Termux package installation guidance. On ARM64 Termux, add the Termux `aapt2` override to `gradle.properties`:

```properties
android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2
```

## Security Notes

- API keys are never hardcoded in source code; locally they are encrypted via `AndroidKeyStore`.
- For public distribution, place a backend proxy in front of the Gemini API instead of distributing personal API keys inside client APKs.
- Android's built-in `SpeechRecognizer` does not perform biometric voiceprint authentication, so Voice Guardian enforces manual PIN verification for sensitive actions.
