# PAI POCKET

An Android-first tiny desktop companion.

## Current milestone: 0.1.0 foundation
- Native Android project using Kotlin.
- Basic launcher screen.
- Overlay permission flow.
- Draggable floating pet placeholder.
- Tap the pet to open a placeholder chat screen.
- GitHub Actions builds a debug APK and uploads it as an artifact.

## Build
GitHub Actions runs `gradle assembleDebug` on pushes to `main`.
Download the `pai-pocket-debug` artifact from the workflow run.

## Important
This is an early technical prototype. It does not contain the final character artwork,
AI connection, voice features, or persistent conversation memory yet.
The overlay service is intentionally minimal and may need device-specific lifecycle
handling and foreground-service work before long-running use on all Android versions.

Never commit API keys, passwords, signing keys, or private tokens.
