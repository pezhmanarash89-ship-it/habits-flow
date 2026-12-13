package com.example

import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class DateUtilsTest {

    @Test
    fun `calculateCurrentStreak counts consecutive days ending today`() {
        val today = DateUtils.todayDateKey()
        val yesterday = DateUtils.dateKeyDaysAgo(1)
        val twoDaysAgo = DateUtils.dateKeyDaysAgo(2)

        val streak = DateUtils.calculateCurrentStreak(setOf(today, yesterday, twoDaysAgo))
        assertEquals(3, streak)
    }

    @Test
    fun `calculateCurrentStreak keeps streak alive when yesterday completed`() {
        val yesterday = DateUtils.dateKeyDaysAgo(1)
        val twoDaysAgo = DateUtils.dateKeyDaysAgo(2)

        val streak = DateUtils.calculateCurrentStreak(setOf(yesterday, twoDaysAgo))
        assertEquals(2, streak)
    }

    @Test
    fun `calculateBestStreak finds longest consecutive run`() {
        val dates = setOf(
            "2026-12-01",
            "2026-12-02",
            "2026-12-03",
            "2026-12-06",
            "2026-12-07",
        )
        assertEquals(3, DateUtils.calculateBestStreak(dates))
    }
}
