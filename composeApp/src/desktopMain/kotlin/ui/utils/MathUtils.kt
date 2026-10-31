package ui.utils

fun ceilDiv(a: Long, b: Long): Long = a / b + if (a % b == 0L) 0 else 1