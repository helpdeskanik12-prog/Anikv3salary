# Architecture — Grade-3 Salary, Attendance, Pay Slip & ID Card App

## Principles
- **100% offline**: Zero network calls, no server, no login, no ads, no analytics. `INTERNET` and `ACCESS_NETWORK_STATE` permissions are explicitly stripped via `tools:node="remove"` in `AndroidManifest.xml` and verified in CI using `aapt2 dump permissions`.
- **Single source of truth for money**: All salary math lives in `domain/calculator` (pure Kotlin, zero Android imports, `BigDecimal` only, rounded to 2 decimals only for display).
- **Immutable month snapshots**: Each month stores its own snapshot of salary settings so future rate changes never modify past months or pay slips.
- **Bengali-first UI**: All visible text resides in string resources (`res/values/strings.xml`), formatted with Bengali numerals, month names, weekday names, and the `৳` currency symbol using the bundled `Noto Sans Bengali` font.

## Layers (MVVM + Clean Architecture)
- `core/` — Theme (Material 3 light/dark, Noto Sans Bengali), Bengali date/money utilities, file helpers, shared UI components.
- `domain/` — Pure Kotlin models, `SalaryCalculator`, and use cases. No Android SDK dependencies.
- `data/` — Room database, DAOs, entities, DataStore preferences, repositories, encrypted backup/restore, Excel zip/XML importer, OCR pipeline (planned Phases 3, 7, 8).
- `feature/` — Jetpack Compose screens & ViewModels grouped by screen:
  - `dashboard` — Month switcher, net pay card, worked days, OT hours, quick "আজকের হাজিরা"
  - `setup` — Monthly salary rate snapshot editor
  - `attendance` — Calendar & list view, fast day editor, bulk select
  - `summary` — Attendance counts, earnings, deductions, manual overrides
  - `payslip` — A4 Bengali PDF generator using Android `PdfDocument`
  - `identity` — Manual profile fields, photos, custom fields
  - `scanner` — CameraX capture + ML Kit (Latin) + Tesseract (`ben` + `eng`) review flow
  - `history` — Multi-month history and comparison chart
  - `settings` — Default rates, theme, PIN/biometric lock, encrypted backup/restore, CSV/Excel import-export
- `di/` — Hilt dependency injection modules.

## Signing & CI/CD
- All builds run on GitHub Actions (`.github/workflows/build-apk.yml`).
- Every release uses the same fixed signing key stored in GitHub Secrets so updates install seamlessly over previous versions without losing data.
- `versionCode` increments automatically on every CI build (`GITHUB_RUN_NUMBER`).
