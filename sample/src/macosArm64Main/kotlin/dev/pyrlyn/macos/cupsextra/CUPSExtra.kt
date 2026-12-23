package dev.pyrlyn.macos.cupsextra

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun utf8ToUtf32(): Boolean = memScoped {
    val output = allocArray<ULongVar>(8)
    cupsUTF8ToUTF32(output, "Aé".cstr.ptr.reinterpret(), 8) == 2 && output[0] == 0x41uL && output[1] == 0xe9uL
}
