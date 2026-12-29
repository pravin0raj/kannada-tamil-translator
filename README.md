# Tamil ↔ Kannada Voice Translator

An Android conversation assistant for Tamil speakers communicating with Kannada speakers.

## Confirmed product decisions

- **Distribution:** directly installable Android APK (Google Play publishing is not required).
- **Conversation history:** stored locally on the phone only.
- **Version 1:** two-way push-to-talk.
- **Version 2:** automatic conversation mode after Version 1 is stable.
- **UI:** modern premium dark-first design.
- **Development:** native Kotlin + Jetpack Compose.
- **Build:** GitHub Actions cloud build; no local computer required.

## Version 1 — Push-to-talk

- Tamil speaker: tap the Tamil microphone, speak Tamil, view the Kannada translation, and play it aloud.
- Kannada speaker: tap the Kannada microphone, speak Kannada, view the Tamil translation, and play it aloud.
- Show both original and translated text.
- Keep conversation history locally using Room.
- Provide clear listening, translating, and playback states.
- Handle microphone permission denial and speech-recognition errors gracefully.
- Do not store audio recordings or upload conversation history.

## Version 2 — Automatic conversation mode

Add a one-tap conversation mode after push-to-talk is stable. It will alternate between Tamil and Kannada turns with safeguards against the phone hearing its own text-to-speech output.

## Translation and connectivity

Target both online and offline translation where supported. Offline speech recognition availability depends on the Android speech service and installed language packs; the app must clearly explain when a language is unavailable offline and offer an online fallback when connectivity exists.

## Platform and build

- Native Android app (Kotlin + Jetpack Compose)
- Target device: Nothing Phone 3 / Android 17
- Cloud build through GitHub Actions
- Deliver a signed APK for direct installation
- Keep release signing credentials out of the repository

## Privacy

Speech is processed by the selected Android speech-recognition service. The app should not upload or retain audio recordings itself. Conversation text history is stored locally on the device only. No account or backend is required for Version 1.

## Cost target

No paid API, subscription, backend, or cloud database is required for Version 1. Internet/data may still be needed for speech recognition, first-time model downloads, and APK downloads.

## Development status

Requirements and implementation roadmap captured. Android project implementation and device testing are pending.

See [Implementation Plan](docs/IMPLEMENTATION-PLAN.md) and [UI Design](docs/UI-DESIGN.md).
