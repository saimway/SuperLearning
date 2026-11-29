package com.saimway.superlearning

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.ui.AppRoute
import com.saimway.superlearning.ui.SuperLearningViewModel
import com.saimway.superlearning.ui.components.AmbientBackdropGlow
import com.saimway.superlearning.ui.components.ChallengeContractSheet
import com.saimway.superlearning.ui.components.CoinEmblem
import com.saimway.superlearning.ui.components.FloatingDockNavBar
import com.saimway.superlearning.ui.components.ParticleCelebrationOverlay
import com.saimway.superlearning.ui.components.RollingCounterText
import com.saimway.superlearning.ui.components.TactileGlowButton
import com.saimway.superlearning.ui.components.TopCommandHud
import com.saimway.superlearning.ui.screens.CampaignScreen
import com.saimway.superlearning.ui.screens.ChapterDetailScreen
import com.saimway.superlearning.ui.screens.HomeScreen
import com.saimway.superlearning.ui.screens.PlayerScreen
import com.saimway.superlearning.ui.screens.ProfileScreen
import com.saimway.superlearning.ui.screens.QuizScreen
import com.saimway.superlearning.ui.screens.StoreScreen
import com.saimway.superlearning.ui.theme.LocalSuperTokens
import com.saimway.superlearning.ui.theme.SuperLearningTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val vm: SuperLearningViewModel = viewModel()
            val snapshot by vm.snapshot.collectAsStateWithLifecycle()

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            SuperLearningTheme(equippedThemeId = snapshot.appState.profile.equippedThemeId) {
                SuperLearningRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun SuperLearningRoot(vm: SuperLearningViewModel) {
    val tokens = LocalSuperTokens.current
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val nowEpochMs by vm.nowEpochMs.collectAsStateWithLifecycle()
    val backStack by vm.backStack.collectAsStateWithLifecycle()
    val sheetChapterId by vm.contractSheetChapterId.collectAsStateWithLifecycle()
    val burstKey by vm.celebrationBurstKey.collectAsStateWithLifecycle()
    val rewardPopup by vm.activeRewardPopup.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()

    val currentRoute = backStack.lastOrNull() ?: AppRoute.Home
    val isTopLevelTab = currentRoute is AppRoute.Home ||
        currentRoute is AppRoute.Campaign ||
        currentRoute is AppRoute.Store ||
        currentRoute is AppRoute.Profile

    BackHandler(enabled = backStack.size > 1) {
        vm.popRoute()
    }

    LaunchedEffect(toastBanner) {
        if (toastBanner != null) {
            delay(3400L)
            vm.dismissToastBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdropGlow()

        if (!snapshot.isLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = tokens.accentPrimary)
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isTopLevelTab) {
                    TopCommandHud(
                        profile = snapshot.appState.profile,
                        nowEpochMs = nowEpochMs,
                        onCoinsClick = { vm.navigateToRoot(AppRoute.Store) },
                        onRankClick = { vm.navigateToRoot(AppRoute.Profile) },
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240)))
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "routeTransition",
                    ) { route ->
                        when (route) {
                            is AppRoute.Home -> HomeScreen(
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                onOpenCampaign = { subj -> vm.navigateToRoot(AppRoute.Campaign(subj)) },
                                onOpenChapter = { chId -> vm.pushRoute(AppRoute.ChapterDetail(chId)) },
                                onOpenChallengeSheet = { chId -> vm.openChallengeSheet(chId) },
                                onResumeLecture = { chId, lecId -> vm.pushRoute(AppRoute.Player(chId, lecId)) },
                                onStartAmbush = { chId, lecId ->
                                    vm.pushRoute(AppRoute.Quiz(chId, lecId, sprintBeat = true, isAmbush = true))
                                },
                                onApplyTimeWarp = { ch -> vm.applyTimeWarp(ch) },
                                onOpenStore = { vm.navigateToRoot(AppRoute.Store) },
                            )
                            is AppRoute.Campaign -> CampaignScreen(
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                initialSubject = route.subject,
                                onChapterClick = { chId, hasContract ->
                                    vm.openChapterEntry(chId, hasContract)
                                },
                            )
                            is AppRoute.Store -> StoreScreen(
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                onBuyOrEquip = { itemId -> vm.buyOrEquipStoreItem(itemId) },
                            )
                            is AppRoute.Profile -> ProfileScreen(
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                onSyncRemoteCurriculum = { url -> vm.syncRemoteCurriculum(url) },
                                onExportProgress = { vm.exportProgressSnapshot() },
                                onStartAmbush = { chId, lecId ->
                                    vm.pushRoute(AppRoute.Quiz(chId, lecId, sprintBeat = true, isAmbush = true))
                                },
                            )
                            is AppRoute.ChapterDetail -> ChapterDetailScreen(
                                chapterId = route.chapterId,
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                onBack = { vm.popRoute() },
                                onOpenChallengeSheet = { chId -> vm.openChallengeSheet(chId) },
                                onApplyTimeWarp = { ch -> vm.applyTimeWarp(ch) },
                                onWatchLecture = { chId, lecId -> vm.pushRoute(AppRoute.Player(chId, lecId)) },
                                onAttachDriveLink = { lecId, raw -> vm.attachDriveLink(lecId, raw) },
                                onAddCustomLecture = { ch, t, mins, url -> vm.addCustomLecture(ch, t, mins, url) },
                            )
                            is AppRoute.Player -> PlayerScreen(
                                chapterId = route.chapterId,
                                lectureId = route.lectureId,
                                snapshot = snapshot,
                                onBack = { vm.popRoute() },
                                onAttachDriveLink = { lecId, raw -> vm.attachDriveLink(lecId, raw) },
                                onSaveNotes = { lecId, notes -> vm.saveLectureNotes(lecId, notes) },
                                onProceedToQuiz = { chId, lecId, sprintBeat ->
                                    vm.popRoute()
                                    vm.pushRoute(AppRoute.Quiz(chId, lecId, sprintBeat))
                                },
                            )
                            is AppRoute.Quiz -> QuizScreen(
                                chapterId = route.chapterId,
                                lectureId = route.lectureId,
                                sprintBeat = route.sprintBeat,
                                isAmbush = route.isAmbush,
                                snapshot = snapshot,
                                onBack = { vm.popRoute() },
                                onConsumeArmorPiercer = { cb -> vm.consumeArmorPiercer(cb) },
                                onSubmitLectureQuiz = { ch, lec, corr, tot, sprint ->
                                    vm.submitLectureQuiz(ch, lec, corr, tot, sprint)
                                },
                                onCompleteAmbush = { ch, passed ->
                                    vm.completeAmbushQuiz(ch, passed)
                                },
                            )
                        }
                    }
                }
            }

            if (isTopLevelTab) {
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                    FloatingDockNavBar(
                        currentRoute = currentRoute,
                        onSelect = { target -> vm.navigateToRoot(target) },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toastBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            toastBanner?.let { banner ->
                Surface(
                    onClick = { vm.dismissToastBanner() },
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.bgElevated.copy(alpha = 0.96f),
                    border = BorderStroke(
                        1.dp,
                        if (banner.isWarning) tokens.dangerCrimson else tokens.accentPrimary,
                    ),
                    tonalElevation = 10.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (banner.isWarning) Icons.Rounded.Warning else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (banner.isWarning) tokens.dangerCrimson else tokens.accentPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = banner.message,
                            color = tokens.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        ParticleCelebrationOverlay(burstTrigger = burstKey)

        sheetChapterId?.let { chId ->
            val targetChapter = snapshot.catalog.chapters.firstOrNull { it.id == chId }
            if (targetChapter != null) {
                val merged = remember(targetChapter, snapshot.appState.customLectures) {
                    GameStateReducer.mergedLecturesFor(targetChapter, snapshot.appState.customLectures)
                }
                val effective = targetChapter.copy(lectures = merged)
                ChallengeContractSheet(
                    chapter = effective,
                    lectureCount = merged.size,
                    totalMinutes = merged.sumOf { it.durationMinutes },
                    onDismiss = { vm.dismissChallengeSheet() },
                    onIgnite = { tier -> vm.igniteChapterChallenge(effective, tier) },
                )
            }
        }

        rewardPopup?.let { reward ->
            AlertDialog(
                onDismissRequest = { vm.dismissRewardPopup() },
                containerColor = tokens.bgElevated,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (reward.chapterConquered) tokens.coinGold else tokens.successMint,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = reward.title,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = reward.subtitle,
                            color = tokens.textSecondary,
                            fontSize = 13.sp,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.surfaceCard, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoinEmblem(size = 20.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                RollingCounterText(
                                    targetValue = reward.coinsDelta,
                                    prefix = "+",
                                    suffix = " Coins",
                                    color = tokens.coinGold,
                                    style = androidx.compose.ui.text.TextStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                )
                            }
                            RollingCounterText(
                                targetValue = reward.xpDelta,
                                prefix = "+",
                                suffix = " XP",
                                color = tokens.accentPrimary,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                            )
                        }
                    }
                },
                confirmButton = {
                    TactileGlowButton(
                        text = if (reward.chapterConquered) "ONWARD!" else "KEEP FIRE ALIVE",
                        onClick = { vm.dismissRewardPopup() },
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (reward.chapterConquered) tokens.coinGold else tokens.successMint,
                    )
                },
            )
        }
    }
}
