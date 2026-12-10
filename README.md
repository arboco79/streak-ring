# Time since... – Android Widget

A home screen widget that shows how long ago something happened. It uses a progress ring on light frosted glass.

[![Build & Test](https://github.com/arboco79/time-since-widget/actions/workflows/build-apk.yml/badge.svg)](https://github.com/arboco79/time-since-widget/actions/workflows/build-apk.yml)

🇩🇪 [Deutsche Version weiter unten](#deutsch)

## Features

- **Two views. Tap to switch between them:**
  - **Day:** the ring fills once every 24 hours. The centre shows the number of days, and the subline shows the time left until the next full day.
  - **Milestone:** the ring fills toward the next goal (1 week → 2 weeks → 30 → 50 → 100 → 200 days → 1 year → 500 days → 2 years → 1000 days → every following year). The centre shows the percentage, and the subline shows the goal and the time remaining.
- **Readout that grows with the time:** `4 d 2 h 25 min` → `1 mo 15 d 5 h` → `1 y 2 mo 3 d`. The months and years follow the calendar, so they are not a 30-day approximation.
- **Resizable:** 4×1 is the default. The layout adapts to 2×1, 2×2 and 4×2.
- **Any start date and time.** Each widget can have its own start, so you can track several things at once.
- **Updates every minute** without waking the device, which is easy on the battery.
- **Look:** white frosted glass at 70 % opacity with a soft light rim and an orange ring.

> The widget text is in German. Text and colours live in a few small Kotlin files (see below) if you want to change them.

## Install

### Option A – download the APK

1. Download **`TimeSince.apk`** from the **[latest release](https://github.com/arboco79/time-since-widget/releases/latest)**. You can open the link directly on your phone.
2. Open the file. Allow installing from this source when Android asks.

### Option B – build it yourself

1. Open this folder in **Android Studio** (*File → Open*).
2. Connect your phone with USB debugging enabled and press ▶ *Run*, or use *Build → Build APK(s)*.

From the command line, with JDK 21:

```bash
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

## Usage

1. Long-press the home screen, open **Widgets** and drag **Time since... – Ring** onto it.
2. Pick the date and time, add a label if you like, and tap **Speichern** (Save).
3. Tap the widget to switch between Day and Milestone.
4. To edit a widget later on Android 12+, long-press it and tap the edit icon. On any Android version you can open the **Time since...** app and tap **Bearbeiten** (Edit).

## Project layout

| File | Purpose |
|---|---|
| `app/src/main/java/.../TimeFormat.kt` | Time maths: durations, calendar months/years, milestones |
| `app/src/main/java/.../Painter.kt` | Colours (`Palette`), ring and glass drawn as bitmaps |
| `app/src/main/java/.../ZeitWidget.kt` | The widget (Jetpack Glance) with its four layouts |
| `app/src/main/java/.../Ticker.kt` | Minute updates, boot/time-change handling, widget receiver |
| `app/src/main/java/.../Ui.kt` | Overview app and configuration screen (Jetpack Compose, Material 3) |
| `app/src/test/.../TimeFormatTest.kt` | Unit tests for the time maths |
| `.github/workflows/build-apk.yml` | Runs tests and lint, builds the APK; a `v*` tag publishes a release |

**Tech:** Kotlin 2.4, AGP 9.5, Gradle 9.9, Jetpack Glance 1.2, Jetpack Compose / Material 3, minSdk 26 (Android 8.0), targetSdk 37 (Android 17). Release builds are shrunk with R8.

## Notes

- Android widgets cannot blur the wallpaper behind them, so the "glass" is translucent but not frosted-blurred.
- Widgets can only use system fonts.
- Minute updates use the `USE_EXACT_ALARM` permission. That is fine for sideloading, but Google Play would not accept it for this kind of app.
- Without signing secrets the release APK is signed with the debug key, for personal use. Set `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` as GitHub secrets (or the `RELEASE_*` environment variables locally) to sign with your own key.
- To publish a release, push a version tag: `git tag v1.1.0 && git push origin v1.1.0`.
- Widget data is not backed up and not transferred to a new phone, because it is tied to the widget IDs on this device.

---

<a id="deutsch"></a>

# Time since... – Android-Widget (Deutsch)

Ein Startbildschirm-Widget, das anzeigt, wie lange etwas her ist. Es zeigt einen Fortschrittsring auf hellem Milchglas.

## Funktionen

- **Zwei Ansichten, Antippen wechselt zwischen ihnen:**
  - **Tag:** Der Ring füllt sich alle 24 Stunden. In der Mitte stehen die Tage, darunter die Zeit bis zum nächsten vollen Tag.
  - **Meilenstein:** Der Ring füllt sich bis zum nächsten Ziel (1 Woche → 2 Wochen → 30 → 50 → 100 → 200 Tage → 1 Jahr → …). In der Mitte steht der Prozentwert, darunter Ziel und Restzeit.
- **Die Anzeige wächst mit:** `4 T 2 Std 25 Min` → `1 Mon 15 T 5 Std` → `1 J 2 Mon 3 T`.
- **Größe frei wählbar:** 4×1 ist Standard. Das Layout passt sich an 2×1, 2×2 und 4×2 an.
- **Startdatum und Uhrzeit frei einstellbar.** Jedes Widget kann einen eigenen Startpunkt haben, mehrere Zähler sind möglich.
- **Aktualisierung jede Minute**, ohne das Gerät aufzuwecken.

## Installation

- **APK:** **`TimeSince.apk`** aus dem **[neuesten Release](https://github.com/arboco79/time-since-widget/releases/latest)** herunterladen. Den Link kannst du direkt auf dem Handy öffnen. Dann die Datei öffnen und die Installation aus dieser Quelle erlauben.
- **Selbst bauen:** Den Ordner in Android Studio öffnen und auf ▶ *Run* tippen.

## Bedienung

1. Auf dem Startbildschirm lange drücken, unter **Widgets** den Eintrag **Time since... – Ring** wählen und auf den Bildschirm ziehen.
2. Datum, Uhrzeit und optional eine Bezeichnung eintragen, dann auf **Speichern** tippen.
3. Zum Wechseln zwischen Tag und Meilenstein auf das Widget tippen.
4. Zum späteren Ändern ab Android 12 das Widget lange drücken und auf das Bearbeiten-Symbol tippen. Auf jeder Android-Version geht es auch in der App über **Bearbeiten**.

Farben und Glasdichte stehen in `Painter.kt` (`Palette`).
