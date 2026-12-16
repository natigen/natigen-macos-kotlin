#!/usr/bin/env bash
# One exact PR head, no hosted artifact publication, no SDK redistribution, no Intel runtime.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${EXPECTED_HEAD:?Exact PR head required}"
: "${NATIGEN:?}"
: "${GRADLE:?}"
: "${KONAN25:?}"
: "${KONAN24:?}"
test "$(git rev-parse HEAD)" = "$EXPECTED_HEAD"
test "$(uname -m)" = arm64
mkdir -p .build/ci
python3 -m unittest discover -s tools -p 'test_*.py' -v

# Metadata must reproduce twice from the same locally installed SDK and pinned compiler.
for index in 1 2; do
  python3 tools/inventory_sdk.py --native-home "$KONAN25" --natigen "$NATIGEN" \
    --output ".build/ci/inventory-$index.json"
done
cmp .build/ci/inventory-1.json .build/ci/inventory-2.json
cmp inventory/sdk-27.2.json .build/ci/inventory-1.json

# The first Gradle invocation provisions the pinned Gradle plugin and Maven dependencies from
# their declared official repositories on a clean runner; a second offline run proves the entry point.
tasks=(:permissions:macosArm64Test :sample:runDebugExecutableMacosArm64)
if [[ -f tools/verify_link_matrix.py ]]; then tasks=(verifyGeneratedLinks "${tasks[@]}"); fi
"$GRADLE" --no-daemon --max-workers=2 "${tasks[@]}" -Pnatigen="$NATIGEN" -Pkotlin.native.home="$KONAN25"
"$GRADLE" --offline --no-daemon --max-workers=2 "${tasks[@]}" -Pnatigen="$NATIGEN" -Pkotlin.native.home="$KONAN25" \
  | tee .build/ci/arm64-runtime.log
grep -Fx 'PASS: CoreFoundation, CoreGraphics, CoreServices and Natigen LSM' .build/ci/arm64-runtime.log
# DiscRecording has one previously documented host limitation; verify it against the C oracle below.
# Any other runtime block is a regression, not a silently accepted success.
if grep '^BLOCKED:' .build/ci/arm64-runtime.log | grep -Fvx 'BLOCKED: DiscRecording DRBurnGetTypeID returned 0; runtime functionality not established'; then
  echo 'Unexpected runtime blocker; independent review required' >&2
  exit 1
fi

tools/verify_publication.sh "$NATIGEN" "$GRADLE" -Pkotlin.native.home="$KONAN25"

# T1's generator remains the baseline; subsequent catalog batches check every actual generated definition.
if [[ -f tools/frameworks.json ]]; then
  python3 -c 'import json; print("\n".join(json.load(open("tools/frameworks.json"))))' > .build/ci/modules.txt
  while IFS= read -r module; do
    [[ "$module" =~ ^[a-z][a-z0-9]*$ ]]
    python3 tools/generate_framework.py --module "$module" --natigen "$NATIGEN" --target macos_arm64 \
      --output "$module/build/generated/$module.def" --check
  done < .build/ci/modules.txt
else
  python3 tools/generate_lsm.py --natigen "$NATIGEN" --target macos_arm64 --output lsm/build/generated/lsm.def --check
fi

# Existing published x64 verification script generates, checks, compiles and links only.
# It does not execute the resulting Mach-O and must not claim Intel runtime coverage.
tools/verify_legacy_x64.sh "$NATIGEN" "$KONAN24"
file .build/legacy/sample.kexe | grep -F 'x86_64'
python3 tools/ci_provider_overlap.py --target macos_arm64 --native-home "$KONAN25"
python3 tools/ci_provider_overlap.py --target macos_x64 --native-home "$KONAN24"

# Expand the same gate as later reviewed batches add their reporting/oracle files.
if [[ -f tools/verify_link_matrix.py ]]; then
  python3 tools/verify_link_matrix.py --target macos_arm64 --output inventory/link-macos_arm64.json --check
  python3 tools/verify_link_matrix.py --target macos_x64 --output inventory/link-macos_x64.json --check
fi
if [[ -f tools/coverage_report.py ]]; then python3 tools/coverage_report.py --check; fi
if [[ -f tools/granularity_report.py ]]; then python3 tools/granularity_report.py --check; fi
if [[ -f tools/disc_recording_oracle.c ]]; then
  xcrun --sdk macosx clang -arch arm64 tools/disc_recording_oracle.c -framework DiscRecording -o .build/ci/disc-oracle
  disc_oracle=$(.build/ci/disc-oracle)
  printf '%s\n' "$disc_oracle"
  if grep -Fx 'BLOCKED: DiscRecording DRBurnGetTypeID returned 0; runtime functionality not established' .build/ci/arm64-runtime.log; then
    test "$disc_oracle" = DRBurnGetTypeID=0
  else
    grep -Fx 'PASS: DiscRecording representative type ID' .build/ci/arm64-runtime.log
    [[ "$disc_oracle" =~ ^DRBurnGetTypeID=[1-9][0-9]*$ ]]
  fi
fi
if [[ -f tools/fat_layout_oracle.c ]]; then
  for arch in arm64 x86_64; do xcrun --sdk macosx clang -arch "$arch" -fsyntax-only tools/fat_layout_oracle.c; done
fi
# Spatial ships only inline headers under usr/include (no Spatial.framework), so the oracle links nothing extra.
if [[ -f tools/spatial_coordinates_oracle.c ]]; then
  xcrun --sdk macosx clang -arch arm64 tools/spatial_coordinates_oracle.c -o .build/ci/spatial-oracle
  .build/ci/spatial-oracle
  xcrun --sdk macosx clang -arch x86_64 -fsyntax-only tools/spatial_coordinates_oracle.c
fi
if [[ -f tools/verify_spatial_double_blocker.sh ]]; then tools/verify_spatial_double_blocker.sh "$KONAN25"; fi
# Generated material lives only on the ephemeral runner and must not appear as tracked edits.
git diff --exit-code
test -z "$(git status --porcelain --untracked-files=all)"
printf 'PASS exact head=%s, ARM64 native runtime, legacy x64 cross-link only\n' "$EXPECTED_HEAD"
