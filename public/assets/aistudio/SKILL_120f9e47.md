---
name: ui-design
description: Design, implement, critique, or materially modify user interfaces. Use for screens, navigation, components, forms, onboarding, layout, visual hierarchy, accessibility, responsive behavior, and UI polish. Do not load for unrelated backend or business-logic tasks unless they affect the interface.
---

# UI Design and Implementation Workflow

Use this skill when a task creates or materially changes an interface.

## 1. Discover before designing

1. Read the relevant project instructions and task requirements.
2. Inspect the existing screen, neighboring screens, shared components, theme, design tokens, and navigation patterns.
3. Identify target users, context of use, primary task, key information, and important constraints.
4. Determine the supported platforms, device sizes, input methods, and accessibility expectations.
5. Identify loading, empty, error, success, disabled, focused, and destructive states relevant to the task.

Do not invent product requirements. Ask only when an unknown blocks a safe or correct implementation; otherwise state reasonable assumptions.

## 2. Make explicit design decisions

Before implementation, establish:

- The primary user task and primary action.
- The information hierarchy and what must be visible first.
- Which existing patterns should be reused.
- Which elements can be removed, simplified, or progressively disclosed.
- How the interface communicates state and prevents or recovers from errors.
- What responsive, adaptive, or accessibility behavior is relevant.

Use the simplest layout that fully supports the task. Novelty is not a requirement.

## 3. Preserve the product's visual language

- Reuse the established theme, tokens, typography, spacing, shapes, and components when appropriate.
- Search for reusable components before creating new ones.
- Prefer semantic values and shared tokens over arbitrary hardcoded values.
- Follow platform conventions unless there is a clear product reason not to.
- Introduce new patterns only when they solve a real design problem.
- Keep changes scoped; do not redesign unrelated screens.

If the project has no coherent design system, derive only a small set of repeatable decisions from the existing product and make them explicit. Do not create an elaborate design system for a one-off screen.

## 4. Avoid generic AI-generated design

Do not apply these elements automatically:

- Repeated cards or panels around every group of content.
- Badges, pills, metrics, or dashboard summaries without a user need.
- Gradients, heavy shadows, glass effects, or floating elements without a purpose.
- Decorative icons, illustrations, or mascots that compete with the task.
- Arbitrary typography or color changes made solely to look distinctive.
- Excessive animation, staggered reveals, or ornamental transitions.
- Duplicate headings, redundant labels, or unnecessary explanatory text.
- Extra dialogs, components, sections, or controls that increase complexity.

These are not bans. Use any of them when they improve comprehension, feedback, navigation, accessibility, or a deliberate product identity. Explain unusual or high-impact choices briefly.

## 5. Implement for real content and states

Consider realistic content, including:

- Long and short labels.
- Empty and large data sets.
- Missing, malformed, or delayed data.
- Errors and retry paths.
- Keyboard, focus, selection, and disabled states.
- Screen insets, scrolling, resizing, orientation, and text scaling where relevant.
- Confirmation and recovery for destructive or consequential actions.

Do not design only for ideal sample data.

## 6. Accessibility and platform behavior

Apply the target platform's current guidance. Check interactive target size, contrast, text scaling, screen-reader semantics, focus order, keyboard and alternative input, feedback, and reduced motion where relevant. Do not copy measurements or conventions from one platform to another without checking.

For Android Compose, use meaningful semantics and test them where appropriate. Follow Android's current accessibility and touch-target guidance.

## 7. Verify the rendered result

When runtime tools are available:

1. Build and launch the app or relevant preview environment.
2. Navigate to the changed screen.
3. Capture or inspect the actual rendered UI.
4. Review visual hierarchy, alignment, spacing, line wrapping, clipping, contrast, density, and content behavior.
5. Exercise the main interaction and relevant states.
6. Fix issues and inspect again.

A source-code review or successful compile is not visual verification. If a runtime or screenshot tool is unavailable, state that clearly and list the remaining manual checks.

## 8. Test and report

Run relevant build, lint, UI, and business-logic tests. Add or update tests for important user-visible behavior when appropriate. Use screenshot regression tests only when the project has a stable setup and maintainable reference images.

In the completion report, state:

- What changed and why.
- Which existing patterns or tokens were reused.
- Which build and tests were run, including results.
- Whether the actual rendered interface was inspected.
- Any limitations or unverified states.

Use the checklist in [references/visual-qa-checklist.md](references/visual-qa-checklist.md) before declaring meaningful UI work complete.
