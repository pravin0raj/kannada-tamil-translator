# UI Design Direction

## Product feel
Modern, polished, premium, friendly, and easy to use in real-world conversations. The app should feel like a live phone-call interpreter, not a dictionary or a two-microphone recording utility.

## Visual direction
- Deep navy / charcoal foundation with restrained gradient surfaces.
- Teal and violet accents used selectively for language direction and actions.
- High-contrast, readable Tamil and Kannada typography.
- Rounded conversation cards, soft elevation, subtle borders, and generous spacing.
- Smooth, restrained transitions and clear live-listening animations.
- Large touch targets suitable for quick use in shops and public transport.

## Main conversation screen
- Clear app title and connection/offline status.
- One prominent **Start Conversation** control to begin a two-way session.
- One **End Conversation** control while a session is active.
- No separate always-visible Tamil and Kannada microphone buttons in the primary live mode.
- Show the current state clearly: Ready, Listening to Tamil, Translating to Kannada, Speaking Kannada, Listening to Kannada, Translating to Tamil, Speaking Tamil, or Needs attention.
- Display both original and translated text for each turn in a chronological conversation transcript.
- Show which language is currently expected, while automatically alternating between Tamil and Kannada turns.
- Provide a small manual recovery/turn-override action if language detection or listening gets stuck.
- Conversation history accessible without crowding the main screen.

## Live conversation behaviour
1. User taps Start Conversation once.
2. App listens for the Tamil-speaking user, recognizes Tamil, translates it into Kannada, and speaks the Kannada result.
3. App pauses recognition while its own translated speech is playing to prevent acoustic feedback.
4. After playback completes, app resumes listening for the Kannada-speaking person.
5. App recognizes Kannada, translates it into Tamil, speaks the Tamil result, then resumes listening for the next Tamil turn.
6. This alternating cycle continues until the user taps End Conversation.

## Navigation
Bottom navigation:
1. Conversation
2. History
3. Settings

## Interaction principles
- The primary experience is one-tap, phone-call-style live conversation, not repeated push-to-talk.
- Make the expected speaker and current processing state obvious.
- Never listen to the phone's own TTS output; stop recognition during playback and resume afterward.
- Provide timeout, retry, pause/resume, and manual turn override for noisy environments or recognition failures.
- Keep the core Start/End action reachable with one hand.
- Do not rely on colour alone to communicate language direction or status.
- Be transparent when speech recognition requires internet or a language is unavailable.

## Future
- Improve interruption handling, barge-in, echo cancellation, and robust automatic language/turn detection after the first live mode is stable.
- Consider light theme support after the primary dark premium experience is implemented and tested.

## Accessibility
- Large readable labels and touch targets.
- Strong text/background contrast.
- Screen-reader labels for Start, End, pause/resume, and manual turn override.
- Support Tamil and Kannada scripts without clipping or fallback glyphs.
