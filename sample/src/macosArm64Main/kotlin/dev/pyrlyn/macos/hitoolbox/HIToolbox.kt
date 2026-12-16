package dev.pyrlyn.macos.hitoolbox

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
fun currentEventTime(): Double = GetCurrentEventTime()
