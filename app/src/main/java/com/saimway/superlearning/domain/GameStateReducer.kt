package com.saimway.superlearning.domain

import com.saimway.superlearning.data.model.ChallengeTier
import com.saimway.superlearning.data.model.ChapterProgress
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.CurriculumCatalog
import com.saimway.superlearning.data.model.CustomLectureEntry
import com.saimway.superlearning.data.model.LectureProgress
import com.saimway.superlearning.data.model.LectureSpec
import com.saimway.superlearning.data.model.SavedAppState
import com.saimway.superlearning.data.model.StoreCatalog
import com.saimway.superlearning.data.model.StoreItemCategory

sealed interface GameNotice {
    data class RewardGranted(
        val title: String,
        val subtitle: String,
        val coinsDelta: Int,
        val xpDelta: Int,
        val chapterConquered: Boolean = false,
    ) : GameNotice

    data class ChallengeIgnited(
        val chapterTitle: String,
        val bossName: String,
        val tier: ChallengeTier,
        val windowLabel: String,
    ) : GameNotice

    data class InfoToast(
        val message: String,
        val isWarning: Boolean = false,
    ) : GameNotice
}

data class ReducerOutcome(
    val state: SavedAppState,
    val notices: List<GameNotice> = emptyList(),
)

object GameStateReducer {

    fun mergedLecturesFor(
        chapter: ChapterSpec,
        customLectures: List<CustomLectureEntry>,
    ): List<LectureSpec> {
        val extras = customLectures.filter { it.chapterId == chapter.id }.map { it.lecture }
        return (chapter.lectures + extras).sortedBy { it.order }
    }

    fun evaluateTimeTicks(
        state: SavedAppState,
        catalog: CurriculumCatalog,
        nowMs: Long,
        todayEpochDay: Long,
    ): ReducerOutcome {
        var profile = state.profile
        val notices = mutableListOf<GameNotice>()

        if (profile.dailyEpochDay != todayEpochDay) {
            profile = profile.copy(
                dailyEpochDay = todayEpochDay,
                dailyLecturesCleared = 0,
                dailyBlitzCleared = 0,
                dailyAmbushesCleared = 0,
            )
        }

        if (profile.lastStudyEpochDay != -1L) {
            val daysMissed = todayEpochDay - profile.lastStudyEpochDay
            if (daysMissed >= 2L) {
                if (profile.streakShields > 0) {
                    profile = profile.copy(
                        streakShields = profile.streakShields - 1,
                        lastStudyEpochDay = todayEpochDay - 1L,
                    )
                    notices += GameNotice.InfoToast(
                        message = "Cryo Streak Shield activated! Your ${profile.streakDays}-day Fire survived.",
                    )
                } else if (profile.streakDays > 0) {
                    profile = profile.copy(
                        streakDays = 0,
                        lastStudyEpochDay = todayEpochDay - 1L,
                    )
                    notices += GameNotice.InfoToast(
                        message = "Missed a study day without a Shield — Fire Streak reset. Re-ignite today!",
                        isWarning = true,
                    )
                }
            }
        }

        val chapterMap = state.chapterProgress.toMutableMap()
        val chaptersById = catalog.chapters.associateBy { it.id }
        state.chapterProgress.forEach { (id, progress) ->
            if (progress.status == ContractStatus.ACTIVE && nowMs > progress.deadlineEpochMs) {
                val chapter = chaptersById[id]
                val maxHp = chapter?.bossMaxHp ?: 300
                val regenHp = (progress.bossCurrentHp + (maxHp * 0.25).toInt()).coerceAtMost(maxHp)
                chapterMap[id] = progress.copy(
                    status = ContractStatus.EXPIRED_PENALTY,
                    bossCurrentHp = regenHp,
                )
                if (chapter != null) {
                    notices += GameNotice.InfoToast(
                        message = "${chapter.bossName} escaped the deadline and healed 25% HP! Re-lock Challenge.",
                        isWarning = true,
                    )
                }
            }
        }

        return ReducerOutcome(
            state = state.copy(profile = profile, chapterProgress = chapterMap),
            notices = notices,
        )
    }

