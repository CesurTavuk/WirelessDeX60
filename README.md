# Wireless DeX 60

Android app prototype for Android 14+ focused on launching the device's built-in wireless display / Cast settings and providing a Quick Settings tile.

## Current prototype (0.1.0)

- Minimum Android version: Android 14 (API 34).
- Quick Settings tile: opens Wireless DeX 60.
- TV connection shortcut: opens the Android system Cast settings screen when the device exposes it.
- Dark desktop-inspired UI preview.
- GitHub Actions workflow builds a debug APK on every push to `main` and on manual dispatch.

## Important compatibility notes

This first build is a **launcher and UI prototype**, not a complete Miracast implementation.

Android apps cannot universally force every manufacturer's Miracast service to connect, nor can an ordinary app replace the system's external-display desktop environment or redirect all keyboard/mouse input to a TV. Those features depend on Android version, vendor firmware, and the TV's receiver.

A MediaProjection stream is not the same protocol as Miracast: capturing a screen does not make a native Miracast TV accept a custom app stream. Android 14+ also requires user consent for each MediaProjection session and specific foreground-service declarations when capture is implemented.

HD/60 FPS and screen-off casting are goals to test on each phone/TV combination; zero latency cannot be guaranteed.

## Build

The GitHub Actions workflow builds:

`app/build/outputs/apk/debug/app-debug.apk`

Open the repository's **Actions** tab, select the latest successful **Android APK** run, and download the `WirelessDeX60-debug` artifact.
