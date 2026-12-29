# Tamil ↔ Kannada Voice Translator

An Android conversation assistant for Tamil speakers communicating with Kannada speakers.

## Version 1 — Push-to-talk

- Tamil speaker: tap the Tamil microphone, speak Tamil, view the Kannada translation, and play it aloud.
- Kannada speaker: tap the Kannada microphone, speak Kannada, view the Tamil translation, and play it aloud.
- Show both original and translated text.
- Keep an in-session conversation history.
- Provide clear listening, translating, and playback states.
- Handle microphone permission denial and speech-recognition errors gracefully.

## Version 2 — Automatic conversation mode

Add a one-tap conversation mode after push-to-talk is stable. It will alternate between Tamil and Kannada turns with safeguards against the phone hearing its own text-to-speech output.

## Translation and connectivity

Target both online and offline translation where supported. Offline speech recognition availability depends on the Android speech service and installed language packs; the app must clearly explain when a language is unavailable offline and offer an online fallback when connectivity exists.

## Platform

- Native Android app (Kotlin + Jetpack Compose)
- Target the user's Android phone
- Cloud build through GitHub Actions; no local computer required

## Privacy

Speech is processed by the selected Android speech-recognition service. The app should not upload or retain audio recordings itself. Conversation text history remains local to the app unless the user explicitly exports it.

## Development status

Initial requirements captured. Implementation and device testing are pending.
