#!/usr/bin/env bash
# Public, pinned compiler releases only. The installed licensed Xcode SDK is never copied or uploaded.
set -euo pipefail
: "${RUNNER_TEMP:?GitHub-hosted ephemeral runner required}"
: "${GITHUB_ENV:?GitHub-hosted ephemeral runner required}"
: "${DEVELOPER_DIR:?Select exact Xcode SDK first}"
root="$RUNNER_TEMP/macos-kmp-toolchains"
mkdir "$root"
fetch() {
  local url="$1" digest="$2" dest="$3"
  curl --fail --location --retry 2 --connect-timeout 15 --max-time 180 --silent --show-error "$url" -o "$dest"
  printf '%s  %s\n' "$digest" "$dest" | shasum -a 256 -c -
}

# Digests verified against official release asset metadata or Gradle distribution checksum.
fetch 'https://github.com/natigen/natigen-kotlin/releases/download/v0.2.0/natigen-0.2.0-aarch64-apple-darwin.tar.gz' \
  681fd0a86b6fc1a503f52aacf5c9fc6710bde4cf15c934d67a084441913f83f1 "$root/natigen.tgz"
mkdir "$root/natigen"
test "$(tar -tzf "$root/natigen.tgz")" = natigen
tar -xzf "$root/natigen.tgz" -C "$root/natigen"
test -x "$root/natigen/natigen"
rm "$root/natigen.tgz"

fetch 'https://services.gradle.org/distributions/gradle-9.9.3-bin.zip' \
  4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b "$root/gradle.zip"
unzip -q "$root/gradle.zip" -d "$root"
rm "$root/gradle.zip"

fetch 'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_aarch64_mac_hotspot_21.0.13.1_2.tar.gz' \
  48067f2b7c958ed104a9d8a5749be7d25220b0a356b4d2d1bcfaab3e16ad0b14 "$root/jdk.tgz"
mkdir "$root/jdk"
tar -xzf "$root/jdk.tgz" --strip-components=1 -C "$root/jdk"
rm "$root/jdk.tgz"
export JAVA_HOME="$root/jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
test -x "$JAVA_HOME/bin/java"
"$JAVA_HOME/bin/java" -version 2>&1 | grep -F '21.0.13.1'

fetch 'https://github.com/JetBrains/kotlin/releases/download/v2.5.0/kotlin-native-prebuilt-macos-aarch64-2.5.0.tar.gz' \
  70c5e9fd067b3f687ab9f176842b353972cbd675945cf2ed4a1f298c21112d19 "$root/konan25.tgz"
mkdir "$root/konan25"
tar -xzf "$root/konan25.tgz" --strip-components=1 -C "$root/konan25"
rm "$root/konan25.tgz"

fetch 'https://github.com/JetBrains/kotlin/releases/download/v2.4.21/kotlin-native-prebuilt-macos-aarch64-2.4.21.tar.gz' \
  bf4edb526d91e17d0862102f69250525d788e79011f86c2c64362749adf260ae "$root/konan24.tgz"
mkdir "$root/konan24"
tar -xzf "$root/konan24.tgz" --strip-components=1 -C "$root/konan24"
rm "$root/konan24.tgz"

# Verify both compiler distributions before any cinterop or build. The legacy compiler is a
# cross-link-only tool; x86_64 binaries are never run. Native dependency downloads are the
# version-selected JetBrains components, not a downloaded Apple SDK.
"$root/konan25/bin/konanc" -version 2>&1 | grep -F 'Kotlin/Native: 2.5.0'
"$root/konan24/bin/konanc" -version 2>&1 | grep -F 'Kotlin/Native: 2.4.21'
"$root/konan25/bin/konanc" -target macos_arm64 -Xcheck-dependencies
"$root/konan24/bin/konanc" -target macos_x64 -Xcheck-dependencies
"$root/natigen/natigen" --version | grep -Fx 'natigen 0.2.0'
"$root/gradle-9.9.3/bin/gradle" --version | grep -F 'Gradle 9.9.3'
{
  printf 'JAVA_HOME=%s\n' "$JAVA_HOME"
  printf 'NATIGEN=%s\n' "$root/natigen/natigen"
  printf 'GRADLE=%s\n' "$root/gradle-9.9.3/bin/gradle"
  printf 'KONAN25=%s\n' "$root/konan25"
  printf 'KONAN24=%s\n' "$root/konan24"
  printf 'GRADLE_USER_HOME=%s\n' "$root/gradle-home"
} >> "$GITHUB_ENV"