    fun acceptChapterChallenge(
        state: SavedAppState,
        chapter: ChapterSpec,
        tier: ChallengeTier,
        nowMs: Long,
    ): ReducerOutcome {
        val mergedLectures = mergedLecturesFor(chapter, state.customLectures)
        val effectiveChapter = chapter.copy(lectures = mergedLectures)
        val hours = ParkinsonEngine.hoursForTier(effectiveChapter, tier)
        val deadlineMs = nowMs + hours * ParkinsonEngine.HOUR_MS
        val existing = state.chapterProgress[chapter.id]

        val completedCount = mergedLectures.count { state.lectureProgress[it.id]?.completed == true }
        val maxHp = (mergedLectures.size.coerceAtLeast(1) * 100)
        val initialHp = if (existing != null && existing.status == ContractStatus.EXPIRED_PENALTY) {
            existing.bossCurrentHp.coerceIn(50, maxHp)
        } else {
            (maxHp - completedCount * 100).coerceAtLeast(100)
        }

        val updatedProgress = ChapterProgress(
            chapterId = chapter.id,
            status = ContractStatus.ACTIVE,
            tier = tier,
            startedAtEpochMs = nowMs,
            deadlineEpochMs = deadlineMs,
            conqueredAtEpochMs = existing?.conqueredAtEpochMs ?: 0L,
            bossCurrentHp = initialHp,
            timeWarpUsed = false,
            ambushCompletedAtEpochMs = existing?.ambushCompletedAtEpochMs ?: 0L,
        )

        val chapterMap = state.chapterProgress.toMutableMap().apply {
            put(chapter.id, updatedProgress)
        }

        val windowLabel = ParkinsonEngine.formatDurationHours(hours)
        return ReducerOutcome(
            state = state.copy(chapterProgress = chapterMap),
            notices = listOf(
                GameNotice.ChallengeIgnited(
                    chapterTitle = chapter.title,
                    bossName = chapter.bossName,
                    tier = tier,
                    windowLabel = windowLabel,
                ),
            ),
        )
    }

    fun applyTimeWarp(
        state: SavedAppState,
        chapter: ChapterSpec,
    ): ReducerOutcome {
        if (state.profile.timeWarpScrolls <= 0) {
            return ReducerOutcome(
                state = state,
                notices = listOf(GameNotice.InfoToast("No Time-Warp Scrolls in bag. Visit the Store!", isWarning = true)),
            )
        }
        val progress = state.chapterProgress[chapter.id]
        if (progress == null || progress.status != ContractStatus.ACTIVE) {
            return ReducerOutcome(
                state = state,
                notices = listOf(GameNotice.InfoToast("Chapter Challenge is not currently active.", isWarning = true)),
            )
        }
        if (progress.timeWarpUsed) {
            return ReducerOutcome(
                state = state,
                notices = listOf(GameNotice.InfoToast("Time-Warp can only be used once per Challenge!", isWarning = true)),
            )
        }

        val updatedProgress = progress.copy(
            deadlineEpochMs = progress.deadlineEpochMs + ParkinsonEngine.TIME_WARP_BONUS_MS,
            timeWarpUsed = true,
        )
        val chapterMap = state.chapterProgress.toMutableMap().apply {
            put(chapter.id, updatedProgress)
        }
        return ReducerOutcome(
            state = state.copy(
                profile = state.profile.copy(timeWarpScrolls = state.profile.timeWarpScrolls - 1),
                chapterProgress = chapterMap,
            ),
            notices = listOf(
                GameNotice.InfoToast("Time-Warp Activated! +12 hours added to ${chapter.title}."),
            ),
        )
    }

