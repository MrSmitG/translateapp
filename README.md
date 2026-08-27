# ScreenTranslateOverlay

Android overlay translator for `translateapp`. A floating bubble captures on-screen text (optional accessibility) and translates it via [MyMemory](https://mymemory.translated.net/).

## Why the app kept stopping on the phone

The system dialog **“ScreenTranslateOverlay keeps stopping”** is an uncaught process crash. On Android 15+ phones (targetSdk 35) the usual trigger is the overlay **start order**, not translation:

1. The app holds `SYSTEM_ALERT_WINDOW`.
2. The service called `startForeground()` **before** a visible `TYPE_APPLICATION_OVERLAY` window existed.
3. The system then throws `ForegroundServiceStartNotAllowedException` and the phone shows “keeps stopping”.

This build:

- Shows the bubble with `addView` **first**, then promotes the foreground service
- Starts with `startService()` from the visible activity (not `startForegroundService()`)
- Never sets `FLAG_LAYOUT_NO_LIMITS` / `FLAG_LAYOUT_IN_SCREEN` (Android 15/16 `addView` crash)
- Builds the bubble from framework widgets (no Material XML inflate from a Service)
- If it still fails, reopen the app — the **Last crash** card includes the overlay start log and stack trace

## Permissions

1. **Display over other apps** — required. Grant this before Start overlay.
2. **Notifications** — needed so the overlay can stay running in the background.
3. **Screen-text access (Accessibility)** — optional. If off, paste text into the bubble.

## Build

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew :core:test
./gradlew :app:assembleDebug
```

Install `app/build/outputs/apk/debug/app-debug.apk` on the phone (uninstall the previous build first).

## Layout

- `core/` — overlay flag policy and translation JSON parsing (unit tested)
- `app/` — Android UI, overlay service, accessibility reader, crash reporter
