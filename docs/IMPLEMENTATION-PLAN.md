# Implementation Plan

## Confirmed product decisions

- Distribution: directly installable Android APK.
- Conversation history: local device storage only.
- Version 1 interaction: push-to-talk, with separate Tamil and Kannada microphone actions.
- Version 2: automatic conversation mode, after Version 1 is stable.
- UI: modern premium dark-first design.
- Development: native Kotlin + Jetpack Compose.
- Build: GitHub Actions; user should not need a local computer.
- Translation: evaluate online and offline options before choosing the production default. The app architecture must support either provider without changing conversation UI or history.

## Proposed architecture

### Android app
- Kotlin + Jetpack Compose for screens and interaction.
- ViewModel + Kotlin coroutines for UI state and asynchronous work.
- Android SpeechRecognizer behind a speech-recognition interface for the initial speech-input implementation, subject to target-device language support.
- A TranslationProvider interface with interchangeable online and offline implementations.
- Candidate online provider: Google Cloud Translation Basic (NMT), called through a small server-side proxy so API credentials are not embedded in the APK.
- Candidate offline provider: Google ML Kit on-device Translation, subject to Tamil ↔ Kannada model availability, download size, quality, and device testing.
- Android TextToSpeech behind a speech-output interface.
- Room database for local conversation history.
- DataStore for lightweight preferences such as speech rate and selected translation mode/provider.

### Version 1 conversation pipeline

Tamil speaker:
1. User taps the Tamil microphone.
2. Request RECORD_AUDIO permission if not already granted.
3. Recognize Tamil speech and show the recognized Tamil text.
4. Pass the text to the selected TranslationProvider for Kannada.
5. Show Kannada translation.
6. Speak Kannada using Android TextToSpeech when a Kannada voice is available.

Kannada speaker:
1. User taps the Kannada microphone.
2. Recognize Kannada speech and show the recognized Kannada text.
3. Pass the text to the selected TranslationProvider for Tamil.
4. Show Tamil translation.
5. Speak Tamil using Android TextToSpeech when a Tamil voice is available.

The app must expose listening, translating, speaking, success, and error states. Recognition must stop before translated speech playback to avoid feedback.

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
- Show translation-provider/network status and useful error states.

Exit criteria: screens run on the target phone with no clipping of Tamil or Kannada text.

### Phase 2 — Speech recognition
- Implement Tamil and Kannada recognition separately.
- Add permission, unavailable-language, network, timeout, and no-speech handling.
- Verify both language codes and recognition behavior on the Nothing Phone 3.
- If Android SpeechRecognizer does not reliably support either language, evaluate a cloud Speech-to-Text provider and its pricing.

Exit criteria: both languages can be recognized reliably in the supported operating conditions.

### Phase 3 — Translation provider evaluation and integration
- Compare online translation cost, quotas, latency, privacy, and Tamil ↔ Kannada quality.
- Check offline model availability, download size, licensing, device requirements, and quality.
- Test both options with the same set of everyday Bengaluru travel/shop phrases, names, numbers, and respectful forms.
- Implement the chosen provider behind TranslationProvider; keep the alternate implementation possible.
- If both providers are practical, allow a Settings choice and clearly indicate when internet is required.
- Handle timeout, retry, model-not-ready, network, and provider errors.

Exit criteria: provider decision is documented with real test results; both translation directions work using the selected provider(s).

### Phase 4 — Text-to-speech
- Initialize Android TextToSpeech.
- Check Tamil and Kannada voice availability.
- Add replay, stop, and speech-rate controls.
- Provide readable text if a voice is unavailable.

Exit criteria: each direction can speak the translated text when a compatible voice exists.

### Phase 5 — Local conversation history
- Store text turns locally using Room.
- Save source language, source text, translated text, provider/mode, and timestamp.
- Add history list, conversation detail, delete-one, and clear-all.
- Do not store audio recordings or upload conversation history.

Exit criteria: history survives app restart and remains on-device.

### Phase 6 — Reliability and accessibility
- Test noisy environments, accents, interruptions, screen rotation, app backgrounding, network loss, low storage, and offline-provider model readiness.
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

- Android speech recognition may use a remote service. Language support and offline availability depend on the installed recognition provider and device configuration.
- Online translation requires connectivity and may have usage costs. Pricing, free quotas, and billing requirements must be checked against current provider terms before choosing it.
- Offline translation requires language models on the device. Model availability, download size, quality, and first-time download requirements must be verified for Tamil ↔ Kannada; do not promise offline support until tested.
- Translation quality must be tested with everyday spoken phrases, names, local terms, and respectful forms. Machine translation is not guaranteed to be perfect.
- TTS voice availability and quality depend on installed Android TTS engines and voice data. Always check language availability.
- One phone cannot reliably listen continuously while speaking through its own loudspeaker without echo handling. Version 1 therefore uses explicit push-to-talk turns.
- If offline translation is not available or performs poorly, the app should explain the limitation and offer the online option when configured.
- Direct APK distribution requires allowing installation from the source app/browser and may show Android's standard install warnings. Users should install only APKs built from this trusted repository.
- A release APK must be signed. Keep the private signing key and passwords out of GitHub source files; use repository secrets and a secure backup.

## Cost target

Prefer a ₹0 recurring translation cost if quality and reliability are acceptable, but do not choose a provider until online and offline options are tested. Online provider charges, free quotas, proxy costs, and cloud speech costs must be checked before production use. GitHub Actions public-repository build workflow is used for APK builds. Local Room storage avoids cloud history costs.

## Device validation checklist

Run on the user's Nothing Phone 3 / Android 17:
- Tamil speech recognition and Kannada speech recognition.
- Tamil TTS and Kannada TTS availability.
- Tamil ↔ Kannada online translation quality, latency, and cost.
- Tamil ↔ Kannada offline model availability, download size, quality, and airplane-mode behavior.
- Translation and recognition error behavior when network is disabled.
- Microphone permission denied/granted.
- Text clipping and font rendering.
- APK install, launch, update, and local history persistence.
