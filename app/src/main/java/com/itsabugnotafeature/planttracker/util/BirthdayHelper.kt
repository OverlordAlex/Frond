package com.itsabugnotafeature.planttracker.util

import java.util.Calendar

object BirthdayHelper {
    fun isBirthdayToday(acquiredAt: Long?, createdAt: Long): Boolean {
        val refDate = acquiredAt ?: createdAt
        val cal = Calendar.getInstance()
        val today = cal.clone() as Calendar
        cal.timeInMillis = refDate
        if (today.get(Calendar.YEAR) <= cal.get(Calendar.YEAR)) return false
        return today.get(Calendar.MONTH) == cal.get(Calendar.MONTH) &&
            today.get(Calendar.DAY_OF_MONTH) == cal.get(Calendar.DAY_OF_MONTH)
    }

    fun yearsInCollection(acquiredAt: Long?, createdAt: Long): Int {
        val refDate = acquiredAt ?: createdAt
        val cal = Calendar.getInstance()
        val refCal = Calendar.getInstance().apply { timeInMillis = refDate }
        var years = cal.get(Calendar.YEAR) - refCal.get(Calendar.YEAR)
        if (cal.get(Calendar.DAY_OF_YEAR) < refCal.get(Calendar.DAY_OF_YEAR)) years--
        return years.coerceAtLeast(0)
    }
}
