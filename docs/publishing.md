# Publishing

Nothing is published yet. The creator approved the registry, coordinates and version below for the first release on 2026-12-16.

| | First release |
| --- | --- |
| Registry | Maven Central |
| Coordinates | `io.github.pyrlyn.macos:<module>`, for example `io.github.pyrlyn.macos:sqlite` |
| Version | `0.1.0-rc.1` (`releaseVersion` in `gradle.properties`) |
| Target | `macosArm64`, built with Kotlin 2.5.0 against macOS SDK 27.2 |

## Why Maven Central

- Consumers need no extra repository or token. GitHub Packages [requires a token even for public packages](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-gradle-registry), on every developer machine and CI job.
- The cost is that a release is permanent: Central [does not allow changing or removing a published version](https://central.sonatype.org/faq/can-i-change-a-component/). It also needs a verified namespace and a signing key.
- GitHub Packages stays available in the same workflow. It needs no setup and suits a trial release.

## What is published

Each module in `tools/frameworks.json` becomes one Kotlin Multiplatform library: raw cinterop bindings in the Kotlin package `dev.pyrlyn.macos.<module>`, with no hand-written API. The package name differs from the Maven group on purpose: only the group follows the verified namespace. The `permissions` module is published the same way: Natigen bindings in `dev.pyrlyn.macos.permissions.raw` plus a small hand-written API. Modules that only reuse `platform.*` (`foundation`, `appkit` and others) and `sample` are not published.

`tools/verify_publication.sh <natigen>` publishes to `build/staging`, checks the artifact set, the POMs and that no path of the build machine is inside, then builds and runs `tools/consumer`, a separate Gradle build that sees only those artifacts.

## One-time setup for Maven Central

1. Make sure the namespace `io.github.pyrlyn`, which covers the group `io.github.pyrlyn.macos`, is verified in the [Central Portal](https://central.sonatype.com/publishing/namespaces) for the account that owns the token ([instructions](https://central.sonatype.org/register/namespace/)).
2. Publish the public half of the signing key to a key server.
3. Create the GitHub environment `release` and add a required reviewer.
4. Add the `natigen` organization secrets `SONA_USERNAME` and `SONA_PASSWORD` (a portal user token, not the login), `SONA_GPG_KEY` (ASCII-armored private key) and `SONA_GPG_PASSPHRASE`, and give this repository access to them. The names match the ones `pyrlyn` uses for its other libraries.

## Release

1. Set `releaseVersion` and merge.
2. Run the `Release` workflow on `main` with the registry and the same version. It repeats the checks above on the pinned Xcode before uploading.
3. For Maven Central, review the deployment in the portal and press Publish. Until then it can be dropped.

## Apple SDK declarations

The KLIBs contain declarations derived from Apple SDK headers (names, types, constants), not the headers or any SDK binary. The creator confirmed on 2026-12-16 that distributing these bindings is fine.
