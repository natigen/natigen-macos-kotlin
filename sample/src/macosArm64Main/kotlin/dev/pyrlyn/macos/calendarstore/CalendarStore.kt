package dev.pyrlyn.macos.calendarstore

import kotlinx.cinterop.*

// An alarm in memory: the calendar database is never opened.
@OptIn(ExperimentalForeignApi::class)
fun alarmKeepsItsTrigger(): Boolean = CalAlarm().run {
    setRelativeTrigger(-300.0)
    relativeTrigger() == -300.0
}
