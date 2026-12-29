package com.friendschess.engine

/** "5:00" normally, "9.4" in the last ten seconds. */
fun formatClock(millis: Long): String {
    if (millis < 10_000) {
        val tenths = (millis + 99) / 100
        if (tenths < 100) return "${tenths / 10}.${tenths % 10}"
    }
    val seconds = (millis + 999) / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

/** Total milliseconds for a custom time, or null if the input is not usable. */
fun customMillis(minutes: String, seconds: String): Long? {
    val m = if (minutes.isBlank()) 0 else minutes.toIntOrNull() ?: return null
    val s = if (seconds.isBlank()) 0 else seconds.toIntOrNull() ?: return null
    if (m !in 0..180 || s !in 0..59 || m + s == 0) return null
    return (m * 60L + s) * 1000L
}
