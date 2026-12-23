package dev.pyrlyn.macos.audiovideobridging

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun multicastAddressIsRecognized(): Boolean = AVBMACAddress().run {
    setStringRepresentation("01:00:5e:00:00:fb")
    isMulticast()
}
