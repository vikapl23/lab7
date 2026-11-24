package com.lab.vibrationanalyzer.presentation.common.format

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Формати часу для екранів (раніше кожен екран мав свою приватну копію).

fun formatTime(ms: Long): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))

fun formatTimeMillis(ms: Long): String = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(ms))

fun formatDateTime(ms: Long): String = SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()).format(Date(ms))
