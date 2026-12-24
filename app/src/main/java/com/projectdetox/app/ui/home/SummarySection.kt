package com.projectdetox.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.PeriodSummary
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.components.CountValueRow
import com.projectdetox.app.ui.components.StatusValueRow
import com.projectdetox.app.ui.theme.ProjectDetoxTheme
import java.util.Locale

@Composable
fun SummarySection(
    weekSummary: PeriodSummary,
    monthSummary: PeriodSummary,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.stats_summary_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.stats_week_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CountValueRow(
            label = stringResource(R.string.stats_week_total),
            count = weekSummary.total,
            countColor = MaterialTheme.colorScheme.onSurface,
        )
        StatusValueRow(
            label = stringResource(R.string.stats_week_average),
            value = formatAverage(weekSummary.average),
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.stats_month_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CountValueRow(
            label = stringResource(R.string.stats_month_total),
            count = monthSummary.total,
            countColor = MaterialTheme.colorScheme.onSurface,
        )
        StatusValueRow(
            label = stringResource(R.string.stats_month_average),
            value = formatAverage(monthSummary.average),
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun formatAverage(average: Double): String =
    String.format(Locale.US, "%.1f", average)

@Preview(showBackground = true)
@Composable
private fun SummarySectionPreview() {
    ProjectDetoxTheme {
        SummarySection(
            weekSummary = PeriodSummary(total = 37, average = 5.3),
            monthSummary = PeriodSummary(total = 82, average = 4.6),
        )
    }
}
