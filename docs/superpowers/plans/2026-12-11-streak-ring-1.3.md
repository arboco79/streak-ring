# Streak Ring 1.3 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rename the app to Streak Ring, move every visible text into string resources with English as default and German as translation, and drop zero units from the time display.

**Architecture:** `TimeFormat` stays pure Kotlin. It receives its words through a `TimeWords` interface keyed by two enums (`W` for texts, `P` for plurals) whose lowercase names equal the resource names. The app implements `TimeWords` from `Resources`; unit tests implement it by parsing the real `values/strings.xml` and `values-de/strings.xml`, so translations are tested on the JVM.

**Tech Stack:** Kotlin, Compose, Glance 1.2.0, AGP 9.5.3, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-11-streak-ring-1.3-design.md`

## Global Constraints

- Application ID `de.zeitseit.widget`, package names, preference keys and stored values (`"tag"`, `"ziel"`) do not change.
- English is the default locale (`values/`), German is `values-de/`. Visible name "Streak Ring" in both.
- No hardcoded user-visible strings remain in Kotlin (except the `✓` glyph and number formats).
- Version 1.3.0, versionCode 13. Release asset `StreakRing.apk`, CI artifact `StreakRing-apk`.
- Commits without Claude attribution trailers (user rule).

## Review Focus

- **Existing widgets after update:** a 1.2.1 widget (German prefs) must render unchanged apart from text format → covered by keeping keys; check on emulator by installing 1.2.1 first, then 1.3.0 over it (Task 4).
- **All-zero durations:** `human` and `span` of 0 ms must show "0 Min" / "0 min", never an empty string → test in Task 1.
- **Missing translation:** every `W`/`P` key must exist in both XML files → test in Task 1.
- **German phone, English app (per-app language):** the widget is rendered by the app process with the app locale → check on emulator via Settings → Apps → Streak Ring → Language (Task 4).
- **Font scale 200 %:** longer English/German strings must not break the wide widget → screenshot check in Task 4.

---

### Task 1: TimeWords and localised TimeFormat

**Files:**
- Create: `app/src/main/java/de/zeitseit/widget/TimeWords.kt`
- Modify: `app/src/main/java/de/zeitseit/widget/TimeFormat.kt`
- Create: `app/src/main/res/values-de/strings.xml`; Modify: `app/src/main/res/values/strings.xml`
- Create: `app/src/test/java/de/zeitseit/widget/XmlTimeWords.kt`
- Modify: `app/src/test/java/de/zeitseit/widget/TimeFormatTest.kt`

**Interfaces:**
- Produces:
  - `enum class W { YEARS_SHORT, MONTHS_SHORT, DAYS_SHORT, HOURS_SHORT, MINUTES_SHORT, OF_GOAL, GOAL_SUB, GOAL_REACHED, GOAL_DONE, UNTIL_NEXT_DAY, STARTS, START_AT, START_IN, SINCE }`
  - `enum class P { DAY_LABEL, GOAL_DAYS, GOAL_WEEKS, GOAL_MONTHS, GOAL_YEARS, GOAL_DAYS_DATIVE, GOAL_WEEKS_DATIVE, GOAL_MONTHS_DATIVE, GOAL_YEARS_DATIVE }`
  - `interface TimeWords { val locale: Locale; fun text(key: W, vararg args: Any): String; fun plural(key: P, count: Int): String }`
  - `GoalUnit` loses its German strings; `Goal.label(words)` and `Goal.labelDative(words)` replace the properties.
  - `TimeFormat.human(start, now, words, zone)`, `span(ms, words)`, `formatDateTime(ms, words, zone)`, `state(start, now, mode, words, zone, goal)`.
  - Resource names = enum name lowercased (`W.YEARS_SHORT` → `years_short`, `P.GOAL_DAYS_DATIVE` → `goal_days_dative`).

| Key | en | de |
|---|---|---|
| years_short | `%d y` | `%d J` |
| months_short | `%d mo` | `%d Mon` |
| days_short | `%d d` | `%d T` |
| hours_short | `%d h` | `%d Std` |
| minutes_short | `%d min` | `%d Min` |
| of_goal | `of %s` | `von %s` |
| goal_sub | `Goal %1$s · %2$s left` | `Ziel %1$s · noch %2$s` |
| goal_reached | `Goal reached` | `Ziel erreicht` |
| goal_done | `%s done` | `%s geschafft` |
| until_next_day | `%1$s left until day %2$d` | `noch %1$s bis Tag %2$d` |
| starts | `starts` | `startet` |
| start_at | `Start %s` | `Start %s` |
| start_in | `in %s` | `in %s` |
| since | `since %s` | `seit %s` |
| day_label (plural, no number) | day / days | Tag / Tage |
| goal_days / _dative | `%d day(s)` both | `%d Tag/Tage` · dative `%d Tag/Tagen` |
| goal_weeks / _dative | `%d week(s)` | `%d Woche/Wochen` (same) |
| goal_months / _dative | `%d month(s)` | `%d Monat/Monate` · dative `%d Monat/Monaten` |
| goal_years / _dative | `%d year(s)` | `%d Jahr/Jahre` · dative `%d Jahr/Jahren` |

Automatic goals become `(days, P, amount)` pairs: 7→weeks 1, 14→weeks 2, 30/50/100/200→days, 365→years 1, 500→days, 730→years 2, 1000→days, beyond → years n.

- [ ] **Step 1: Write `XmlTimeWords(dir: String, locale: Locale)`** in the test source set: parses `src/main/res/<dir>/strings.xml` (`<string>` and `<plurals>`, unescaping `\'`), `plural` picks `one` for count 1 else `other`, then formats with `String.format(locale, …)`. Constants `DE = XmlTimeWords("values-de", Locale.GERMANY)`, `EN = XmlTimeWords("values", Locale.US)`.
- [ ] **Step 2: Rewrite the tests** so every existing call passes `DE` and keeps today's German expectations, except the format changes below; add English twins and new cases:
  - `"28 T"` for 31 Jan → 28 Feb (was `"28 T 0 Std 0 Min"`); `"1 Mon 1 T"` for 31 Jan → 1 Mar.
  - `"1 J"` for 2025-01-01 → 2026-01-01; `"1 J 3 T"` for 2025-01-01 → 2026-01-04.
  - `"0 Min"` for future start and for `span(-1)`; `"18 Std"` for `span(18 * H)`.
  - Day mode `big == "4 T"`, `sub == "noch 18 Std bis Tag 5"`.
  - EN: `"4 d 2 h 25 min"`, `"1 y 2 mo 3 d"`, `big == "4 d"`, `label == "days"`, `"of 30 days"`, `"Goal 90 days · 80 d left"`, `"Goal reached"`, `"10 days done"`.
  - `formatDateTime(ms(2026,11,22,8), DE)` == `"22.11.2026, 08:00"`; EN result contains `"2026"`.
  - `every key exists in both languages`: for each `W` and `P`, both XML files define it.
