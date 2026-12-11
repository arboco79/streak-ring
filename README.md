<div align="center">

<img src="docs/icon.svg" width="96" alt="Streak Ring app icon" />

# Streak Ring

**A calm home screen widget that shows how long ago something happened.**<br>
Quit smoking, sober days, a relationship, a new habit: see it at a glance, live, every minute.

[![Build & Test](https://github.com/arboco79/streak-ring/actions/workflows/build-apk.yml/badge.svg)](https://github.com/arboco79/streak-ring/actions/workflows/build-apk.yml)
[![Latest release](https://img.shields.io/github/v/release/arboco79/streak-ring?label=download&color=F28C38)](https://github.com/arboco79/streak-ring/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![No tracking](https://img.shields.io/badge/tracking-none-46A758)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

<img src="docs/screenshots/en/hero.png" width="760" alt="Streak Ring widgets with icons on an Android home screen in three styles, next to the setup screen" />

<img src="docs/flag-de.svg" height="14" alt="" /> [Deutsche Version](#deutsch) · [⬇ Download APK](https://github.com/arboco79/streak-ring/releases/latest/download/StreakRing.apk)

</div>

---

## ✨ Features

| | |
|---|---|
| ⭕ **Two views, one tap** | **Day** fills the ring once every 24 h. **Milestone** fills it toward the next goal: 1 week → 2 weeks → 30 → 50 → 100 → 200 days → 1 year → 500 days → 2 years → 1000 days → every year after that. |
| 🎯 **Your own goal** | Or set a goal per widget, e.g. 90 days, 6 weeks, 6 months or 1 year. When it is reached the ring shows “Goal reached” for a day, then the automatic goals take over. |
| 📅 **Real calendar maths** | The readout grows with the time: `4 d 2 h 25 min` → `1 mo 15 d 5 h` → `1 y 2 mo 3 d`, and drops zeros (`1 y`). Months and years follow the calendar, not a 30-day guess. |
| 🏷️ **An icon per widget** | Optional: smoke-free, no alcohol, medication, gambling, phone, sugar, sport and more, shown in the ring colour before the label. |
| 🎨 **Your look per widget** | Ring colour (presets or any colour from the colour picker), light or dark glass and opacity, set separately for every widget. |
| 📐 **Four sizes** | 4×1 is the default; the layout adapts to 2×1, 2×2 and 4×2. |
| 🔢 **As many counters as you like** | Every widget has its own start date, title and style. |
| 🔋 **Easy on the battery** | Minute updates without waking the device. No full-size images are redrawn per minute on Android 12+, and nothing is written to storage each minute. |
| 🌍 **English and German** | Follows your phone's language; on Android 13+ you can pick the app language separately. |
| 🔒 **Private by design** | No internet permission, no ads, no analytics. Your data stays on your phone. |

## 📸 Screenshots

<p align="center">
  <img src="docs/screenshots/en/sizes.png" width="31%" alt="Widgets in different sizes on the home screen" />
  &nbsp;
  <img src="docs/screenshots/en/config.png" width="31%" alt="Setup screen with pinned live preview, label, icon choice and start time" />
  &nbsp;
  <img src="docs/screenshots/en/app.png" width="31%" alt="App overview listing all widgets" />
</p>

## ⬇️ Install

1. Download **[StreakRing.apk](https://github.com/arboco79/streak-ring/releases/latest/download/StreakRing.apk)** from the latest release. You can open the link directly on your phone.
2. Open the file and allow installing from this source when Android asks.
3. Long-press your home screen → **Widgets** → **Streak Ring**, or open the app and tap **Add widget to home screen**.
4. Pick date, time, a label, colour and opacity, then tap **Save**.

> **Updating from 1.2.0 or older?** Uninstall the old version once. Builds up to 1.2.0 were signed with changing keys, so Android refuses to install over them, and your widgets have to be set up again. From 1.2.1 on every release is signed with the same key, so later updates install over the old version and keep your widgets.

Tap the widget to switch between Day and Milestone. To edit it later, long-press it and tap the edit icon (Android 12+), or use **Edit** in the app.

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
| `app/src/main/java/.../TimeWords.kt` | Words for the time maths, read from the string resources |
| `app/src/main/res/values*/strings.xml` | All texts: English (default) and German |
| `app/src/main/java/.../Painter.kt` | Widget colours (`WidgetTheme`) and the ring bitmap |
| `app/src/main/java/.../ZeitWidget.kt` | The widget (Jetpack Glance) with its four layouts |
| `app/src/main/java/.../Ticker.kt` | Minute clock, boot/time-change handling, widget receiver |
| `app/src/main/java/.../Ui.kt` | Overview app and configuration screen (Compose, Material 3) |
| `app/src/test/.../TimeFormatTest.kt` | Unit tests for the time maths in both languages, read from the real string files |
| `.github/workflows/build-apk.yml` | Tests and lint on every push/PR; a `v*` tag publishes a release |

Good to know: Android widgets cannot blur the wallpaper, so the glass is translucent but not frosted. Widgets can only use system fonts. Minute updates use `USE_EXACT_ALARM`, which is fine for sideloading but would not be accepted on Google Play for this kind of app.

</details>

See the [changelog](CHANGELOG.md) for what changed in each version.

## 📄 License

Streak Ring is free software under the [GNU General Public License v3.0](LICENSE). You may use, study, share and modify it; modified versions you distribute must stay under the GPL-3.0 and keep their source open.

The widget icons are [Material Symbols](https://github.com/google/material-design-icons) (Rounded) by Google, used under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

---

<a id="deutsch"></a>

<div align="center">

# <img src="docs/flag-de.svg" height="26" alt="" /> Streak Ring – Deutsch

**Ein ruhiges Startbildschirm-Widget, das zeigt, wie lange etwas her ist.**

<img src="docs/screenshots/de/hero.png" width="760" alt="Streak-Ring-Widgets mit Icons auf einem Android-Startbildschirm in drei Stilen, daneben die Einrichtung" />

</div>

## Funktionen

- **Zwei Ansichten, Antippen wechselt:** *Tag* füllt den Ring alle 24 Stunden, *Meilenstein* füllt ihn bis zum nächsten Ziel (1 Woche → 2 Wochen → 30 → 50 → 100 → 200 Tage → 1 Jahr → …).
- **Eigenes Ziel:** pro Widget z. B. 90 Tage, 6 Wochen, 6 Monate oder 1 Jahr. Ist es erreicht, zeigt der Ring einen Tag lang „Ziel erreicht“, danach geht es automatisch weiter.
- **Echte Kalenderrechnung:** `4 T 2 Std 25 Min` → `1 Mon 15 T 5 Std` → `1 J 2 Mon 3 T`, Nullen fallen weg (`1 J`).
- **Deutsch und Englisch:** folgt der Sprache des Handys; ab Android 13 lässt sich die App-Sprache auch einzeln wählen.
- **Icon pro Widget (optional):** Rauchfrei, kein Alkohol, Medikament, Glücksspiel, Handy, Zucker, Sport und mehr, in der Ringfarbe vor der Bezeichnung.
- **Eigener Look pro Widget:** Ringfarbe (Vorlagen oder beliebige Farbe per Farbwähler), helles oder dunkles Glas, Deckkraft.
- **Vier Größen:** 4×1, 2×1, 2×2 und 4×2.
- **Beliebig viele Zähler**, jeder mit eigenem Startzeitpunkt.
- **Akkuschonend und privat:** keine Internet-Berechtigung, keine Werbung, kein Tracking.

## Installation

1. **[StreakRing.apk](https://github.com/arboco79/streak-ring/releases/latest/download/StreakRing.apk)** herunterladen (geht direkt auf dem Handy).
2. Datei öffnen und die Installation aus dieser Quelle erlauben.
3. Startbildschirm lange drücken → **Widgets** → **Streak Ring** – oder in der App auf **Widget zum Startbildschirm hinzufügen** tippen.
4. Datum, Uhrzeit, Bezeichnung, Farbe und Deckkraft wählen, dann **Speichern**.

> **Update von 1.2.0 oder älter?** Die alte Version einmal deinstallieren. Bis 1.2.0 waren die Builds mit wechselnden Schlüsseln signiert, deshalb lässt Android die neue Version nicht darüber installieren, und die Widgets müssen neu eingerichtet werden. Ab 1.2.1 ist jedes Release mit demselben Schlüssel signiert: Spätere Updates lassen sich einfach drüberinstallieren, die Widgets bleiben erhalten.

Antippen des Widgets wechselt zwischen Tag und Meilenstein. Ändern: Widget lange drücken → Bearbeiten-Symbol (ab Android 12) oder in der App über **Bearbeiten**.

<p align="center">
  <img src="docs/screenshots/de/sizes.png" width="31%" alt="Widgets in verschiedenen Größen auf dem Startbildschirm" />
  &nbsp;
  <img src="docs/screenshots/de/config.png" width="31%" alt="Einrichtung mit fester Live-Vorschau, Bezeichnung, Icon-Auswahl und Startzeitpunkt" />
  &nbsp;
  <img src="docs/screenshots/de/app.png" width="31%" alt="App-Übersicht mit allen Widgets" />
</p>

## Lizenz

Freie Software unter der [GNU General Public License v3.0](LICENSE): nutzen, untersuchen, teilen und verändern ist erlaubt. Veränderte Versionen, die du weitergibst, müssen ebenfalls unter der GPL-3.0 stehen und ihren Quellcode offenlegen.

Die Widget-Icons sind [Material Symbols](https://github.com/google/material-design-icons) (Rounded) von Google unter der [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).
