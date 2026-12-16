# T16 result

Added the `permissions` module: status, request and System Settings pane for Accessibility, event posting, input monitoring, Screen Recording and Local Network, over `platform.*` with no generated bindings. Partial Accessibility grants, new in macOS 27.3, are reported as `Limited`.

Checked on macOS 27.0.1 arm64 with Xcode 27.3 and Kotlin/Native 2.5.0: five module tests pass, the existing sample still runs with its known DiscRecording block, and the link matrix is unchanged. The module source also compiles for macos_x64 with Kotlin/Native 2.4.21. Not run: `request()`, `openSettings()`, `Limited` on a real macOS 27.3 system, and the pinned Xcode 27.2 CI gate.
