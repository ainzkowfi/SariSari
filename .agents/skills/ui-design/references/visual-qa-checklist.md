# Visual QA Checklist for UI Changes

Use after any meaningful UI change in Sari-Sari. Record one status per applicable item: **Pass**, **Fail**, **N/A**, or **Not verified**.

- **`[Code]`** items can be assessed from source code inspection or automated tests.
- **`[Runtime]`** items require rendering in a real device, emulator, or screenshot harness. In environments without an emulator/ADB, mark every **`[Runtime]`** item **Not verified**—never treat compilation or source review as a pass.

## A. Task and hierarchy

- [ ] `[Code]` Screen's primary task and primary CTA are clearly identifiable in layout order and emphasis.
- [ ] `[Code]` Counter-critical values (prices, totals, stock status, balances) are prioritized over secondary metadata.
- [ ] `[Code]` Labels use plain, consistent retail terminology (Sell, Stock, Utang, Insights, etc.) with no duplicate headings or filler copy.
- [ ] `[Runtime]` First-glance visual hierarchy reads clearly in context without competing focal points.

## B. Design-system consistency

- [ ] `[Code]` New/modified Composables use `MaterialTheme.colorScheme` and `StoreTheme.semantics` (no new hardcoded hex literals).
- [ ] `[Code]` Typography reuses `Type.kt` roles (`DisplayMoneyStyle`, `KpiValueStyle`, `CardPriceStyle`, `LabelBadgeStyle`, `Typography`) and `FontFamily.SansSerif` (does not wire unused static TTFs in `res/font/`).
- [ ] `[Code]` Peso values use `MoneyText` or `fontFeatureSettings = "tnum"` to prevent column jitter.
- [ ] `[Code]` Existing components in `StoreComponents.kt` and `ui/components/` were checked and reused before introducing new ones.
- [ ] `[Code]` Any new visual pattern or departure from neighboring screens is explained and scoped strictly to the task.

## C. Layout, content, and insets

- [ ] `[Code]` Horizontal padding (`16.dp` screens / `20.dp` sheets, or matching neighboring screen) and spacing are consistent.
- [ ] `[Code]` Dynamic labels specify safe `maxLines` and `overflow` (e.g., `TextOverflow.Ellipsis`) where truncation could break rows.
- [ ] `[Code]` Zero-data empty, filtered-empty, sparse, and large-list states are each handled explicitly.
- [ ] `[Code]` `safeDrawing` / `statusBarsPadding()` / `navigationBars` / `imePadding()` insets are applied without stacking duplicate `WindowInsets` (on `ModalBottomSheet`, check `contentWindowInsets = { WindowInsets(0) }` + `navigationBars.union(ime)`).
- [ ] `[Code]` Phone (`< 600.dp`) and wide/tablet (`>= 600.dp` `NavigationRail`) layouts are accounted for without hardcoded screen-width pixel assumptions.
- [ ] `[Runtime]` Text wraps without clipping, overlap, or awkward truncation using long product/debtor names and large peso totals.
- [ ] `[Runtime]` Scrolling, sticky docks, and edge fades blend smoothly over `AppHeaderWash` and `MaterialTheme.colorScheme.background`.
- [ ] `[Runtime]` Opening the soft keyboard does not cover active inputs, submit buttons, or create blank gaps.

## D. Interaction, motion, and safety

- [ ] `[Code]` Form inputs validate clearly and surface actionable error text (not silent failures).
- [ ] `[Code]` Disabled and active/selected states differ structurally (not only via subtle opacity).
- [ ] `[Code]` Destructive actions require confirmation (`AlertDialog`); reversible actions offer undo where appropriate.
- [ ] `[Code]` Custom overlays/secondary screens wire `BackHandler` to dismiss cleanly without losing unrelated state.
- [ ] `[Code]` Gallery image selection (if touched) uses `ActivityResultContracts.PickVisualMedia` with no broad storage permissions.
- [ ] `[Code]` Exit animations snapshot displayed content if state clears on close (no empty flash).
- [ ] `[Runtime]` Transitions are smooth on target hardware, preserve spatial continuity, and do not delay rapid counter input.

## E. Accessibility

- [ ] `[Code]` Every interactive control reserves at least `48.dp x 48.dp` (`minimumInteractiveComponentSize()` before custom sizes; no `< 48.dp` constraint on `IconButton` or clickable `Surface`).
- [ ] `[Code]` Meaningful images/icons have non-null `contentDescription`; decorative icons pass `null`.
- [ ] `[Code]` Primary interactive controls define unique `snake_case` `Modifier.testTag(...)` IDs.
- [ ] `[Code]` Status indicators pair color with text or icon (never color alone).
- [ ] `[Code]` Custom continuous or transition animations respect reduced-motion needs where feasible (note any missing handling honestly).
- [ ] `[Runtime]` Foreground/background contrast meets WCAG targets (`>= 4.5:1` normal text, `>= 3:1` large text and essential UI icons) across canvas, cards, and header wash.
- [ ] `[Runtime]` Layout remains usable at enlarged system font scales (e.g., 1.3x–1.5x) and with TalkBack reading/focus order.

## F. Build, tests, and disclosure

- [ ] `[Code]` `./gradlew :app:assembleDebug` (or `compile_applet` in AI Studio Build) succeeded.
- [ ] `[Code]` `./gradlew :app:testDebugUnitTest` succeeded when logic, state, or Robolectric/Compose tests apply.
- [ ] `[Runtime]` Changed screen(s) visually inspected on emulator/device/screenshot (**Not verified** in cloud build environment).
- [ ] `[Runtime]` Main interactive flow exercised end-to-end on emulator/device (**Not verified** in cloud build environment).
- [ ] `[Code]` Completion note accurately reports build/test results, explicitly states whether visual inspection occurred, and lists remaining manual checks.
