package com.projectdetox.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.DailyTotal
import com.projectdetox.app.ui.animation.animateBarFraction
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.theme.ProjectDetoxTheme
import java.time.LocalDate

private const val CHART_HEIGHT_DP = 120

/** The Statistics moment: a quiet 7-day tally with today's bar in accent. */
@Composable
fun WeeklyHistorySection(
    historyDays: List<DailyTotal>,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.stats_history_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (historyDays.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_no_history),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val maxCount = historyDays.maxOf { it.videoCount }.coerceAtLeast(1)
            val today = LocalDate.now()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT_DP.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    historyDays.forEachIndexed { index, day ->
                        DayBar(
                            day = day,
                            maxCount = maxCount,
                            index = index,
                            isToday = day.date == today,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    historyDays.forEach { day ->
                        Text(
                            text = dayLabel(day.date),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.date == today) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayBar(
    day: DailyTotal,
    maxCount: Int,
    index: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val barFraction = if (maxCount > 0) {
        day.videoCount.toFloat() / maxCount
    } else {
        0f
    }
    val animatedFraction = animateBarFraction(
        targetFraction = barFraction,
        index = index,
    )
    val barHeight = (CHART_HEIGHT_DP * animatedFraction).dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (day.videoCount > 0) {
            Text(
                text = day.videoCount.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        val barColor = when {
            day.videoCount == 0 -> MaterialTheme.colorScheme.surfaceVariant
            isToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        }
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(barHeight.coerceAtLeast(2.dp))
                .background(
                    color = barColor,
                    shape = com.projectdetox.app.ui.theme.SmallShape,
                ),
        )
    }
}

internal fun dayLabel(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "Sen"
    2 -> "Sel"
    3 -> "Rab"
    4 -> "Kam"
    5 -> "Jum"
    6 -> "Sab"
    else -> "Min"
}

@Preview(showBackground = true)
@Composable
private fun WeeklyHistorySectionPreview() {
    val today = LocalDate.now()
    ProjectDetoxTheme {
        WeeklyHistorySection(
            historyDays = listOf(
                DailyTotal(today.minusDays(6), 4),
                DailyTotal(today.minusDays(5), 0),
                DailyTotal(today.minusDays(4), 7),
                DailyTotal(today.minusDays(3), 2),
                DailyTotal(today.minusDays(2), 11),
                DailyTotal(today.minusDays(1), 5),
                DailyTotal(today, 8),
            ),
        )
    }
}
