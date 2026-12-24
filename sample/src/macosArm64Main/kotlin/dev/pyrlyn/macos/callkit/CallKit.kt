package dev.pyrlyn.macos.callkit

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun translationEnginesDiffer(): Boolean = CXTranslationEngine.entries.map { it.value }.distinct().size == CXTranslationEngine.entries.size
