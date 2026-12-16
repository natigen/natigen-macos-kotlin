package dev.pyrlyn.macos.netfs

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreFoundation.CFURLRef
import kotlin.reflect.KFunction1

// Merely expose a typed reference for compile/link validation; the sample never mounts or probes a volume.
@OptIn(ExperimentalForeignApi::class)
fun remountDeclaration(): KFunction1<CFURLRef?, CFURLRef?> = ::NetFSCopyURLForRemountingVolume
