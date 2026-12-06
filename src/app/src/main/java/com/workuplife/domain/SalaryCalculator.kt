package com.workuplife.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class SalaryCalculator(private val config: WorkConfig) {

    fun calculateTotalWorkDays(yearMonth: YearMonth): Int {
        var count = 0
        for (day in 1..yearMonth.lengthOfMonth()) {
            if (config.workDays.contains(yearMonth.atDay(day).dayOfWeek)) count++
        }
        return count.coerceAtLeast(1)
    }

    fun calculatePassedWorkDays(today: LocalDate): Int {
        var count = 0
        for (day in 1 until today.dayOfMonth) {
            if (config.workDays.contains(today.withDayOfMonth(day).dayOfWeek)) count++
        }
        return count
    }

    private fun dailySalaryFor(yearMonth: YearMonth): BigDecimal =
        BigDecimal.valueOf(config.monthlySalary)
            .divide(BigDecimal.valueOf(calculateTotalWorkDays(yearMonth).toLong()), 4, RoundingMode.HALF_UP)

    val dailySalary: BigDecimal
        get() = dailySalaryFor(YearMonth.now())

    val totalWorkSeconds: Long
        get() {
            var duration = Duration.between(config.startTime, config.endTime).seconds
            if (duration <= 0) duration += 24 * 3600
            return duration
        }

    private fun secondSalaryFor(yearMonth: YearMonth): BigDecimal =
        dailySalaryFor(yearMonth).divide(BigDecimal.valueOf(totalWorkSeconds), 12, RoundingMode.HALF_UP)

    private fun hourlySalaryFor(yearMonth: YearMonth): BigDecimal =
        dailySalaryFor(yearMonth).divide(BigDecimal.valueOf(totalWorkSeconds / 3600.0), 4, RoundingMode.HALF_UP)

    val secondSalary: BigDecimal
        get() = secondSalaryFor(YearMonth.now())

    val hourlySalary: BigDecimal
        get() = hourlySalaryFor(YearMonth.now())

    fun calculateCurrentState(now: LocalDateTime): SalaryState {
        val today = now.toLocalDate()
        val yearMonth = YearMonth.from(today)
        val isWorkDay = config.workDays.contains(today.dayOfWeek)
        val dailySalary = dailySalaryFor(yearMonth)
        val secondSalary = secondSalaryFor(yearMonth)
        val hourlySalary = hourlySalaryFor(yearMonth)

        val start = today.atTime(config.startTime)
        var end = today.atTime(config.endTime)
        if (!end.isAfter(start)) end = end.plusDays(1)

        val windowDuration = Duration.between(start, end).seconds
        val isFinished = isWorkDay && !now.isBefore(end)

        val progress = when {
            !isWorkDay || now.isBefore(start) -> 0f
            isFinished -> 1f
            else -> (Duration.between(start, now).seconds.toFloat() / windowDuration.toFloat()).coerceIn(0f, 1f)
        }

        val todayEarnings = if (isWorkDay) {
            when {
                now.isBefore(start) -> BigDecimal.ZERO
                isFinished -> dailySalary
                else -> secondSalary.multiply(BigDecimal.valueOf(Duration.between(start, now).seconds))
            }
        } else {
            BigDecimal.ZERO
        }

        val passedDays = calculatePassedWorkDays(today)
        val monthlyEarned = dailySalary.multiply(BigDecimal.valueOf(passedDays.toLong())).add(todayEarnings)

        return SalaryState(
            currentEarnings = todayEarnings,
            monthlyEarned = monthlyEarned,
            remainingDays = (calculateTotalWorkDays(yearMonth) - passedDays - (if (isWorkDay) 1 else 0)).coerceAtLeast(0),
            progress = progress,
            isWorking = isWorkDay && !now.isBefore(start) && !isFinished,
            isFinished = isFinished,
            dailySalary = dailySalary,
            hourlySalary = hourlySalary
        )
    }
}

data class SalaryState(
    val currentEarnings: BigDecimal,
    val monthlyEarned: BigDecimal,
    val remainingDays: Int,
    val progress: Float,
    val isWorking: Boolean,
    val isFinished: Boolean,
    val dailySalary: BigDecimal,
    val hourlySalary: BigDecimal
)