    fun attachDriveLink(
        state: SavedAppState,
        lectureId: String,
        rawInput: String,
    ): ReducerOutcome {
        val extracted = DriveUrlParser.extractFileId(rawInput)
            ?: return ReducerOutcome(
                state = state,
                notices = listOf(
                    GameNotice.InfoToast(
                        message = "Could not recognize a Google Drive file ID or link.",
                        isWarning = true,
                    ),
                ),
            )
        val existing = state.lectureProgress[lectureId] ?: LectureProgress(lectureId = lectureId)
        val map = state.lectureProgress.toMutableMap().apply {
            put(lectureId, existing.copy(customDriveFileId = extracted))
        }
        return ReducerOutcome(
            state = state.copy(lectureProgress = map),
            notices = listOf(GameNotice.InfoToast("Google Drive class linked & ready in Theater!")),
        )
    }

    fun saveLectureNotes(
        state: SavedAppState,
        lectureId: String,
        notes: String,
    ): SavedAppState {
        val existing = state.lectureProgress[lectureId] ?: LectureProgress(lectureId = lectureId)
        val map = state.lectureProgress.toMutableMap().apply {
            put(lectureId, existing.copy(notes = notes))
        }
        return state.copy(lectureProgress = map)
    }

    fun addCustomLecture(
        state: SavedAppState,
        chapter: ChapterSpec,
        title: String,
        durationMinutes: Int,
        driveInput: String,
    ): ReducerOutcome {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return ReducerOutcome(
                state = state,
                notices = listOf(GameNotice.InfoToast("Enter a lecture title first.", isWarning = true)),
            )
        }
        val driveId = DriveUrlParser.extractFileId(driveInput).orEmpty()
        val existingCount = mergedLecturesFor(chapter, state.customLectures).size
        val newLecture = LectureSpec(
            id = "${chapter.id}_custom_${System.currentTimeMillis()}",
            order = existingCount + 1,
            title = cleanTitle,
            durationMinutes = durationMinutes.coerceIn(5, 240),
            driveFileId = driveId,
            questions = listOf(
                com.saimway.superlearning.data.model.QuizQuestionSpec(
                    id = "${chapter.id}_custom_q1_${System.currentTimeMillis()}",
                    prompt = "Self-Check Mastery: Did you actively derive formulas & solve examples from '$cleanTitle'?",
                    options = listOf(
                        "Yes — watched actively & took clear notes",
                        "Partially — need another quick pass",
                        "Skipped most of the lecture",
                        "Watched passively without notes",
                    ),
                    correctIndex = 0,
                    explanation = "Active recall + written derivations boost retention over passive video watching.",
                ),
            ),
        )

        val chapterMap = state.chapterProgress.toMutableMap()
        val chProgress = chapterMap[chapter.id]
        if (chProgress != null && chProgress.status == ContractStatus.ACTIVE) {
            chapterMap[chapter.id] = chProgress.copy(bossCurrentHp = chProgress.bossCurrentHp + 100)
        }

