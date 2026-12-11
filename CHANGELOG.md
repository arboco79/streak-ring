# Changelog

## 1.4.0 – 2026-12-11

### New
- **Icon per widget:** pick one of 20 icons (smoke-free, no alcohol, medication, gambling, phone, sugar, sport, …) or none. It sits small, in the ring colour, before the label in the 4×1, 2×2 and 4×2 widgets. Existing widgets keep showing no icon.
- **Any ring colour:** the “+” next to the colour presets opens a colour picker with hue bar, brightness/saturation field and a HEX field for exact values.

### Changed
- Redesigned setup screen: the preview stays at the top while you scroll, and the settings are grouped into “What?”, “Goal” and “Look”. The opacity slider uses the ring colour.

## 1.3.0 – 2026-12-11

### Changed
- **New name: Streak Ring** (formerly “Time since…”). The app ID stays the same, so this installs over 1.2.1 and keeps your widgets.
- The time display drops zero units: “1 y” instead of “1 y 0 mo 0 d”, “1 mo 14 d” instead of “1 mo 14 d 0 h”.
- Dates and times use the format of your language.

### New
- **English** user interface. The app follows the system language (German or English; other languages get English). On Android 13+ you can pick the app language under Settings → Apps → Streak Ring → Language.

## 1.2.1 – 2026-12-11

### Changed
- First release signed with a permanent release key. Updating from 1.2.0 or older needs one uninstall; from now on updates install over the previous version and keep your widgets.

## 1.2.0 – 2026-12-11

### New
- **Your own milestone per widget:** choose “Automatisch” (as before) or “Eigenes Ziel” with an amount in days, weeks, months or years. Months and years follow the calendar. When the goal is reached the ring is full and shows “Ziel erreicht” for one day; after that the automatic goals continue. Choosing a new goal switches the widget to the milestone view.

### Improved
- Correct German in the ring caption: “von 30 Tagen”, “von 2 Jahren” instead of “von 30 Tage”.

## 1.1.3 – 2026-12-11

### Fixed
- **Samsung (One UI):** colour changes and taps sometimes never reached the widget. Glance draws widgets in a WorkManager job, which One UI stops a few seconds after the app leaves the foreground. The widget is now drawn directly, without that job.
- Not all ring colours could be picked: on narrower screens Yellow and Grey were hidden off-screen. The colour swatches now wrap onto a second line.
- The inactive view dot could keep a tint of the previous ring colour.

## 1.1.2 – 2026-12-10

### Fixed
- Tapping the widget did nothing in release builds; it now switches between Day and Milestone again. R8 had removed the constructor Glance uses to create the tap action.
- Changing colour or background via long-press → widget settings sometimes left the widget half updated (new text colour on the old background). The widget is now redrawn once more right after saving.

## 1.1.1 – 2026-12-10

### Fixed
- The release APK of 1.1.0 crashed on start. Jetpack Glance pulled in an old WorkManager (2.7.1) whose shrinker rules no longer match the current R8, which removed a class WorkManager needs at startup. WorkManager is now pinned to 2.12.0.

## 1.1.0 – 2026-12-10

### Fixed
- Status bar icons were unreadable (white on light background).
- Adding the widget from the app now opens its configuration right away instead of leaving an empty widget.
- The configuration screen no longer flashes white and keeps your input when the phone is rotated.

### Improved
- **Battery and memory:** on Android 12+ the widget no longer redraws a full-size image every minute, and nothing is written to storage each minute.
- Widget corners follow the launcher's own corner radius on Android 12+.
- The app follows the system's light or dark mode.
- Screen readers announce the widget's title, time and view.
- Release APK is about 2 MB thanks to R8 shrinking.

### Security
- The configuration screen only accepts this app's own widgets.
- Receivers only react to the system events they expect.
- Widget data is excluded from cloud backups and device transfer.

### Under the hood
- Kotlin 2.4, Android Gradle Plugin 9.5, Gradle 9.9, JDK 21, target Android 17 (API 37).
- Version catalog, current AndroidX libraries, Jetpack Glance 1.2.
- Unit tests for the time maths; CI runs tests and lint on every push and pull request.
- Releases are published from `v*` tags.

## 1.0.6
- Ring colour, background and opacity can be set per widget.

## 1.0.0
- First release: “Time since…” ring widget with day and milestone views.
