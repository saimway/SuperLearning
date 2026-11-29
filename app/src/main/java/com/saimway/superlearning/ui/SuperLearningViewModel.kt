package com.saimway.superlearning.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.saimway.superlearning.SuperLearningApplication
import com.saimway.superlearning.data.model.ChallengeTier
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.LectureSpec
import com.saimway.superlearning.data.model.SubjectGroup
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.GameNotice
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface AppRoute {
    data object Home : AppRoute
    data class Campaign(val subject: SubjectGroup? = null) : AppRoute
    data object Store : AppRoute
    data object Profile : AppRoute
    data class ChapterDetail(val chapterId: String) : AppRoute
    data class Player(val chapterId: String, val lectureId: String) : AppRoute
    data class Quiz(
        val chapterId: String,
        val lectureId: String,
        val sprintBeat: Boolean,
        val isAmbush: Boolean = false,
    ) : AppRoute
}

class SuperLearningViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as SuperLearningApplication).repository

    val snapshot: StateFlow<SuperLearningSnapshot> = repository.snapshot

    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    private val _backStack = MutableStateFlow<List<AppRoute>>(listOf(AppRoute.Home))
    val backStack: StateFlow<List<AppRoute>> = _backStack.asStateFlow()

    private val _contractSheetChapterId = MutableStateFlow<String?>(null)
    val contractSheetChapterId: StateFlow<String?> = _contractSheetChapterId.asStateFlow()

    private val _celebrationBurstKey = MutableStateFlow(0)
    val celebrationBurstKey: StateFlow<Int> = _celebrationBurstKey.asStateFlow()

    private val _activeRewardPopup = MutableStateFlow<GameNotice.RewardGranted?>(null)
    val activeRewardPopup: StateFlow<GameNotice.RewardGranted?> = _activeRewardPopup.asStateFlow()

    private val _toastBanner = MutableStateFlow<GameNotice.InfoToast?>(null)
    val toastBanner: StateFlow<GameNotice.InfoToast?> = _toastBanner.asStateFlow()

    init {
        viewModelScope.launch {
            var tickCounter = 0
            while (isActive) {
                delay(1000L)
                _nowEpochMs.value = System.currentTimeMillis()
                tickCounter++
                if (tickCounter % 15 == 0) {
                    repository.evaluateDeadlines()
                }
            }
        }

        viewModelScope.launch {
            repository.notices.collect { notice ->
                when (notice) {
                    is GameNotice.RewardGranted -> {
                        _activeRewardPopup.value = notice
                        if (notice.coinsDelta > 15 || notice.chapterConquered) {
                            _celebrationBurstKey.value++
                        }
                    }
                    is GameNotice.ChallengeIgnited -> {
                        _celebrationBurstKey.value++
                        _toastBanner.value = GameNotice.InfoToast(
                            message = "${notice.tier.title} locked: ${notice.windowLabel} to defeat ${notice.bossName}!",
                        )
                    }
                    is GameNotice.InfoToast -> {
                        _toastBanner.value = notice
                        if (!notice.isWarning && notice.message.contains("Unlocked", ignoreCase = true)) {
                            _celebrationBurstKey.value++
                        }
                    }
                }
            }
        }
    }

    fun navigateToRoot(route: AppRoute) {
        _backStack.value = listOf(route)
    }

    fun pushRoute(route: AppRoute) {
        _backStack.value = _backStack.value + route
    }

    fun popRoute(): Boolean {
        val current = _backStack.value
        if (current.size <= 1) return false
        _backStack.value = current.dropLast(1)
        return true
    }

    fun openChapterEntry(chapterId: String, hasActiveOrDoneContract: Boolean) {
        if (hasActiveOrDoneContract) {
            pushRoute(AppRoute.ChapterDetail(chapterId))
        } else {
            _contractSheetChapterId.value = chapterId
        }
    }

    fun openChallengeSheet(chapterId: String) {
        _contractSheetChapterId.value = chapterId
    }

    fun dismissChallengeSheet() {
        _contractSheetChapterId.value = null
    }

    fun igniteChapterChallenge(chapter: ChapterSpec, tier: ChallengeTier) {
        repository.acceptChapterChallenge(chapter, tier)
        _contractSheetChapterId.value = null
        val top = _backStack.value.lastOrNull()
        if (top !is AppRoute.ChapterDetail || top.chapterId != chapter.id) {
            pushRoute(AppRoute.ChapterDetail(chapter.id))
        }
    }

    fun applyTimeWarp(chapter: ChapterSpec) = repository.applyTimeWarp(chapter)

    fun attachDriveLink(lectureId: String, rawInput: String) =
        repository.attachDriveLink(lectureId, rawInput)

    fun saveLectureNotes(lectureId: String, notes: String) =
        repository.saveLectureNotes(lectureId, notes)

    fun addCustomLecture(
        chapter: ChapterSpec,
        title: String,
        durationMinutes: Int,
        driveInput: String,
    ) = repository.addCustomLecture(chapter, title, durationMinutes, driveInput)

    fun consumeArmorPiercer(onResult: (Boolean) -> Unit) =
        repository.consumeArmorPiercer(onResult)

    fun submitLectureQuiz(
        chapter: ChapterSpec,
        lecture: LectureSpec,
        correctCount: Int,
        totalCount: Int,
        sprintBeat: Boolean,
    ) = repository.submitLectureQuiz(chapter, lecture, correctCount, totalCount, sprintBeat)

    fun completeAmbushQuiz(chapter: ChapterSpec, passed: Boolean) =
        repository.completeAmbushQuiz(chapter, passed)

    fun buyOrEquipStoreItem(itemId: String) = repository.buyOrEquipStoreItem(itemId)

    fun syncRemoteCurriculum(url: String) = repository.syncRemoteCurriculum(url)

    fun exportProgressSnapshot(): String = repository.exportProgressSnapshot()

    fun dismissRewardPopup() {
        _activeRewardPopup.value = null
    }

    fun dismissToastBanner() {
        _toastBanner.value = null
    }
}
