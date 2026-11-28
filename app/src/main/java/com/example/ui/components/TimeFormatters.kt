package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatters {
  private val timeHmFormat = SimpleDateFormat("HH:mm", Locale.US)
  private val timeHmsFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
  private val dateTimeFormat = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US)

  fun formatHm(millis: Long): String = synchronized(timeHmFormat) { timeHmFormat.format(Date(millis)) }

  fun formatHms(millis: Long): String =
    synchronized(timeHmsFormat) { timeHmsFormat.format(Date(millis)) }

  fun formatDateTime(millis: Long): String =
    synchronized(dateTimeFormat) { dateTimeFormat.format(Date(millis)) }

  fun formatSigned(value: Double, decimals: Int = 5): String {
    val prefix = if (value > 0) "+" else ""
    return "$prefix${String.format(Locale.US, "%.${decimals}f", value)}"
  }
}
