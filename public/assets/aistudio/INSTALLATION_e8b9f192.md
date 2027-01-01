# Installation and adaptation

This bundle is a starting point, not a drop-in configuration for every coding agent. Agent products use different instruction names, discovery rules, and skill directories.

## Suggested structure

```text
repository-root/
├── AGENTS.md
└── .agents/
    └── skills/
        └── ui-design/
            ├── SKILL.md
            └── references/
                └── visual-qa-checklist.md
```

## Apply it safely

1. Read the existing project instructions before replacing or merging anything. Preserve important build, test, security, architecture, and product-specific rules.
2. Merge the contents of `AGENTS.md` into the repository's existing instructions rather than blindly overwriting them.
3. Put the `ui-design` skill in the skill directory supported by your coding agent. The `.agents/skills` path is used by some Codex-style setups; other agents may require a different location or format.
4. Keep the visual QA checklist at the relative path referenced from `SKILL.md`, or update the reference if you move it.
5. Add actual project-specific details: architecture, theme files, shared components, supported platforms, build commands, and test commands.
6. Test the setup with one small UI task. Confirm that the agent discovers the skill, reuses project patterns, and reports verification accurately.
7. Remove or revise any instruction that causes needless ceremony, conflicts with the project, or cannot be enforced in the available environment.

## Do not copy blindly

- Do not replace existing `AGENTS.md` content without reviewing it.
- Do not add dependencies just to satisfy the guide.
- Do not claim visual testing when no runtime inspection occurred.
- Do not treat all style suggestions as hard prohibitions.
- Do not assume that the skill path or file format is universal.
