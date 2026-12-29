# Tamil ↔ Kannada Voice Translator

An Android conversation assistant for Tamil speakers communicating with Kannada speakers.

## Confirmed product decisions

- **Distribution:** directly installable Android APK.
- **Conversation history:** stored locally on the phone only.
- **Version 1:** two-way push-to-talk with separate Tamil and Kannada microphone actions.
- **Version 2:** automatic conversation mode after Version 1 is stable.
- **UI:** modern premium dark-first design.
- **Development:** native Kotlin + Jetpack Compose.
- **Build:** GitHub Actions cloud build; no local computer required.
- **Translation:** evaluate online and offline providers before selecting the production default. The app architecture will support swapping providers.

## Version 1 — Push-to-talk

- Tamil speaker: tap the Tamil microphone, speak Tamil, view the Kannada translation, and play it aloud.
- Kannada speaker: tap the Kannada microphone, speak Kannada, view the Tamil translation, and play it aloud.
- Show both original and translated text.
- Keep conversation history locally using Room.
- Provide clear listening, translating, and playback states.
- Handle microphone permission denial, network loss, and speech-recognition errors gracefully.
- Do not store audio recordings or upload conversation history.

## Translation options under evaluation

- **Online:** Google Cloud Translation Basic (or another suitable provider), accessed through a server-side proxy so API credentials are not embedded in the APK. Check current pricing and quotas before enabling.
- **Offline:** Google ML Kit on-device Translation, subject to Tamil ↔ Kannada model availability, download size, quality, and testing on the target phone.

The app will use a TranslationProvider interface so the selected provider can be changed without rewriting the conversation UI. No claim of offline support will be made until the actual Tamil ↔ Kannada model and quality are verified.

## Version 2 — Automatic conversation mode

Add a one-tap conversation mode after push-to-talk is stable. It will alternate between Tamil and Kannada turns with safeguards against the phone hearing its own text-to-speech output.

## Platform and build

- Native Android app (Kotlin + Jetpack Compose)
- Target device: Nothing Phone 3 / Android 17
- Cloud build through GitHub Actions
- Deliver a signed APK for direct installation
- Keep release signing credentials and API secrets out of the repository

## Privacy

Speech is processed by the selected Android speech-recognition service or any explicitly selected cloud speech provider. The app should not retain audio recordings itself. Conversation text history is stored locally on the device only. Online translation, if selected, sends text securely to the configured provider. No user account or cloud history is required.

## Cost target

Prefer a ₹0 recurring translation cost if quality and reliability are acceptable. Compare online provider pricing/free quotas against offline model availability and quality before making the final choice. Speech recognition and any server-side proxy may have separate limits or costs.

## Development status

Requirements and implementation roadmap captured. Android project implementation and device testing are in progress.

See [Implementation Plan](docs/IMPLEMENTATION-PLAN.md) and [UI Design](docs/UI-DESIGN.md).
