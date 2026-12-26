# FoxAI Voice for iOS

The iOS client for FoxAI Voice.

## Compatibility target

- Minimum target: iOS 10.0 (subject to build and device testing)
- Explicit test target: iOS 15
- UI: UIKit for compatibility with older iOS releases
- Speech input: Apple's Speech framework where available and authorized
- Spoken responses: AVFoundation
- AI: OpenAI API through the project's backend; never embed a private API key in the app

## Planned assistant experience

- Siri-inspired cyan/blue/violet glowing orb
- Tap-to-talk voice interaction
- Live listening, thinking, and speaking states
- Text chat fallback
- Spoken AI responses

## Platform limitations

iOS does not allow ordinary third-party apps to provide unrestricted system-wide wake-word listening or unrestricted control of other apps/settings. Background audio and microphone behavior must follow Apple's permissions and lifecycle rules. On unsupported situations, the app will use tap-to-talk.

## Build status

Planning scaffold only. Native app source and verified builds have not yet been added.
