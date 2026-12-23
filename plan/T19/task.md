---
status: in progress
priority: P0
complexity: 5
readiness: 100%
agent: Claude Code / claude-opus-5-6
---

# T19. Objective-C frameworks

After T18 the only SDK headers without a binding were the Objective-C ones that Kotlin/Native does not ship, and the C functions that take a block. Both need cinterop's Objective-C mode, which the Natigen `objc` driver writes. Done means both are bound from Natigen's definitions, not from hand-written ones.

1. Generate every definition through `natigen --worker`; the driver comes from `language` in `tools/frameworks.json`.
2. Set the package, the linker options and the functions to leave out in `tools/generate_framework.py`, because the worker's request has no field for them.
3. Add a module per Objective-C framework. A framework that already has a C module gets its Objective-C headers in the same module.
4. Link frameworks weakly, so a binary still starts on a macOS that lacks one.
5. Use a class in the sample only when that needs no device, network, credentials, window or permission prompt.

Check: the same commands as T18, with a Natigen that has the `objc` driver.
