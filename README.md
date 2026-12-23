# macOS KMP bindings

Modular Kotlin Multiplatform access to the macOS SDK. The project generates only uncovered public C and Objective-C API bindings with Natigen and official Kotlin/Native cinterop; it reuses `platform.*` for bindings already shipped by Kotlin/Native. C++ and Swift-only APIs are not bound.

## Use as a dependency

Not released yet; see [docs/publishing.md](docs/publishing.md) for the registry, coordinates and version. After a release:

```kotlin
kotlin {
    macosArm64()
    sourceSets.commonMain.dependencies {
        implementation("io.github.pyrlyn.macos:sqlite:0.1.0-rc.1")
    }
}
```

Each module holds raw C bindings in `dev.pyrlyn.macos.<module>` and carries its own linker flags. The hand-written calls used as evidence below live in `sample` and are not published.

## First pilot

The modules `corefoundation`, `coregraphics` and `coreservices` prove reuse of existing platform libraries. Their small facade functions are examples, not replacements for complete platform packages. `lsm` adds a genuinely uncovered public C framework (LatentSemanticMapping) via Natigen, and `sample` is a KMP consumer. It exercises actual native calls, including direct imports of generated C declarations and shared CoreFoundation types.

| Module | Binding source | 2.5.0 macOS arm64 | 2.5.0 macOS x64 |
| --- | --- | --- | --- |
| CoreFoundation | `platform.CoreFoundation` | representative runtime PASS | unsupported by toolchain |
| CoreGraphics | `platform.CoreGraphics` | representative runtime PASS | unsupported by toolchain |
| CoreServices | `platform.CoreServices` | representative runtime PASS | unsupported by toolchain |
| LatentSemanticMapping | Natigen 0.1.0 + cinterop | generated, compiled, linked, representative runtime PASS | unsupported by toolchain |

These are framework-level representative checks, not claims that every public symbol works. macOS x64 is deprecated in Kotlin/Native 2.4.21 and removed from the 2.5.0 target list. A separate cached 2.4.21 toolchain can cross-compile/link the pilot, but does not establish native x64 runtime or default KMP packaging support.

## Permissions

[`permissions`](permissions/README.md) is a typed API for checking and requesting macOS privacy permissions (Accessibility, Screen Recording, input events) and opening their System Settings panes.

## Install and reproduce locally

