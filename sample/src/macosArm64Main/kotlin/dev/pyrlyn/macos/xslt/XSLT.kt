package dev.pyrlyn.macos.xslt

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun libraryVersionNumber(): Int = xsltLibxsltVersion
