package dev.pyrlyn.macos.iobluetoothui

import kotlinx.cinterop.*
import platform.Foundation.NSStringFromClass

// Kept as a declaration: the controller opens a window and uses Bluetooth.
@OptIn(ExperimentalForeignApi::class)
fun deviceSelectorClassName(): String = NSStringFromClass(IOBluetoothDeviceSelectorController)
