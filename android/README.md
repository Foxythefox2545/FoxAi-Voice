# FoxAI Voice — Android

FoxAI Voice is a native Android voice-assistant app with its own launcher icon and a dedicated assistant screen inspired by the interaction patterns of Siri and Bixby.

## Included in this preview

- Native Kotlin Android app (no large UI framework)
- Custom FoxAI launcher icon
- Full-screen assistant-style interface
- Animated cyan / blue / violet voice orb
- Tap the orb or microphone to start speech recognition
- Text conversations and spoken replies using Android Text-to-Speech
- Optional HTTPS AI backend connection, saved on the device
- Minimum Android version: 6.0 (API 23)

## AI connection

This app is the Android client. To generate actual AI answers, connect it to a secure FoxAI backend URL. It sends:

```json
{ "message": "Hello FoxAI" }
```

The server should return:

```json
{ "reply": "Hello! How can I help?" }
```

Keep model-provider API keys on the server. Do not put secret keys in the APK. Without a configured backend, the app can capture speech and speak a setup message, but it does not pretend to generate AI answers.

## Side-button / system assistant note

This preview opens as a standalone assistant app. Making it the assistant launched by holding Samsung's Side button requires Android's assistant-role integration and support from the installed One UI version. The app cannot silently remap the hardware key. On supported Samsung devices, check **Settings → Advanced features → Side button → Press and hold → Digital assistant** after a compatible default assistant has been configured. This preview does not yet register as a full Android VoiceInteractionService, so the Side button integration is not claimed as complete.

## Build

Open the `android/` directory in Android Studio, or build with Gradle 8.9 and JDK 17:

```bash
gradle assembleDebug
```

APK output:

`android/app/build/outputs/apk/debug/app-debug.apk`
