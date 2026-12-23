# T19 result

Every definition comes from `natigen --worker`. 24 new modules bind the Objective-C frameworks that `platform.*` lacks, and ten existing modules moved to cinterop's Objective-C mode, which adds functions that take a block and the Objective-C headers of CoreMediaIO, DiscRecording and DiscRecordingUI. The catalog now has 89 modules and 1,202 headers. Only six headers are still `waiting`, all new in SDK 27.3 while CI pins 27.2.

The generator was a local build of `natigen-kotlin` commit `6ceebd7` (pull request 11 there, not merged or released). Natigen 0.1.0 cannot generate this, so CI fails until a release has the `objc` driver and the pin in `tools/ci_provision.sh` moves.

Found on the way:

- cinterop leaves out declarations that the SDK marks unavailable on macOS. `tools/check_exports.py` asks clang about them, so they do not count as missing symbols.
- BrowserEngineCore declares nothing for Intel, and `libSystemHealth` has no Intel slice.
- `axr_type_t` of AppleEXR became a `UInt` alias with top-level constants.

Checked on Xcode 27.3, arm64: unit tests, `verifyGeneratedLinks`, the sample run, the permissions tests, reproducible definitions, provider overlap and link matrix on both targets, `check_exports.py` (11,485 functions, 257 classes) and `verify_publication.sh`. The legacy x64 script generated and compiled every module, then failed on the BrowserEngineCore sample; after the fix only its link step was run again, and it passed. x64 was not run. 15 new modules have a runtime check in the sample; the other 9 are linked only, for the reasons in `inventory/batch-16-results.json`. Nothing was built against SDK 27.2.