        return ReducerOutcome(
            state = state.copy(
                customLectures = state.customLectures + CustomLectureEntry(chapter.id, newLecture),
                chapterProgress = chapterMap,
            ),
            notices = listOf(GameNotice.InfoToast("Added '$cleanTitle' to ${chapter.title}!")),
        )
    }

    fun consumeArmorPiercer(state: SavedAppState): ReducerOutcome {
        if (state.profile.armorPiercers <= 0) {
            return ReducerOutcome(
                state = state,
                notices = listOf(GameNotice.InfoToast("Out of Armor Piercers! Buy one in the Store.", isWarning = true)),
            )
        }
        return ReducerOutcome(
            state = state.copy(profile = state.profile.copy(armorPiercers = state.profile.armorPiercers - 1)),
        )
    }

    fun submitLectureQuiz(
        state: SavedAppState,
        chapter: ChapterSpec,
        lecture: LectureSpec,
        correctCount: Int,
        totalCount: Int,
        sprintBeat: Boolean,
        nowMs: Long,
        todayEpochDay: Long,
    ): ReducerOutcome {
        val safeTotal = totalCount.coerceAtLeast(1)
        val accuracyPercent = ((correctCount * 100.0) / safeTotal).toInt().coerceIn(0, 100)

        if (accuracyPercent < 60) {
            return ReducerOutcome(
                state = state.copy(
                    profile = state.profile.copy(
                        coins = state.profile.coins + 10,
                        xp = state.profile.xp + 20,
                    ),
                ),
                notices = listOf(
                    GameNotice.RewardGranted(
                        title = "Boss Blocked Attack ($accuracyPercent%)",
                        subtitle = "Score at least 60% to deal Boss damage. Review the concepts & strike again!",
                        coinsDelta = 10,
                        xpDelta = 20,
                        chapterConquered = false,
                    ),
                ),
            )
        }

        val mergedLectures = mergedLecturesFor(chapter, state.customLectures)
        val effectiveChapter = chapter.copy(
            lectures = mergedLectures,
            bossMaxHp = mergedLectures.size.coerceAtLeast(1) * 100,
        )

        val chapterMap = state.chapterProgress.toMutableMap()
        val existingChapter = chapterMap[chapter.id] ?: run {
            val hours = ParkinsonEngine.hoursForTier(effectiveChapter, ChallengeTier.LOCK_IN)
            ChapterProgress(
                chapterId = chapter.id,
                status = ContractStatus.ACTIVE,
                tier = ChallengeTier.LOCK_IN,
                startedAtEpochMs = nowMs,
                deadlineEpochMs = nowMs + hours * ParkinsonEngine.HOUR_MS,
                bossCurrentHp = effectiveChapter.bossMaxHp,
            )
        }

        val oldLecture = state.lectureProgress[lecture.id] ?: LectureProgress(lectureId = lecture.id)
        val firstCompletion = !oldLecture.completed
        val updatedLecture = oldLecture.copy(
            completed = true,
            bestQuizScorePercent = maxOf(oldLecture.bestQuizScorePercent, accuracyPercent),
            completedAtEpochMs = if (oldLecture.completedAtEpochMs > 0L) oldLecture.completedAtEpochMs else nowMs,
        )
        val lectureMap = state.lectureProgress.toMutableMap().apply {
            put(lecture.id, updatedLecture)
        }

        var profile = state.profile
        val doubleActive = profile.doubleBoosterUntilEpochMs > nowMs
        val (baseCoins, baseXp) = ParkinsonEngine.calculateLectureRewards(
            tier = existingChapter.tier,
            accuracyPercent = accuracyPercent,
            sprintBeat = sprintBeat,
            doubleElixirActive = doubleActive,
            streakDays = profile.streakDays,
        )

        var totalCoins = baseCoins
        var totalXp = baseXp

        val newStreak = when {
            profile.lastStudyEpochDay == -1L -> 1
            profile.lastStudyEpochDay == todayEpochDay -> profile.streakDays.coerceAtLeast(1)
            profile.lastStudyEpochDay == todayEpochDay - 1L -> profile.streakDays + 1
            else -> 1
        }

        val dailyReset = profile.dailyEpochDay != todayEpochDay
        val prevDailyLectures = if (dailyReset) 0 else profile.dailyLecturesCleared
        val prevDailyBlitz = if (dailyReset) 0 else profile.dailyBlitzCleared
        val prevDailyAmbushes = if (dailyReset) 0 else profile.dailyAmbushesCleared

        val newDailyLectures = prevDailyLectures + 1
        val isBlitzOrSprint = sprintBeat || existingChapter.tier == ChallengeTier.BLITZ
        val newDailyBlitz = prevDailyBlitz + if (isBlitzOrSprint) 1 else 0

        if (prevDailyLectures == 0) totalCoins += 40
        if (prevDailyBlitz == 0 && isBlitzOrSprint) totalCoins += 50

        val damage = ParkinsonEngine.bossDamageForLecture(
            chapter = effectiveChapter,
            accuracyPercent = accuracyPercent,
            sprintBeat = sprintBeat,
        )
        val allLecturesCleared = mergedLectures.all { lectureMap[it.id]?.completed == true }
        val newlyConquered = allLecturesCleared && existingChapter.status != ContractStatus.CONQUERED
        val beatDeadline = existingChapter.status == ContractStatus.ACTIVE && nowMs <= existingChapter.deadlineEpochMs

        val newHp = if (allLecturesCleared) 0 else (existingChapter.bossCurrentHp - damage).coerceAtLeast(25)

        val updatedChapterProgress = if (newlyConquered) {
            val conquestFactor = existingChapter.tier.multiplier * (if (doubleActive) 2.0 else 1.0) * (if (beatDeadline) 1.0 else 0.5)
            totalCoins += (chapter.baseCoinReward * conquestFactor).toInt()
            totalXp += (chapter.baseXpReward * conquestFactor).toInt()
            existingChapter.copy(
                status = ContractStatus.CONQUERED,
                conqueredAtEpochMs = nowMs,
                bossCurrentHp = 0,
            )
        } else {
            existingChapter.copy(
                status = if (existingChapter.status == ContractStatus.CONQUERED) ContractStatus.CONQUERED else ContractStatus.ACTIVE,
                bossCurrentHp = newHp,
            )
        }
        chapterMap[chapter.id] = updatedChapterProgress

        val milestoneShield = if (newStreak > profile.streakDays && newStreak % 5 == 0) 1 else 0

        profile = profile.copy(
            coins = profile.coins + totalCoins,
            xp = profile.xp + totalXp,
            streakDays = newStreak,
            bestStreakDays = maxOf(profile.bestStreakDays, newStreak),
            lastStudyEpochDay = todayEpochDay,
            totalStudyMinutes = profile.totalStudyMinutes + if (firstCompletion) lecture.durationMinutes else 0,
            streakShields = profile.streakShields + milestoneShield,
            dailyEpochDay = todayEpochDay,
            dailyLecturesCleared = newDailyLectures,
            dailyBlitzCleared = newDailyBlitz,
            dailyAmbushesCleared = prevDailyAmbushes,
        )

        val headline = if (newlyConquered) {
            "BOSS CONQUERED: ${chapter.bossName}!"
        } else {
            "Direct Strike! -$damage Boss HP"
        }
        val sub = buildString {
            append("$accuracyPercent% accuracy")
            if (sprintBeat) append(" • Sprint Bonus")
            if (doubleActive) append(" • 2x Elixir")
            if (milestoneShield > 0) append(" • +1 Streak Shield!")
        }

        return ReducerOutcome(
            state = state.copy(
                profile = profile,
                chapterProgress = chapterMap,
                lectureProgress = lectureMap,
            ),
            notices = listOf(
                GameNotice.RewardGranted(
                    title = headline,
                    subtitle = sub,
                    coinsDelta = totalCoins,
                    xpDelta = totalXp,
                    chapterConquered = newlyConquered,
                ),
            ),
        )
    }

    fun completeAmbushQuiz(
        state: SavedAppState,
        chapter: ChapterSpec,
        passed: Boolean,
        nowMs: Long,
        todayEpochDay: Long,
    ): ReducerOutcome {
        val progress = state.chapterProgress[chapter.id] ?: return ReducerOutcome(state)
        val doubleActive = state.profile.doubleBoosterUntilEpochMs > nowMs
        val coins = (if (passed) 85 else 20) * (if (doubleActive) 2 else 1)
        val xp = (if (passed) 130 else 35) * (if (doubleActive) 2 else 1)

        val chapterMap = state.chapterProgress.toMutableMap().apply {
            put(chapter.id, progress.copy(ambushCompletedAtEpochMs = nowMs))
        }
        val profile = state.profile
        val sameDay = profile.dailyEpochDay == todayEpochDay
        val newAmbushes = (if (sameDay) profile.dailyAmbushesCleared else 0) + if (passed) 1 else 0

        return ReducerOutcome(
            state = state.copy(
                profile = profile.copy(
                    coins = profile.coins + coins,
                    xp = profile.xp + xp,
                    dailyEpochDay = todayEpochDay,
                    dailyAmbushesCleared = newAmbushes,
                ),
                chapterProgress = chapterMap,
            ),
            notices = listOf(
                GameNotice.RewardGranted(
                    title = if (passed) "Territory Defended!" else "Ambush Survived",
                    subtitle = if (passed) "Spaced-repetition recall verified on ${chapter.title}." else "Keep reviewing ${chapter.title} formulas!",
                    coinsDelta = coins,
                    xpDelta = xp,
                ),
            ),
        )
    }

    fun buyOrEquipStoreItem(
        state: SavedAppState,
        itemId: String,
        nowMs: Long,
    ): ReducerOutcome {
        val item = StoreCatalog.items.firstOrNull { it.id == itemId }
            ?: return ReducerOutcome(state)
        var profile = state.profile

        if (item.category == StoreItemCategory.THEME && item.id in profile.unlockedThemeIds) {
            return ReducerOutcome(
                state = state.copy(profile = profile.copy(equippedThemeId = item.id)),
                notices = listOf(GameNotice.InfoToast("Equipped ${item.name}!")),
            )
        }
        if (item.category == StoreItemCategory.TITLE && item.id in profile.unlockedTitleIds) {
            return ReducerOutcome(
                state = state.copy(profile = profile.copy(equippedTitleId = item.id)),
                notices = listOf(GameNotice.InfoToast("Title updated to '${item.name}'!")),
            )
        }

        if (profile.coins < item.costCoins) {
            val need = item.costCoins - profile.coins
            return ReducerOutcome(
                state = state,
                notices = listOf(
                    GameNotice.InfoToast(
                        message = "Need $need more Coins for ${item.name}. Crush a lecture quiz!",
                        isWarning = true,
                    ),
                ),
            )
        }

        profile = profile.copy(coins = profile.coins - item.costCoins)

        profile = when (item.id) {
            StoreCatalog.ITEM_STREAK_SHIELD -> profile.copy(streakShields = profile.streakShields + 1)
            StoreCatalog.ITEM_TIME_WARP -> profile.copy(timeWarpScrolls = profile.timeWarpScrolls + 1)
            StoreCatalog.ITEM_ARMOR_PIERCER -> profile.copy(armorPiercers = profile.armorPiercers + 1)
            StoreCatalog.ITEM_DOUBLE_SPARK -> {
                val base = maxOf(nowMs, profile.doubleBoosterUntilEpochMs)
                profile.copy(doubleBoosterUntilEpochMs = base + 24L * ParkinsonEngine.HOUR_MS)
            }
            else -> when (item.category) {
                StoreItemCategory.THEME -> profile.copy(
                    unlockedThemeIds = profile.unlockedThemeIds + item.id,
                    equippedThemeId = item.id,
                )
                StoreItemCategory.TITLE -> profile.copy(
                    unlockedTitleIds = profile.unlockedTitleIds + item.id,
                    equippedTitleId = item.id,
                )
                StoreItemCategory.CONSUMABLE -> profile
            }
        }

        val actionMsg = when (item.category) {
            StoreItemCategory.THEME -> "Unlocked & Equipped ${item.name}!"
            StoreItemCategory.TITLE -> "Unlocked & Equipped title '${item.name}'!"
            StoreItemCategory.CONSUMABLE -> if (item.id == StoreCatalog.ITEM_DOUBLE_SPARK) {
                "2x Spark Elixir active for 24 hours!"
            } else {
                "Purchased ${item.name}!"
            }
        }

        return ReducerOutcome(
            state = state.copy(profile = profile),
            notices = listOf(GameNotice.InfoToast(actionMsg)),
        )
    }
}
