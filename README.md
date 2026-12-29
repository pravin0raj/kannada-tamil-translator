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
- **Translation:** online only. No offline translation models or offline translation mode.

## Version 1 — Push-to-talk

- Tamil speaker: tap the Tamil microphone, speak Tamil, view the Kannada translation, and play it aloud.
- Kannada speaker: tap the Kannada microphone, speak Kannada, view the Tamil translation, and play it aloud.
- Show both original and translated text.
- Keep conversation history locally using Room.
- Provide clear listening, translating, and playback states.
- Handle microphone permission denial, network loss, and speech-recognition errors gracefully.
- Do not store audio recordings or upload conversation history.

## Version 2 — Automatic conversation mode

Add a one-tap conversation mode after push-to-talk is stable. It will alternate between Tamil and Kannada turns with safeguards against the phone hearing its own text-to-speech output. Translation remains online-only.

## Translation and connectivity

Use an online translation service for Tamil ↔ Kannada. The proposed provider is Google Cloud Translation Basic (Neural Machine Translation), accessed through a small server-side proxy so API credentials are not embedded in the APK. Internet connectivity is required for translation. No offline translation models are downloaded or used.

Speech recognition will initially use Android's speech recognition service, subject to Tamil and Kannada language support on the target device. If that is unreliable, evaluate a cloud speech-to-text provider and its cost.

## Platform and build

- Native Android app (Kotlin + Jetpack Compose)
- Target device: Nothing Phone 3 / Android 17
- Cloud build through GitHub Actions
- Deliver a signed APK for direct installation
- Keep release signing credentials and API secrets out of the repository

## Privacy

Speech is processed by the selected Android speech-recognition service or any explicitly selected cloud speech provider. The app should not retain audio recordings itself. Conversation text history is stored locally on the device only. Translation text is sent securely to the online translation provider through the proxy. No user account or cloud history is required.

## Cost target

Keep service costs as low as possible. Google Cloud Translation Basic currently lists 500,000 characters per month free, then US$20 per million characters for standard NMT usage; prices can change. Speech recognition and the proxy may also have usage limits or costs depending on the provider and usage. Monitor usage and configure quotas/budget alerts.

## Development status

Requirements and implementation roadmap captured. Android project implementation and device testing are pending.

See [Implementation Plan](docs/IMPLEMENTATION-PLAN.md) and [UI Design](docs/UI-DESIGN.md).
