---
status: in progress
priority: P1
complexity: 2
readiness: 100%
agent: Claude Code / claude-fable-5-2
---

# T16. Permissions API for DeskPair Agent

DeskPair Agent's onboarding needs permission status checks, requests and System Settings panes. The raw calls already exist in `platform.*`, so done means a small typed `permissions` module over them, with tests that never prompt, and the missing APIs recorded in `permissions/README.md`.

1. Add the module, reusing `platform.*` and looking up the SDK 27.3 Accessibility constants at run time.
2. Test the status rules and the constant lookup; run the tests in `tools/ci_native.sh`.
3. Document the API and how DeskPair maps to it.

Check: `gradle :permissions:macosArm64Test` passes and the existing sample still links and runs.
