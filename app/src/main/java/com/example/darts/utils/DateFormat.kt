package com.example.darts.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DATE_TIME_PATTERN = "dd.MM.yyyy HH:mm"

fun formatDateTime(date: Date = Date()): String =
    SimpleDateFormat(DATE_TIME_PATTERN, Locale.getDefault()).format(date)

fun formatStoredDate(value: String): String =
    value.toLongOrNull()?.let { formatDateTime(Date(it)) } ?: value
