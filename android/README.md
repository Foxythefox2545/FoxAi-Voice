# FoxAI Voice — Android

First Android preview for the FoxAI Voice assistant.

## Current preview

- Native Kotlin Android app (no large UI framework)
- Siri-inspired cyan/blue/violet glowing orb
- Tap-to-talk using the Android speech recognition service
- Spoken responses using Android Text-to-Speech
- Text input
- Optional HTTPS backend URL field
- Minimum Android version: 6.0 (API 23)
- Target SDK: 35

## Build

Open the `android/` directory in Android Studio, or build with Gradle 8.9 and JDK 17:

```bash
gradle assembleDebug
```

APK output:

`android/app/build/outputs/apk/debug/app-debug.apk`

## AI backend contract

The app sends a POST request to the configured HTTPS endpoint:

```json
{ "message": "Hello FoxAI" }
```

The endpoint should return:

```json
{ "reply": "Hello! How can I help?" }
```

Keep the OpenAI API key on the server. Never put it in this Android app.

## Current limitations

This is an early installable UI/voice preview, not a finished Bixby/Siri replacement. If no backend URL is configured, the app demonstrates speech recognition and text-to-speech but does not generate an AI answer. Always-listening wake-word activation and system-wide controls are not included yet.
