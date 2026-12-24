package dev.pyrlyn.macos.osakit

import kotlinx.cinterop.*

// Reads the list of installed script languages; compiles and runs no script.
@OptIn(ExperimentalForeignApi::class)
fun appleScriptIsAvailable(): Boolean = OSALanguage.availableLanguages().any { (it as OSALanguage).name() == "AppleScript" }