- [ ] **Step 3: Run** `.\gradlew.bat testDebugUnitTest` → compile failure (no `TimeWords`).
- [ ] **Step 4: Implement** `TimeWords.kt` and the new `TimeFormat` signatures. Zero-dropping rule: build the unit list (largest first, same three-unit windows as today), drop parts equal to 0, and if nothing is left return `minutes_short` with 0. `span` uses the same rule with its two units. Day-mode `big` = `text(DAYS_SHORT, d)`. `formatDateTime` uses `DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(words.locale)`, except German, which keeps the pattern `dd.MM.yyyy, HH:mm` (CLDR medium German gives the same).
- [ ] **Step 5: Run** `.\gradlew.bat testDebugUnitTest` → all pass.
- [ ] **Step 6: Commit** `Localise TimeFormat through TimeWords; drop zero units`.

### Task 2: UI and widget strings, ResTimeWords, locale config

**Files:**
- Modify: `Ui.kt`, `ZeitWidget.kt`, `TimeWords.kt` (add `ResTimeWords(context)`), both `strings.xml`
- Create: `app/src/main/res/resources.properties` (`unqualifiedResLocale=en-US`)
- Modify: `app/build.gradle.kts` (`androidResources { generateLocaleConfig = true; localeFilters += listOf("en", "de") }`)

