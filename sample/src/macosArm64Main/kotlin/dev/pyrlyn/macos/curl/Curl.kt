package dev.pyrlyn.macos.curl

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

@OptIn(ExperimentalForeignApi::class)
fun curlVersion(): String? = curl_version()?.toKString()
