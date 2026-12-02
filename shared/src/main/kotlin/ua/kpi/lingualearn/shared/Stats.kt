package ua.kpi.lingualearn.shared

/**
 * Розрахунок статистики навчання: XP, точність, серія днів поспіль (streak).
 * Код без залежностей від платформи, тому однаково працює на сервері та на Android
 * (у тому числі на API 24, де немає java.time без desugaring).
 */
object Stats {

    private const val DAY_MS = 86_400_000L

    /** Номер дня від 1970-01-01 з урахуванням зсуву часового поясу. */
    fun epochDay(timestamp: Long, utcOffsetMinutes: Int): Long =
        Math.floorDiv(timestamp + utcOffsetMinutes * 60_000L, DAY_MS)

    /** Перетворення номера дня у рядок yyyy-MM-dd (алгоритм civil_from_days). */
    fun formatDay(epochDay: Long): String {
        val z = epochDay + 719_468
        val era = Math.floorDiv(z, 146_097L)
        val doe = z - era * 146_097
        val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
        var y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        if (m <= 2) y += 1
        return "%04d-%02d-%02d".format(y, m, d)
    }

    /** XP за вправу: 10 за кожну правильну відповідь + бонус 20 за ідеальний результат. */
    fun xpFor(correct: Int, total: Int): Int =
        if (total <= 0) 0 else correct * 10 + if (correct == total) 20 else 0

    fun compute(results: List<ResultDto>, now: Long, utcOffsetMinutes: Int, days: Int = 7): StatsDto {
        val totalCorrect = results.sumOf { it.correct }
        val totalQuestions = results.sumOf { it.total }
        val activeDays = results.map { epochDay(it.timestamp, utcOffsetMinutes) }.toSortedSet()
        val today = epochDay(now, utcOffsetMinutes)

        // Поточна серія: рахуємо дні назад від сьогодні (або від учора, якщо сьогодні ще не займались).
        var current = 0
        var cursor = if (today in activeDays) today else today - 1
        while (cursor in activeDays) { current++; cursor-- }

        // Найкраща серія за весь час.
        var best = 0
        var run = 0
        var prev: Long? = null
        for (day in activeDays) {
            run = if (prev != null && day == prev + 1) run + 1 else 1
            best = maxOf(best, run)
            prev = day
        }

        val byDay = results.groupBy { epochDay(it.timestamp, utcOffsetMinutes) }
        val lastDays = (days - 1 downTo 0).map { back ->
            val day = today - back
            val list = byDay[day].orEmpty()
            DayStatDto(formatDay(day), list.sumOf { it.xp }, list.size)
        }

        return StatsDto(
            totalXp = results.sumOf { it.xp },
            totalExercises = results.size,
            accuracy = if (totalQuestions == 0) 0.0 else totalCorrect.toDouble() / totalQuestions,
            currentStreak = current,
            bestStreak = best,
            lastDays = lastDays,
        )
    }
}