Use a licensed local Xcode SDK, Python 3 and `mise` tools pinned in `mise.toml`. Obtain the Natigen 0.1.0 arm64 archive and SHA256SUMS from the [official project release](https://github.com/natigen/natigen-kotlin/releases/tag/v0.1.0). Verify checksum before extracting the executable. The Objective-C modules need a newer Natigen, see the sixteenth batch. Keep it in `.build/natigen/` (ignored), or specify the absolute path to an already installed matching Natigen. No SDK header, SDK binary, generated KLIB or `.def` containing absolute local paths belongs in Git.

```sh
mise install
mise x -- gradle --offline --no-daemon --max-workers=2 :sample:runDebugExecutableMacosArm64 -Pnatigen="$PWD/.build/natigen/natigen"
python3 tools/generate_lsm.py --natigen .build/natigen/natigen --target macos_arm64 --output lsm/build/generated/lsm.def --check
python3 -m unittest discover -s tools -p 'test_*.py' -v
```

The Gradle command assumes plugin and compiler caches are already available; for a new machine, provision the pinned toolchain before using `--offline`. A successful sample prints `PASS: CoreFoundation, CoreGraphics, CoreServices and Natigen LSM`. Generation occurs on each build to avoid stale definitions when the locally installed SDK changes. The definition and KLIB remain local. The sample tests a representative API call from each module and verifies generated declarations reuse `CFTypeID` from `platform.CoreFoundation`.

To regenerate the metadata-only SDK inventory, using your installed distribution:

```sh
python3 tools/inventory_sdk.py \
  --native-home "$HOME/.konan/kotlin-native-prebuilt-macos-aarch64-2.5.0" \
  --natigen .build/natigen/natigen --output .build/inventory.json
cmp inventory/sdk-27.3.json .build/inventory.json  # or sdk-27.2.json, for the Xcode that is selected
```

The checked-in snapshots apply to Xcode 27.2 (27B52), the version CI pins, and Xcode 27.3 (27C47), both with Kotlin/Native 2.5.0 and Natigen 0.1.0; the counts here are for 27.2. Different SDK/tool versions can legitimately change inventory output. It lists relative header names, module-map names, coarse language hints and framework target status, not header contents or local SDK paths. The 381 framework rows include nested frameworks, of which eight are physical aliases of another SDK framework. After deduplication, 272 candidate frameworks and 6,468 framework header candidates remain. Public frameworks that the SDK links into the OS cryptex (WebKit, JavaScriptCore, SafariServices, AuthenticationServices) are included, and `headers_without_provider` lists the headers of each framework that no installed `platform.*` library contains. Candidate status does not establish public API documentation, availability, ABI or usable symbols. The standalone `usr/include` root additionally contains 1,414 header candidates, ten header aliases and 61 public-layout module maps; their library grouping and availability remain unreviewed. `PrivateFrameworks`, private-named headers, underscore implementation modules and symlinks outside scope are excluded. Swift-only modules without C-family headers are not claimed as bindable.

### Optional legacy x64 check

Only use an existing cached 2.4.21 compiler; this command does not change the project's default toolchain or download dependencies:

```sh
tools/verify_legacy_x64.sh "$PWD/.build/natigen/natigen" "$HOME/.konan/kotlin-native-prebuilt-macos-aarch64-2.4.21"
```

A linked Mach-O x86_64 executable is cross-link evidence, not native runtime acceptance. Do not run it automatically under Rosetta or publish it as a supported architecture.

## Status of every framework and library

`inventory/status.json` gives each public framework and each group of standalone `usr/include` headers of SDK 27.3 one final status, derived from its headers:

| Status | Meaning |
| --- | --- |
| `platform` | Kotlin/Native already binds the header in `platform.*` |
| `generated` | A module of this repository binds the whole header; `modules` names it |
| `waiting` | Bindable, but not yet: the six headers that are new in SDK 27.3 wait for the Xcode that CI pins |
| `not-bindable` | Cannot be bound from Kotlin for a macOS process; `reasons` says why |

A row takes the first of `waiting`, `generated`, `platform`, `not-bindable` that any of its headers has. The reasons are reviewed by hand in `tools/unbound_headers.json`. `python3 tools/status_report.py` rebuilds the file and fails on a header without a decision, and on a rule that no longer matches anything. `generated` means that cinterop compiled every declaration of the header it can represent; it does not mean that every call was run.

The SDK also has a `SubFrameworks` folder with implementation parts of ARKit, CoreAI, RealityKit and UIKit. It is not in the inventory and nothing there is bound: the parts are Swift-only, empty, repeat the ARKit headers, or declare UIKit types for iOS.

## Distribution status

Nothing has been released. Maven packaging and portable metadata are ready ([docs/publishing.md](docs/publishing.md)); the creator has approved distributing bindings generated from Apple SDK headers. The release itself awaits the creator, and broad framework coverage remains open. See `plan/` and `roadmap.md` for scope and evidence.

## Second C batch (partial header scopes)

| Module | Reviewed header / existing provider | macOS arm64 runtime |
| --- | --- | --- |
| ColorSync | `platform.ApplicationServices` transitive platform binding | PASS, nonzero CFTypeID |
| PCSC | `pcsclite.h` | PASS, success status description |
| OpenAL | `al.h` (deprecated framework) | PASS, error status 0; no audio context or device |
| OpenCL | `cl.h` (deprecated framework) | PASS, invalid argument status -30; no GPU context or device |
| DiscRecording | `DRCoreBurn.h` | generated, compiled, linked; BLOCKED, type ID 0 on the tested ARM64 host |

Use the same `:sample:runDebugExecutableMacosArm64` entry point. It prints a distinct blocked status for DiscRecording if the representative call returns zero; it must not count this as a functional runtime pass. The independent C oracle returned the same zero on the tested system, so the observed result is not unique to Kotlin interop. Reproduce it with `xcrun --sdk macosx clang -arch arm64 tools/disc_recording_oracle.c -framework DiscRecording -o .build/disc-oracle && .build/disc-oracle`. It tests no smart-card reader, audio output, optical drive or OpenCL device operations. The reviewed scopes are deliberately narrow. In preliminary probes, an umbrella-generated `.def` produced a KLIB but missed transitive leaf declarations for PCSC and OpenAL. The final catalog uses explicit leaf headers, verifies actual imported declarations on a Kotlin consumer and does not manually edit generated definitions. ColorSync's functions already exist in the installed `platform.ApplicationServices` metadata, so this module reuses them instead of generating duplicate platform types. The remaining framework headers, availability and symbol coverage are still unvalidated.

Since schema 2, the inventory reads installed Kotlin/Native KLIB manifests for framework header provider evidence (29 transitive framework rows on arm64, including ColorSync in ApplicationServices). This is discovery evidence, not full symbol coverage. `tools/frameworks.json` is the reviewed generation catalog; `tools/generate_framework.py` generates a target-specific definition using pinned Natigen. `tools/generate_lsm.py` remains compatible with the first pilot. Use `--module <catalog-key>` and `--check` to validate each generated definition. The legacy x64 script separately attempts the same catalog and sample with cached 2.4.21; no native x64 runtime is claimed.

## Third C batch (partial standalone and framework scopes)

| Module | Reviewed public header | macOS arm64 representative runtime |
| --- | --- | --- |
| LDAP | `usr/include/ldap.h`, links `-lldap`; framework header is a forwarding include | PASS, local status description |
| Kerberos | `krb5.h` (legacy API) | PASS, synthetic duration `2h` → 7200, invalid input rejected |
| Tcl | `tcl.h` and public included declaration headers | PASS, reported version `(8, 5, 9)` |
| DirectoryService | `DirServicesUtils.h` (deprecated) | PASS, status `eDSNoErr`; allocated string freed |

No network, credentials, service connection, device or interpreter execution was used by these tests. They are narrow representative calls, not full library coverage. The shared Gradle entry point now builds all nine generated cinterop modules and preserves the earlier DiscRecording BLOCKED report. A separate cached Kotlin/Native 2.4.21 x64 catalog builds and links the complete sample, but no x64 runtime was exercised. Default Kotlin/Native 2.5.0 still only supports macOS arm64.

Since schema 3, inventory canonicalizes physical framework aliases and records installed providers of standalone headers. Eight alias rows are retained explicitly but not counted twice. Schema 4 also canonicalizes ten standalone header aliases (e.g. ncurses.h → curses.h); 642 standalone rows contain existing platform provider evidence; this does not establish complete declaration coverage. The LDAP candidate used the reviewed standalone header directly because the framework header simply forwards to it. `tools/frameworks.json` now supports `header_root: sdk_include` and explicit `linker_opts` for such cases, while retaining existing framework generation semantics.

## Fourth batch: nested C scopes and Objective-C platform reuse

| Module | Reviewed header / existing provider | macOS arm64 evidence |
| --- | --- | --- |
| Carbon/HIToolbox | `CarbonEventsCore.h`, links Carbon umbrella | PASS, monotonic event clock without inspecting input |
| CoreMediaIO | `CMIOSampleBuffer.h` | PASS, in-memory no-data marker preserves sequence 42 using existing `platform.CoreMedia.CMSampleBufferRef`; releases object |
| VideoDecodeAcceleration | `VDADecoder.h` (deprecated) | PASS, public configuration key is nonempty; no video decoding |
| NetFS | `NetFS.h` | generated, compiled, linked, declaration-only; typed `CFURLRef` reference and native imported symbol verified, no invocation |
| Foundation | `platform.Foundation` | PASS, local fixed NSUUID and shared NSObject description |
| AppKit | `platform.AppKit` | PASS, in-memory NSColor values and the same `platform.darwin.NSObject` identity; no windows |

`NetFSMountURLAsync` takes a block, so it is bound only since the sixteenth batch. The NetFS code intentionally performs no networking, mount, volume or credential operation. The catalog now supports nested public framework paths (e.g. `Carbon/HIToolbox`) and reviewed compiler flags. Existing Foundation/AppKit classes are reused; Natigen 0.1.0 only supports `--language=c|c++`, so generating missing Objective-C APIs requires a separate Natigen extension (language/blocks, protocols, ownership, nullability/availability) before claiming broader coverage. This batch did not modify Natigen or duplicate existing platform declarations. The cached legacy Kotlin/Native 2.4.21 verification generated and linked the expanded catalog and sample as x86_64; no runtime was exercised.

### Cumulative measured scope

`inventory/coverage.json` is generated from the measured batch reports, separate from the discovery inventory. Regenerate with `python3 tools/coverage_report.py`; verify with `python3 tools/coverage_report.py --check`. Current measured counts: 131 partial semantic scopes, 124 generated and 7 existing platform reuse, grouped into 89 generated KLIB modules. 104 representative runtime passes (97 generated, 7 reused), one blocked runtime (DiscRecording), and 26 declaration-only scopes (NetFS, Spatial double Cartesian conversion and those of the fifteenth and sixteenth batches). These are not whole-framework coverage percentages.

## Fifth batch: standalone public C libraries

| Module | Reviewed header / existing provider | macOS arm64 evidence |
| --- | --- | --- |
| SQLite | `usr/include/sqlite3.h`, `-lsqlite3` | PASS, 3.54.0 and in-memory open/close without filesystem DB or SQL |
| libxslt | `libxslt/xslt.h`, `-lxslt`, local SDK `libxml2` include root | PASS, library version 10135; no transformation |
| libedit | `editline/readline.h`, `-ledit` | PASS, read-only version `EditLine wrapper`; no terminal input |
| libmenu | `menu.h`, `-lmenu` | PASS, local item allocation/name/description/free; no terminal initialization |
| Expat | `platform.osx` already contains `XML_ExpatVersion` | PASS, `expat_2.7.4`; no duplicate binding |

The generator catalog only specifies reviewed SDK-relative include directories; machine-specific paths remain local to generated definitions. The sample uses no network, credentials, device operations, raw SQL or document parsing. The libmenu fixture retains input cstrings until the native item is freed. The expanded cached Kotlin/Native 2.4.21 x64 catalog and final sample cross-link passed; runtime not run.

### Candidate selection for subsequent batches

Run `python3 tools/candidates.py --root standalone --limit 6` or `python3 tools/candidates.py --root framework --prefix CoreMediaIO --limit 6`. The deterministic shortlist excludes known platform-provided headers/framework rows, previously selected exact header scopes, explicitly included measured headers (including actual generated KLIB manifest entries), aliases and non-C hints. Current discovery shortlist has 354 framework and 782 standalone header candidates. Those are **not** measured coverage or even guaranteed valid public APIs. Every candidate still requires manual documentation/availability/transitive-provider/safety review before generation. The shortlist never invokes Natigen or changes the SDK.

## Sixth batch: standalone archive, document, version and ABI metadata scopes

| Module | Reviewed public header | macOS arm64 representative semantic check |
| --- | --- | --- |
| AppleArchive | `AppleArchive/AppleArchive.h` | PASS, empty in-memory header field/payload counts zero, destroyed |
| libtidy | `tidy/tidy.h` | PASS, empty document allocation/release, release date nonempty; no parsing |
| libexslt | `libexslt/exslt.h` | PASS, version 820; no transformation |
| libcurl | `curl/curl.h` | PASS, library version prefix; no network or initialization |
| ICU | `unicode/uversion.h` | PASS, version 78.1 returned into local buffers; no user data |
| libffi | `ffi/ffi.h` | PASS, fixed zero-argument void layout prepared using generated default ABI enum; no function/closure invocation |

AppleArchive leaf `AAHeader.h` explicitly rejects direct inclusion; use the documented umbrella, not a manual workaround. The actual generated cinterop manifest includes 19 related public headers in that scope; the other five new scopes bring the total to 45 included header rows, not full tested symbols. No files, archives, HTML/XML documents, network, credentials or devices are accessed by these tests. Existing platform types are reused where the metadata requires them. Earlier DiscRecording remains BLOCKED and NetFS remains declaration/link-only.

### Automated compile/link matrix

Every generated catalog entry now specifies representative native import symbols. The common Gradle task first builds/links the actual sample, then validates every generated KLIB's architecture and included-header metadata and the final Mach-O symbol import table. The check fails if an expected native symbol, scope manifest or target is missing. Run it separately from semantic runtime checks:

```sh
mise x -- gradle --offline --no-daemon --max-workers=2 verifyGeneratedLinks :sample:runDebugExecutableMacosArm64 -Pnatigen="$PWD/.build/natigen/natigen"
python3 tools/verify_link_matrix.py --target macos_arm64 --output inventory/link-macos_arm64.json --check
```

`inventory/link-macos_arm64.json` records 89 generated KLIB modules, 220 actual native imports, 5 defined inline bridges and 10 linked layout fixtures; it is metadata only, not a runtime or whole-symbol coverage claim. Separate cached legacy Kotlin/Native 2.4.21 x64 link verification also passed for the same modules; runtime was not exercised. After the optional cached legacy x64 verification script, `python3 tools/verify_link_matrix.py --target macos_x64 --output inventory/link-macos_x64.json --check` validates the corresponding legacy import matrix. The manually authored in-memory semantic checks remain in the sample and measured batch reports. They explicitly distinguish runtime pass, blocked and declaration-only cases.

## Seventh batch: utility and header-only C scopes

| Module | Reviewed header(s) | macOS arm64 representative semantic check |
| --- | --- | --- |
| APR/APR-util | `apr-1/apu_version.h`, `apr-1/apr_base64.h` | PASS, versions 1.7.6/1.6.3 and local synthetic `hello` → `aGVsbG8=` → `hello` |
| Mach-O utilities | `mach-o/utils.h` | PASS, known architecture maps to existing `platform.darwin.CPU_TYPE_ARM64`, invalid name rejected; no file access |
| Mach-O fat layout | `mach-o/fat.h` | PASS, structure sizes 8/20/32 and magic constants; independent compiled C oracle |
| Spatial | `Spatial/SPAngle.h` | PASS, local angle 90° conversion round-trip using actual generated inline bridges |
| Net-SNMP version | `net-snmp/net-snmp-config.h`, `net-snmp/version.h` | PASS, version 5.6.2.1 only; no initialization, authentication, network or device ops |

APR and APR-util share prerequisite headers, so the inputs are intentionally grouped in one generated module instead of creating duplicate types; the reviewed catalog supports ordered `headers` lists. Natigen excluded four unsupported Mach-O callback functions (`macho_best_slice`, `macho_best_slice_in_fd`, `macho_for_each_slice`, `macho_for_each_slice_in_fd`); they remain gaps, not covered APIs. Neither Mach-O file/slice APIs nor network operations are exercised. The fat layout oracle compiles against the official SDK for both architectures without reading any binary:

```sh
xcrun --sdk macosx clang -arch arm64 -fsyntax-only tools/fat_layout_oracle.c
xcrun --sdk macosx clang -arch x86_64 -fsyntax-only tools/fat_layout_oracle.c
```

The schema-2 link matrix separates actual external SDK imports from defined inline cinterop bridges and a linked layout-test fixture. Spatial has two real defined bridge symbols; fat layout has no SDK function to import, so its compiled fixture symbol is verified instead of inventing an import. Semantic runtime results remain independent.

### Framework versus header granularity

`python3 tools/granularity_report.py --check` verifies `inventory/granularity.json`. Current discovery inventory: 272 canonical candidate framework rows, 6,468 framework header candidates and 1,414 standalone header candidates. Generated KLIB manifests actually include 1202 unique header paths: 549 framework header candidates across 51 framework owners and 653 standalone header candidates, all matched to discovery identities. Included-header metadata proves inputs to cinterop, not exhaustive declaration or runtime coverage. The 131 measured partial scopes and 104 representative runtime passes are separate units. Do not convert these counts into a full-SDK support percentage.


### Eighth public C batch

| Scope | Header | ARM64 representative result |
|---|---|---|
| AppleEXR | `AppleEXR.h` | PASS, version nonzero and half/float sizes are 2/4 bytes; no file decoding |
| libxml2 tree | `libxml/tree.h` | PASS, create document and node, verify identical root and name, free document; no parser or external resources |
| LDAP UTF-8 utilities | `ldap_utf8.h` | PASS, synthetic U+00E9 → C3 A9 → U+00E9 from Kotlin text and native buffer; no LDAP session |
| SASL version metadata | `sasl/sasl.h` | PASS, structured vendor/version/major metadata; no authentication, initialization or network |

The generated manifests add 24 distinct included headers, with no overlap with the earlier generated modules or installed platform KLIB manifests. Natigen excludes `axr_data_create` because of its unsupported type; the AppleEXR decoder and encoder are not verified. `sasl_version` returns vendor-defined encoded version data; use the documented structured `sasl_version_info` for the metadata test instead of assuming an integer layout. Ruby's version header probe exposes constants only, not the native global declarations; it has not been added as a validated runtime scope.


### Ninth public C batch: grouped utility expansion

| Module | New semantic slice | ARM64 representative result |
|---|---|---|
| APR | `apr-1/apr_fnmatch.h` | PASS, fixed pattern positive and negative on synthetic filenames; no filesystem access |
| APR | `apr-1/apr_date.h` | PASS, fixed HTTP-format date yields exact microsecond timestamp; malformed date returns 0 |
| ICU | `unicode/uchar.h`, `unicode/ustring.h` | PASS, scalar é → É and UTF-16 éa → ÉA with length and status validation |
| ICU | `unicode/uregex.h` | PASS, fixed pattern accepts `a42`, rejects `aXY`, validates status and frees regular expression |
| Spatial | `Spatial/SPAngleFloat.h` | PASS, -45° round trip through the actual float inline bridges |
| LDAP schema | `ldap_schema.h` | PASS, parse a fixed in-memory attribute description, verify OID and name, free result; no LDAP session |

The six separately measured semantic slices share four KLIB groups: the existing APR, ICU and Spatial modules receive ordered additional headers; only LDAP schema is a new KLIB. This preserves one owner per shared header and one package for related types. Exact manifest delta is 20 new headers, zero overlap with other previously generated KLIBs and installed platform manifests. Header coverage does not imply that every declaration in those headers has been tested.


### Tenth public C batch: local string and XML utilities

| Module | New semantic slice | ARM64 representative result |
|---|---|---|
| APR | `apr-1/apr_cstr.h` | PASS, case-insensitive equal/mismatch; -42 accepted and malformed decimal rejected |
| APR | `apr-1/apr_escape.h` | PASS, fixed A&B encoded as A&amp;B with required buffer size and status checked |
| APR | `apr-1/apr_strmatch.h` | PASS, precompiled pattern returns correct substring and rejects a mismatch; process-local pool released |
| libxml2 | `libxml/xpath.h` | PASS, fixed synthetic tree yields XPath count 1 and all allocations released |
| libxml2 | `libxml/xmlwriter.h` | PASS, exact escaped XML text written to local memory only |
| libxml2 | `libxml/chvalid.h` | PASS, valid characters accepted, zero and surrogate rejected |

All inputs are short fixed synthetic values. APR precompiled patterns retain the input's native pointer, so the fixture deliberately keeps its memory alive through the pool's lifetime; temporary Kotlin C-string conversion would not satisfy that contract. A one-off local C check (not committed, not part of the CI gate) gave the same match/mismatch result. The APR and libxml2 headers extend existing modules, add six unique included header paths, and do not duplicate shared declarations. No file, real document, network, external entity, authentication, device or persistent system work is performed.


### Eleventh public C batch: local utility and coordinate groups

| Module | New semantic slice | ARM64 representative result |
|---|---|---|
| APR | `apr-1/apr_strings.h` | PASS, natural numeric filename order and case-insensitive equality |
| APR | `apr-1/apr_hash.h` | PASS, local hash table insert/read/count/miss/remove; both pointers retained through pool lifetime |
| libxml2 | `libxml/uri.h` | PASS, parse only a synthetic relative URI, validate relative path/fragment and absent scheme/server |
| libxml2 | `libxml/pattern.h` | PASS, synthetic root matches and different child does not, release allocations |
| libxml2 | `libxml/xmlunicode.h` | PASS, Unicode letter category positive/negative values |
| Spatial | `Spatial/SPSphericalCoordinates3D.h` | DECLARATION-ONLY, direct Kotlin by-value consumer fails compilation |
| Spatial | `Spatial/SPSphericalCoordinates3DFloat.h` | PASS, Cartesian point (0,0,2) yields radius 2 and zero angles through actual inline bridge |

All seven headers extend existing KLIB groups with no duplicate shared types or header providers. The double-precision function is declared in the generated KLIB, but Kotlin/Native 2.5.0 rejects the direct `CValue<SPPoint3D>` call as too complex; neither callable link evidence nor runtime success is claimed for it. The negative compiler fixture reproduces that exact limitation, rejects unrelated compilation failures, and flags unexpected success for reassessment:

```sh
tools/verify_spatial_double_blocker.sh "$HOME/.konan/kotlin-native-prebuilt-macos-aarch64-2.5.0"
```

The working float conversion, not the double declaration-only scope, contributes a newly verified inline bridge to the compiled sample. No external input, file/network/auth/device operations are used.

An independent official-header C oracle verifies both precision variants on ARM64 and cross-checks the Intel C declaration syntax (Intel execution is not claimed):

```sh
mkdir -p .build
xcrun --sdk macosx clang -arch arm64 tools/spatial_coordinates_oracle.c -o .build/spatial-oracle
.build/spatial-oracle
xcrun --sdk macosx clang -arch x86_64 -fsyntax-only tools/spatial_coordinates_oracle.c
```


### Twelfth public C batch: in-memory serialization and local values

| Module | New semantic scope | ARM64 representative result |
|---|---|---|
| APR | `apr-1/apr_uuid.h` | PASS, fixed synthetic UUID text parse/format round-trip, malformed text rejected; no identity lookup or UUID generation |
| APR | `apr-1/apr_atomic.h` | PASS, single process-local 32-bit value set/read/add/increment/decrement and return values; no concurrent or performance claim |
| libxml2 | `libxml/xmlreader.h` | PASS, fixed in-memory XML reader visits expected element names then EOF, native input held through reader disposal |
| libxml2 | `libxml/xmlsave.h` | PASS, fixed tree serializes to exact empty element (optional trailing newline ignored) in memory |
| libxml2 | `libxml/HTMLparser.h` | PASS, fixed HTML buffer, XPath confirms one paragraph, NONET enabled |
| libxml2 | `libxml/c14n.h` | PASS, fixed synthetic attributes inserted out of order serialize in canonical order, returned buffer freed via SDK allocator |

The same two KLIB groups gain eight unique included-header paths, with no duplicate header provider. The reader transitively adds `libxml/relaxng.h` and `libxml/xmlschemas.h`; these are input metadata only, not additional tested scopes, and were pending semantic validation at T12 (subsequently tested in T13 below). No real documents, files, network connections, external entities, external content, device or auth activity. Prior Spatial double direct-call compiler limitation remains separately reproduced.


### Thirteenth public C batch: schema and local memory conversion

| Module | New semantic scope | ARM64 representative result |
|---|---|---|
| APR | `apr-1/apr_xlate.h` | PASS, fixed UTF-8 é converted to exact Latin-1 byte E9, input/output counts and close verified |
| APR | `apr-1/apr_xml.h` | PASS, feed fixed XML memory buffer, verify root/child names and release process-local pool |
| libxml2 | `libxml/xmlschemas.h` | PASS, previously metadata-only XSD, fixed in-memory integer schema accepts 42 and rejects invalid text |
| libxml2 | `libxml/relaxng.h` | PASS, previously metadata-only RELAX NG, fixed element schema accepts expected root and rejects mismatch |
| libxml2 | `libxml/xmlschemastypes.h` | PASS, borrowed predefined integer type accepts 42 and rejects invalid scalar |
| libxml2 | `libxml/HTMLtree.h` | PASS, fixed local HTML memory dump includes expected paragraph and exact returned size |

The fixed namespace identifiers in schema strings are not retrieval URLs; no imports/includes, external entities, or external documents are used, and document parse calls are NONET. Expected validation diagnostics for the two negative fixtures confirm rejection, not a test failure. Nine new included header paths, no duplicate providers. APR XML transitively includes file/inheritance/user declarations, and schema types include schema internals; these are header-input metadata only, not runtime-tested APIs or actions performed. The two T12 pending schema scopes are now independently measured. Existing Spatial double direct-call compile blocker is preserved and rechecked.


### Fourteenth public C batch: local data structures and validation

| Module | New semantic scope | ARM64 representative result |
|---|---|---|
| APR | `apr-1/apr_queue.h` | PASS, bounded one-item local nonblocking queue, full/empty EAGAIN and exact returned data; no worker threads |
| APR | `apr-1/apr_getopt.h` | PASS, fixed synthetic argv parses -a and -b local then EOF; no real process arguments |
| libxml2 | `libxml/xmlregexp.h` | PASS, previously transitive header, fixed local pattern accepts a42 and rejects abc |
| libxml2 | `libxml/xmlautomata.h` | PASS, previously transitive header, local one-token automata accepts sample and rejects other |
| libxml2 | `libxml/schematron.h` | PASS, fixed local schema accepts expected attribute and rejects mismatch; no external resources |
| XAR | `xar/xar.h` | PASS, deprecated library local iterator allocate/release and magic/version metadata only; no archive opened or extracted |

APR/XML keep their existing owner modules; XAR is a new KLIB, not a recommendation for new archive formats. Four new included-header paths with no duplicate providers. Prior Spatial direct double call compiler blocker is reproduced again, not claimed as runtime. Native ARM64 Gradle regenerates and compiles current modules; deterministic recheck explicitly covers the three changed definitions. To conserve disk, cached legacy x64 regenerates/compiles/checks only APR, XML and XAR, verifies that the generator and other 31 catalog entries match exact base `52546e5a34c6976e4ce3894f33f889c298ad14a4`, reuses the 31 read-only validated base KLIBs, then compiles and links the current full sample. The resulting actual legacy link matrix passes all 34 modules; no x64 runtime or fresh generation of unchanged KLIBs is claimed. No real archive/file/network/auth/device/system activity.


### Fifteenth public C batch: whole headers

The earlier batches chose single headers. This one binds the whole public C surface that `platform.*` lacks: 31 new modules, and more headers in 25 existing ones. `inventory/batch-15-results.json` lists the headers, the check of each new module and the functions Natigen left out.

- Each header has one owner. A module that needs types of another one names it in `depends`; Gradle, the generator and the legacy script pass that KLIB to cinterop, so the types are shared instead of repeated.
- 16 new modules have a representative call or a layout check in the sample. The other 15 are linked but not called, because even their simplest call needs a device, a window, a login session or an entitlement.
- Headers declare 1,384 functions that no library exports, mostly server callbacks of `rpcsvc`, Net-SNMP internals and old Carbon and X11 calls. Kotlin would compile a call and only the user's link would fail, so `tools/unexported_functions.json` leaves them out. `python3 tools/check_exports.py`, run after a Gradle build, compares every generated function with the `.tbd` stubs of the SDK and fails on a new one; `--write` records it.
- Two modules repeat types that `platform.*` also has, because their headers declare them again: `kerberos` (the framework has its own copy of `krb5.h`, `platform.osx` has the one from `usr/include`) and `ruby` (`struct stat` and `struct timeval`). Do not mix the two sets.
- `librdma` exists only for arm64, so the sample checks its structure layout and calls nothing from it.
- Functions that take a block need cinterop's Objective-C mode; the sixteenth batch adds them.

### Sixteenth batch: Objective-C frameworks and blocks

This batch binds the Objective-C frameworks that `platform.*` lacks: 24 new modules, and Objective-C headers or C functions that take a block in ten existing ones. `inventory/batch-16-results.json` lists the headers and the check of each new module.

**It needs a Natigen with the `objc` driver.** Natigen 0.1.0 has no such driver and no `--worker` mode, so this batch was generated with a local build of `natigen-kotlin` commit `6ceebd7`. That version has no command line for single headers any more, so `tools/generate_framework.py` asks the worker for the C modules too; their definitions did not change.

- `"language": "objc"` in `tools/frameworks.json` selects the driver. The worker's request has no field for the package, the linker options and the functions to leave out, so `tools/generate_framework.py` sets them.
- Objective-C frameworks are linked with `-weak_framework`: a binary still starts on a macOS that lacks the framework. Check that a class exists before you use it there, because a `.def` file carries no availability marks.
- CoreMediaIO, DiscRecording and DiscRecordingUI keep one module each for their C and Objective-C headers. `coreaudiotap` holds the two Objective-C headers of CoreAudio, whose C part is `platform.CoreAudio`.
- 15 new modules have a representative call or a layout check in the sample. The other 9 are linked and at most looked up by class name, because they need a window, a device, a permission or a system service. The block support is checked with `macho_for_each_slice`.
- AVRouting is not bound: the SDK marks all its classes unavailable on macOS.
- `libSystemHealth` exists only for arm64, so the sample checks its constants and uses no class from it.
- BrowserEngineCore declares nothing for Intel (`arm64_only` in the catalog), so its legacy x64 KLIB is empty and the x64 link check uses a stub.
- `tools/check_exports.py` also checks that every declared class has a symbol. cinterop itself leaves out what the SDK marks unavailable on macOS: 376 of the 462 ARKit functions, for example.
- cinterop's Objective-C mode reads some enumerations differently: `axr_type_t` of AppleEXR is now a `UInt` alias with top-level constants (`axr_type_float`), not a class.
