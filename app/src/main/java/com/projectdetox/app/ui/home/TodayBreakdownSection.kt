package com.projectdetox.app.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.R
import com.projectdetox.app.domain.AppDisplayNames
import com.projectdetox.app.domain.model.AppUsage
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.components.CountValueRow
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun TodayBreakdownSection(
    todayBreakdown: List<AppUsage>,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.stats_today_breakdown_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (todayBreakdown.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_no_data_today),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            todayBreakdown.forEach { usage ->
                CountValueRow(
                    label = AppDisplayNames.of(usage.packageName),
                    count = usage.videoCount,
                    countColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayBreakdownSectionPreview() {
    ProjectDetoxTheme {
        TodayBreakdownSection(
            todayBreakdown = listOf(
                AppUsage(packageName = "com.instagram.android", videoCount = 12),
                AppUsage(packageName = "com.zhiliaoapp.musically", videoCount = 3),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayBreakdownSectionEmptyPreview() {
    ProjectDetoxTheme {
        TodayBreakdownSection(todayBreakdown = emptyList())
    }
}
