# Design System Master File — Keuanganku (Android / Jetpack Compose)

> **Source:** Generated and refined with `ui-ux-pro-max` (`Personal Finance Tracker` palette + `Minimalism & Swiss Style` + `Financial Trust` typography + `jetpack-compose` stack rules + `pro-rules.md`).
> **Usage:** All UI tasks (`Theme.kt`, `HomeScreen`, `TransactionFormScreen`, `SummaryScreen`, `CategoryManagementScreen`, `SettingsScreen`) MUST follow these tokens and rules.

---

**Project:** Keuanganku  
**Platform:** Android Native (Jetpack Compose, Material 3)  
**Category:** Personal Finance Tracker  
**Style:** Minimalism & Swiss Style (clean, high-contrast, crisp surface hierarchy, tabular numbers, zero decorative bloat)

---

## 1. Color Tokens (Light & Dark Modes)

Use Material 3 `ColorScheme` + centralized `KeuangankuColors` semantic tokens (Dynamic Color optional/toggleable, with these exact brand tokens as the cohesive default/fallback so financial semantics remain crisp and trustworthy).

| Role | Light Hex | Dark Hex | Usage |
|------|-----------|----------|-------|
| **Primary** | `#1E40AF` (Trust Blue) | `#60A5FA` | Primary actions, active nav indicator, focused controls |
| **On Primary** | `#FFFFFF` | `#0F172A` | Text/icons on primary buttons & balance hero accent |
| **Primary Container** | `#DBEAFE` | `#1E3A8A` | Tonal highlights, active filter chip containers |
| **Background (Canvas)** | `#F8FAFC` (Slate 50 — never harsh `#FFFFFF` canvas) | `#0F172A` (Slate 900) | Screen background |
| **Surface / Card** | `#FFFFFF` | `#192134` | Elevated transaction & summary cards |
| **Surface Variant** | `#F1F5F9` (Slate 100) | `#222D45` | Subtle containers, month selector pill, chip resting state |
| **On Surface (Primary Text)** | `#0F172A` | `#F8FAFC` | Primary headings, amounts, titles (contrast >= 4.5:1) |
| **On Surface Variant (Muted)** | `#475569` (Slate 600) | `#94A3B8` (Slate 400) | Secondary labels, dates, optional notes (contrast >= 4.5:1) |
| **Outline / Divider** | `#E2E8F0` | `#2E3A54` | Hairline 1dp borders & dividers (visible in both modes) |
| **Income / Positive** | `#059669` (Emerald 600) | `#34D399` (Emerald 400) | `+Rp ...` amounts & income indicators (always paired with `+`) |
| **Income Container** | `#ECFDF5` | `#064E3B` | Subtle badge background for income icon/summary |
| **Expense / Negative / Destructive** | `#DC2626` (Red 600) | `#F87171` (Red 400) | `-Rp ...` amounts, negative balance, delete confirmation (always paired with `-`) |
| **Expense Container** | `#FEF2F2` | `#7F1D1D` | Subtle badge background for expense icon/summary |

---

## 2. Typography & Numerals

- **Style:** Clean Financial Sans (`FontFamily.SansSerif` / system geometric sans on Android; crisp weight hierarchy, zero cursive or decorative display fonts).
- **Tabular Numerals (`fontFeatureSettings = "tnum"`):** REQUIRED on every Rupiah amount, percentage, and summary figure so digits align vertically without horizontal jitter while typing or scrolling.
- **Scale & Hierarchy:**
  - **Hero Balance (`Sisa Uang`):** `32.sp`, `FontWeight.Bold`, `letterSpacing = (-0.5).sp`, `tnum`.
  - **Form Nominal Input:** `30.sp`, `FontWeight.Bold`, `tnum` — immediately scannable while typing.
  - **Section / Screen Titles:** `20.sp`–`22.sp`, `FontWeight.SemiBold`.
  - **Row Title / Amount:** `15.sp`–`16.sp`, `FontWeight.Medium` / `SemiBold`, `tnum`.
  - **Date Section Header / Labels:** `13.sp`, `FontWeight.Medium`, muted foreground (`>= 4.5:1`).
  - **Minimum text size:** Never below `12.sp`.

---

## 3. Spacing, Layout & Touch Rhythm (Android Native)

- **4/8dp spacing grid:** `4.dp` (tight), `8.dp` (inline/icon gap), `12.dp` (card internal element gap), `16.dp` (screen horizontal gutter & card padding), `24.dp` (major section gap).
- **Corner radii:** `16.dp` (Hero balance card, dialogs), `12.dp` (transaction cards, inputs, primary CTA), `20.dp` / pill (category filter chips, month selector).
- **Touch targets:** Minimum `48.dp x 48.dp` on all interactive buttons, month arrows (`<` / `>`), edit/delete category icon buttons, and transaction rows.
- **Safe areas & scroll clearance:** Respect `Scaffold` `innerPadding`, `imePadding()` on forms, and add bottom list padding (`88.dp`) on `HomeScreen` so the last transaction is never obscured behind the `[ + ]` FAB.

---

## 4. Icons & Visual Discipline (Anti-AI-Slop Rules)

- **Zero emojis as UI icons:** Never use emojis (`🍔`, `🚗`, `⚙️`) for categories, tabs, or settings. Use a single consistent vector icon family: **Material Rounded (`Icons.Rounded.*`)** with consistent sizing (`20.dp` inline, `24.dp` nav/actions).
- **No AI purple/pink gradients, glass blur clutter, or floating neon glows.** Use crisp flat/tonal elevation (`1.dp` hairline borders in both modes) and generous whitespace.
- **Never rely on color alone:** Income and expense always display explicit `+` / `-` prefixes and labels (`Masuk` / `Keluar`), and negative balance shows `-Rp ...` plus red emphasis.
- **Accessibility semantics:** Decorative icons paired with text use `contentDescription = null`; standalone icon buttons (`<`, `>`, Pengaturan, Tambah, Edit, Hapus) always have explicit Indonesian `contentDescription`.

---

## 5. Jetpack Compose Engineering Rules (`--stack jetpack-compose`)

- Use `LazyColumn` with stable `key = { ... }` for transaction lists, category breakdowns, and category management lists (never `Column.verticalScroll()` for dynamic lists).
- Use `sealed interface Route` / typed route objects for Navigation Compose rather than ad-hoc raw string concatenation where practical.
- Use one-shot `Channel<Event>` + `receiveAsFlow()` for navigation / snackbar events (never replay navigation events via `StateFlow` without consuming).
- Expose immutable `List` snapshots in `StateFlow` UI state (never `MutableList`).
- Keep centralized tokens in `Theme.kt` — zero hardcoded screen-level hex colors inside composables.
