package dev.pyrlyn.macos.applescriptobjc

import kotlinx.cinterop.*
import platform.Foundation.NSBundle
import platform.Foundation.NSSelectorFromString

// The framework adds one method to NSBundle. Calling it runs the scripts of the bundle, so the sample only asks for it.
@OptIn(ExperimentalForeignApi::class)
fun scriptLoader(bundle: NSBundle, load: Boolean): Boolean {
    if (load) bundle.loadAppleScriptObjectiveCScripts()
    return bundle.respondsToSelector(NSSelectorFromString("loadAppleScriptObjectiveCScripts"))
}
