# Sari-Sari — Project & UI Guidance

Concise, always-active rules for all work in this repository. For tasks that create, redesign, or materially change any screen, dialog, sheet, or reusable component, load `.agents/skills/ui-design/SKILL.md` and run its visual QA checklist before finishing.

## Product and architecture

- **App:** Sari-Sari — offline-first, light-mode-only sari-sari store POS (`applicationId = "com.aistudio.sarisari.tndkhp"`, `namespace = "com.example"`, Room v9, `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`).
- **Stack:** Kotlin, Jetpack Compose, Material 3, Room (`KSP`), Navigation Compose, DataStore Preferences, CameraX + ML Kit Barcode Scanning, Coil, Coroutines / `StateFlow`.
- **Architecture:** Single-module MVVM.
  - Entry & edge-to-edge light system bars: `app/src/main/java/com/example/MainActivity.kt`
  - App shell & routing: `app/src/main/java/com/example/sarisari/ui/SariSariApp.kt` (private `StoreTab` enum with string routes `"sell"`, `"stock"`, `"utang"`, `"insights"`; overlays such as Current Sale, Scanner, and Onboarding Replay use boolean/state flags)
  - State holder: `app/src/main/java/com/example/sarisari/ui/StoreViewModel.kt`
  - Repository layer: `app/src/main/java/com/example/sarisari/data/repository/StoreRepository.kt`
  - Local persistence: `app/src/main/java/com/example/sarisari/data/local/` (`StoreDatabase.kt`, `StorePreferences.kt`, `ProductImageStorage.kt`, `entity/`, `dao/`, `dto/`)
  - Hardware & updates: `app/src/main/java/com/example/sarisari/scanner/`, `app/src/main/java/com/example/sarisari/update/`
  - Feature UI: `app/src/main/java/com/example/sarisari/ui/{sell,stock,utang,insights,inventory,restock,onboarding}/`
- **Form factors:** Vertical phone layout primary; switches to `NavigationRail` when `maxWidth >= 600.dp`.

## Design-system source of truth

- **Colors:** `app/src/main/java/com/example/ui/theme/Color.kt` (light-mode only; do not duplicate hex values in docs or Composables).
- **Theme & semantic tokens:** `app/src/main/java/com/example/ui/theme/Theme.kt` (`SariSariTheme`, `StoreTheme.semantics`, `AppHeaderWash`).
- **Typography:** `app/src/main/java/com/example/ui/theme/Type.kt` (`Typography`, `DisplayMoneyStyle`, `KpiValueStyle`, `CardPriceStyle`, `LabelBadgeStyle`).
  - **Typography trap:** `app/src/main/res/font/inter.ttf` and `plus_jakarta_sans.ttf` are unused single-weight (400) static TTFs; `Type.kt` intentionally uses `FontFamily.SansSerif` so weights 400–700 render distinctly. Do not wire those bundled TTFs into `Type.kt`.
- **Shared components:** `app/src/main/java/com/example/sarisari/ui/components/`
  - `StoreComponents.kt`: `MoneyText`, `HigCard`, `StatCard`, `StatusBadge`, `QtyStepper`, `EmptyState`, `SectionHeader`
  - Specialized: `FloatingBlobNavBar.kt`, `SpeedDialFab.kt`, `AlphabetIndexRail.kt`, `PosKeypad.kt`, `DebtorPickerDialog.kt`, `SaleTicketDialog.kt`, `ReceiptImageExporter.kt`, `StoreCharts.kt`, `UpdateDialog.kt`

## Core rules

- **Reuse before creating:** Check `StoreComponents.kt`, existing theme tokens, and neighboring screens before adding new components or tokens.
- **No new hardcoded colors:** In new or modified Composables, use `MaterialTheme.colorScheme` or `StoreTheme.semantics` instead of hex literals. (A few pre-existing literals exist in `InsightsAnalyticsComponents.kt` and `SpeedDialFab.kt`; leave unrelated files alone unless tasked.)
- **Scoped changes & no unnecessary dependencies:** Do not introduce new libraries, fonts, product flavors, or unrelated visual refactoring without a concrete product need.
- **Task-first anti-slop:** Do not add cards, badges, gradients, shadows, decorative icons, illustrations, or animations by default; keep them only when they serve clarity, feedback, hierarchy, or deliberate product identity.
- **Platform & accessibility baseline:** Use `48.dp x 48.dp` minimum touch targets, non-null `contentDescription` for meaningful icons/images, `Modifier.testTag("snake_case_id")` on primary interactive controls, `ActivityResultContracts.PickVisualMedia` (no broad storage permissions), and `BackHandler` on custom overlays.
- **System invariants:** Never modify `debug.keystore`, `debug.keystore.base64`, or `signingConfigs` in `app/build.gradle.kts`. Never create or edit `local.properties`.

## Build, test, and verification

- **Compile (CLI):** `./gradlew :app:assembleDebug` (in AI Studio Build, prefer the `compile_applet` tool).
- **Unit & Robolectric tests:** `./gradlew :app:testDebugUnitTest` (tests in `app/src/test/java/com/example/`; `isIncludeAndroidResources = true` and `androidx.compose.ui.test.junit4` are already configured for local JVM tests).
- **Optional full lint (slower):** `./gradlew :app:lintDebug` (not needed for routine compilation checks).
- **Runtime limitation:** Cloud build environments have **no Android emulator or ADB**. Never run `adb` or `androidTest` instrumented tests, and never claim a UI was visually inspected on-device or in an emulator; mark runtime visual checks as **Not verified** and list remaining manual checks.
