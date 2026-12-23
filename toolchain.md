# Toolchain

| Program | How to install | Why here | Source |
| --- | --- | --- | --- |
| Xcode 27.2 (27B52), macOS SDK 27.2 | Apple Xcode | Licensed local SDK and linker | https://developer.apple.com/xcode/ |
| Xcode 27.3 (27C47), macOS SDK 27.3 | Apple Xcode | Second inventory snapshot; CI stays on 27.2 | https://developer.apple.com/xcode/ |
| Natigen 0.1.0 | Verified release archive | Generate cinterop definitions | https://github.com/natigen/natigen-kotlin/releases/tag/v0.1.0 |
| Natigen with the `objc` driver, commit 6ceebd7 | Local build until it is released | Generate every definition since T19 | https://github.com/natigen/natigen-kotlin |
| Python 3 | Local interpreter | Deterministic inventory and orchestration | https://www.python.org/ |
| Gradle 9.9.3 / Temurin 21.0.13.1 | mise | KMP build | https://gradle.org/ / https://adoptium.net/ |

## Gradle dependencies

| Package | Where | Source | Why here |
| --- | --- | --- | --- |
| Kotlin Multiplatform 2.5.0 | local | https://kotlinlang.org/docs/multiplatform.html | Default arm64 native build and cinterop |
| com.vanniktech.maven.publish 0.37.0 | local | https://github.com/vanniktech/gradle-maven-publish-plugin | Maven publications, signing and Central Portal upload |
| Kotlin/Native 2.4.21 | optional cached local distribution, not a Gradle dependency | https://kotlinlang.org/docs/native-overview.html | Separate legacy x64 compatibility check |

No shared workspace Kotlin libraries are required by this pilot: it is a small SDK interop and test consumer, not a process monitor, TUI, GraalVM packaging or remote-cache application.
