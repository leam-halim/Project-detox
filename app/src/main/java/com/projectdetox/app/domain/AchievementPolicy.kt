package com.projectdetox.app.domain

enum class AchievementId {
    STREAK_3,
    STREAK_7,
    STREAK_30,
    TOTAL_100,
    TOTAL_1000,
}

data class Achievement(
    val id: AchievementId,
    val unlocked: Boolean,
    val progress: Int,
    val target: Int,
)

/**
 * Pure rules for simple gamification achievements.
 * Progress is capped at [Achievement.target] so the UI can show x / y.
 */
object AchievementPolicy {

    fun evaluate(
        underLimitStreak: Int,
        totalAllTime: Int,
    ): List<Achievement> = listOf(
        milestone(AchievementId.STREAK_3, underLimitStreak, target = 3),
        milestone(AchievementId.STREAK_7, underLimitStreak, target = 7),
        milestone(AchievementId.STREAK_30, underLimitStreak, target = 30),
        milestone(AchievementId.TOTAL_100, totalAllTime, target = 100),
        milestone(AchievementId.TOTAL_1000, totalAllTime, target = 1000),
    )

    private fun milestone(id: AchievementId, progress: Int, target: Int): Achievement =
        Achievement(
            id = id,
            unlocked = progress >= target,
            progress = progress.coerceIn(0, target),
            target = target,
        )
}
