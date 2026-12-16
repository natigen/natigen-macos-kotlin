@file:OptIn(ExperimentalForeignApi::class)

package dev.pyrlyn.macos.permissions

import dev.pyrlyn.macos.permissions.raw.AXIsProcessTrusted
import dev.pyrlyn.macos.permissions.raw.AXIsProcessTrustedWithOptions
import dev.pyrlyn.macos.permissions.raw.CGPreflightListenEventAccess
import dev.pyrlyn.macos.permissions.raw.CGPreflightPostEventAccess
import dev.pyrlyn.macos.permissions.raw.CGPreflightScreenCaptureAccess
import dev.pyrlyn.macos.permissions.raw.CGRequestListenEventAccess
import dev.pyrlyn.macos.permissions.raw.CGRequestPostEventAccess
import dev.pyrlyn.macos.permissions.raw.CGRequestScreenCaptureAccess
import dev.pyrlyn.macos.permissions.raw.kAXTrustedCheckOptionPrompt
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.CPointed
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.AppKit.NSWorkspace
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.NSURL
import platform.posix.RTLD_LAZY
import platform.posix.dlopen
import platform.posix.dlsym

/** A macOS privacy permission that the person grants in System Settings. */
public enum class Permission(internal val pane: String) {
    /** Controlling other applications through the Accessibility API. */
    Accessibility("Privacy_Accessibility"),

    /** Posting mouse and keyboard events with `CGEventPost`. System Settings lists it under Accessibility. */
    PostEvents("Privacy_Accessibility"),

    /** Observing keyboard and mouse events of other applications. */
    InputMonitoring("Privacy_ListenEvent"),

    /** Capturing the screen, for example with ScreenCaptureKit. */
    ScreenRecording("Privacy_ScreenCapture"),

    /** Reaching devices on the local network. macOS has no public call that reports it. */
    LocalNetwork("Privacy_LocalNetwork"),
}

public enum class PermissionStatus {
    Granted,
    NotGranted,

    /** Accessibility only, macOS 27.3 and later: allowed for some applications, not for all of them. */
    Limited,

    /** macOS offers no public way to tell. */
    Unknown,
}

/**
 * The current status. Never prompts. Do not cache it: the person can change it at any time, and macOS
 * sends no event. [Permission.ScreenRecording] may keep its old answer until the app restarts.
 */
public fun Permission.status(): PermissionStatus = when (this) {
    Permission.Accessibility -> accessibilityStatus()
    Permission.PostEvents -> granted(CGPreflightPostEventAccess())
    Permission.InputMonitoring -> granted(CGPreflightListenEventAccess())
    Permission.ScreenRecording -> granted(CGPreflightScreenCaptureAccess())
    Permission.LocalNetwork -> PermissionStatus.Unknown
}

/**
 * Asks macOS for the permission, which also adds the app to the list in System Settings. macOS may prompt
 * only the first time, so follow up with [openSettings]. Returns the answer known when the call returns.
 * [Permission.LocalNetwork] has no request call; macOS asks by itself on first use.
 */
public fun Permission.request(): PermissionStatus {
    when (this) {
        Permission.Accessibility -> requestAccessibility()
        Permission.PostEvents -> CGRequestPostEventAccess()
        Permission.InputMonitoring -> CGRequestListenEventAccess()
        Permission.ScreenRecording -> CGRequestScreenCaptureAccess()
        Permission.LocalNetwork -> Unit
    }
    return status()
}

/** Address of the permission's pane in System Settings. Apple does not document these addresses. */
public val Permission.settingsUrl: String
    get() = "x-apple.systempreferences:com.apple.preference.security?$pane"

/** Opens the permission's pane in System Settings. Returns false if macOS could not open it. */
public fun Permission.openSettings(): Boolean =
    NSURL.URLWithString(settingsUrl)?.let { NSWorkspace.sharedWorkspace.openURL(it) } ?: false

private fun granted(value: Boolean) = if (value) PermissionStatus.Granted else PermissionStatus.NotGranted

// Added in macOS 27.3: linking them would break older systems, so they are looked up at run time and may be null.
private val targetOption by lazy { stringConstant("kAXTrustedCheckOptionTargetBundleIdentifier") }
private val allApplications by lazy { stringConstant("kAXTrustedCheckTargetAllApplications") }

private fun accessibilityStatus(): PermissionStatus {
    val option = targetOption
    val all = allApplications
    val trustedForAll = if (option != null && all != null) trusted(option to all) else null
    return accessibilityStatus(AXIsProcessTrusted().toBoolean(), trustedForAll)
}

/** [trustedForAll] is null on systems that only know one grant for every application. */
internal fun accessibilityStatus(trusted: Boolean, trustedForAll: Boolean?): PermissionStatus = when {
    trustedForAll ?: trusted -> PermissionStatus.Granted
    trusted -> PermissionStatus.Limited
    else -> PermissionStatus.NotGranted
}

private fun requestAccessibility() {
    val prompt = kAXTrustedCheckOptionPrompt to kCFBooleanTrue
    val option = targetOption
    val all = allApplications
    if (option != null && all != null) trusted(prompt, option to all) else trusted(prompt)
}

private fun trusted(vararg options: Pair<CPointer<*>?, CPointer<*>?>): Boolean {
    val dictionary = CFDictionaryCreateMutable(
        null, options.size.toLong(), kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr,
    )
    try {
        options.forEach { (key, value) -> CFDictionarySetValue(dictionary, key, value) }
        return AXIsProcessTrustedWithOptions(dictionary).toBoolean()
    } finally {
        CFRelease(dictionary)
    }
}

// The C type Boolean is an unsigned char, and Natigen keeps it that way.
internal fun UByte.toBoolean(): Boolean = this != 0.toUByte()

/** Reads an exported `CFStringRef` constant, or returns null if this system does not have it. */
internal fun stringConstant(name: String): CFStringRef? =
    dlsym(dlopen(null, RTLD_LAZY), name)?.reinterpret<CPointerVar<CPointed>>()?.pointed?.value?.reinterpret()
