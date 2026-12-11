# Streak Ring 1.4 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Optional icon per widget (shown before the label) and a grouped setup screen with a custom colour dialog.

**Architecture:** A `WidgetIcon` enum maps a stable string id (stored in Glance prefs under `icon`) to a vector drawable and a label string. The widget draws the tinted drawable before the title. The setup screen pins the preview above a scrolling column of three Material 3 cards; a Compose `ColorPickerDialog` uses pure HSV helpers in `ColorMath.kt`.

**Tech Stack:** Kotlin, Compose Material 3, Glance 1.2.0, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-11-streak-ring-1.4-design.md`

## Global Constraints

- App ID, existing preference keys and values unchanged; new key `icon` (string), absent = no icon.
- Icons: Material Symbols Rounded 24 px Android XML from `https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android/<id>/materialsymbolsrounded/<id>_24px.xml`, saved as `app/src/main/res/drawable/ic_streak_<id>.xml`.
- All new texts in `values/` (en) and `values-de/` (de).
- Version 1.4.0, versionCode 14. Commits without Claude attribution trailers.

## Review Focus

- **Unknown icon id in prefs** (e.g. a future id after a downgrade) → renders as no icon, no crash → test in Task 1.
- **Hex input in the dialog**: invalid text keeps the previous colour and disables "Apply" → test of `parseHex` in Task 3.
- **Grey/black/white in the HSV picker**: hue is undefined for greys; converting back and forth must keep the colour → test in Task 3.
- **Very long label with icon** in 4×1 at 200 % font → the title row stays one line (maxLines = 1) → emulator check in Task 4.
- **Light background**: icon tint must stay visible on the light glass → emulator screenshot in Task 4.

---

### Task 1: WidgetIcon model and icon drawables

**Files:** Create `app/src/main/java/de/zeitseit/widget/WidgetIcon.kt`, `app/src/main/res/drawable/ic_streak_*.xml` (20 files), test `app/src/test/java/de/zeitseit/widget/WidgetIconTest.kt`; modify both `strings.xml` (icon labels), `ZeitWidget.kt` (`Keys.ICON = stringPreferencesKey("icon")`).

**Interfaces – Produces:**
- `enum class WidgetIcon(val id: String, @DrawableRes val drawable: Int, @StringRes val label: Int)` with the 20 entries in the spec order.
- `fun WidgetIcon.Companion.fromId(id: String?): WidgetIcon?` → null for null/unknown.
- `fun Keys.icon(prefs: Preferences): WidgetIcon?`.
- String keys `icon_<id>` (e.g. `icon_smoke_free` "Smoke-free" / "Rauchfrei"), plus `icon_none` "No icon" / "Kein Icon", `icon_section` "Icon" / "Icon".

- [ ] Step 1: `WidgetIconTest`: `fromId("smoke_free") == WidgetIcon.SMOKE_FREE`; `fromId("unknown") == null`; `fromId(null) == null`; ids unique; 20 entries; every `icon_<id>` key exists in both XML files (reuse `XmlTimeWords.strings`).
- [ ] Step 2: run `.\gradlew.bat testDebugUnitTest` → compile failure.
- [ ] Step 3: download the 20 XML files (curl with retry), rename, set `android:tint` removed / fill `@android:color/white` so Glance tint applies; implement enum and strings.
- [ ] Step 4: tests pass. Commit `Add widget icon model and Material Symbols drawables`.

### Task 2: Icon in the widget

**Files:** `ZeitWidget.kt`.
**Consumes:** `Keys.icon`, `WidgetIcon.drawable`.

- [ ] `TitleRow(t, icon: WidgetIcon?, title: String, sizeSp, center)` composable: `Row(verticalAlignment = CenterVertically)` with `Image(ImageProvider(icon.drawable), null, size = iconDp, colorFilter = ColorFilter.tint(color(t.accent)))`, 4.dp spacer, `Text(title, maxLines = 1)`. Used in Wide (only where the title shows today), Square and Large (Large: icon before `head`). Shown when `icon != null || title.isNotBlank()`.
- [ ] Verify `.\gradlew.bat assembleDebug` and lint; commit `Show the widget icon before the label`.

### Task 3: Colour maths and colour dialog

**Files:** Create `ColorMath.kt` (pure), `ColorPicker.kt` (Compose); test `ColorMathTest.kt`; move `parseHex`/`toHex` from `Ui.kt` into `ColorMath.kt` (internal).

**Interfaces – Produces:**
- `data class Hsv(val h: Float, val s: Float, val v: Float)`; `fun argbToHsv(argb: Int): Hsv`; `fun hsvToArgb(hsv: Hsv): Int` (alpha 0xFF).
- `internal fun parseHex(text: String): Int?`, `internal fun toHex(color: Int): String`.
- `@Composable fun ColorPickerDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit)`.

- [ ] Step 1: `ColorMathTest`: round trip for all 9 presets plus `0xFF000000`, `0xFFFFFFFF`, `0xFF808080` (exact ARGB back, ±1 per channel allowed); `argbToHsv(0xFFFF0000).h == 0f`; `hsvToArgb(Hsv(120f, 1f, 1f)) == 0xFF00FF00`; `parseHex("#F28C38") == 0xFFF28C38`, `parseHex("F28C38")` same, `parseHex("#F28C3") == null`, `parseHex("#GGGGGG") == null`; `toHex(0xFFF28C38) == "#F28C38"`.
- [ ] Step 2: run → fail. Step 3: implement (standard HSV formulas, no Android classes). Step 4: pass.
- [ ] Step 5: `ColorPickerDialog`: `AlertDialog` with a saturation/value field (Canvas, horizontal white→hue gradient, vertical transparent→black, drag/tap sets s/v), a hue bar (Canvas rainbow, drag sets h), a swatch, an `OutlinedTextField` for HEX (updates the colour when valid, error state otherwise), buttons Cancel / Apply (Apply disabled while HEX invalid). Thumbs ≥ 24 dp, touch areas ≥ 48 dp, `semantics` with content descriptions.
- [ ] Commit `Add HSV colour maths and colour picker dialog`.

### Task 4: Setup screen redesign

**Files:** `Ui.kt`, both `strings.xml`, `app/build.gradle.kts` (1.4.0 / 14), `CHANGELOG.md`, `README.md` (feature row + icon credit + new screenshots EN/DE).
**Consumes:** `WidgetIcon`, `ColorPickerDialog`, `Keys.ICON`.

- [ ] `ConfigScreen`: `Column(fillMaxSize)` = title + `WidgetPreview` (pinned, preview also shows the icon before the label) + `Column(weight(1f).verticalScroll)` with three `ElevatedCard`/`Card`s titled `section_what` ("What?"/"Was?"), `section_goal` ("Goal"/"Ziel"), `section_look` ("Look"/"Aussehen"), then Cancel/Save row. Card padding 16.dp, spacing 12.dp, outer 20.dp.
- [ ] Icon picker: `FlowRow` of 48-dp circular toggles (first "no icon" = `Icons`-free empty circle with a slash glyph or the text "–"), selected one filled with the ring colour, icon tinted `onPrimary`/`onSurfaceVariant`; `semantics { contentDescription = stringResource(icon.label); selected = … }`.
- [ ] Colours: presets + a "+" swatch opening `ColorPickerDialog`; a custom (non-preset) colour shows as an extra selected swatch. HEX field removed from the screen.
- [ ] Opacity `Slider(colors = SliderDefaults.colors(thumbColor = Color(accent), activeTrackColor = Color(accent)))`.
- [ ] `ConfigInitial` + `save()` carry `icon: WidgetIcon?` (store `icon.id` or remove key).
- [ ] Verify: `.\gradlew.bat testDebugUnitTest lintRelease`; emulator: existing widget keeps settings and shows no icon; pick icon + custom colour; 4×1 / 2×2 / 4×2 light and dark; 200 % font; screenshots EN + DE into `docs/screenshots/{en,de}/`.
- [ ] Commit `Redesign setup screen with cards, icon picker and colour dialog; version 1.4.0`.
