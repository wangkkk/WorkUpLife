package com.workuplife.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

class SalaryCalculatorTest {

    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    )

    @Test
    fun calculatesWorkdaysForLeapYearFebruary() {
        val calculator = SalaryCalculator(WorkConfig(workDays = weekdays))

        assertEquals(21, calculator.calculateTotalWorkDays(YearMonth.of(2024, 2)))
    }

    @Test
    fun countsOnlyCompletedWorkdaysBeforeToday() {
        val calculator = SalaryCalculator(WorkConfig(workDays = weekdays))

        assertEquals(5, calculator.calculatePassedWorkDays(LocalDate.of(2024, 6, 10)))
    }

    @Test
    fun restDayDoesNotAppearFinishedAfterConfiguredEndTime() {
        val calculator = SalaryCalculator(WorkConfig(workDays = weekdays))
        val state = calculator.calculateCurrentState(LocalDateTime.of(2024, 6, 8, 20, 0))

        assertEquals(BigDecimal.ZERO, state.currentEarnings)
        assertEquals(0f, state.progress)
        assertFalse(state.isWorking)
        assertFalse(state.isFinished)
    }

    @Test
    fun beforeWorkStartsEarningsAndProgressAreZero() {
        val calculator = SalaryCalculator(WorkConfig(monthlySalary = 20000.0, workDays = weekdays))
        val state = calculator.calculateCurrentState(LocalDateTime.of(2024, 6, 10, 8, 0))

        assertEquals(BigDecimal.ZERO, state.currentEarnings)
        assertEquals(0f, state.progress)
        assertFalse(state.isWorking)
        assertFalse(state.isFinished)
    }

    @Test
    fun reachingEndTimeCompletesTheWorkday() {
        val calculator = SalaryCalculator(WorkConfig(monthlySalary = 20000.0, workDays = weekdays))
        val state = calculator.calculateCurrentState(LocalDateTime.of(2024, 6, 10, 18, 0))

        assertEquals(0, state.currentEarnings.compareTo(BigDecimal("1000.0000")))
        assertEquals(1f, state.progress)
        assertFalse(state.isWorking)
        assertTrue(state.isFinished)
    }

    @Test
    fun earningsUseTheMonthBeingCalculated() {
        val calculator = SalaryCalculator(
            WorkConfig(
                monthlySalary = 21000.0,
                startTime = LocalTime.of(9, 0),
                endTime = LocalTime.of(18, 0),
                workDays = weekdays
            )
        )
        val state = calculator.calculateCurrentState(LocalDateTime.of(2024, 2, 1, 13, 30))

        assertEquals(0, state.dailySalary.compareTo(BigDecimal("1000.0000")))
        assertTrue(state.currentEarnings.subtract(BigDecimal("500")).abs() < BigDecimal("0.0001"))
    }

    @Test
    fun overnightShiftUsesNextDayAsItsEnd() {
        val calculator = SalaryCalculator(
            WorkConfig(
                startTime = LocalTime.of(22, 0),
                endTime = LocalTime.of(6, 0),
                workDays = weekdays
            )
        )

        assertEquals(8 * 60 * 60L, calculator.totalWorkSeconds)
    }
}
