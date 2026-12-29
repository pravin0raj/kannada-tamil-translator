# Implementation Plan

## Confirmed product decisions

- Distribution: directly installable Android APK.
- Conversation history: local device storage only.
- Version 1 interaction: push-to-talk, with separate Tamil and Kannada microphone actions.
- Version 2: automatic conversation mode, after Version 1 is stable.
- UI: modern premium dark-first design.
- Development: native Kotlin + Jetpack Compose.
- Build: GitHub Actions; user should not need a local computer.

## Proposed architecture

### Android app
- Kotlin + Jetpack Compose for screens and interaction.
- ViewModel + Kotlin coroutines for UI state and asynchronous work.
- Android SpeechRecognizer behind a speech-recognition interface.
- ML Kit on-device Translation behind a translation interface.
- Android TextToSpeech behind a speech-output interface.
- Room database for local conversation history.
- DataStore for lightweight preferences such as speech rate and selected mode.

### Version 1 conversation pipeline

Tamil speaker:
1. User taps the Tamil microphone.
2. Request RECORD_AUDIO permission if not already granted.
3. Recognize Tamil speech and show the recognized Tamil text.
4. Translate Tamil to Kannada.
5. Show Kannada translation.
6. Speak Kannada using Android TextToSpeech when a Kannada voice is available.

Kannada speaker:
1. User taps the Kannada microphone.
2. Recognize Kannada speech and show the recognized Kannada text.
3. Translate Kannada to Tamil.
4. Show Tamil translation.
5. Speak Tamil using Android TextToSpeech when a Tamil voice is available.

The app must expose listening, translating, speaking, success, and error states. Recognition must stop before translated speech playback to avoid feedback.

## Implementation phases and acceptance criteria

### Phase 0 — Repository and build foundation
- Create Android Gradle project and package structure.
- Add GitHub Actions workflow to build a debug APK.
- Confirm APK artifact can be downloaded.
- Keep signing secrets out of the repository.

Exit criteria: a clean GitHub Actions build produces an installable debug APK.

### Phase 1 — Premium UI shell
- Build Conversation, History, and Settings screens.
- Add premium dark theme, typography, language cards, microphone controls, and status indicators.
- Add responsive layouts and accessible touch targets.

Exit criteria: screens run on the target phone with no clipping of Tamil or Kannada text.

### Phase 2 — Speech recognition
- Implement Tamil and Kannada recognition separately.
- Add permission, unavailable-language, network, timeout, and no-speech handling.
- Detect on-device recognition support where Android APIs allow it.
- Never claim offline recognition unless it is verified.

Exit criteria: both languages can be recognized on the target device in the supported operating conditions.

### Phase 3 — Translation
- Integrate ML Kit translation for Tamil ↔ Kannada.
- Download required language models on demand with visible progress.
- Handle first-use network requirements, model-not-ready, and translation failures.
- Test casual phrases and common Bengaluru travel/shop conversations.

Exit criteria: both directions translate successfully after model setup, including airplane-mode tests.

### Phase 4 — Text-to-speech
- Initialize Android TextToSpeech.
- Check Tamil and Kannada voice availability.
- Add replay, stop, and speech-rate controls.
- Provide readable text if a voice is unavailable.

Exit criteria: each direction can speak the translated text when a compatible voice exists.

### Phase 5 — Local conversation history
- Store text turns locally using Room.
- Save source language, source text, translated text, and timestamp.
- Add history list, conversation detail, delete-one, and clear-all.
- Do not store audio recordings or upload conversation text.

Exit criteria: history survives app restart and remains on-device.

### Phase 6 — Reliability and accessibility
- Test noisy environments, accents, interruptions, screen rotation, app backgrounding, low network, and low storage.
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

Exit criteria: stable turn-taking in realistic face-to-face tests.

## Known limitations and mitigations

- Android speech recognition may use a remote service. Offline availability and supported languages depend on the installed recognition provider and device configuration.
- ML Kit translation models work on-device after download, but first-time model acquisition needs connectivity. Tamil-to-Kannada quality must be tested; translation may use an English intermediate representation.
- TTS voice availability and quality depend on installed Android TTS engines and voice data. Always check language availability.
- One phone cannot reliably listen continuously while speaking through its own loudspeaker without echo handling. Version 1 therefore uses explicit push-to-talk turns.
- Direct APK distribution requires allowing installation from the source app/browser and may show Android's standard install warnings. Users should install only APKs built from this trusted repository.
- A release APK must be signed. Keep the private signing key and passwords out of GitHub source files; use repository secrets and a secure backup.

## Cost target

Target ₹0 recurring service cost:
- No backend or user account in Version 1.
- On-device translation.
- Android speech recognition and TTS where available.
- Local Room database.
- GitHub Actions public-repository build workflow.

Internet/data usage may still be required for speech-recognition providers, first-time model downloads, and downloading APK artifacts. Paid cloud speech/translation is an optional future fallback, not a Version 1 dependency.

## Device validation checklist

Run on the user's Nothing Phone 3 / Android 17:
- Tamil speech recognition online and offline.
- Kannada speech recognition online and offline.
- Tamil TTS and Kannada TTS availability.
- ML Kit model download and offline translation in both directions.
- Microphone permission denied/granted.
- Airplane mode after model downloads.
- Text clipping and font rendering.
- APK install, launch, update, and local history persistence.
