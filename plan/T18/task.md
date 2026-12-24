---
status: in progress
priority: P0
complexity: 5
readiness: 100%
agent: Claude Code / claude-opus-5-6
---

# T18. Whole headers of the remaining C frameworks and libraries

The catalog bound one or a few functions of a library, and nothing said which SDK headers are still missing. Done means every public C header that can be compiled for a macOS process is either in `platform.*` or in one of our modules, and every framework and standalone header group has one final status with a reason when it is not bound.

1. Extend `tools/frameworks.json` from single headers to whole libraries and add the missing ones.
2. Let one module depend on another, so shared types have one owner.
3. Add `tools/status_report.py`, the reviewed reasons in `tools/unbound_headers.json` and the result `inventory/status.json`.
4. Link every module into the sample. Run a call only when it needs no device, network, credentials, window or permission prompt.

Objective-C headers are a separate task, because Natigen 0.1.0 has no Objective-C driver.

Check: `python3 -m unittest discover -s tools -p 'test_*.py'`, `gradle verifyGeneratedLinks :sample:runDebugExecutableMacosArm64` and `tools/verify_legacy_x64.sh` pass, and `python3 tools/status_report.py --check` finds no header without a status.
