package dev.pyrlyn.macos.installerplugins

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: the class works only inside Installer.
@OptIn(ExperimentalForeignApi::class)
fun installerSectionClassName(): String = NSStringFromClass(InstallerSection)