**Interfaces:**
- Consumes: Task 1 `TimeWords`, `W`, `P`.
- Produces: `class ResTimeWords(context: Context) : TimeWords` mapping each enum via an exhaustive `when` to `R.string`/`R.plurals`; locale = `context.resources.configuration.locales[0]`.

New string keys (en / de), all used via `stringResource`/`context.getString`:
`app_name` Streak Ring / Streak Ring · `widget_name` Streak Ring / Streak Ring · `widget_description` Shows how long it has been. Tap to switch between day and milestone. / Zeigt, wie lange etwas her ist. Antippen wechselt zwischen Tag und Meilenstein. · `main_intro` (the three-sentence intro) · `add_widget` Add widget to home screen / Widget zum Startbildschirm hinzufügen · `add_widget_unsupported` · `your_widgets` · `no_widgets` · `untitled` · `not_set_up` · `edit` · `milestone` · `goal_auto` · `goal_custom` · `goal_amount` · `goal_amount_error` (`%d` = max) · `goal_hint_custom` · `goal_hint_auto` · `config_title` · `start_time` · `label_optional` · `time_suffix` (en `%s`, de `%s Uhr`) · `ring_color` · `custom_color` · `background` · `light` · `dark` · `opacity` (`%d %%`) · `opacity_hint` · `cancel` · `save` · `widget_tap_to_set_up` · `mode_day` · `mode_milestone` · `widget_a11y_mode` (en `View %s, tap to switch`, de `Ansicht %s, antippen zum Wechseln`). English wording is the builder's call; German keeps today's text verbatim.

- [ ] **Step 1:** Replace every hardcoded string listed by `grep -n '"[^"]*[A-Za-zäöüß ]\{3,\}' Ui.kt ZeitWidget.kt` with resources; pass `ResTimeWords(context)` into every `TimeFormat` call; date/time chips use `ofLocalizedDate(FormatStyle.MEDIUM)` / `ofLocalizedTime(FormatStyle.SHORT)` plus `time_suffix`.
- [ ] **Step 2: Verify** `grep` above returns only comments/keys; `.\gradlew.bat testDebugUnitTest lintRelease` → green, no new lint warnings (incl. `MissingTranslation`).
- [ ] **Step 3: Commit** `Move all visible texts to resources, add English`.

### Task 3: Rename to Streak Ring (code, CI, docs)

**Files:** `app/build.gradle.kts` (versionCode 13, versionName 1.3.0), `.github/workflows/build-apk.yml` (`StreakRing.apk`, artifact `StreakRing-apk`, release name `Streak Ring v…`, English release body), `CHANGELOG.md` (1.3.0 entry: rename, English, zero units, per-app language), `D:\Android\CLAUDE.md` (§2 strings rule: English default; §9 project row: Streak Ring, repo `arboco79/streak-ring`).

- [ ] **Step 1:** Apply the edits. **Step 2:** `.\gradlew.bat assembleRelease` succeeds. **Step 3:** Commit `Rename app to Streak Ring, version 1.3.0`.

### Task 4: Device check

- [ ] Update path: install the GitHub 1.2.1 APK on the emulator, set up a widget (title, colour, custom goal), then install the 1.3.0 APK from the PR's CI artifact over it (both signed with the release key) → the widget keeps title, date, colour and goal.
- [ ] Check DE and EN (`adb shell cmd locale set-app-locales de.zeitseit.widget --locales en`), font scale 2.0, all widget sizes; screenshot each.

### Task 5: Screenshots, README, repo

- [ ] New screenshots EN + DE (`docs/screenshots/en/*.png`, `docs/screenshots/de/*.png`), new `hero.png` with "Streak Ring".
- [ ] README: title Streak Ring, all links `arboco79/streak-ring`, `StreakRing.apk`, EN images in EN part, DE images in DE part.
- [ ] After merge approval: `gh repo rename streak-ring`, update description/topics, `git remote set-url origin https://github.com/arboco79/streak-ring.git`. Social preview upload stays with the user.
