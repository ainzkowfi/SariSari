---
name: ui-design
description: Design, implement, critique, or materially modify user interfaces in the Sari-Sari Android Jetpack Compose app. Use for screens, navigation, dialogs, sheets, components, forms, onboarding, layout, visual hierarchy, accessibility, adaptive behavior, motion, and UI polish. Do not load for unrelated database, repository, updater, or pure business-logic tasks unless they affect the interface.
---

# UI Design and Implementation Workflow

Use this skill for tasks that create or materially change a Sari-Sari interface. Always follow `/AGENTS.md` for architecture, theme source-of-truth paths, build/test commands, and invariants—do not restate them here.

## 1. Discover before designing

1. Inspect the target screen, neighboring screens, and relevant state in `SariSariApp.kt` and `StoreViewModel.kt`.
2. Check `StoreComponents.kt`, `Color.kt`, `Theme.kt`, and `Type.kt` for existing primitives and semantic tokens.
3. Identify relevant states: loading, zero-data empty, filtered-empty, error, success, disabled, focused, keyboard open (`WindowInsets.ime`), and destructive confirmation.

Ask the user only when an unknown genuinely blocks a safe or correct design; otherwise state brief assumptions.

## 2. Evaluate the task before picking UI

Write down (briefly, internally or in plan mode):

- Who is using this screen and in what context (e.g., busy sari-sari counter, bright daylight, one-handed phone use, or wide screen `>= 600.dp`)?
- What is the primary task and primary action?
- What information must be visible immediately, and what can be grouped, delayed, or removed?
- Which mistakes are likely (wrong qty/payment, duplicate barcode, accidental delete), and how does the UI prevent or recover from them?
- Can this problem be solved by removing clutter, renaming a label, or improving hierarchy instead of adding a new component?

## 3. Preserve the product's visual language

- Reuse established components (`MoneyText`, `HigCard`, `StatCard`, `StatusBadge`, `QtyStepper`, `EmptyState`, `SectionHeader`, `AppHeaderWash`) and typography roles (`DisplayMoneyStyle`, `KpiValueStyle`, `CardPriceStyle`, `LabelBadgeStyle`).
- Follow established screen conventions unless the user requests a change (e.g., Settings icon badges currently use one unified primary brand color on its soft container; `SariSariMascotVector` appears in onboarding and zero-data empty states in Sell, Stock, and Utang rather than as persistent counter decoration).
- Keep changes scoped to the task; explain any deliberate departure from existing patterns.

## 4. Contextual anti-slop guidelines

Avoid adding these by default:

- Repeated card containers around minor content groups.
- Extra badges, pills, dashboard metrics, or headings without a clear counter/owner decision need.
- Decorative gradients, heavy shadows, glass effects, icons, or mascots that compete with prices, totals, or primary actions.
- Ornamental or slow animations that delay checkout; keep motion functional (spatial continuity, state feedback) and avoid blocking user input.
- Wordy explanatory text or duplicate labels.
- Extra sheets, dialogs, or controls when simplification works better.

None of these are hard bans—use them when they demonstrably improve comprehension, feedback, navigation, accessibility, or deliberate brand identity.

## 5. Implement for real content and Android behavior

- **Realistic data:** Long product/debtor names (`maxLines`/`overflow`), large peso amounts (`MoneyText` tabular numerals), empty vs filtered-empty lists, missing barcodes/images, duplicate-barcode validation.
- **Insets & keyboard:** Handle `safeDrawing`, `statusBarsPadding()`, `navigationBars`, and `WindowInsets.ime` (`imePadding()` on content, hiding bottom nav/FABs when IME is open, `WindowInsets.navigationBars.union(WindowInsets.ime)` with `contentWindowInsets = { WindowInsets(0) }` on `ModalBottomSheet`, and clearing focus/IME on step transitions away from inputs).
- **Recovery & safeguards:** Confirm destructive actions (`AlertDialog`), provide undo where fast recovery helps (e.g., cart item removal), and handle system Back via `BackHandler` in custom overlays without losing state unexpectedly.
- **Accessibility:** `48.dp` minimum touch targets (put `minimumInteractiveComponentSize()` before custom sizes/clickables; do not shrink `IconButton` or clickable `Surface` below `48.dp`), meaningful `contentDescription` (`null` if purely decorative), `snake_case` `testTag`s, status conveyed by text/icon as well as color, `dp`/`sp` scaling, and respect for reduced-motion needs where custom continuous/transition animations are added.

## 6. Verify honestly and test appropriately

1. Compile (`compile_applet` in AI Studio Build, or `./gradlew :app:assembleDebug` via CLI).
2. Run `./gradlew :app:testDebugUnitTest` when state, validation, or UI-driving logic changes. Where helpful for critical flows, consider adding JVM Compose UI tests (`androidx.compose.ui.test.junit4` + Robolectric are already in `app/build.gradle.kts`).
3. Review every applicable item in [references/visual-qa-checklist.md](references/visual-qa-checklist.md).
4. **Never claim visual or device inspection** if no emulator/screenshot tool was used—mark `[Runtime]` items **Not verified** and list concise manual checks for the user's device or streaming emulator.

## 7. Completion report

State concisely: what changed and why, which tokens/components were reused, build and test results, whether rendered UI was actually inspected, and any remaining unverified checks or concerns.
