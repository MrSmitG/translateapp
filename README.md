# ScreenTranslateOverlay

Android overlay translator for `translateapp`. A floating bubble captures on-screen text (optional accessibility) and translates it via [MyMemory](https://mymemory.translated.net/).

## Why the app kept stopping

The system dialog **“ScreenTranslateOverlay keeps stopping”** is an uncaught crash. In overlay translators that crash almost always happens when the floating window starts, not during translation. The causes this project guards against:

| Crash | When it happens | Fix in this repo |
|---|---|---|
| `ForegroundServiceDidNotStartInTimeException` | Overlay service started with `startForegroundService()` but `startForeground()` was delayed | `OverlayService` calls `startForeground()` in `onCreate` before adding any view |
| `MissingForegroundServiceTypeException` | Android 14+ overlay service missing a FGS type | Manifest `foregroundServiceType="specialUse"` + `FOREGROUND_SERVICE_SPECIAL_USE` + `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` |
| `WindowManager.BadTokenException` | `addView` without **Display over other apps** | `OverlayAttachGuard` refuses to start unless `Settings.canDrawOverlays()` is true |
| `IllegalArgumentException` on `addView` | Android 15+ rejects `FLAG_LAYOUT_NO_LIMITS` / `FLAG_LAYOUT_IN_SCREEN` for `TYPE_APPLICATION_OVERLAY` | `OverlayWindowPolicy.overlayFlags()` omits those flags on API 35+ |
| `InflateException` | Overlay layout inflated from an unthemed `Service` context | Overlay is inflated with `ContextThemeWrapper(Theme.ScreenTranslateOverlay)` |

If it still crashes, reopen the app. The **Last crash** card on the home screen shows the saved stack trace (`CrashReporter` writes `filesDir/last_crash.txt`).

## Permissions

1. **Display over other apps** — required. The overlay will not start without it.
2. **Notifications** — required for the foreground-service notification on Android 13+.
3. **Screen-text access (Accessibility)** — optional. If off, paste text into the overlay panel.

## Build

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew :core:test
./gradlew :app:assembleDebug
```

Install `app/build/outputs/apk/debug/app-debug.apk` on a device.

## Layout

- `core/` — JVM logic for overlay flag policy and translation JSON parsing (unit tested, no Android SDK)
- `app/` — Android UI, overlay service, accessibility reader, crash reporter
