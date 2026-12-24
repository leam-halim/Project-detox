package com.projectdetox.app.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.R
import com.projectdetox.app.domain.Achievement
import com.projectdetox.app.domain.AchievementId
import com.projectdetox.app.domain.AchievementPolicy
import com.projectdetox.app.ui.components.AppCard
import com.projectdetox.app.ui.components.StatusDot
import com.projectdetox.app.ui.theme.Dimens
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun AchievementSection(
    achievements: List<Achievement>,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.stats_achievements_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        achievements.forEach { achievement ->
            AchievementRow(achievement = achievement)
        }
    }
}

@Composable
private fun AchievementRow(
    achievement: Achievement,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.InCardGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(
            color = if (achievement.unlocked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(achievementTitleRes(achievement.id)),
                style = MaterialTheme.typography.bodyLarge,
                color = if (achievement.unlocked) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (!achievement.unlocked) {
                Text(
                    text = stringResource(
                        R.string.achievement_progress,
                        achievement.progress,
                        achievement.target,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(
                if (achievement.unlocked) {
                    R.string.achievement_unlocked
                } else {
                    R.string.achievement_locked
                },
            ),
            style = MaterialTheme.typography.labelMedium,
            color = if (achievement.unlocked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

private fun achievementTitleRes(id: AchievementId): Int = when (id) {
    AchievementId.STREAK_3 -> R.string.achievement_streak_3
    AchievementId.STREAK_7 -> R.string.achievement_streak_7
    AchievementId.STREAK_30 -> R.string.achievement_streak_30
    AchievementId.TOTAL_100 -> R.string.achievement_total_100
    AchievementId.TOTAL_1000 -> R.string.achievement_total_1000
}

@Preview(showBackground = true)
@Composable
private fun AchievementSectionPreview() {
    ProjectDetoxTheme {
        AchievementSection(
            achievements = AchievementPolicy.evaluate(
                underLimitStreak = 4,
                totalAllTime = 120,
            ),
        )
    }
}
