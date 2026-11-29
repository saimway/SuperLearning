package com.saimway.superlearning.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ChallengeTier(
    val title: String,
    val subtitle: String,
    val multiplier: Double,
) {
    BLITZ(
        title = "Blitz Protocol",
        subtitle = "Extreme Parkinson's squeeze — highest payout",
        multiplier = 2.0,
    ),
    LOCK_IN(
        title = "Lock-In Sprint",
        subtitle = "Tight balanced deadline — strong bonus",
        multiplier = 1.5,
    ),
    SIEGE(
        title = "Steady Siege",
        subtitle = "Full focus window — standard reward",
        multiplier = 1.0,
    ),
}

@Serializable
enum class ContractStatus {
    AVAILABLE,
    ACTIVE,
    CONQUERED,
    EXPIRED_PENALTY,
}

@Serializable
data class ChapterProgress(
    val chapterId: String,
    val status: ContractStatus = ContractStatus.AVAILABLE,
    val tier: ChallengeTier = ChallengeTier.LOCK_IN,
    val startedAtEpochMs: Long = 0L,
    val deadlineEpochMs: Long = 0L,
    val conqueredAtEpochMs: Long = 0L,
    val bossCurrentHp: Int = 100,
    val timeWarpUsed: Boolean = false,
    val ambushCompletedAtEpochMs: Long = 0L,
)

@Serializable
data class LectureProgress(
    val lectureId: String,
    val completed: Boolean = false,
    val bestQuizScorePercent: Int = 0,
    val customDriveFileId: String = "",
    val notes: String = "",
    val completedAtEpochMs: Long = 0L,
)

@Serializable
data class CustomLectureEntry(
    val chapterId: String,
    val lecture: LectureSpec,
)

@Serializable
data class UserProfileState(
    val coins: Int = 120,
    val xp: Int = 0,
    val streakDays: Int = 1,
    val bestStreakDays: Int = 1,
    val lastStudyEpochDay: Long = -1L,
    val totalStudyMinutes: Int = 0,
    val streakShields: Int = 1,
    val timeWarpScrolls: Int = 0,
    val armorPiercers: Int = 1,
    val doubleBoosterUntilEpochMs: Long = 0L,
    val unlockedThemeIds: Set<String> = setOf("theme_obsidian"),
    val equippedThemeId: String = "theme_obsidian",
    val unlockedTitleIds: Set<String> = setOf("title_initiate"),
    val equippedTitleId: String = "title_initiate",
    val dailyEpochDay: Long = -1L,
    val dailyLecturesCleared: Int = 0,
    val dailyBlitzCleared: Int = 0,
    val dailyAmbushesCleared: Int = 0,
    val remoteCurriculumUrl: String = "",
)

@Serializable
data class SavedAppState(
    val profile: UserProfileState = UserProfileState(),
    val chapterProgress: Map<String, ChapterProgress> = emptyMap(),
    val lectureProgress: Map<String, LectureProgress> = emptyMap(),
    val customLectures: List<CustomLectureEntry> = emptyList(),
)
