package com.myvault.personal.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Note(
    val id: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean = false
) {
    val formattedModifiedDate: String
        get() {
            val now = System.currentTimeMillis()
            val diff = now - updatedAt
            val oneDayMillis = 24 * 60 * 60 * 1000L
            val sdfTime = SimpleDateFormat("h:mm a", Locale.getDefault())
            val sdfDate = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

            val calNow = Calendar.getInstance().apply { timeInMillis = now }
            val calUpdated = Calendar.getInstance().apply { timeInMillis = updatedAt }

            val isToday = calNow.get(Calendar.YEAR) == calUpdated.get(Calendar.YEAR) &&
                    calNow.get(Calendar.DAY_OF_YEAR) == calUpdated.get(Calendar.DAY_OF_YEAR)

            val isYesterday = calNow.get(Calendar.YEAR) == calUpdated.get(Calendar.YEAR) &&
                    calNow.get(Calendar.DAY_OF_YEAR) - calUpdated.get(Calendar.DAY_OF_YEAR) == 1

            return when {
                isToday -> "Modified today, ${sdfTime.format(Date(updatedAt))}"
                isYesterday -> "Modified yesterday, ${sdfTime.format(Date(updatedAt))}"
                else -> "Modified ${sdfDate.format(Date(updatedAt))}"
            }
        }
}
