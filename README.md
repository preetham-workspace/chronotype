# ChronoType

A customizable time widget studio for Android built with Kotlin and Jetpack Compose.

![ChronoType Preview](screenshots/preview.png)

## Download APK

Grab the latest automatically built APK from the [Releases page](https://github.com/preetham-workspace/chronotype/releases/latest).

## Highlights

- 36 bundled font styles with live typography controls (scale, tracking, slant)
- Four home-screen widget sizes (`4×2`, `2×2`, `4×1`, `2×1`) with custom backdrop colors or blurred photo backgrounds
- Auto day/night theme adaptation and one-tap contrast guard
- Live Open-Meteo weather (no API key required) and 3-city world clock layout
- Shareable style codes, PNG cards, and swipeable Desk Clock mode

## Tech Stack

- Kotlin · Jetpack Compose · Material 3 · Android App Widgets · Gradle (Kotlin DSL)

## Build Locally

1. Open this folder in **Android Studio**.
2. Create a `.env` file based on `.env.example` if needed.
3. Remove the `debugConfig` signing line in `app/build.gradle.kts` if building without a custom debug keystore.
4. Run on an emulator or physical Android device (Android 7.0+ / API 24+).
