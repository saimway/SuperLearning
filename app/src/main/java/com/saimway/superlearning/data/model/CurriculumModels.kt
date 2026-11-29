package com.saimway.superlearning.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class SubjectGroup(
    val displayName: String,
    val shortCode: String,
) {
    PHYSICS("Physics", "PHY"),
    CHEMISTRY("Chemistry", "CHE"),
    MATH("Higher Math", "MAT"),
    BIOLOGY("Biology", "BIO"),
}

@Serializable
data class QuizQuestionSpec(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

@Serializable
data class LectureSpec(
    val id: String,
    val order: Int,
    val title: String,
    val durationMinutes: Int,
    val driveFileId: String = "",
    val questions: List<QuizQuestionSpec> = emptyList(),
)

@Serializable
data class ChapterSpec(
    val id: String,
    val chapterNumber: Int,
    val globalOrder: Int,
    val subjectGroup: SubjectGroup,
    val paperId: String,
    val paperTitle: String,
    val paperNumber: Int,
    val title: String,
    val bossName: String,
    val recommendedDays: Int,
    val bossMaxHp: Int,
    val baseCoinReward: Int,
    val baseXpReward: Int,
    val lectures: List<LectureSpec>,
)

@Serializable
data class CurriculumCatalog(
    val version: Int,
    val syllabusName: String,
    val chapters: List<ChapterSpec>,
)
