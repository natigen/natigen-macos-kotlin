// Input for Natigen: the macOS privacy permission calls used by this module.
// The SDK headers cannot be the input: cinterop skips a header that a platform.* library already covers,
// so the generated library would be empty.
// The SDK 27.3 Accessibility constants are left out because linking them would break older systems.
#include <CoreFoundation/CoreFoundation.h>
#include <stdbool.h>

// HIServices/AXUIElement.h
extern Boolean AXIsProcessTrusted(void);
extern Boolean AXIsProcessTrustedWithOptions(CFDictionaryRef options);
extern CFStringRef kAXTrustedCheckOptionPrompt;

// CoreGraphics/CGEvent.h
extern bool CGPreflightListenEventAccess(void);
extern bool CGRequestListenEventAccess(void);
extern bool CGPreflightPostEventAccess(void);
extern bool CGRequestPostEventAccess(void);

// CoreGraphics/CGWindow.h
extern bool CGPreflightScreenCaptureAccess(void);
extern bool CGRequestScreenCaptureAccess(void);
