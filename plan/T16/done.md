# T16 result

Added the `permissions` module: status, request and System Settings pane for Accessibility, event posting, input monitoring, Screen Recording and Local Network, over bindings that the Natigen CLI generates from `natigen_permissions.h` on every build. Partial Accessibility grants, new in macOS 27.3, are reported as `Limited`.

Checked on macOS 27.0.1 arm64 with Xcode 27.3 and Kotlin/Native 2.5.0: five module tests pass, the existing sample still runs with its known DiscRecording block, and the link matrix is unchanged. The generated KLIB holds the eight functions and one constant, and no path of the build machine. Not run: `request()`, `openSettings()`, `Limited` on a real macOS 27.3 system, and the pinned Xcode 27.2 CI gate.
