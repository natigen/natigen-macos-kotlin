---
status: in progress
priority: P0
complexity: 3
readiness: 100%
agent: Claude Code / claude-opus-5-6
---

# T17. Header-level SDK inventory with cryptex frameworks

The inventory reported WebKit, JavaScriptCore, SafariServices and AuthenticationServices as excluded, because the SDK links them into the OS cryptex, and it treated a framework as covered when `platform.*` has only one of its headers. Done means both are fixed, the installed SDK 27.3 has a snapshot, and the snapshot for the pinned Xcode 27.2 still matches what CI regenerates.

1. Resolve cryptex paths in one place, `tools/header_identity.py`, for the SDK layout and the KLIB manifests.
2. List the headers without a `platform.*` provider for each framework.
3. Add `inventory/sdk-27.3.json` and update `inventory/sdk-27.2.json`.

Check: `python3 -m unittest discover -s tools -p 'test_*.py'` passes and `tools/inventory_sdk.py` reproduces the snapshot of the selected SDK.
