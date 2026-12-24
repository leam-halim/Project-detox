package com.projectdetox.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.projectdetox.app.domain.model.PeriodSummary
import com.projectdetox.app.ui.animation.AnimatedCountText
import com.projectdetox.app.ui.theme.ProjectDetoxTheme
import java.util.Locale

@Composable
fun SummarySection(
    weekSummary: PeriodSummary,
    monthSummary: PeriodSummary,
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
                text = stringResource(R.string.stats_summary_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.stats_week_title),
                style = MaterialTheme.typography.titleSmall,
            )
            AnimatedCountStatusRow(
                label = stringResource(R.string.stats_week_total),
                count = weekSummary.total,
            )
            StatusRow(
                label = stringResource(R.string.stats_week_average),
                value = formatAverage(weekSummary.average),
                valueColor = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = stringResource(R.string.stats_month_title),
                style = MaterialTheme.typography.titleSmall,
            )
            AnimatedCountStatusRow(
                label = stringResource(R.string.stats_month_total),
                count = monthSummary.total,
            )
            StatusRow(
                label = stringResource(R.string.stats_month_average),
                value = formatAverage(monthSummary.average),
                valueColor = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun AnimatedCountStatusRow(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
        AnimatedCountText(
            count = count,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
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
