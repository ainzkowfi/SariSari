# UI Design Quality & Anti-Slop Guide for Coding Agents

**Purpose:** A practical, research-informed framework for improving the interfaces produced by coding agents while reducing generic, repetitive, overdecorated, or poorly verified UI.

**Scope:** Product-agnostic. Applies to web applications, mobile applications, desktop software, and other interactive interfaces. Platform-specific requirements must be checked against the target platform's current guidance.

**Audience:** Developers configuring coding agents, agent designers, and teams maintaining AI-assisted software projects.

---

## Executive recommendation

Do not try to solve weak UI generation by adding a huge list of aesthetic prohibitions to every prompt. Give the agent a small set of durable project rules, load detailed design expertise only for UI work, and require a review of the rendered result when the environment makes that possible.

The recommended architecture has three layers:

1. **Project instructions (`AGENTS.md` or equivalent):** Short, always-active guidance about the product, architecture, existing design system, constraints, and verification commands.
2. **A UI design skill:** An on-demand workflow for understanding the task, inspecting existing patterns, making design decisions, implementing the UI, and reviewing it.
3. **A visual QA checklist:** A repeatable final review of hierarchy, layout, states, accessibility, responsiveness, and visual consistency.

The guiding principle is: **teach the agent to make better design decisions, preserve product identity, and evaluate its work—not merely to make interfaces look more novel.**

## 1. What “anti-slop” should mean

In this guide, *UI slop* means interface output that looks plausible at a glance but is generic, repetitive, poorly reasoned, unnecessarily decorative, inconsistent with the product, or not validated against real usage.

Common symptoms include:

- Repeated card grids, rounded containers, pills, gradients, shadows, and floating elements without a clear purpose.
- A dashboard-like layout applied to products that do not need one.
- Decorative icons, illustrations, metrics, badges, or headings that add noise rather than meaning.
- Too many competing visual priorities.
- Arbitrary typography or color changes that conflict with an existing design system.
- Components added to make a screen appear more sophisticated rather than to support a task.
- Unnecessary animations or transitions.
- A design that looks attractive in a static mockup but fails when content is long, data is empty, an error occurs, or the keyboard opens.
- A coding agent declaring success because the code compiles, without checking the actual interface.

Anti-slop is **not** a fixed aesthetic. Minimalism, expressive typography, strong color, cards, shadows, gradients, illustrations, and animation can all be appropriate. They become a problem when selected by default or without a user-centered reason.

## 2. Research findings and proposed additions

The following recommendations combine established usability guidance, platform documentation, and research on specialized instructions for coding agents. Each item is assessed for its likely benefit and whether it belongs in an agent configuration.

### 2.1 Add: design-system awareness

**Priority: Essential**  
**Implementation cost: Low to medium**

Before changing a UI, the agent should inspect the existing theme, tokens, components, typography, spacing conventions, navigation patterns, and relevant screens. It should reuse established patterns where they still serve the task.

Require the agent to:

- Locate the source of truth for colors, typography, spacing, shapes, elevation, and semantic states.
- Reuse semantic tokens rather than scattering arbitrary literal values.
- Search for existing components before creating new ones.
- Follow product-specific interaction and navigation conventions.
- Preserve intentional design choices unless the task calls for changing them.
- Explain why a new token, component, font, pattern, or dependency is needed.
- Avoid unrelated visual refactoring while implementing a focused feature.

**Why it is worth adding:** Without project context, agents tend to produce locally plausible but globally inconsistent screens. Design-system awareness reduces drift and prevents repeated reinvention.

**Implementation note:** Do not require every project to have a large formal design system. If one does not exist, the agent should infer and document only the smallest useful set of recurring patterns, then get appropriate review before treating them as standards.

### 2.2 Add: a visual verification loop

**Priority: Essential**  
**Implementation cost: Medium**

A successful build is not proof of good UI. Where tools and runtime access permit, the agent should inspect the interface as rendered, not rely exclusively on source code or previews.

Recommended loop:

1. Build or run the application using the project's documented workflow.
2. Open the changed screen or component in a representative runtime environment.
3. Capture a screenshot or otherwise inspect the rendered interface.
4. Review hierarchy, alignment, spacing, density, text wrapping, clipping, contrast, and content behavior.
5. Exercise the important interaction states, including loading, empty, error, success, focused, disabled, and destructive-confirmation states when applicable.
6. Correct issues and inspect the result again.
7. Report what was verified and what could not be verified.

For web interfaces, browser rendering and viewport inspection may be appropriate. For native apps, use an emulator or device where available. For desktop interfaces, inspect relevant window sizes, scaling, and input modes.

