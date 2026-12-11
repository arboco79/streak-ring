<div align="center">

<img src="docs/icon.svg" width="96" alt="Time since… app icon" />

# Time since…

**A calm home screen widget that shows how long ago something happened.**<br>
Quit smoking, sober days, a relationship, a new habit: see it at a glance, live, every minute.

[![Build & Test](https://github.com/arboco79/time-since-widget/actions/workflows/build-apk.yml/badge.svg)](https://github.com/arboco79/time-since-widget/actions/workflows/build-apk.yml)
[![Latest release](https://img.shields.io/github/v/release/arboco79/time-since-widget?label=download&color=F28C38)](https://github.com/arboco79/time-since-widget/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![No tracking](https://img.shields.io/badge/tracking-none-46A758)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

<img src="docs/screenshots/hero.png" width="760" alt="Time since… widgets on an Android home screen in three styles, next to the configuration screen" />

<img src="docs/flag-de.svg" height="14" alt="" /> [Deutsche Version](#deutsch) · [⬇ Download APK](https://github.com/arboco79/time-since-widget/releases/latest/download/TimeSince.apk)

</div>

---

## ✨ Features

| | |
|---|---|
| ⭕ **Two views, one tap** | **Day** fills the ring once every 24 h. **Milestone** fills it toward the next goal: 1 week → 2 weeks → 30 → 50 → 100 → 200 days → 1 year → 500 days → 2 years → 1000 days → every year after that. |
| 🎯 **Your own goal** | Or set a goal per widget, e.g. 90 days, 6 weeks, 6 months or 1 year. When it is reached the ring shows “Ziel erreicht” for a day, then the automatic goals take over. |
| 📅 **Real calendar maths** | The readout grows with the time: `4 T 2 Std 25 Min` → `1 Mon 15 T 5 Std` → `1 J 2 Mon 3 T`. Months and years follow the calendar, not a 30-day guess. |
| 🎨 **Your look per widget** | Ring colour (presets or any hex colour), light or dark glass and opacity, set separately for every widget. |
| 📐 **Four sizes** | 4×1 is the default; the layout adapts to 2×1, 2×2 and 4×2. |
| 🔢 **As many counters as you like** | Every widget has its own start date, title and style. |
| 🔋 **Easy on the battery** | Minute updates without waking the device. No full-size images are redrawn per minute on Android 12+, and nothing is written to storage each minute. |
| 🔒 **Private by design** | No internet permission, no ads, no analytics. Your data stays on your phone. |

## 📸 Screenshots

<p align="center">
  <img src="docs/screenshots/sizes.png" width="31%" alt="Widgets in different sizes on the home screen" />
  &nbsp;
  <img src="docs/screenshots/config.png" width="31%" alt="Configuration screen with live preview, colours and opacity" />
  &nbsp;
  <img src="docs/screenshots/app.png" width="31%" alt="App overview listing all widgets" />
</p>

## ⬇️ Install

1. Download **[TimeSince.apk](https://github.com/arboco79/time-since-widget/releases/latest/download/TimeSince.apk)** from the latest release. You can open the link directly on your phone.
2. Open the file and allow installing from this source when Android asks.
3. Long-press your home screen → **Widgets** → **Time since… – Ring**, or open the app and tap **Widget zum Startbildschirm hinzufügen**.
4. Pick date, time, a title, colour and opacity, then tap **Speichern**.

> **Updating from 1.2.0 or older?** Uninstall the old version once. Builds up to 1.2.0 were signed with changing keys, so Android refuses to install over them, and your widgets have to be set up again. From 1.2.1 on every release is signed with the same key, so later updates install over the old version and keep your widgets.

Tap the widget to switch between Day and Milestone. To edit it later, long-press it and tap the edit icon (Android 12+), or use **Bearbeiten** in the app.

> The interface is in German for now.

## 🔒 Privacy & security

- **No internet permission:** the app cannot send anything anywhere. No location, contacts or storage access either.
- **Permissions it does use:** exact alarms (minute updates) and boot completed (resume after a restart). Jetpack Glance runs on WorkManager, which adds wake lock, network state and foreground service declarations; the app itself uses none of them for networking.
- **No backups to the cloud:** widget data is tied to the widget IDs on this phone, so it is neither backed up nor transferred.
- **Hardened components:** the configuration screen only accepts this app's own widgets, receivers only react to the system events they expect, and all pending intents are explicit.
- **Release builds are shrunk with R8** and lint runs as a gate in CI.

## 🛠️ Build it yourself

Requires JDK 21 and the Android SDK.

```bash
./gradlew testDebugUnitTest   # unit tests for the time maths
./gradlew assembleRelease     # → app/build/outputs/apk/release/app-release.apk
```

Without signing secrets the release is signed with the debug key (fine for personal use). To sign with your own key, set `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` locally, or `RELEASE_KEYSTORE_BASE64` and the three passwords as GitHub secrets.

**Releases** are published by pushing a version tag: `git tag vX.Y.Z && git push origin vX.Y.Z` (matching `versionName` in `app/build.gradle.kts`).

<details>
<summary><b>Tech stack & project layout</b></summary>

**Kotlin 2.4 · AGP 9.5 · Gradle 9.9 · Jetpack Glance 1.2 · Jetpack Compose / Material 3 · DataStore · minSdk 26 · targetSdk 37**

| File | Purpose |
|---|---|
| `app/src/main/java/.../TimeFormat.kt` | Time maths: durations, calendar months/years, milestones |
| `app/src/main/java/.../Painter.kt` | Widget colours (`WidgetTheme`) and the ring bitmap |
| `app/src/main/java/.../ZeitWidget.kt` | The widget (Jetpack Glance) with its four layouts |
| `app/src/main/java/.../Ticker.kt` | Minute clock, boot/time-change handling, widget receiver |
| `app/src/main/java/.../Ui.kt` | Overview app and configuration screen (Compose, Material 3) |
| `app/src/test/.../TimeFormatTest.kt` | Unit tests for the time maths |
| `.github/workflows/build-apk.yml` | Tests and lint on every push/PR; a `v*` tag publishes a release |

Good to know: Android widgets cannot blur the wallpaper, so the glass is translucent but not frosted. Widgets can only use system fonts. Minute updates use `USE_EXACT_ALARM`, which is fine for sideloading but would not be accepted on Google Play for this kind of app.

</details>

See the [changelog](CHANGELOG.md) for what changed in each version.

## 📄 License

Time since… is free software under the [GNU General Public License v3.0](LICENSE). You may use, study, share and modify it; modified versions you distribute must stay under the GPL-3.0 and keep their source open.

---

<a id="deutsch"></a>

<div align="center">

# <img src="docs/flag-de.svg" height="26" alt="" /> Time since… – Deutsch

**Ein ruhiges Startbildschirm-Widget, das zeigt, wie lange etwas her ist.**

</div>

## Funktionen

- **Zwei Ansichten, Antippen wechselt:** *Tag* füllt den Ring alle 24 Stunden, *Meilenstein* füllt ihn bis zum nächsten Ziel (1 Woche → 2 Wochen → 30 → 50 → 100 → 200 Tage → 1 Jahr → …).
- **Eigenes Ziel:** pro Widget z. B. 90 Tage, 6 Wochen, 6 Monate oder 1 Jahr. Ist es erreicht, zeigt der Ring einen Tag lang „Ziel erreicht“, danach geht es automatisch weiter.
- **Echte Kalenderrechnung:** `4 T 2 Std 25 Min` → `1 Mon 15 T 5 Std` → `1 J 2 Mon 3 T`.
- **Eigener Look pro Widget:** Ringfarbe, helles oder dunkles Glas, Deckkraft.
- **Vier Größen:** 4×1, 2×1, 2×2 und 4×2.
- **Beliebig viele Zähler**, jeder mit eigenem Startzeitpunkt.
- **Akkuschonend und privat:** keine Internet-Berechtigung, keine Werbung, kein Tracking.

## Installation

1. **[TimeSince.apk](https://github.com/arboco79/time-since-widget/releases/latest/download/TimeSince.apk)** herunterladen (geht direkt auf dem Handy).
2. Datei öffnen und die Installation aus dieser Quelle erlauben.
3. Startbildschirm lange drücken → **Widgets** → **Time since… – Ring** – oder in der App auf **Widget zum Startbildschirm hinzufügen** tippen.
4. Datum, Uhrzeit, Bezeichnung, Farbe und Deckkraft wählen, dann **Speichern**.

> **Update von 1.2.0 oder älter?** Die alte Version einmal deinstallieren. Bis 1.2.0 waren die Builds mit wechselnden Schlüsseln signiert, deshalb lässt Android die neue Version nicht darüber installieren, und die Widgets müssen neu eingerichtet werden. Ab 1.2.1 ist jedes Release mit demselben Schlüssel signiert: Spätere Updates lassen sich einfach drüberinstallieren, die Widgets bleiben erhalten.

Antippen des Widgets wechselt zwischen Tag und Meilenstein. Ändern: Widget lange drücken → Bearbeiten-Symbol (ab Android 12) oder in der App über **Bearbeiten**.

## Lizenz

Freie Software unter der [GNU General Public License v3.0](LICENSE): nutzen, untersuchen, teilen und verändern ist erlaubt. Veränderte Versionen, die du weitergibst, müssen ebenfalls unter der GPL-3.0 stehen und ihren Quellcode offenlegen.
