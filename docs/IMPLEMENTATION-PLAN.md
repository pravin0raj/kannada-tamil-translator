# Implementation Plan

## Confirmed product decisions

- Distribution: directly installable Android APK.
- Conversation history: local device storage only.
- Version 1 interaction: one-tap, phone-call-style live conversation. The user starts once; the app alternates Tamil and Kannada turns automatically and continues until End Conversation.
- No repeated manual microphone taps during the normal conversation flow.
- Version 2: improve interruption handling, barge-in, echo cancellation, and robust turn/language detection after V1 is stable.
- UI: modern premium dark-first design.
- Development: native Kotlin + Jetpack Compose.
- Build: GitHub Actions; user should not need a local computer.
- Translation: evaluate online and offline options before choosing the production default. The app architecture must support either provider without changing conversation UI or history.

## Proposed architecture

### Android app
- Kotlin + Jetpack Compose for screens and interaction.
- ViewModel + Kotlin coroutines for UI state and asynchronous work.
- Speech recognition behind a speech-recognition interface. Start by evaluating Android SpeechRecognizer for Tamil and Kannada on the target device.
- A TranslationProvider interface with interchangeable online and offline implementations.
- Candidate online provider: Google Cloud Translation Basic (NMT), called through a small server-side proxy so API credentials are not embedded in the APK.
- Candidate offline provider: Google ML Kit on-device Translation, subject to Tamil ↔ Kannada model availability, download size, quality, and device testing.
- Android TextToSpeech behind a speech-output interface.
- Room database for local conversation history.
- DataStore for lightweight preferences such as speech rate and selected translation mode/provider.

### Version 1 live conversation pipeline

1. User taps **Start Conversation** once and grants microphone permission if needed.
2. App starts in the Tamil-speaker listening state.
3. Recognize the Tamil utterance and show the original Tamil text.
4. Stop/pause speech recognition before playback so the app cannot hear its own speaker output.
5. Translate Tamil to Kannada, show the Kannada result, and speak it using Android TextToSpeech when a Kannada voice is available.
6. After TTS completion, automatically resume listening for the Kannada-speaking person.
7. Recognize the Kannada reply and show the original Kannada text.
8. Translate Kannada to Tamil, show the Tamil result, and speak it using Android TextToSpeech when a Tamil voice is available.
9. After TTS completion, automatically resume listening for the next Tamil turn.
10. Repeat the alternating cycle until the user taps **End Conversation**.

The app must expose explicit states: Ready, ListeningTamil, TranslatingToKannada, SpeakingKannada, ListeningKannada, TranslatingToTamil, SpeakingTamil, Paused, and Error. Recognition must not run while the app is speaking translated audio. Provide timeout, retry, pause/resume, and manual turn override for noisy environments or failed language/turn detection.

## Implementation phases and acceptance criteria

### Phase 0 — Repository and build foundation
- Create Android Gradle project and package structure.
- Add GitHub Actions workflow to build a debug APK.
- Confirm APK artifact can be downloaded.
- Keep signing secrets and API credentials out of the repository.

Exit criteria: a clean GitHub Actions build produces an installable debug APK.

### Phase 1 — Premium live-conversation UI shell
- Build Conversation, History, and Settings screens.
- Add one large Start Conversation action and an End Conversation action for active sessions.
- Remove the two-microphone layout from the primary conversation screen.
- Add live status, expected speaker, chronological bilingual transcript, and retry/manual turn controls.
- Add premium dark theme, typography, responsive layouts, and accessible touch targets.
- Show translation-provider/network status and useful error states.

Exit criteria: screens run on the target phone with no clipping of Tamil or Kannada text; the live session states are visible and understandable.

### Phase 2 — Speech recognition and automatic turn loop
- Implement Tamil and Kannada recognition behind an interface.
- Add microphone permission, language-unavailable, network, timeout, no-speech, and retry handling.
- Automatically alternate expected speaker after each translated TTS playback.
- Stop recognition while TTS is speaking and resume after the TTS completion callback.
- Add pause/resume and manual turn override for noisy conditions.
- Verify both language codes and recognition behavior on the Nothing Phone 3.
- If Android SpeechRecognizer does not reliably support either language, evaluate a cloud Speech-to-Text provider and its pricing.

Exit criteria: a full Tamil → Kannada spoken turn followed by a Kannada → Tamil spoken reply works repeatedly without manual mic taps in supported operating conditions.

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
- Integrate TTS completion callbacks with the automatic listening state machine.

Exit criteria: each direction speaks the translated text when a compatible voice exists, then listening resumes without capturing the app's own playback.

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
- Test echo/feedback prevention and repeated turn transitions.

Exit criteria: no crashes in the agreed test scenarios; clear recovery for expected failures.

### Phase 7 — Release APK
- Configure release signing through GitHub Actions secrets.
- Reuse the same permanent signing key for every future APK update.
- Produce a signed APK for direct installation.
- Document installation and update steps.
- Keep the signing key securely backed up by the owner.

Exit criteria: signed APK installs and updates over the previous signed version on the target device.

### Phase 8 — Advanced live conversation (Version 2)
- Improve interruption handling and barge-in where technically reliable.
- Improve automatic language/turn detection and recovery from unexpected speaker order.
- Evaluate acoustic echo cancellation and audio routing options.
- Add robust handling for overlapping speech and longer conversations.

Exit criteria: stable, natural turn-taking in realistic face-to-face tests.

## Known limitations and mitigations

- Android speech recognition may use a remote service. Language support and offline availability depend on the installed recognition provider and device configuration.
- Online translation requires connectivity and may have usage costs. Pricing, free quotas, and billing requirements must be checked against current provider terms before choosing it.
- Offline translation requires language models on the device. Model availability, download size, quality, and first-time download requirements must be verified for Tamil ↔ Kannada; do not promise offline support until tested.
- Translation quality must be tested with everyday spoken phrases, names, local terms, and respectful forms. Machine translation is not guaranteed to be perfect.
- TTS voice availability and quality depend on installed Android TTS engines and voice data. Always check language availability.
- A phone cannot safely recognize its own loudspeaker TTS as a new speaker turn. The initial live loop must stop recognition during playback and resume after TTS completion. This avoids basic feedback but does not provide full-duplex interruption handling.
- If offline translation is not available or performs poorly, the app should explain the limitation and offer the online option when configured.
- Direct APK distribution requires allowing installation from the source app/browser and may show Android's standard install warnings. Users should install only APKs built from this trusted repository.
- A release APK must be signed. Keep the private signing key and passwords out of GitHub source files; use repository secrets and a secure backup. Reuse the same key for updates.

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
- Tamil → Kannada → Kannada → Tamil live turn loop over multiple cycles.
- Recognition pauses during TTS playback and resumes afterward.
- Pause/resume, manual turn override, and End Conversation.
- Text clipping and font rendering.
- APK install, launch, update, and local history persistence.
