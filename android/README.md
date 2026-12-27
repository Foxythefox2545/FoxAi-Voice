# FoxAI Voice — Android

FoxAI Voice is a native Android voice assistant with an on-device AI mode.

## Offline AI

The Android app integrates Google's LiteRT-LM runtime and runs compatible `.litertlm` model files locally. Once a model is downloaded and imported, text generation runs on the phone and does not send prompts to an AI API.

- Local model inference using the CPU backend
- Import compatible `.litertlm` files from device storage
- Switch between imported local models
- Model weights are stored in the app's private storage
- Speech input and spoken replies
- No model weights are bundled in the APK

## Starter models

The app links to these LiteRT-LM model repositories:

- **Gemma 3 270M IT** — around 304 MB; recommended starting point for lower-memory phones. Download `gemma3-270m-it-q8.litertlm`.
  https://huggingface.co/litert-community/gemma-3-270m-it/tree/main
- **Gemma 3 1B IT** — around 584 MB; more capable but heavier. Download `gemma3-1b-it-int4.litertlm`.
  https://huggingface.co/litert-community/Gemma3-1B-IT/tree/main

Some model pages require a Hugging Face login and acceptance of the model licence. Download the `.litertlm` file in the browser, then choose **Import .litertlm model** in FoxAI. The app does not collect or store a Hugging Face token.

For a 4 GB RAM phone, start with Gemma 3 270M. Larger models may be slow or may not fit comfortably in available memory. Actual performance depends on the chipset, free RAM, and thermals.

## Offline limitations

- The initial model download requires internet; inference is offline after import.
- Android speech recognition availability and language support depend on the speech service installed on the device. Some speech-to-text services may still use the network.
- Text-to-speech uses the installed Android TTS voice.
- FoxAI is the assistant app and personality running open-weight models; it is not a foundation model trained from scratch by this project.
- Model weights are not included in the APK, keeping the installation small.

## Build

Open the `android/` directory in Android Studio, or build with Gradle 8.9 and JDK 17:

```bash
gradle assembleDebug
```

APK output: `android/app/build/outputs/apk/debug/app-debug.apk`

## System assistant / Side key

This preview opens as a standalone assistant app. Making it the assistant launched by holding Samsung's Side button still requires Android's assistant-role / VoiceInteractionService integration and support from the installed One UI version. The app does not silently remap the hardware key.
