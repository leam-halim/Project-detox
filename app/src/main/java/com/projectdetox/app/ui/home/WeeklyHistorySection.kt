package com.projectdetox.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.DailyTotal
import com.projectdetox.app.ui.animation.animateBarFraction
import com.projectdetox.app.ui.theme.ProjectDetoxTheme
import java.time.LocalDate

private const val CHART_HEIGHT_DP = 100

@Composable
fun WeeklyHistorySection(
    historyDays: List<DailyTotal>,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_history_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (historyDays.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_no_history),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                val maxCount = historyDays.maxOf { it.videoCount }.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CHART_HEIGHT_DP.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        historyDays.forEachIndexed { index, day ->
                            DayBar(
                                day = day,
                                maxCount = maxCount,
                                index = index,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        historyDays.forEach { day ->
                            Text(
                                text = dayLabel(day.date),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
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
        Text(
            text = if (day.videoCount > 0) day.videoCount.toString() else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(barHeight.coerceAtLeast(2.dp))
                .background(
                    color = if (day.videoCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = MaterialTheme.shapes.small,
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
    val today = LocalDate.of(2026, 12, 1)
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
