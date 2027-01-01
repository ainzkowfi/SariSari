# Project UI and Design Guidance

These rules apply to all coding work. Use the detailed UI design skill for tasks that create or materially change an interface.

## Product and architecture context

Before changing code, inspect the repository's documentation, architecture, conventions, and existing implementation. Identify the source of truth for the design system, shared components, navigation, and UI state. Do not assume a framework or folder structure without checking.

## Design-system preservation

- Reuse existing design tokens, typography, components, and interaction patterns when they remain appropriate.
- Prefer semantic tokens over scattered literal color, spacing, and typography values.
- Do not introduce a new visual style, font, design system, dependency, or component library without a concrete reason.
- Avoid unrelated visual refactoring when completing a focused task.
- Explain meaningful departures from established patterns.

## UX and anti-slop

- Understand the user's primary task before designing the interface.
- Prioritize clarity, hierarchy, consistency, accessibility, and task completion over novelty.
- Do not add cards, badges, illustrations, gradients, shadows, animations, metrics, or decorative icons by default.
- Do not ban these elements categorically; use them when they serve a clear product or interaction purpose.
- Prefer removing unnecessary complexity over adding UI to make a screen look more elaborate.
- Follow the target platform's current conventions and accessibility guidance.

## Implementation and verification

- Make the smallest maintainable change that solves the task.
- Preserve existing functionality and relevant behavior.
- Run the repository's relevant build, lint, and test commands.
- For meaningful UI changes, use the `ui-design` skill and its visual QA checklist.
- Inspect the rendered result when a suitable browser, emulator, simulator, or device is available.
- Never claim visual or interaction verification that was not actually performed. State limitations clearly.

## Repository-specific configuration

Maintain this file with the actual project details:

- Architecture and module boundaries.
- Design-system source files.
- Shared component locations.
- Supported platforms and form factors.
- Build, lint, and test commands.
- Any product-specific accessibility or interaction requirements.

Do not leave placeholder commands or assumptions in the final project instructions.
