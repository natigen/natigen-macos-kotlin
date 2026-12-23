#!/usr/bin/env bash
set -euo pipefail
if [ "$#" -ne 2 ]; then
  echo 'Usage: tools/verify_legacy_x64.sh <Natigen executable with the objc driver> <Kotlin/Native 2.4.21 home>' >&2
  exit 2
fi
natigen="$1"
kn="$2"
cd "$(dirname "$0")/.."
"$kn/bin/konanc" -version 2>&1 | grep -F 'Kotlin/Native: 2.4.21'
"$kn/bin/konanc" -list-targets | grep -F 'macos_x64'
mkdir -p .build/legacy
libraries=()
while read -r module depends; do
  uses=()
  for name in $depends; do uses+=(-library ".build/legacy/$name.klib"); done
  python3 tools/generate_framework.py --module "$module" --natigen "$natigen" --target macos_x64 --output ".build/legacy/$module.def"
  python3 tools/generate_framework.py --module "$module" --natigen "$natigen" --target macos_x64 --output ".build/legacy/$module.def" --check
  "$kn/bin/cinterop" -def ".build/legacy/$module.def" -target macos_x64 -Xoverride-konan-properties airplaneMode=true ${uses[@]+"${uses[@]}"} -o ".build/legacy/$module"
  libraries+=(-library ".build/legacy/$module.klib")
done < <(python3 -c 'import json; [print(name, *item.get("depends", [])) for name, item in json.load(open("tools/frameworks.json")).items()]')
python3 tools/generate_permissions.py --natigen "$natigen" --target macos_x64 --output .build/legacy/permissions.def
"$kn/bin/cinterop" -def .build/legacy/permissions.def -compiler-option "-I$PWD/permissions/src/nativeInterop/cinterop" \
  -target macos_x64 -Xoverride-konan-properties airplaneMode=true -o .build/legacy/permissions
libraries+=(-library .build/legacy/permissions.klib)
sources=()
while IFS= read -r -d '' source; do sources+=("$source"); done < <(find . -path './.build' -prune -o -path '*/build' -prune -o -path '*/macosArm64Main/kotlin/dev/pyrlyn/macos/browserenginecore' -prune \
  -o \( -path '*/src/macosArm64Main/kotlin/*.kt' -o -path '*/src/legacyX64/kotlin/*.kt' \) -type f -print0)
# Source-only compatibility check, not a published Gradle target or runtime result.
"$kn/bin/konanc" -target macos_x64 -Xoverride-konan-properties=airplaneMode=true "${libraries[@]}" "${sources[@]}" \
  -o .build/legacy/sample -entry dev.pyrlyn.macos.sample.main
file .build/legacy/sample.kexe | grep -F 'x86_64'
