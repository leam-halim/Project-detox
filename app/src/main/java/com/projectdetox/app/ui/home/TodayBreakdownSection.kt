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
import com.projectdetox.app.domain.AppDisplayNames
import com.projectdetox.app.domain.model.AppUsage
import com.projectdetox.app.ui.animation.AnimatedCountText
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun TodayBreakdownSection(
    todayBreakdown: List<AppUsage>,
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
                text = stringResource(R.string.stats_today_breakdown_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (todayBreakdown.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_no_data_today),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                todayBreakdown.forEach { usage ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = AppDisplayNames.of(usage.packageName),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        AnimatedCountText(
                            count = usage.videoCount,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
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
