# UI Design Quality & Anti-Slop Guide (Reference)

> **Background reference only.** This file explains the reasoning and research behind the project's UI governance. Coding agents should load `/AGENTS.md` and `/.agents/skills/ui-design/SKILL.md` (with `references/visual-qa-checklist.md`) rather than reading this doc on every task.

## Three-layer architecture

1. **Always-active project rules (`/AGENTS.md`):** Short, durable context about Sari-Sari's architecture, design-system source files, platform invariants, and build/test commands.
2. **On-demand UI design skill (`/.agents/skills/ui-design/SKILL.md`):** Loaded only for meaningful UI/UX work; covers discovery, task-centered UX evaluation, visual consistency, anti-slop judgment, Android behavior, and honest reporting.
3. **Visual QA checklist (`/.agents/skills/ui-design/references/visual-qa-checklist.md`):** Separates objectively checkable **`[Code]`** criteria from **`[Runtime]`** checks that require a device/emulator.

## Core principles

1. **Intent before aesthetics:** Understand the user, task, constraints, and counter context before choosing a layout or visual treatment.
2. **Consistency before novelty:** Respect the existing design language and Android conventions; introduce change deliberately.
3. **Function before decoration:** Every element should communicate state, establish hierarchy, aid navigation, enable an action, or reinforce brand identity without competing with the task.
4. **Restraint before complexity:** Prefer the simplest interface that fully supports the task; remove only what is unnecessary.
5. **Verification before completion:** Compile and test what you can, inspect rendered UI when runtime tools exist, and honestly mark unavailable runtime checks **Not verified**.

## Anti-patterns to avoid in agent instructions

- Do not ban familiar fonts or demand novelty on every screen (in fact, Sari-Sari intentionally uses `FontFamily.SansSerif` for reliable multi-weight rendering).
- Do not demand experimental aesthetics at the expense of predictable retail workflows.
- Do not animate everything—use motion strictly for continuity, state, or feedback without slowing checkout.
- Do not add components, cards, or dialogs by default; simplifying or removing can be the better fix.
- Do not enforce one aesthetic across unrelated products.
- Do not treat a checklist as a substitute for usability judgment.

## Current adoption status in Sari-Sari

| Rank | Practice | Status |
|---:|---|---|
| 1 | Design-system awareness | Active in `/AGENTS.md` |
| 2 | Honest visual verification disclosure | Active (`[Code]` vs `[Runtime]` split; no emulator/ADB in cloud) |
| 3 | Contextual anti-slop rules | Active in `/AGENTS.md` and `SKILL.md` |
| 4 | Task-centered UX evaluation | Active in `SKILL.md` |
| 5 | Android accessibility checks | Active (`48.dp` targets, contrast, semantics, scaling, reduced-motion awareness) |
| 6 | On-demand UI design skill | Active at `/.agents/skills/ui-design/SKILL.md` |
| 7 | Behavior-oriented UI tests | **Partial** — pure business-logic unit tests + 2 Robolectric smoke tests exist; Compose UI interaction tests (`compose-ui-test-junit4`) are configured in Gradle but not yet written |
| 8 | Adaptive layout awareness | Active (`>= 600.dp` `NavigationRail`) |
| 9 | Automated screenshot regression | Deferred until local/CI rendering is stable |
| 10 | Independent design subagent | Deferred until justified |

## Research references

1. Anthropic — Improving frontend design through Skills: https://claude.com/resources/articles/improving-frontend-design-through-skills
2. OpenAI — Codex customization: project guidance and skills: https://learn.chatgpt.com/docs/customization/overview
3. OpenAI — Build skills: https://learn.chatgpt.com/docs/build-skills
4. Nielsen Norman Group — 10 Usability Heuristics for User Interface Design: https://www.nngroup.com/articles/ten-usability-heuristics/
5. Android Developers — Accessibility in Jetpack Compose: https://developer.android.com/develop/ui/compose/accessibility
6. Android Developers — Compose semantics: https://developer.android.com/develop/ui/compose/accessibility/semantics
7. Android Accessibility — Touch target size: https://support.google.com/accessibility/android/answer/7101858
8. Android Developers — Screenshot testing: https://developer.android.com/training/testing/ui-tests/screenshot
9. Android Developers — Compose Preview Screenshot Testing: https://developer.android.com/studio/preview/compose-screenshot-testing
10. Android Developers — Build adaptive apps with Jetpack Compose: https://developer.android.com/develop/ui/compose/build-adaptive-apps
