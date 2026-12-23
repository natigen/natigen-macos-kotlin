package dev.pyrlyn.macos.managedconfigurationfiles

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun unknownServiceIsUnmanaged(): Boolean = memScoped {
    val path = allocArray<ByteVar>(1024)
    mcf_service_path_for_service_type("dev.pyrlyn.absent", path, 1024uL) == 0uL
}
