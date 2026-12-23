package dev.pyrlyn.macos.healthkit

import kotlinx.cinterop.*

// Parses a unit; the health store is never opened.
@OptIn(ExperimentalForeignApi::class)
fun unitRoundTrip(): Boolean = HKUnit.unitFromString("kg").unitString() == "kg"
