package com.harmoni.pos.order.util

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeUtils {

    const val TIMEZONE = "Asia/Jakarta"

    private val ISO = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    private val OUT = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private val TODAY = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    init {
        ISO.timeZone = TimeZone.getTimeZone("UTC")
        OUT.timeZone = TimeZone.getTimeZone(TIMEZONE)
    }

    @JvmStatic
    fun toJakarta(isoUtc: String?): String {
        if (isoUtc.isNullOrEmpty()) return ""
        return try {
            val date: Date
            synchronized(ISO) {
                date = ISO.parse(isoUtc) ?: return isoUtc
            }
            synchronized(OUT) {
                OUT.format(date)
            }
        } catch (_: ParseException) {
            isoUtc
        }
    }

    @JvmStatic
    fun todayDate(): String = synchronized(TODAY) {
        TODAY.format(Date())
    }
}
