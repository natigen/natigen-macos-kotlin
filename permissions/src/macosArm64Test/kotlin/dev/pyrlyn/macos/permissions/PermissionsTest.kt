@file:OptIn(ExperimentalForeignApi::class)

package dev.pyrlyn.macos.permissions

import kotlinx.cinterop.ExperimentalForeignApi
import platform.ApplicationServices.AXIsProcessTrusted
import platform.ApplicationServices.kAXTrustedCheckOptionPrompt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

// These tests only read status. They never call request() or openSettings(), which act on the person's Mac.
class PermissionsTest {
    @Test
    fun oneGrantForEveryApplicationBeforeMacos273() {
        assertEquals(PermissionStatus.Granted, accessibilityStatus(trusted = true, trustedForAll = null))
        assertEquals(PermissionStatus.NotGranted, accessibilityStatus(trusted = false, trustedForAll = null))
    }

    @Test
    fun partialGrantIsNotReportedAsGranted() {
        assertEquals(PermissionStatus.Granted, accessibilityStatus(trusted = true, trustedForAll = true))
        assertEquals(PermissionStatus.Limited, accessibilityStatus(trusted = true, trustedForAll = false))
        assertEquals(PermissionStatus.NotGranted, accessibilityStatus(trusted = false, trustedForAll = false))
    }

    @Test
    fun constantLookupMatchesTheLinkedSymbolAndToleratesAMissingOne() {
        assertEquals(kAXTrustedCheckOptionPrompt, stringConstant("kAXTrustedCheckOptionPrompt"))
        assertNull(stringConstant("kNatigenNoSuchConstant"))
    }

    @Test
    fun everyStatusCanBeReadWithoutPrompting() {
        assertEquals(PermissionStatus.Unknown, Permission.LocalNetwork.status())
        Permission.entries.filter { it != Permission.LocalNetwork }
            .forEach { assertNotEquals(PermissionStatus.Unknown, it.status(), it.name) }
        assertEquals(AXIsProcessTrusted(), Permission.Accessibility.status() != PermissionStatus.NotGranted)
    }

    @Test
    fun settingsUrlsNameThePane() {
        val prefix = "x-apple.systempreferences:com.apple.preference.security?"
        assertEquals("${prefix}Privacy_ScreenCapture", Permission.ScreenRecording.settingsUrl)
        assertEquals(Permission.Accessibility.settingsUrl, Permission.PostEvents.settingsUrl)
    }
}
