package dev.pyrlyn.macos.browserenginecore

import kotlinx.cinterop.*

// Asks whether the switch exists; changes no memory protection.
@OptIn(ExperimentalForeignApi::class)
fun jitWitnessSupport(): Int = be_memory_inline_jit_restrict_with_witness_supported()
