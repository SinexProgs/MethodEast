package utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault())

fun getDateMillisAsString(dateMillis: Long): String {
    return dateFormatter.format(Instant.ofEpochMilli(dateMillis))
}

fun getLocalDateAsString(localDate: LocalDate): String {
    return dateFormatter.format(localDate)
}

fun localDateToMillis(localDate: LocalDate): Long {
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

fun millisToLocalDate(millis: Long): LocalDate {
    return Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
}