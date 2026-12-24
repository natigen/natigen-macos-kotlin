package dev.pyrlyn.macos.automator

import kotlinx.cinterop.*

// An empty workflow in memory: no document is opened and no action runs.
@OptIn(ExperimentalForeignApi::class)
fun emptyWorkflowHasNoActions(): Boolean = AMWorkflow().actions().isEmpty()
