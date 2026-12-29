# Tamil ↔ Kannada Voice Translator

An Android conversation assistant for Tamil speakers communicating with Kannada speakers.

## Confirmed product decisions

- **Distribution:** directly installable Android APK.
- **Conversation history:** stored locally on the phone only.
- **Version 1:** one-tap, phone-call-style live conversation. Start once; the app automatically alternates Tamil and Kannada turns until End Conversation.
- **No repeated microphone taps** during the normal conversation flow.
- **Version 2:** improve interruption handling, barge-in, echo cancellation, and robust turn/language detection.
- **UI:** modern premium dark-first design.
- **Development:** native Kotlin + Jetpack Compose.
- **Build:** GitHub Actions cloud build; no local computer required.
- **Translation:** evaluate online and offline providers before selecting the production default. The app architecture will support swapping providers.

## Version 1 — Live conversation

1. Tap **Start Conversation** once.
2. Speak Tamil. The app recognizes Tamil, translates it into Kannada, and speaks the Kannada translation.
3. The app pauses recognition while its translated voice is playing to avoid hearing itself.
4. It automatically listens for the other person's Kannada reply.
5. It translates the Kannada reply into Tamil and speaks it aloud.
6. It resumes listening for the next Tamil turn and repeats until **End Conversation** is tapped.

The screen shows both original and translated text, the current speaker/listening state, and clear recovery controls. The normal conversation flow does not require tapping separate language microphones.

## Translation options under evaluation

- **Online:** Google Cloud Translation Basic (or another suitable provider), accessed through a server-side proxy so API credentials are not embedded in the APK. Check current pricing and quotas before enabling.
- **Offline:** Google ML Kit on-device Translation, subject to Tamil ↔ Kannada model availability, download size, quality, and testing on the target phone.

The app will use a TranslationProvider interface so the selected provider can be changed without rewriting the conversation UI. No claim of offline support will be made until the actual Tamil ↔ Kannada model and quality are verified.

## Platform and build

- Native Android app (Kotlin + Jetpack Compose)
- Target device: Nothing Phone 3 / Android 17
- Cloud build through GitHub Actions
- Deliver a signed APK for direct installation and future updates using the same permanent signing key
- Keep release signing credentials and API secrets out of the repository

## Privacy

Speech is processed by the selected Android speech-recognition service or any explicitly selected cloud speech provider. The app should not retain audio recordings itself. Conversation text history is stored locally on the device only. Online translation, if selected, sends text securely to the configured provider. No user account or cloud history is required.

## Cost target

Prefer a ₹0 recurring translation cost if quality and reliability are acceptable. Compare online provider pricing/free quotas against offline model availability and quality before making the final choice. Speech recognition and any server-side proxy may have separate limits or costs.

## Development status

- Android project foundation and an earlier debug APK build: completed.
- Live conversation UI and alternating Tamil/Kannada speech-recognition flow: implemented; pending build and real-device verification.
- On-device ML Kit translation integration: implemented for Tamil and Kannada; model download and translation quality need device testing.
- Android Text-to-Speech playback and automatic listen-after-playback: implemented; installed Tamil/Kannada voice availability must be tested on the target phone.
- Room database for local translated-text history: implemented; persistence and deletion need device verification.
- No audio recording archive is implemented.
- Settings, provider selection, robust foreground/background handling, and permanent release signing remain in progress.
- The app is not yet release-ready. Do not treat source commits as proof of a successful build or tested live translation.

See [Implementation Plan](docs/IMPLEMENTATION-PLAN.md) and [UI Design](docs/UI-DESIGN.md).