**Why it is worth adding:** UI defects often appear only at runtime: constrained layouts, system insets, keyboard overlap, actual font metrics, long labels, dynamic data, and platform behavior are difficult to judge from code alone.

**Important constraint:** The agent must never claim that it visually inspected a screen if it only compiled the code or examined a preview source file.

### 2.3 Add: task-centered UX and cognitive-load evaluation

**Priority: Essential**  
**Implementation cost: Low**

Before implementation, the agent should be able to state:

- Who is using this screen and in what context?
- What is the user's primary task?
- What information is necessary to complete that task?
- What should be most prominent, and why?
- What can be removed, delayed, grouped, or progressively disclosed?
- What mistakes are likely, and how can the design prevent them?
- How does the user understand the current state and recover from errors?

Use established usability principles as a review lens: visibility of system status, match with users' language and mental models, user control, consistency, error prevention, recognition rather than recall, efficiency, minimalist presentation, error recovery, and appropriate help.

**Why it is worth adding:** Cognitive load is not reduced by making every screen sparse. It is reduced by making relevant information and next actions easier to find, understand, and use.

### 2.4 Add: platform-appropriate accessibility checks

**Priority: High**  
**Implementation cost: Low to medium**

Accessibility should be considered during design and implementation, not appended as a final cosmetic pass.

The agent should check applicable requirements for:

- Adequate interactive target size and spacing.
- Text scaling and readable content at larger font settings.
- Foreground/background contrast.
- Screen-reader names, roles, values, and states.
- Logical focus and reading order.
- Keyboard and alternative input support where relevant.
- Error identification and understandable feedback.
- Avoiding color as the only way to communicate meaning.
- Reduced-motion preferences when animation is used.

Use the target platform's current standards. For example, Android guidance recommends touch targets of at least 48 by 48 dp. Do not copy that measurement blindly to other platforms; use their own units and recommendations.

**Why it is worth adding:** Accessibility checks improve usability for more people and often reveal broader interaction and information-design problems.

### 2.5 Add: an on-demand UI design skill

**Priority: High**  
**Implementation cost: Low to medium**

Put the detailed UI workflow in a reusable skill or task-specific instruction file rather than loading it into every coding task.

The skill should activate for work such as:

- Creating or redesigning a screen.
- Changing navigation or information architecture.
- Creating or modifying reusable UI components.
- Implementing onboarding, forms, dashboards, settings, or interaction flows.
- Improving accessibility, responsiveness, or visual hierarchy.

It should not be loaded for unrelated database, API, build, or business-logic work unless that task has a meaningful UI impact.

**Why it is worth adding:** Specialized instructions can improve task performance without adding irrelevant design context to every coding session. Skills also provide a place for examples, checklists, scripts, and platform-specific references.

### 2.6 Add: behavior-oriented UI tests

**Priority: High**  
**Implementation cost: Medium**

Test important user journeys and interaction outcomes, not only whether components render.

Useful test coverage includes:

- Primary actions and navigation.
- Form validation and submission.
- Loading, empty, error, and success states.
- Dialog and sheet behavior.
- Keyboard and focus behavior.
- Accessibility semantics where supported by the framework.
- Regression tests for critical workflows.

Prefer existing test infrastructure and test conventions. Add new dependencies only when they provide a clear capability that the existing stack cannot provide adequately.

**Why it is worth adding:** A visually polished screen can still be unusable when actions do not work, focus is lost, validation is confusing, or navigation breaks.

### 2.7 Conditional: adaptive and responsive layout awareness

**Priority: Medium; high when multiple form factors are supported**  
**Implementation cost: Medium**

The agent should consider available space and input mode rather than assuming a single fixed viewport. Test the configurations that matter to the product: narrow and wide windows, orientation changes, tablets, foldables, desktop window resizing, keyboard presence, and pointer or keyboard input as applicable.

Do not add complex adaptive behavior when the product genuinely targets one stable form factor and the extra work has no user benefit. Do not simply stretch a phone layout to fill a tablet; reconsider information density, navigation, and task flow.

**Why it is conditional:** Adaptive design is valuable when the product supports multiple sizes or windowing modes, but unnecessary abstraction adds maintenance cost when it does not.

### 2.8 Conditional: design-token expansion

**Priority: Medium**  
**Implementation cost: Low to medium**

Add tokens when a value or decision recurs and needs a shared source of truth. Useful categories may include semantic colors, typography roles, spacing steps, corner radii, elevation, motion durations, and component dimensions.

Do not create a token for every one-off value. A token system should make meaningful decisions consistent, not turn every implementation detail into configuration.

### 2.9 Conditional: automated screenshot regression

**Priority: Later, after the visual workflow is stable**  
**Implementation cost: Medium to high**

