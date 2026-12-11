# Streak Ring 1.3 – rename and localisation

Approved in conversation on 2026-12-11.

## Why

"Time since…" is generic and hard to find, and its English name clashes with a German-only UI.
The app gets its own name, **Streak Ring**, and an English UI so it can reach users outside
Germany. 1.3 is the first of three releases: 1.4 brings the redesigned config screen and icons,
1.5 brings restart with record, a richer overview and countdown mode.

## Goals

- The visible name is "Streak Ring" everywhere: launcher, widget picker, app title, README, GitHub.
- Every visible text lives in string resources. **English is the default** (`values/`), German is a
  translation (`values-de/`). The app follows the system language; other languages fall back to English.
- Per-app language on Android 13+ (`localeConfig`), so a German phone can run the app in English.
- The elapsed-time text drops zero units: "1 J 0 Mon 0 T" becomes "1 J" / "1 y",
  "1 Mon 14 T 0 Std" becomes "1 Mon 14 T" / "1 mo 14 d". The ring centre gets a space: "18 T" / "18 d".
- Dates use the locale's own format instead of the fixed "dd.MM.yyyy, HH:mm".
- The GitHub repo is renamed to `arboco79/streak-ring` (GitHub redirects old links); description,
  topics, README (EN + DE), screenshots (one English and one German set) and hero image are updated.

## Non-goals

- No icons, config redesign, restart/record, overview redesign or countdown (1.4/1.5).
- The application ID `de.zeitseit.widget` and the stored preference keys/values (`MODE_TAG = "tag"`,
  `MODE_ZIEL = "ziel"`, key names) stay unchanged; changing them would break updates and existing widgets.
- The local folder `D:\Android\time-since-widget` stays; renaming it would break the running session.

## Anti-goals

- Existing widgets must not lose their settings after the update.
- No regression in the Samsung session-free rendering or release-build R8 behaviour.

## Approaches

1. **Resources + small word provider (chosen).** `TimeFormat` stays pure Kotlin and testable; it gets
   its words (unit abbreviations, plurals, "of …", "goal …", "left …") through a `TimeWords` interface.
   The app implements it from `Resources` (strings and plurals); tests implement it by reading the real
   `values/strings.xml` and `values-de/strings.xml`, so the actual translations are tested on the JVM.
2. Hard-coded DE/EN word tables in Kotlin. Simpler, but breaks the "all texts in strings.xml" rule and
   makes further languages a code change.
3. Robolectric tests against real resources. Most faithful, but adds a heavy test dependency for little gain.

## Decided details

- German grammar stays correct: dative in "von 30 Tagen"; English "of 30 days".
- Goal unit labels come from plurals (`1 Woche` / `2 Wochen`, `1 week` / `2 weeks`).
- Widget mode label in the widget's content description: "Day"/"Milestone" vs "Tag"/"Meilenstein".
- CLAUDE.md is updated: English default, German translation.

## Left to the builder

- Exact English abbreviations (proposal: `d`, `h`, `min`, `mo`, `y`) and wording of help texts.
- Screenshot composition; reuse of the existing hero layout with the new name.
