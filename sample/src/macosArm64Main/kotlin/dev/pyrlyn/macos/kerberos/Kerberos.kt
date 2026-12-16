package dev.pyrlyn.macos.kerberos

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun parseDurationSeconds(duration: String): Int? = memScoped {
    val result = alloc<IntVar>()
    val status = krb5_string_to_deltat(duration.cstr.ptr, result.ptr)
    if (status == 0) result.value else null
}
