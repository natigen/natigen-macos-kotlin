package dev.pyrlyn.macos.systemhealth

import kotlinx.cinterop.*

// libSystemHealth has no x86_64 slice, so a class reference here would break the legacy x64 link of this sample.
@OptIn(ExperimentalForeignApi::class)
fun componentTypes(): List<ULong> = listOf(SHComponentTypeBattery, SHComponentTypeDisplay, SHComponentTypeTouchID)
