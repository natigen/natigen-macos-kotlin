package dev.pyrlyn.macos.sqlite

import cnames.structs.sqlite3
import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun inMemoryOpenClose(): Boolean = memScoped {
    val out = alloc<CPointerVar<sqlite3>>()
    out.value = null
    val status = sqlite3_open(":memory:", out.ptr)
    val db = out.value ?: return@memScoped false
    val closeStatus = sqlite3_close(db)
    status == SQLITE_OK && closeStatus == SQLITE_OK
}
