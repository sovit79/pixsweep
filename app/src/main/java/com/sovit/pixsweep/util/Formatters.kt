package com.sovit.pixsweep.util

import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.0f MB", bytes / mb)
        else -> String.format(Locale.US, "%.0f KB", bytes / kb)
    }
}

fun monthLabel(epochMs: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = epochMs
    return String.format(
        Locale.getDefault(), "%d-%02d",
        cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1
    )
}
