<div align="center">

# Relax Translator

[简体中文](README.md) · **English**

**An Android translator that explains why a word fits.**

Translate a sentence or a screenshot with your preferred language model. See the translation first, then read examples, pronunciation and usage notes as they arrive.

[**Download the APK**](https://github.com/dhc316/relax-translator/releases/latest) · [Quick start](#quick-start) · [Build](#build) · [Handoff (中文)](docs/HANDOFF.md)

Android 8.0+ · Kotlin · Jetpack Compose · 简体中文 / English / 日本語 · [CC BY-NC-SA 4.0](LICENSE)

</div>

| Swipe between presets | Read the result first | Japanese interface |
| :---: | :---: | :---: |
| <img src="docs/assets/screenshots/home-en.png" width="260" alt="Home screen in English with a stacked input card"> | <img src="docs/assets/screenshots/detail-en.png" width="260" alt="Japanese translation with kana and romanization"> | <img src="docs/assets/screenshots/detail-ja.png" width="260" alt="Translation detail in Japanese"> |

## One sentence, different choices

“这份工作很适合你。” → **This job is a good fit for you.**

Why not *suitable* or *appropriate*? “A good fit” describes the match between a person and a role. “Suitable” focuses on meeting requirements. “Appropriate” asks whether something fits a particular occasion. Try **Compare words** in the offline demo to see the difference.

- **Quick or detailed.** Turn Extras off for a single translation request. Or choose any of seven sections: pronunciation, word choices, grammar, corrections, background, tone and alternatives.
- **Learn how it sounds.** Listen to either text, even with Extras off. Japanese readings include kana and rōmaji when the model supplies them. Adjust speech rate and choose installed Chinese, English and Japanese voices.
- **Keep contexts separate.** Swipe between preset cards. Each keeps its own draft, translation history, target, model, instructions and extras. Limit the context you send by time, count or both.
- **Use your model.** Configure a Chat Completions-compatible endpoint. Select a photo with a vision-capable model. Streaming and reasoning effort are configurable per model, including DeepSeek controls.
- **Keep what arrived.** A dropped connection or cancellation retains completed sections once a translation has been received.

## Quick start

1. Install the APK from [Releases](https://github.com/dhc316/relax-translator/releases/latest). Use the built-in examples to try the interface without an API key. The demo is not a general-purpose offline translation model.
2. In **Menu → Settings → App language**, choose System, 简体中文, English or 日本語. This affects the interface and new explanations, not your translation target or existing history.
3. Select **Add translation model**. Enter a display name, HTTPS base URL (typically ending in `/v1`), model ID and your provider’s API key. Test and save. Enable image input only for compatible models.
4. Choose a target at the bottom left. Set **Extras** and **Context** separately, type or attach a photo and tap the arrow. Tap a previous result to edit and translate again.

| Language and speech | Voice settings |
| :---: | :---: |
| <img src="docs/assets/screenshots/settings-ja.png" width="280" alt="Settings in Japanese"> | <img src="docs/assets/screenshots/voices.png" width="280" alt="Speech speed and system voice choices"> |

Voice availability, playback and pronunciation depend on the device’s text-to-speech engine. The picker lists voices reported as installed and offline-capable. If none match, playback tries the system language voice, which may use a network service. Check the engine’s privacy settings before playing sensitive content.

## Requests and privacy

Presets, drafts, photos and history are kept in the app’s private storage. API keys are encrypted using Android Keystore. Exported history excludes API keys, but includes translation text and request context. Treat it as private.

With extras selected, two requests run in parallel: a fast translation and a structured translation with the selected extras. Both include the current input and any enabled context. They may both incur provider charges. Only one record is saved. Disable Extras or deselect every section for one request. Streaming reduces the wait for completed fields, not the time before a model starts answering.

If a provider rejects an optional parameter, use **Default** reasoning and disable streaming or JSON mode as needed. A successful connection test checks the quick translation path, not all model capabilities.

## Build

Open `android/` in Android Studio with Android SDK 35 and JDK 17+ (tested with 21). On Windows, with Python and PowerShell 7:

```powershell
./tools/setup-sdk.ps1
./build.ps1 -Tasks @('assembleDebug','testDebugUnitTest','lintDebug')
```

Tools live in `.local/`. Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk`. The official signing key is not included. A local debug build cannot update the official APK in place. For the 1.3.1 validation details see [the report](artifacts/v1.3.1/verification.json).

## License

This project is licensed under **[CC BY-NC-SA 4.0 (Attribution-NonCommercial-ShareAlike 4.0 International)](LICENSE)**:

- **Free to use**: Free to download, study, modify and share for non-commercial purposes.
- **Non-Commercial**: Commercial use is prohibited without prior written permission from the author.
- **Attribution**: You must credit the original author and link back to `https://github.com/dhc316/relax-translator`.
- **ShareAlike**: Any modified or derivative work distributed publicly must remain open source under the same CC BY-NC-SA 4.0 license.
