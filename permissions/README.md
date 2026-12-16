# permissions

Status checks, requests and System Settings panes for macOS privacy permissions, as a small Kotlin API. Every permission call in the table below is bound by the Natigen CLI during the build.

Natigen reads `src/nativeInterop/cinterop/natigen_permissions.h`, which declares only those calls, and the result is the package `dev.pyrlyn.macos.permissions.raw`. The SDK headers are not the input because cinterop skips headers that `platform.*` already covers, which leaves the generated library empty. Helpers that are not permission calls (CoreFoundation dictionaries, `NSWorkspace`, `NSURL`, `dlsym`) still come from `platform.*`; Natigen 0.1.0 does not read Objective-C.

```kotlin
import dev.pyrlyn.macos.permissions.*

if (Permission.ScreenRecording.status() != PermissionStatus.Granted) {
    Permission.ScreenRecording.request()
    Permission.ScreenRecording.openSettings()
}
```

| Permission | Status | Request | System Settings pane |
| --- | --- | --- | --- |
| `Accessibility` | `AXIsProcessTrusted`, `AXIsProcessTrustedWithOptions` | `AXIsProcessTrustedWithOptions` with the prompt option | `Privacy_Accessibility` |
| `PostEvents` | `CGPreflightPostEventAccess` | `CGRequestPostEventAccess` | `Privacy_Accessibility` |
| `InputMonitoring` | `CGPreflightListenEventAccess` | `CGRequestListenEventAccess` | `Privacy_ListenEvent` |
| `ScreenRecording` | `CGPreflightScreenCaptureAccess` | `CGRequestScreenCaptureAccess` | `Privacy_ScreenCapture` |
| `LocalNetwork` | always `Unknown`: no public API | none: macOS asks on first use | `Privacy_LocalNetwork` |

## Behavior to know about

- `status()` never prompts. Read it again when you need it; macOS sends no event when a permission changes.
- Screen Recording may keep its old answer until the app restarts.
- The pane addresses are not documented by Apple and can change.
- **macOS 27.3 can allow Accessibility for single applications.** `AXIsProcessTrusted` then returns true even if only one application is allowed. `status()` reports that as `Limited`, and `Granted` only when every application is allowed. The two constants this needs do not exist on earlier systems, so the module looks them up at run time instead of linking them. Earlier systems do not have them and keep the single yes-or-no answer.

## Verification

`:permissions:macosArm64Test` reads every status and checks the mapping rules. It never requests a permission or opens System Settings. Not covered by a test: `request()`, `openSettings()`, and `Limited` on a real macOS 27.3 system.

## DeskPair Agent

| DeskPair Agent needs | Use |
| --- | --- |
| Accessibility status, prompt and pane | `Permission.Accessibility` |
| Whether `CGEventPost` is allowed | `Permission.PostEvents` |
| Screen Recording status, prompt and pane | `Permission.ScreenRecording` |
| Local Network pane | `Permission.LocalNetwork`; its status cannot be read |
| Relaunching and showing the app in Finder | `NSWorkspace` in `platform.AppKit` |
| Displays, input, capture and encoding | `platform.CoreGraphics`, `platform.ScreenCaptureKit`, `platform.VideoToolbox`, `platform.CoreMedia` |
