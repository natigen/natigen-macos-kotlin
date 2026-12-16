---
status: in progress
priority: P0
complexity: 3
readiness: 90%
agent: Claude Code / claude-fable-5-2
---

# T15. Maven publishing

Other projects need these bindings as ordinary Gradle dependencies. Done means every generated module can be published with complete metadata and no build-machine paths, a separate build can consume the result, and a release needs only the creator's decision and secrets.

Plan: make generated definitions SDK-relative; move test fixtures from the modules into `sample`; add publishing metadata, signing and a manual release workflow; verify with `tools/verify_publication.sh`. The release itself is not part of this task.

Check: `tools/verify_publication.sh <natigen>` passes.
