---
name: "Debts — Notebook Ledger Design System"
description: "Calm, notebook-inspired Material 3 design system for a personal debt and loan tracker on Android phone and Linux desktop."
---

## Overview

Debts is a personal, single-user debt and loan ledger designed for Android phones and Linux desktops from one Compose Multiplatform codebase. The interface feels like a well-kept paper notebook: quiet, legible, and free of financial-app noise. Numbers are the primary visual element, set in tabular figures and right-aligned so balances scan effortlessly. Direction is never communicated by color alone—every balance and entry pairs a clear label ("Owes me", "I owe", "Settled") or explicit sign (`+` / `-`) with its tonal role. There are no gradients, glassmorphism, decorative illustrations, or nested cards.

## Colors

The palette pairs a calm fountain-pen slate-blue primary (`#133347` in light mode, `#ACCAE3` in dark mode) with neutral paper-toned surfaces (`#FAF9FB` in light mode, `#121315` in dark mode). Semantic direction tokens distinguish incoming balances (`owed-to-me`, sage-forest) from outgoing balances (`i-owe`, warm terracotta), always paired with explicit text labels or signs. Every foreground/background pair meets WCAG AA contrast (>= 4.5:1 for text, >= 3:1 for large numbers and UI controls).

```yaml
colors:
  light:
    primary: "#133347"
    on-primary: "#FFFFFF"
    primary-container: "#2C4A5E"
    on-primary-container: "#E5F2FF"
    secondary: "#556069"
    on-secondary: "#FFFFFF"
    secondary-container: "#D8E4EF"
    on-secondary-container: "#121D24"
    tertiary: "#47290E"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FFDCC3"
    on-tertiary-container: "#2E1500"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#410002"
    owed-to-me: "#1E5E3E"
    on-owed-to-me: "#FFFFFF"
    owed-to-me-container: "#E2F0E8"
    on-owed-to-me-container: "#14432C"
    i-owe: "#9A3F20"
    on-i-owe: "#FFFFFF"
    i-owe-container: "#FBEAE3"
    on-i-owe-container: "#6E2A12"
    background: "#FAF9FB"
    on-background: "#1A1C1D"
    surface: "#FAF9FB"
    surface-dim: "#DADADB"
    surface-bright: "#FAF9FB"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F4F3F5"
    surface-container: "#EEEDEF"
    surface-container-high: "#E9E8E9"
    surface-container-highest: "#E3E2E4"
    on-surface: "#1A1C1D"
    surface-variant: "#DEE3E9"
    on-surface-variant: "#42474C"
    outline: "#72787D"
    outline-variant: "#C2C7CD"
    inverse-surface: "#2F3032"
    inverse-on-surface: "#F1F0F2"
    inverse-primary: "#ACCAE3"
    scrim: "#000000"
  dark:
    primary: "#ACCAE3"
    on-primary: "#133346"
    primary-container: "#2C4A5E"
    on-primary-container: "#E5F2FF"
    secondary: "#BDC8D2"
    on-secondary: "#27323A"
    secondary-container: "#3D4851"
    on-secondary-container: "#E7F2FD"
    tertiary: "#EEBD97"
    on-tertiary: "#47290E"
    tertiary-container: "#613F22"
    on-tertiary-container: "#FFDCC3"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    owed-to-me: "#8AD4AB"
    on-owed-to-me: "#0B3822"
    owed-to-me-container: "#174B31"
    on-owed-to-me-container: "#CBEED9"
    i-owe: "#F4B097"
    on-i-owe: "#551D0A"
    i-owe-container: "#6E2A12"
    on-i-owe-container: "#FBEAE3"
    background: "#121315"
    on-background: "#E3E2E4"
    surface: "#121315"
    surface-dim: "#121315"
    surface-bright: "#38393B"
    surface-container-lowest: "#0D0E10"
    surface-container-low: "#1A1C1D"
    surface-container: "#1E2021"
    surface-container-high: "#292A2C"
    surface-container-highest: "#343536"
    on-surface: "#E3E2E4"
    surface-variant: "#42474C"
    on-surface-variant: "#C2C7CD"
    outline: "#8C9196"
    outline-variant: "#42474C"
    inverse-surface: "#E3E2E4"
    inverse-on-surface: "#2F3032"
    inverse-primary: "#446277"
    scrim: "#000000"
```

## Typography

**Wix Madefor Display** is used for screen titles and hero balance amounts, **Instrument Sans** is used for all interface labels, person names, and notes, and **Spline Sans Mono** is available for keyboard shortcut hints and technical timestamps. All currency amounts and dates use `fontFeature: "tnum"` (tabular figures) so columns align vertically. Material Symbols Outlined is the single icon set used across Android and Linux desktop.

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 40px
    fontWeight: 600
    lineHeight: 48px
    letterSpacing: -0.5px
    fontFeature: "tnum"
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 32px
    fontWeight: 600
    lineHeight: 40px
    letterSpacing: -0.25px
    fontFeature: "tnum"
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 36px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Built on a strict 4px base grid (with 8px primary rhythm). All interactive touch targets are at least `48px` (`48dp` in Compose) in height and width on both phone and desktop.

- **Phone (`412 × 915`)**: Single-column layout with `16px` horizontal page margins. Primary actions ("Add person", "I gave", "I received", numeric keypad) sit in the lower thumb zone. Modal forms open as bottom sheets.
- **Desktop (`1200 × 800`)**: Master-detail split layout with a `360px`–`400px` people list pane on the left and a fluid person detail pane on the right, separated by a `1px` `outline-variant` divider. Forms and confirmations open as centered dialogs instead of bottom sheets. When the desktop window narrows below `720px`, the split pane collapses to the single-column phone layout.

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 24px
  2xl: 32px
  3xl: 48px
```

## Elevation & Depth

Flat, tonal layering with zero drop shadows on resting surfaces and zero glass or blur effects. Hierarchy is established by stepping between `surface`, `surface-container-low`, and `surface-container`, plus crisp `1px` `outline-variant` hairlines. Avoid placing cards inside cards; use subtle horizontal dividers (`outline-variant`) inside a single container or list. Modal dialogs and bottom sheets use `surface-container-lowest` (light) or `surface-container-high` (dark) over a `scrim` at 40% opacity.

## Shapes

Restrained, notebook-card corners: `8px` for compact chips and keypad keys, `12px` for inputs, list rows, and buttons, `16px` for summary containers and dialogs, and `24px` for mobile bottom-sheet top corners.

```yaml
rounded:
  none: 0px
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp and immediate, matching Jetpack Compose Material 3 defaults without decorative bounce. Interactive state changes (hover, press, focus ring) complete in `100ms`, while dialogs and bottom sheets enter in `220ms` with standard decelerate easing and exit in `150ms`.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone**: Calm, direct, and matter-of-fact. Never celebratory, scolding, or jargon-heavy.
- **Capitalisation**: Sentence case across all headings, buttons, list labels, and settings.
- **Terminology**: Use "People", "Record", "Monthly charge", "Owes me", "I owe", and "Settled". Never use "Transactions", "Accounts", "Debtors", or "Portfolio".
- **Action Labels**: Verb-first and outcome-clear: "I gave", "I received", "Add person", "Save record", "Back up now", "Restore backup".
- **Numbers & Dates**: Always tabular figures (`tnum`), currency symbol prefix, two decimal places (`142.50 MAD`), and concise dates (`24 Dec 2026`, `Today`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
