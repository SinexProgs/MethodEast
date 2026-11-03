package ui.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault())

fun getDateMillisAsString(dateMillis: Long): String {
    return dateFormatter.format(Instant.ofEpochMilli(dateMillis))
}