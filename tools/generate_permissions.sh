#!/usr/bin/env bash
# Generate the permissions cinterop definition with Natigen.
# Usage: tools/generate_permissions.sh <natigen> <clang target> <output.def>
set -euo pipefail
cd "$(dirname "$0")/.."
raw="$3.raw"
mkdir -p "$(dirname "$3")"
"$1" permissions/src/nativeInterop/cinterop/natigen_permissions.h --language=c --target="$2" \
  --compiler-opt=-isysroot --compiler-opt="$(xcrun --sdk macosx --show-sdk-path)" \
  --package=dev.pyrlyn.macos.permissions.raw --linker-opt=-framework --linker-opt=ApplicationServices -o "$raw"
# compilerOpts holds only paths of this machine, and cinterop would copy them into the published KLIB.
grep -v '^compilerOpts' "$raw" > "$3"
rm "$raw"
