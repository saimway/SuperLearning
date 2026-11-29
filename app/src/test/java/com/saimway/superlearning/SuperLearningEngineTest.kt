package com.saimway.superlearning

import com.saimway.superlearning.data.model.ChallengeTier
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.CurriculumCatalog
import com.saimway.superlearning.data.model.LectureSpec
import com.saimway.superlearning.data.model.QuizQuestionSpec
import com.saimway.superlearning.data.model.SavedAppState
import com.saimway.superlearning.data.model.StoreCatalog
import com.saimway.superlearning.data.model.SubjectGroup
import com.saimway.superlearning.data.model.UserProfileState
import com.saimway.superlearning.domain.DriveUrlParser
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.domain.ParkinsonEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperLearningEngineTest {

    private fun sampleChapter(lectureCount: Int = 2): ChapterSpec {
        val lectures = (1..lectureCount).map { idx ->
            LectureSpec(
                id = "lec_$idx",
                order = idx,
                title = "Lecture $idx",
                durationMinutes = 45,
                questions = listOf(
                    QuizQuestionSpec(
                        id = "q_$idx",
                        prompt = "Question $idx",
                        options = listOf("A", "B", "C", "D"),
                        correctIndex = 0,
                        explanation = "Explanation",
                    ),
                ),
            )
        }
        return ChapterSpec(
            id = "physics_1_ch02",
            chapterNumber = 2,
            globalOrder = 2,
            subjectGroup = SubjectGroup.PHYSICS,
            paperId = "PHYSICS_1",
            paperTitle = "Physics 1st Paper",
            paperNumber = 1,
            title = "Vector",
            bossName = "Vector Vanguard",
            recommendedDays = 5,
            bossMaxHp = lectureCount * 100,
            baseCoinReward = 200,
            baseXpReward = 300,
            lectures = lectures,
        )
    }

    @Test
    fun driveUrlParserHandlesAllShareFormats() {
        val shareUrl = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz123456/view?usp=sharing"
        val openUrl = "https://drive.google.com/open?id=1AbCdEfGhIjKlMnOpQrStUvWxYz123456"
        val rawId = "1AbCdEfGhIjKlMnOpQrStUvWxYz123456"

        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz123456", DriveUrlParser.extractFileId(shareUrl))
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz123456", DriveUrlParser.extractFileId(openUrl))
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz123456", DriveUrlParser.extractFileId(rawId))
        assertEquals(
            "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz123456/preview",
            DriveUrlParser.buildPreviewEmbedUrl("1AbCdEfGhIjKlMnOpQrStUvWxYz123456"),
        )
        assertNull(DriveUrlParser.extractFileId("https://example.com/not-drive"))
    }

    @Test
    fun parkinsonLawTierDurationsScaleProperly() {
        val ch = sampleChapter(lectureCount = 3)
        val blitz = ParkinsonEngine.hoursForTier(ch, ChallengeTier.BLITZ)
        val lockIn = ParkinsonEngine.hoursForTier(ch, ChallengeTier.LOCK_IN)
        val siege = ParkinsonEngine.hoursForTier(ch, ChallengeTier.SIEGE)

        assertTrue(blitz < lockIn)
        assertTrue(lockIn <= siege)
        assertEquals(2.0, ChallengeTier.BLITZ.multiplier, 0.01)
    }

    @Test
    fun challengeContractAndBossConquestFlowAwardsCoinsAndConquersBoss() {
        val ch = sampleChapter(lectureCount = 2)
        val now = 1_700_000_000_000L
        val day = 19_675L

        val s1 = GameStateReducer.acceptChapterChallenge(
            state = SavedAppState(),
            chapter = ch,
            tier = ChallengeTier.BLITZ,
            nowMs = now,
        ).state

        val active = s1.chapterProgress[ch.id]
        assertNotNull(active)
        assertEquals(ContractStatus.ACTIVE, active?.status)
        assertEquals(200, active?.bossCurrentHp)

        val s2 = GameStateReducer.submitLectureQuiz(
            state = s1,
            chapter = ch,
            lecture = ch.lectures[0],
            correctCount = 1,
            totalCount = 1,
            sprintBeat = true,
            nowMs = now + 1000L,
            todayEpochDay = day,
        ).state

        assertTrue(s2.lectureProgress["lec_1"]?.completed == true)
        assertEquals(ContractStatus.ACTIVE, s2.chapterProgress[ch.id]?.status)
        assertTrue(s2.profile.coins > 120)

        val outcome3 = GameStateReducer.submitLectureQuiz(
            state = s2,
            chapter = ch,
            lecture = ch.lectures[1],
            correctCount = 1,
            totalCount = 1,
            sprintBeat = true,
            nowMs = now + 2000L,
            todayEpochDay = day,
        )
        val s3 = outcome3.state
        assertEquals(ContractStatus.CONQUERED, s3.chapterProgress[ch.id]?.status)
        assertEquals(0, s3.chapterProgress[ch.id]?.bossCurrentHp)
        assertTrue(s3.profile.coins > s2.profile.coins + 200)
    }

    @Test
    fun streakFreezeShieldProtectsMissedDayAndTimeWarpExtendsDeadline() {
        val ch = sampleChapter(lectureCount = 2)
        val catalog = CurriculumCatalog(version = 1, syllabusName = "HSC 28", chapters = listOf(ch))
        val now = 1_700_000_000_000L

        val initialState = SavedAppState(
            profile = UserProfileState(
                coins = 500,
                streakDays = 6,
                lastStudyEpochDay = 100L,
                streakShields = 1,
                timeWarpScrolls = 1,
            ),
        )

        val afterChallenge = GameStateReducer.acceptChapterChallenge(
            state = initialState,
            chapter = ch,
            tier = ChallengeTier.BLITZ,
            nowMs = now,
        ).state
        val originalDeadline = afterChallenge.chapterProgress[ch.id]!!.deadlineEpochMs

        val afterWarp = GameStateReducer.applyTimeWarp(afterChallenge, ch).state
        assertEquals(
            originalDeadline + ParkinsonEngine.TIME_WARP_BONUS_MS,
            afterWarp.chapterProgress[ch.id]?.deadlineEpochMs,
        )
        assertEquals(0, afterWarp.profile.timeWarpScrolls)

        val afterTick = GameStateReducer.evaluateTimeTicks(
            state = afterWarp,
            catalog = catalog,
            nowMs = now + 1000L,
            todayEpochDay = 102L,
        ).state

        assertEquals(6, afterTick.profile.streakDays)
        assertEquals(0, afterTick.profile.streakShields)
    }

    @Test
    fun storePurchaseUnlocksAndEquipsTheme() {
        val state = SavedAppState(profile = UserProfileState(coins = 500))
        val outcome = GameStateReducer.buyOrEquipStoreItem(
            state = state,
            itemId = StoreCatalog.THEME_CRIMSON,
            nowMs = 1_700_000_000_000L,
        )
        assertEquals(180, outcome.state.profile.coins)
        assertTrue(StoreCatalog.THEME_CRIMSON in outcome.state.profile.unlockedThemeIds)
        assertEquals(StoreCatalog.THEME_CRIMSON, outcome.state.profile.equippedThemeId)
    }
}
