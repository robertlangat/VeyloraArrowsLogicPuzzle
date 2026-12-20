package com.mobitech.arrovexa.utils

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Abstracts the clock so date-based rules (daily challenge, login streaks) are testable. */
interface TimeProvider {
    fun now(): Long
    fun today(): Long
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun now(): Long = System.currentTimeMillis()
    override fun today(): Long = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
}

object Dates {
    fun date(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
    fun monthOf(epochDay: Long): YearMonth = YearMonth.from(date(epochDay))
    fun monthDays(month: YearMonth): LongRange = month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()
    fun monthKey(month: YearMonth): String = "%04d-%02d".format(month.year, month.monthValue)
}
