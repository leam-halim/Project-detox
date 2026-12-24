package com.projectdetox.app.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.R
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.components.StatusDot
import com.projectdetox.app.ui.theme.Dimens
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun StreakSection(
    streakDays: Int,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.stats_streak_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.RowGap),
        ) {
            if (streakDays > 0) {
                StatusDot(color = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = streakDays.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (streakDays > 0) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = stringResource(R.string.stats_streak_unit),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (streakDays > 0) {
                stringResource(R.string.stats_streak_active, streakDays)
            } else {
                stringResource(R.string.stats_streak_none)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StreakSectionActivePreview() {
    ProjectDetoxTheme {
        StreakSection(streakDays = 5)
    }
}

@Preview(showBackground = true)
@Composable
private fun StreakSectionEmptyPreview() {
    ProjectDetoxTheme {
        StreakSection(streakDays = 0)
    }
}
