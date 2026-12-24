# T17 result

`tools/inventory_sdk.py` (schema 5) follows public frameworks into the OS cryptex and lists `headers_without_provider` for each framework. All 359 headers of the four cryptex frameworks are already in `platform.*`. `tools/ci_provider_overlap.py` now shares the header identity rule instead of its own copy.

`inventory/sdk-27.3.json` was generated from Xcode 27.3 (27C47). SDK 27.2 is not installed here, so `inventory/sdk-27.2.json` was updated without it: provider fields were recomputed from the same Kotlin/Native 2.5.0 manifests, and the cryptex rows (four frameworks, WebCore and WebKitLegacy) were taken from 27.3. The header names of the four frameworks equal the Kotlin/Native 2.5.0 manifests, which were built from an older SDK, so they did not change between the two. The next CI run on Xcode 27.2 is the final check of that file.

SDK 27.3 adds five framework headers, one standalone header and two frameworks without C headers over 27.2, and removes nothing.

Checked: the unit tests and the granularity report pass; a second inventory run on 27.3 reproduced the snapshot byte for byte.
