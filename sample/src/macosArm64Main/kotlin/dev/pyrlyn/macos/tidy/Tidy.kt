package dev.pyrlyn.macos.tidy

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString

@OptIn(ExperimentalForeignApi::class)
fun emptyDocumentReleaseDate(): String? {
    val document = tidyCreate() ?: return null
    try {
        return tidyReleaseDate()?.toKString()
    } finally {
        tidyRelease(document)
    }
}
