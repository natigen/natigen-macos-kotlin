package dev.pyrlyn.macos.ffi

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun emptyVoidLayoutAccepted(): Boolean = memScoped {
    val signature = alloc<ffi_cif>()
    // Validate a fixed empty argument layout only; no function or closure is invoked.
    ffi_prep_cif(signature.ptr, ffi_abi.FFI_DEFAULT_ABI, 0u, ffi_type_void.ptr, null) == ffi_status.FFI_OK
}
