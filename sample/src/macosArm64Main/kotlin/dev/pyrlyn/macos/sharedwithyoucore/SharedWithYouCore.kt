package dev.pyrlyn.macos.sharedwithyoucore

import kotlinx.cinterop.*
import platform.Foundation.NSData
import platform.Foundation.create

// The hash must have the length of a SHA-256: the initializer returns nil for an empty one.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun identityKeepsItsHash(): Boolean = memScoped {
    val hash = NSData.create(bytes = allocArray<ByteVar>(32), length = 32u)
    SWPersonIdentity(rootHash = hash).rootHash() == hash
}
