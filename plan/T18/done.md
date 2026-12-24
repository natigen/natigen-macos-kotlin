# T18 result

`tools/frameworks.json` has 65 modules (34 before) that bind 870 whole headers. `depends` lets a module reuse the types of another one, in Gradle, in the generator and in the legacy script. `tools/status_report.py` writes `inventory/status.json`; every framework and standalone header group of SDK 27.3 has a final status, and `tools/unbound_headers.json` gives the reason for each unbound header.

Found on the way: headers declare 1,384 functions that no library exports, so a call would fail only in the user's link. `tools/check_exports.py` finds them and the generator leaves them out. A lookup with `dlsym` on macOS 27.0 found none of them either.

Not bound: functions that take a block. cinterop binds them in its Objective-C mode, so they belong to the Objective-C task, together with the headers marked `waiting`.

Checked on Xcode 27.3, arm64: unit tests, `verifyGeneratedLinks`, the sample run, the permissions tests, reproducible definitions, provider overlap on both targets, `check_exports.py`, `verify_publication.sh`, and the legacy x64 script, which links but does not run. Exact numbers are in `inventory/batch-15-results.json`. Nothing was built against SDK 27.2.
