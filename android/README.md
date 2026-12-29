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

## FoxAI Model Extensions (.fap)

FoxAI supports its own `.fap` extension package format. A FAP file is a small ZIP container renamed to `.fap`, containing a `manifest.json` with:

- `format`: `foxai-fap`
- `version`: `1`
- `id`, `name`, and `description`
- `systemPrompt`: instructions/personality applied to the currently selected local AI model

Import a `.fap` file with **Import .fap extension**, then choose it in the extension picker. Switching extensions reloads the selected local model with the new instructions. Choosing **Default FoxAI** restores the standard assistant instructions.

FAP packs are lightweight assistant profiles, not neural-network weight files. They do not replace the required `.litertlm` model and do not create new foundation models. The included starter pack examples are designed to work with any compatible local model. FAP packages are validated before use; the current reader accepts a ZIP package up to 2 MB and a manifest up to 64 KB.

## Starter models

The app links to these LiteRT-LM model repositories:

- **Gemma 3 270M IT** — around 304 MB; recommended starting point for lower-memory phones. Download `gemma3-270m-it-q8.litertlm`.
  https://huggingface.co/litert-community/gemma-3-270m-it/tree/main
- **Gemma 3 1B IT** — around 584 MB; more capable but heavier. Download `gemma3-1b-it-int4.litertlm`.
  https://huggingface.co/litert-community/Gemma3-1B-IT/tree/main

Some model pages require a Hugging Face login and acceptance of the model licence. Download the `.litertlm` file in the browser, then choose **Import .litertlm model** in FoxAI. You can optionally add a FAP extension to change FoxAI's assistant role and response style. The app does not collect or store a Hugging Face token.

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


## Model Hub, Model Maker and daily credits

The Android app includes **FoxAI Model Hub**:

- Searches the public Hugging Face model catalogue over HTTPS and lists repositories that expose `.litertlm` files.
- Shows available model files and their reported sizes, then downloads them into the app's private model folder.
- Opens the original repository when a download is gated or the host returns HTTP 403. FoxAI does not ask for or store your Hugging Face password or access token.
- Also links to Google's official LiteRT model recipes: https://github.com/google-ai-edge/litert-samples/tree/main/models

The **Model Maker** creates custom `.fap` assistant profiles (name, description and system instructions). These are reusable assistant configurations, not newly trained neural-network weights.

### Daily credits

- Each installation has a local allowance of 100 demo credits per device-local calendar day.
- Small models (under 600 MB): 1 credit per generated reply.
- Models from 600 MB to under 1 GB: 3 credits per reply.
- Models of 1 GB or larger: 5 credits per reply.
- Cloud-backend replies: 2 credits per reply.
- Credits reset automatically when the device-local date changes.
- Credits are an app-side usage counter only; they are not money, do not purchase model access, and are not issued by model hosts.

The catalogue needs internet access. Once a compatible model is downloaded and loaded, local text generation works without an AI API. A listed model is not guaranteed to run well on every device; check model size and hardware compatibility before downloading.


## FoxAI-hosted LiteRT-LM model

FoxAI includes a GitHub Actions conversion workflow at `.github/workflows/build-litertlm.yml`. It converts Google's `google/gemma-3-270m-it` checkpoint into a real `.litertlm` bundle, checks that the output exists and is below the app's 1.5 GB download limit, calculates a SHA-256 checksum, and publishes the bundle as a GitHub Release asset.

### First-time setup and conversion

1. In the repository's **Settings → Secrets and variables → Actions**, add a repository secret named `HF_TOKEN` containing a Hugging Face read token. Gemma may require accepting Google's model terms on its source page while signed in.
2. Open **Actions → Convert and publish FoxAI LiteRT-LM model**.
3. Choose **Run workflow** and wait for the conversion and release upload to finish.
4. Open FoxAI Model Hub and tap **Browse FoxAI hosted models**. The app reads the latest public GitHub Release and downloads its `.litertlm` asset directly into private app storage.

The workflow does not commit large model weights into Git history. It publishes only after conversion succeeds and a non-empty output file passes the size check. The model remains subject to Google's Gemma terms and licence. The first conversion is not automatic because it requires the repository secret and may consume substantial build time.
