package dev.pyrlyn.macos.metalfx

import kotlinx.cinterop.*

// Only a description: a scaler needs a Metal device.
@OptIn(ExperimentalForeignApi::class)
fun descriptorKeepsItsWidth(): Boolean = MTLFXSpatialScalerDescriptor().run {
    setInputWidth(640uL)
    inputWidth() == 640uL
}
