@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

import dev.pyrlyn.macos.lsm.LSMMapGetTypeID
import dev.pyrlyn.macos.permissions.Permission
import dev.pyrlyn.macos.permissions.PermissionStatus
import dev.pyrlyn.macos.permissions.status
import dev.pyrlyn.macos.sqlite.sqlite3_libversion_number

fun main() {
    // One -l library and one framework: both linker flags must travel inside the published KLIB.
    check(sqlite3_libversion_number() > 3_000_000)
    check(LSMMapGetTypeID() != 0uL)
    // Reading a status never prompts.
    check(Permission.ScreenRecording.status() != PermissionStatus.Unknown)
    println("PASS: published artifacts resolve, link and run")
}
