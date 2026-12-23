package dev.pyrlyn.macos.addressbookc

import kotlinx.cinterop.*

// Kept as a declaration: the framework can ask for access to Contacts.
@OptIn(ExperimentalForeignApi::class)
fun contactValuesDeclaration() = ::ABMultiValueCount