Screenshot tests compare a rendered interface with an approved reference image. They are useful for catching unintended visual changes, especially in stable, high-value components and flows.

Adopt them when:

- The project has reliable rendering and test environments.
- Reference images can be reviewed and maintained.
- Font, OS, browser, and rendering variability are understood.
- The team can distinguish intentional design changes from regressions.

Start with a small set of critical screens or components. Do not create a large baseline suite before the design and test setup are stable.

**Important:** Screenshot comparison does not judge whether a design is good. It only detects differences from a reference. Human or agent review is still needed to approve the reference and interpret changes.

### 2.10 Defer: a separate design subagent

**Priority: Later**

A dedicated design subagent may be useful for large teams or complex products that need independent critique, design research, or parallel implementation. It is not the default solution.

Start with one coding agent using a specialized design skill and a separate review pass. Add a subagent only when independent review materially improves quality enough to justify orchestration, context, and coordination costs.

---

## 3. What not to add: anti-patterns in agent instructions

These approaches appear decisive but can produce worse interfaces when treated as universal rules.

### 3.1 Do not ban familiar fonts or require novelty

A design article may recommend avoiding commonly used fonts to prevent generic outputs. That can be useful as a web-design prompt in some contexts, but it is not a universal product rule.

A platform-native or existing product typeface may be the most readable, compatible, performant, or consistent choice. The agent should evaluate typography in context rather than replace it to appear distinctive.

### 3.2 Do not demand experimental aesthetics on every task

Instructions such as “always be bold,” “always be unconventional,” or “make every screen unique” can undermine learned conventions and predictable workflows.

Distinctive design should come from a coherent product identity and task-appropriate decisions, not forced novelty.

### 3.3 Do not animate everything

Motion should communicate state, continuity, spatial relationships, feedback, or meaningful transitions. Avoid motion that delays tasks, distracts users, causes discomfort, or exists only to make the interface feel sophisticated.

Respect platform conventions and reduced-motion preferences where applicable.

### 3.4 Do not add components by default

A design problem does not always require another card, dialog, badge, section, tooltip, or reusable component. Sometimes the best improvement is to remove an element, simplify a flow, clarify a label, or change the hierarchy.

Require a user or engineering reason before adding visible complexity.

### 3.5 Do not enforce one visual style across all products

A coding agent should not force every product into the same “minimal,” “editorial,” “glass,” “neo-brutalist,” or “dashboard” style. It should preserve the existing product identity or establish one based on audience, domain, platform, and requirements.

### 3.6 Do not treat a checklist as a substitute for judgment

Checklists catch omissions. They do not replace usability testing, content understanding, product context, or design judgment. The agent should be allowed to explain why a particular convention is appropriate or why an exception is needed.

---

## 4. Core anti-slop philosophy

Use these principles as the basis for agent behavior.

### 1. Intent before aesthetics

Understand the user, task, constraints, and context before selecting a layout or visual treatment.

### 2. Consistency before novelty

Respect the product's existing design language and platform conventions. Introduce change deliberately, not to create superficial variety.

### 3. Function before decoration

Every visual element should communicate information, establish hierarchy, provide feedback, support navigation, or enable an action. Decorative elements are acceptable when they reinforce the product identity without competing with the task.

### 4. Restraint before complexity

Prefer the simplest interface that fully supports the task. Do not confuse fewer elements with better UX; remove only what is unnecessary.

### 5. Verification before completion

Review the actual rendered interface and important interactions when tools are available. If verification is not possible, disclose the limitation and provide the checks that remain to be performed.

---

## 5. Recommended agent architecture

Use three layers with clear responsibilities.

### Layer 1: Always-active project instructions

Store concise, durable constraints in `AGENTS.md` or the equivalent mechanism supported by the coding agent.

Good content for this layer:

- Product purpose and target users.
- Architecture and source-of-truth locations.
- Existing design-system entry points.
- Component reuse expectations.
- Platform and accessibility constraints.
- Build, lint, and test commands.
- Rules against unrelated refactoring and unnecessary dependencies.
- A pointer to the UI design skill for UI-related work.

Keep it short. Detailed checklists, examples, and platform-specific procedures belong in the skill or references.

### Layer 2: On-demand UI design skill

The skill should contain:

- A clear trigger description.
- A workflow for discovery, UX reasoning, design decisions, implementation, and review.
- Rules for preserving existing product patterns.
- Guidance for platform-specific requirements.
- A link to the visual QA checklist.
- Optional reference files for examples or specialized platforms.

Only load it when the task involves meaningful interface work.

### Layer 3: Visual QA checklist

Keep the review checklist separate so the agent can apply it at the end of UI work and developers can use it for manual reviews.

The checklist should include:

