# Streak Ring 1.4 – icons and a redesigned setup screen

Approved in conversation on 2026-12-11.

## Why

Widgets for different streaks look alike; an icon (cigarette, alcohol, pills, …) makes them recognisable
at a glance. The setup screen is a long, flat list with a technical HEX field; it should be grouped,
calmer and easier to use.

## Goals

- **Icon per widget**, optional ("No icon" is the default, also for existing widgets). 20 Material Symbols
  (Rounded, 24 px, Apache 2.0, from github.com/google/material-design-icons, credited in the README):
  `smoke_free, vaping_rooms, no_drinks, medication, pill, syringe, casino, sports_esports, smartphone,
  cookie, fastfood, coffee, fitness_center, healing, favorite, child_care, pets, work, star, flag`.
- **In the widget** the icon sits small, tinted in the ring colour, directly before the label in the 4×1
  (where the title shows), 2×2 and 4×2 layouts. 2×1 shows no title and no icon. With an icon but no
  label, the icon shows alone. The icon is decorative for TalkBack (`contentDescription = null`).
- **Setup screen**: the preview stays pinned at the top while the form scrolls; the form is grouped into
  three cards: **What?** (label, icon picker, date, time), **Goal** (milestone section as today),
  **Look** (colour presets + "+" custom colour, light/dark, opacity).
- **Custom colour dialog** opened from "+": hue bar and a saturation/brightness field with live swatch;
  a small HEX field inside the dialog for exact values. The old HEX field on the screen goes away.
- **Opacity slider** uses the chosen ring colour.
- English and German texts for everything new.

## Non-goals

- Restart with record, new overview, countdown (1.5).
- No icon in the 2×1 layout; no custom/uploaded icons.

## Anti-goals

- Existing widgets must keep all settings; unknown or missing icon ids render as "no icon".
- No regression of the session-free rendering on Samsung; no large bitmaps per update (icons are vectors).

## Approaches

1. **Vector drawables + stored icon id (chosen).** Each icon is a `res/drawable/ic_streak_<id>.xml`; the
   widget stores a stable string id under a new preference key `icon`. Glance draws the drawable tinted.
   Cheap, sharp at every size, no new dependency.
2. Compose `material-icons-extended`. Only works in Compose UI, not in Glance widgets, and adds a large
   dependency.
3. Rendering icons into bitmaps per update. Contradicts the "no bitmaps per update" rule.

For the colour dialog: a hand-drawn Compose picker (Canvas, HSV) over a third-party colour-picker library,
to avoid a dependency for ~150 lines of UI.

## Left to the builder

- Exact icon size per layout, card styling within Material 3, wording of the new texts.
