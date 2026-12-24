package com.projectdetox.app.domain

import com.projectdetox.app.domain.model.AppUsage
import com.projectdetox.app.domain.model.DailyTotal
import com.projectdetox.app.domain.model.DailyUsage
import com.projectdetox.app.domain.model.PeriodSummary
import java.time.LocalDate

object DashboardSummary {

    fun appBreakdown(todayUsage: List<DailyUsage>): List<AppUsage> =
        todayUsage
            .groupBy { it.packageName }
            .map { (packageName, rows) ->
                AppUsage(
                    packageName = packageName,
                    videoCount = rows.sumOf { it.videoCount },
                )
            }
            .sortedWith(
                compareByDescending<AppUsage> { it.videoCount }
                    .thenBy { it.packageName },
            )

    fun dailyTotals(usage: List<DailyUsage>, dates: List<LocalDate>): List<DailyTotal> {
        val countByDate = usage.groupBy { it.date }
        return dates.map { date ->
            DailyTotal(
                date = date,
                videoCount = countByDate[date]?.sumOf { it.videoCount } ?: 0,
            )
        }
    }

    fun periodSummary(
        usage: List<DailyUsage>,
        startInclusive: LocalDate,
        endInclusive: LocalDate,
        dayCount: Int,
    ): PeriodSummary {
        val total = usage
            .filter { row ->
                !row.date.isBefore(startInclusive) && !row.date.isAfter(endInclusive)
            }
            .sumOf { it.videoCount }
        val average = if (dayCount > 0) total.toDouble() / dayCount else 0.0
        return PeriodSummary(total = total, average = average)
    }
}
