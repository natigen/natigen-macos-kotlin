#!/usr/bin/env bash
# Publish to build/staging, check the artifacts, then build and run tools/consumer against them.
# Usage: tools/verify_publication.sh <natigen> [gradle] [extra Gradle arguments]
set -euo pipefail
cd "$(dirname "$0")/.."
natigen="${1:?Natigen 0.2.0 executable}"
gradle="${2:-gradle}"
shift $(( $# > 1 ? 2 : 1 ))
version=$(sed -n 's/^releaseVersion=//p' gradle.properties)
rm -rf build/staging
"$gradle" --no-daemon --max-workers=2 publishAllPublicationsToStagingRepository -Pnatigen="$natigen" "$@"
python3 tools/check_staging.py build/staging "$version"
"$gradle" --no-daemon --max-workers=2 -p tools/consumer runDebugExecutableMacosArm64 -PreleaseVersion="$version" "$@"
