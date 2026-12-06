package com.workuplife.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

class SloganProviderTest {

    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    )

    @Test
    fun weekendSloganRemainsStableAcrossRefreshes() {
        val config = WorkConfig(workDays = weekdays)
        val morning = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 8, 9, 0))
        val evening = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 8, 20, 0))

        assertEquals(morning, evening)
        assertTrue(morning in setOf("今天是休息日，好好休息！", "充电中，暂停打工", "尽情享受周末吧！"))
    }

    @Test
    fun configuredSaturdayIsTreatedAsWorkday() {
        val config = WorkConfig(workDays = weekdays + DayOfWeek.SATURDAY)
        val slogan = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 8, 10, 0))

        assertFalse(slogan in setOf("今天是休息日，好好休息！", "充电中，暂停打工", "尽情享受周末吧！"))
    }

    @Test
    fun sloganChangesAtConfiguredTimeBoundaries() {
        val config = WorkConfig(
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(18, 0),
            workDays = weekdays
        )

        val beforeStartWindow = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 10, 8, 29))
        val startWindow = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 10, 8, 30))
        val nearEnd = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 10, 17, 30))
        val afterEnd = SloganProvider.getSlogan(config, LocalDateTime.of(2024, 6, 10, 18, 0))

        assertTrue(beforeStartWindow in setOf("新的一天，加油打工人！", "又是为五斗米折腰的一天", "早安，今天的薪水正在路上"))
        assertTrue(startWindow in setOf("胜利的晨曦，冲鸭！", "刚开工，先给自己倒杯水", "打工魂，开启今日份营业"))
        assertTrue(nearEnd in setOf("胜利的曙光就在前方！", "再坚持一下，自由就在眼前", "夕阳无限好，下班要趁早"))
        assertTrue(afterEnd in setOf("别卷了，下班了！", "回家躺着，钱也在走", "开启快乐私人时间！", "收工！生活才是主线任务"))
    }
}
