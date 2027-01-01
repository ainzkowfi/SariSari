# Visual QA Checklist for UI Changes

Use this checklist after a meaningful UI implementation. Mark each item as **Pass**, **Fail**, **Not applicable**, or **Not verified**. Do not treat an unverified item as a pass.

## A. Task and hierarchy

- [ ] The screen's purpose and primary user task are clear.
- [ ] The primary action is easy to identify.
- [ ] Important information is prioritized over secondary content.
- [ ] Labels use language familiar to the intended user.
- [ ] The screen does not contain redundant or irrelevant information.
- [ ] The amount of information is appropriate for the task and context.

## B. Design-system consistency

- [ ] Existing design tokens and semantic colors are reused where appropriate.
- [ ] Typography, spacing, shapes, elevation, and icon styles are consistent with the product.
- [ ] Existing components were considered before new components were created.
- [ ] New visual patterns have a clear reason to exist.
- [ ] The change does not create unrelated visual drift elsewhere.

## C. Layout and content

- [ ] Alignment, spacing, and component sizing are coherent.
- [ ] Text wraps without clipping, overlap, or awkward truncation.
- [ ] Long labels and realistic data fit.
- [ ] Empty, sparse, and dense content states are handled.
- [ ] Scrolling and sticky elements behave as intended.
- [ ] System insets, safe areas, and keyboard presence are handled where relevant.
- [ ] Relevant screen sizes, orientations, and window sizes have been checked.

## D. Interaction and feedback

- [ ] Primary actions work and provide appropriate feedback.
- [ ] Loading, success, empty, and error states are understandable.
- [ ] Disabled and focused states are visually distinguishable.
- [ ] Forms validate input and explain how to correct errors.
- [ ] Dialogs, sheets, menus, and navigation behave predictably.
- [ ] Consequential or destructive actions have appropriate safeguards.
- [ ] Users can recover from common errors or unintended actions.

## E. Accessibility

- [ ] Interactive targets meet the target platform's guidance.
- [ ] Text remains usable with supported text scaling settings.
- [ ] Text and important controls have adequate contrast.
- [ ] Meaning is not communicated by color alone.
- [ ] Controls expose meaningful names, roles, values, and states.
- [ ] Reading order and keyboard/focus order are logical.
- [ ] Keyboard, switch, pointer, or other alternative input is supported where applicable.
- [ ] Motion is purposeful and respects reduced-motion needs where applicable.

## F. Runtime and tests

- [ ] The relevant build or run command succeeded.
- [ ] Relevant unit, UI, integration, or end-to-end tests were run.
- [ ] The changed screen was inspected in a real runtime, emulator, simulator, or browser when available.
- [ ] A screenshot or equivalent visual inspection was performed when available.
- [ ] The main interaction path was exercised.
- [ ] Any visual regression was reviewed rather than blindly accepted.
- [ ] No unrelated files or behavior were changed without justification.

## G. Completion disclosure

- [ ] The completion note summarizes the meaningful UI decisions.
- [ ] Build and test results are reported accurately.
- [ ] Visual inspection is explicitly reported as performed or not performed.
- [ ] Unverified configurations and remaining manual checks are disclosed.

## Review rule

If a check cannot be performed in the current environment, mark it **Not verified** and say why. Do not claim that the interface is accessible, responsive, visually correct, or fully tested based only on source-code inspection.
