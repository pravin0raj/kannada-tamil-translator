# Implementation Plan

## Confirmed product decisions

- Distribution: directly installable Android APK.
- Conversation history: local device storage only.
- Version 1 interaction: push-to-talk, with separate Tamil and Kannada microphone actions.
- Version 2: automatic conversation mode, after Version 1 is stable.
- UI: modern premium dark-first design.
- Development: native Kotlin + Jetpack Compose.
- Build: GitHub Actions; user should not need a local computer.
- Translation: online only. Do not download or maintain offline translation models.

## Proposed architecture

### Android app
- Kotlin + Jetpack Compose for screens and interaction.
- ViewModel + Kotlin coroutines for UI state and asynchronous work.
- Android SpeechRecognizer behind a speech-recognition interface for the initial online speech-input implementation, subject to target-device language support.
- Google Cloud Translation Basic (Neural Machine Translation) for online Tamil ↔ Kannada text translation.
- A small server-side proxy (for example, a Cloudflare Worker) to hold the translation API credential outside the APK, apply request limits, and avoid embedding a reusable secret in the app.
- Android TextToSpeech behind a speech-output interface.
- Room database for local conversation history.
- DataStore for lightweight preferences such as speech rate and selected mode.

### Version 1 conversation pipeline

Tamil speaker:
1. User taps the Tamil microphone.
2. Request RECORD_AUDIO permission if not already granted.
3. Recognize Tamil speech and show the recognized Tamil text.
4. Send the text over HTTPS to the translation proxy.
5. Proxy calls the online translation API for Kannada.
6. Show Kannada translation.
7. Speak Kannada using Android TextToSpeech when a Kannada voice is available.

Kannada speaker:
1. User taps the Kannada microphone.
2. Recognize Kannada speech and show the recognized Kannada text.
3. Send the text over HTTPS to the translation proxy.
4. Proxy calls the online translation API for Tamil.
5. Show Tamil translation.
6. Speak Tamil using Android TextToSpeech when a Tamil voice is available.

The app must expose listening, translating, speaking, success, and error states. Recognition must stop before translated speech playback to avoid feedback. The app must clearly show that internet is required for speech recognition (when using a network-backed recognizer) and translation.

## Implementation phases and acceptance criteria

### Phase 0 — Repository and build foundation
- Create Android Gradle project and package structure.
- Add GitHub Actions workflow to build a debug APK.
- Confirm APK artifact can be downloaded.
- Keep signing secrets and API credentials out of the repository.

Exit criteria: a clean GitHub Actions build produces an installable debug APK.

### Phase 1 — Premium UI shell
- Build Conversation, History, and Settings screens.
- Add premium dark theme, typography, language cards, microphone controls, and status indicators.
- Add responsive layouts and accessible touch targets.
- Show an online-required status and useful offline/network error state.

Exit criteria: screens run on the target phone with no clipping of Tamil or Kannada text.

### Phase 2 — Online speech recognition
- Implement Tamil and Kannada recognition separately.
- Add permission, unavailable-language, network, timeout, and no-speech handling.
- Verify both language codes and recognition behavior on the Nothing Phone 3.
- Do not claim that recognition is guaranteed by Android; recognition availability depends on the installed speech service/provider.

Exit criteria: both languages can be recognized reliably online on the target device. If Android SpeechRecognizer does not reliably support either language, evaluate a cloud Speech-to-Text provider and its pricing before integrating it.

### Phase 3 — Online translation
- Integrate Google Cloud Translation Basic (NMT) through a server-side proxy.
- Translate Tamil → Kannada and Kannada → Tamil.
- Add request timeout, retry policy, rate limiting, usage monitoring, and clear network/API error messages.
- Test casual phrases and common Bengaluru travel/shop conversations.
- No offline translation model, cache-based offline translation, or offline translation promise.

Exit criteria: both directions translate successfully with internet access; loss of connectivity produces a clear retry message.

### Phase 4 — Text-to-speech
- Initialize Android TextToSpeech.
- Check Tamil and Kannada voice availability.
- Add replay, stop, and speech-rate controls.
- Provide readable text if a voice is unavailable.
- TTS may use installed system voice data; this is not offline translation.