- Task and hierarchy review.
- Design-system consistency.
- Layout and content stress cases.
- Interaction states.
- Accessibility.
- Responsive or adaptive behavior where applicable.
- Runtime verification and test results.
- Explicit disclosure of anything not verified.

### Why this structure is preferable

This architecture balances consistency with context efficiency. A short always-active file preserves project rules, while a skill provides richer expertise only when needed. A separate checklist makes review repeatable without bloating every coding task.

The exact folder names and discovery mechanism vary by agent. Use the target agent's current documentation. Do not assume every coding agent supports `AGENTS.md` or the same skill directory structure.

---

## 6. Suggested rollout order

Implement improvements in this order:

| Rank | Addition | Decision |
|---:|---|---|
| 1 | Design-system awareness | Implement first |
| 2 | Visual verification loop | Implement first |
| 3 | Contextual anti-slop rules | Implement first |
| 4 | Task-centered UX evaluation | Implement first |
| 5 | Platform-appropriate accessibility checks | Implement next |
| 6 | On-demand UI design skill | Implement next |
| 7 | Behavior-oriented UI tests | Implement next |
| 8 | Adaptive layout awareness | Add when product scope requires it |
| 9 | Automated screenshot regression | Add after visual testing is stable |
| 10 | Independent design subagent | Defer until justified |

### Suggested first milestone

Start with the first seven items, but keep implementation proportional to the project. Do not introduce new frameworks, dependencies, or automation solely to satisfy the guide. Prefer the tools and conventions already present in the repository.

After several real UI tasks, review whether the rules are improving outcomes. Remove instructions that create repetitive output, unnecessary work, or false confidence.

---

## 7. Copy-ready definition of done for UI work

A UI task is complete when:

- The requested user task is supported correctly.
- Existing product conventions have been inspected and intentionally reused or changed.
- The visual hierarchy makes the primary task understandable.
- Content and controls behave correctly in relevant states.
- Unnecessary decoration and complexity have been avoided.
- Applicable accessibility requirements have been considered.
- Relevant tests and build checks have been run.
- The rendered interface has been inspected when a suitable runtime is available.
- Any unverified behavior or visual state is clearly disclosed.

A task is not complete merely because the code compiles or the interface looks plausible in a source-level preview.

---

## 8. Research references

These references informed the recommendations. Check the live documentation before adopting version-sensitive tooling or platform-specific implementation details.

1. **Anthropic — Improving frontend design through Skills**  
   https://claude.com/resources/articles/improving-frontend-design-through-skills  
   Discusses generic design convergence, specialized frontend instructions, and the value of packaging reusable design expertise as a skill. Treat its aesthetic suggestions as examples, not universal rules.

2. **OpenAI — Codex customization: project guidance and skills**  
   https://learn.chatgpt.com/docs/customization/overview  
   Describes project-level guidance, reusable skills, progressive disclosure, and keeping durable project instructions concise.

3. **OpenAI — Build skills**  
   https://learn.chatgpt.com/docs/build-skills  
   Describes skill structure, metadata, optional references, and progressive loading.

4. **Nielsen Norman Group — 10 Usability Heuristics for User Interface Design**  
   https://www.nngroup.com/articles/ten-usability-heuristics/  
   Foundational usability heuristics covering status visibility, real-world language, user control, consistency, error prevention, recognition, efficiency, minimalist design, error recovery, and help.

5. **Android Developers — Accessibility in Jetpack Compose**  
   https://developer.android.com/develop/ui/compose/accessibility  
   Platform-specific guidance for making Compose interfaces more accessible.

6. **Android Developers — Compose semantics**  
   https://developer.android.com/develop/ui/compose/accessibility/semantics  
   Explains semantic meaning and roles used by accessibility services and UI tests.

7. **Android Accessibility — Touch target size**  
   https://support.google.com/accessibility/android/answer/7101858  
   Recommends 48 by 48 dp interactive targets on Android.

8. **Android Developers — Screenshot testing**  
   https://developer.android.com/training/testing/ui-tests/screenshot  
   Explains screenshot comparison as a way to verify rendered UI and detect visual changes.

9. **Android Developers — Compose Preview Screenshot Testing**  
   https://developer.android.com/studio/preview/compose-screenshot-testing  
   Documents Compose screenshot testing and its current tooling status. Check the page before adopting because APIs and recommended setup can change.

10. **Android Developers — Build adaptive apps with Jetpack Compose**  
    https://developer.android.com/develop/ui/compose/build-adaptive-apps  
    Guidance for adapting interfaces to different device sizes, windowing modes, and input methods.

---

## Closing principle

**Do not teach the coding agent to decorate screens. Teach it to understand the user, respect the product, make deliberate design decisions, implement the smallest effective solution, and verify the result.**
