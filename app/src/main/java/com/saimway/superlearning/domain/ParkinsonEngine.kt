package com.saimway.superlearning.domain

import com.saimway.superlearning.data.model.ChallengeTier
import com.saimway.superlearning.data.model.ChapterProgress
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.ContractStatus
import java.util.Locale
import kotlin.math.roundToInt

enum class DeadlineUrgency {
    CALM,
    FOCUSED,
    CRITICAL,
    EXPIRED,
}

data class RankSnapshot(
    val rankCode: String,
    val rankTitle: String,
    val level: Int,
    val currentLevelXp: Int,
    val nextLevelXp: Int,
)

object ParkinsonEngine {
    const val HOUR_MS = 3_600_000L
    const val DAY_MS = 86_400_000L
    const val TIME_WARP_BONUS_MS = 12L * HOUR_MS
    const val AMBUSH_COOLDOWN_MS = 3L * DAY_MS

    /**
     * Computes tight Parkinson's Law window in hours from lecture workload.
     */
    fun hoursForTier(chapter: ChapterSpec, tier: ChallengeTier): Int {
        val totalVideoMinutes = chapter.lectures.sumOf { it.durationMinutes }.coerceAtLeast(45)
        val blitzHours = ((totalVideoMinutes / 40.0) * 6.0).roundToInt().coerceIn(18, 48)
        return when (tier) {
            ChallengeTier.BLITZ -> blitzHours
            ChallengeTier.LOCK_IN -> (blitzHours * 2).coerceIn(36, 96)
            ChallengeTier.SIEGE -> (chapter.recommendedDays.coerceIn(3, 8) * 24)
        }
    }

    fun formatDurationHours(hours: Int): String {
        val days = hours / 24
        val remHours = hours % 24
        return when {
            days > 0 && remHours > 0 -> "${days}d ${remHours}h"
            days > 0 -> "${days}d"
            else -> "${remHours}h"
        }
    }

    fun formatCountdown(remainingMs: Long): String {
        if (remainingMs <= 0L) return "00:00:00"
        val totalSeconds = remainingMs / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0) {
            String.format(Locale.US, "%dd %02d:%02d:%02d", days, hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        }
    }

    fun formatShortCountdown(remainingMs: Long): String {
        if (remainingMs <= 0L) return "Expired"
        val totalMinutes = remainingMs / 60_000L
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes % (60L * 24L)) / 60L
        val mins = totalMinutes % 60L
        return when {
            days > 0 -> "${days}d ${hours}h left"
            hours > 0 -> "${hours}h ${mins}m left"
            else -> "${mins.coerceAtLeast(1)}m left"
        }
    }

    fun urgencyFor(progress: ChapterProgress, nowMs: Long): DeadlineUrgency {
        if (progress.status != ContractStatus.ACTIVE) return DeadlineUrgency.CALM
        val remaining = progress.deadlineEpochMs - nowMs
        if (remaining <= 0L) return DeadlineUrgency.EXPIRED
        val totalWindow = (progress.deadlineEpochMs - progress.startedAtEpochMs).coerceAtLeast(1L)
        val ratioRemaining = remaining.toFloat() / totalWindow.toFloat()
        return when {
            remaining < 6L * HOUR_MS || ratioRemaining < 0.18f -> DeadlineUrgency.CRITICAL
            remaining < 18L * HOUR_MS || ratioRemaining < 0.45f -> DeadlineUrgency.FOCUSED
            else -> DeadlineUrgency.CALM
        }
    }

    fun bossDamageForLecture(
        chapter: ChapterSpec,
        accuracyPercent: Int,
        sprintBeat: Boolean,
    ): Int {
        val lectureCount = chapter.lectures.size.coerceAtLeast(1)
        val baseSlice = (chapter.bossMaxHp.toDouble() / lectureCount.toDouble()).roundToInt()
        val bonus = if (accuracyPercent >= 80 && sprintBeat) 15 else 0
        return (baseSlice + bonus).coerceAtLeast(50)
    }

    fun calculateLectureRewards(
        tier: ChallengeTier,
        accuracyPercent: Int,
        sprintBeat: Boolean,
        doubleElixirActive: Boolean,
        streakDays: Int,
    ): Pair<Int, Int> {
        val baseCoins = 35 + (accuracyPercent / 2) + if (sprintBeat) 25 else 0
        val baseXp = 60 + accuracyPercent + if (sprintBeat) 40 else 0
        val streakBonus = 1.0 + (streakDays.coerceAtMost(15) * 0.02)
        val elixirFactor = if (doubleElixirActive) 2.0 else 1.0
        val coins = (baseCoins * tier.multiplier * streakBonus * elixirFactor).roundToInt()
        val xp = (baseXp * tier.multiplier * streakBonus * elixirFactor).roundToInt()
        return coins to xp
    }

    fun calculateRank(totalXp: Int): RankSnapshot {
        val xpPerLevel = 400
        val level = (totalXp / xpPerLevel) + 1
        val currentLevelXp = totalXp % xpPerLevel
        val (code, title) = when {
            level >= 30 -> "S" to "HSC 28 Apex Monarch"
            level >= 22 -> "A" to "National Vanguard"
            level >= 15 -> "B" to "Deadline Breaker"
            level >= 9 -> "C" to "Syllabus Hunter"
            level >= 4 -> "D" to "Spark Striker"
            else -> "E" to "Focus Initiate"
        }
        return RankSnapshot(
            rankCode = code,
            rankTitle = title,
            level = level,
            currentLevelXp = currentLevelXp,
            nextLevelXp = xpPerLevel,
        )
    }

    fun isAmbushDue(progress: ChapterProgress, nowMs: Long): Boolean {
        if (progress.status != ContractStatus.CONQUERED) return false
        val referenceMs = maxOf(progress.conqueredAtEpochMs, progress.ambushCompletedAtEpochMs)
        return referenceMs > 0L && (nowMs - referenceMs) >= AMBUSH_COOLDOWN_MS
    }
}
