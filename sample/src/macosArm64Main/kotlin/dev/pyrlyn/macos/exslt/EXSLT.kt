package dev.pyrlyn.macos.exslt

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun versionNumber(): Int = exsltLibexsltVersion
