package utils

fun <T> T.nullIf(condition: Boolean): T? = if (condition) null else this
fun <T> T.nullIfEquals(value: T): T? = if (this == value) null else this