Exit criteria: each direction can speak the translated text when a compatible voice exists.

### Phase 5 — Local conversation history
- Store text turns locally using Room.
- Save source language, source text, translated text, and timestamp.
- Add history list, conversation detail, delete-one, and clear-all.
- Do not store audio recordings or upload conversation history.

Exit criteria: history survives app restart and remains on-device.

### Phase 6 — Reliability and accessibility
- Test noisy environments, accents, interruptions, screen rotation, app backgrounding, network loss, and low storage.
- Add TalkBack labels, large controls, and clear error recovery.
- Measure battery use and avoid unnecessary continuous microphone use.

Exit criteria: no crashes in the agreed test scenarios; clear recovery for expected failures.

### Phase 7 — Release APK
- Configure release signing through GitHub Actions secrets.
- Produce a signed APK for direct installation.
- Document installation and update steps.
- Keep the signing key securely backed up by the owner.

Exit criteria: signed APK installs and updates on the target device.

### Phase 8 — Automatic conversation mode (Version 2)
- Add one-tap session start and stop.
- Implement alternating turn capture and language selection.
- Suppress recognition while TTS is speaking.
- Add timeout, manual turn override, and echo/feedback safeguards.
- Keep online-only translation and make network state visible.

Exit criteria: stable turn-taking in realistic face-to-face tests.

## Known limitations and mitigations

- Online speech recognition depends on the installed Android speech provider and its supported languages. We must test Tamil and Kannada on the target phone. If unsupported or unreliable, a cloud Speech-to-Text service may be needed and can incur charges.
- Online translation requires an internet connection and a configured translation service. Google Cloud Translation Basic currently lists the first 500,000 characters per month as free; usage above that is currently listed at US$20 per million characters. Pricing can change and billing setup may be required. Check current pricing before enabling production usage.
- The translation API credential must not be embedded as a secret in the APK. Use a small server-side proxy with a secret, rate limits, and usage monitoring. That proxy may have its own free-tier limits or costs.
- Tamil ↔ Kannada translation quality must be tested with everyday spoken phrases, names, local terms, and respectful forms. Machine translation is not guaranteed to be perfect.
- TTS voice availability and quality depend on installed Android TTS engines and voice data. Always check language availability.
- One phone cannot reliably listen continuously while speaking through its own loudspeaker without echo handling. Version 1 therefore uses explicit push-to-talk turns.
- No internet means no speech/translation service where the selected recognizer and translation API require network access. Show a clear offline/network-unavailable message; do not imply offline translation.
- Direct APK distribution requires allowing installation from the source app/browser and may show Android's standard install warnings. Users should install only APKs built from this trusted repository.
- A release APK must be signed. Keep the private signing key and passwords out of GitHub source files; use repository secrets and a secure backup.

## Cost target

Keep recurring costs as close to zero as possible, but online services are not guaranteed to remain free:
- Google Cloud Translation Basic currently includes 500,000 characters per month free; above that, listed NMT pricing is US$20 per million characters.
- Android SpeechRecognizer may use the device's speech service without a separate app API bill, but language support and provider behavior vary. Cloud Speech-to-Text is a possible paid fallback; current Google Cloud pricing lists 60 minutes per month free for standard recognition, then charges apply.
- The server-side proxy may fit within a free tier, subject to its current limits.
- Local Room database; no cloud history, login, or account.
- GitHub Actions public-repository build workflow.

Internet/data usage is required for online recognition (if network-backed), translation, and APK downloads. Monitor cloud usage and set budget alerts/quotas where supported. A budget alert is not necessarily a hard spending cap.

## Device validation checklist

Run on the user's Nothing Phone 3 / Android 17:
- Tamil speech recognition online.
- Kannada speech recognition online.
- Tamil TTS and Kannada TTS availability.
- Online translation in both directions.
- Translation and recognition error behavior when network is disabled.
- Microphone permission denied/granted.
- Text clipping and font rendering.
- APK install, launch, update, and local history persistence.
- Verify no offline translation model is downloaded or used.
