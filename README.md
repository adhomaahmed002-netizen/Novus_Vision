# Novus Vision

**A headset-inspired Android launcher project.**

Novus Vision is the project behind **Novus Atlas 3S (2026)**, a native Android launcher shaped by the spatial home-screen experience of Meta Quest and Horizon OS.

## Project identity

| Name | Role |
|---|---|
| **Novus Vision** | Project and brand |
| **Novus Atlas 3S (2026)** | Android launcher app |
| **Novus Vision OS** | Visual design language |

## Current build

The repository now contains the first native Android implementation:

- Discovers installed launcher apps using Android's package manager.
- Opens apps directly.
- Searches the app library and filters apps into Games, Social, Media, and Tools.
- Shows live 24-hour time and battery percentage.
- Includes a shortcut to Android Settings.
- Registers as a selectable Android Home app.
- Uses a dark, headset-inspired interface.
- Does not require root.

The first build is an early foundation. The full spatial design, discovery cards, dock customization, and additional navigation features remain in development.

## Target platform

- **Reference device:** OPPO CPH1969
- **Android:** Android 11 / ColorOS 11.1
- **Minimum Android:** Android 6.0 (API 23)
- **Build:** Debug APK, version 71.0

## Build an APK

Every push to `main` starts the GitHub Actions workflow:

1. Open the repository's **Actions** tab.
2. Select **Build Novus Atlas 3S APK**.
3. Open the latest successful run.
4. Download the `Novus-Atlas-3S-v71-debug` artifact.
5. Extract the ZIP and install `app-debug.apk` on your Android device.

The workflow uses GitHub-hosted runners and uploads the APK as a temporary build artifact. Debug builds are for testing, not Play Store release.

## Project principles

1. Real installed apps, not hardcoded placeholders.
2. Lightweight implementation and standard Android APIs.
3. No root requirement.
4. Clear distinction between working features and planned features.

---

*Novus Vision · A different kind of home screen.*
