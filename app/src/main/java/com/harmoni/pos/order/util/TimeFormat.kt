package com.harmoni.pos.order.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TimeFormat {
    private const val CLOCK_PATTERN = "HH:mm"
    private val CLOCK_FORMATTER = DateTimeFormatter.ofPattern(CLOCK_PATTERN)

    fun formatClock(value: String): String {
        val millis = value.toLongOrNull() ?: return value
        return runCatching {
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(CLOCK_FORMATTER)
        }.getOrDefault(value)
    }
}
