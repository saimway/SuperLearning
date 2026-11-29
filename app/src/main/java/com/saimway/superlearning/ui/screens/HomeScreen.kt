package com.saimway.superlearning.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.SubjectGroup
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.CoinEmblem
import com.saimway.superlearning.ui.components.LiquidProgressBar
import com.saimway.superlearning.ui.components.ParkinsonCountdownRing
import com.saimway.superlearning.ui.components.TactileGlowButton
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun HomeScreen(
    snapshot: SuperLearningSnapshot,
    nowEpochMs: Long,
    onOpenCampaign: (SubjectGroup?) -> Unit,
    onOpenChapter: (String) -> Unit,
    onOpenChallengeSheet: (String) -> Unit,
    onResumeLecture: (chapterId: String, lectureId: String) -> Unit,
    onStartAmbush: (chapterId: String, lectureId: String) -> Unit,
    onApplyTimeWarp: (ChapterSpec) -> Unit,
    onOpenStore: () -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val chapters = snapshot.catalog.chapters
    val state = snapshot.appState
    val profile = state.profile

    val activeContracts = remember(chapters, state.chapterProgress) {
        chapters.mapNotNull { ch ->
            val p = state.chapterProgress[ch.id]
            if (p != null && p.status == ContractStatus.ACTIVE) ch to p else null
        }.sortedBy { it.second.deadlineEpochMs }
    }

    val expiredContracts = remember(chapters, state.chapterProgress) {
        chapters.mapNotNull { ch ->
            val p = state.chapterProgress[ch.id]
            if (p != null && p.status == ContractStatus.EXPIRED_PENALTY) ch to p else null
        }
    }

    val ambushQueue = remember(chapters, state.chapterProgress, nowEpochMs) {
        chapters.filter { ch ->
            val p = state.chapterProgress[ch.id]
            p != null && ParkinsonEngine.isAmbushDue(p, nowEpochMs)
        }
    }

    val conqueredCount = remember(state.chapterProgress) {
        state.chapterProgress.values.count { it.status == ContractStatus.CONQUERED }
    }

    val recommendedStarters = remember(chapters, state.chapterProgress) {
        val preferredIds = listOf("physics_1_ch02", "chemistry_2_ch02", "math_1_ch09", "biology_1_ch01")
        val picked = preferredIds.mapNotNull { id ->
            chapters.firstOrNull { ch ->
                ch.id == id && (state.chapterProgress[ch.id]?.status ?: ContractStatus.AVAILABLE) == ContractStatus.AVAILABLE
            }
        }
        if (picked.isNotEmpty()) {
            picked
        } else {
            chapters.filter {
                (state.chapterProgress[it.id]?.status ?: ContractStatus.AVAILABLE) == ContractStatus.AVAILABLE
            }.take(4)
        }
    }

    val doubleElixirRemainingMs = (profile.doubleBoosterUntilEpochMs - nowEpochMs).coerceAtLeast(0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenCampaign(null) },
                containerColor = tokens.surfaceCard,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HSC 28 • PCMB CAMPAIGN",
                            color = tokens.accentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "$conqueredCount / ${chapters.size} Chapters Conquered",
                            color = tokens.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LiquidProgressBar(
                            progress = if (chapters.isEmpty()) 0f else conqueredCount.toFloat() / chapters.size,
                            fillColor = tokens.successMint,
                            height = 8.dp,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                    )
                }
            }
        }

        if (activeContracts.isNotEmpty()) {
            item {
                Text(
                    text = "ACTIVE PARKINSON CHALLENGES",
                    color = tokens.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                )
            }

            items(activeContracts, key = { it.first.id }) { (chapter, progress) ->
                val lectures = remember(chapter, state.customLectures) {
                    GameStateReducer.mergedLecturesFor(chapter, state.customLectures)
                }
                val doneCount = lectures.count { state.lectureProgress[it.id]?.completed == true }
                val nextLecture = lectures.firstOrNull { state.lectureProgress[it.id]?.completed != true }
                    ?: lectures.firstOrNull()
                val totalWindow = (progress.deadlineEpochMs - progress.startedAtEpochMs).coerceAtLeast(1L)
                val remainingMs = (progress.deadlineEpochMs - nowEpochMs).coerceAtLeast(0L)
                val urgency = ParkinsonEngine.urgencyFor(progress, nowEpochMs)
                val maxHp = (lectures.size.coerceAtLeast(1) * 100)

                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenChapter(chapter.id) },
                    borderColor = when (urgency) {
                        com.saimway.superlearning.domain.DeadlineUrgency.CRITICAL -> tokens.dangerCrimson
                        com.saimway.superlearning.domain.DeadlineUrgency.FOCUSED -> tokens.fireFlame
                        else -> tokens.accentPrimary.copy(alpha = 0.6f)
                    },
                    containerColor = tokens.surfaceCardAlt,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tokens.accentPrimary.copy(alpha = 0.16f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = "${progress.tier.title.uppercase()} • ${progress.tier.multiplier}x",
                                            color = tokens.accentPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = chapter.title,
                                    color = tokens.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${chapter.bossName} • $doneCount/${lectures.size} Classes",
                                    color = tokens.textSecondary,
                                    fontSize = 12.sp,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "BOSS HP: ${progress.bossCurrentHp} / $maxHp",
                                    color = tokens.fireFlame,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LiquidProgressBar(
                                    progress = progress.bossCurrentHp.toFloat() / maxHp.toFloat(),
                                    fillColor = tokens.fireFlame,
                                    height = 9.dp,
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            ParkinsonCountdownRing(
                                remainingFraction = remainingMs.toFloat() / totalWindow.toFloat(),
                                countdownText = ParkinsonEngine.formatCountdown(remainingMs),
                                urgency = urgency,
                                ringSize = 106.dp,
                                subLabel = "DEADLINE",
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (nextLecture != null) {
                                TactileGlowButton(
                                    text = "WATCH: ${nextLecture.title}",
                                    onClick = { onResumeLecture(chapter.id, nextLecture.id) },
                                    modifier = Modifier.weight(1f),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = tokens.bgDeep,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )
                            }
                            if (profile.timeWarpScrolls > 0 && !progress.timeWarpUsed) {
                                Surface(
                                    onClick = { onApplyTimeWarp(chapter) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = tokens.accentSecondary.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, tokens.accentSecondary),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = tokens.accentSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "+12h",
                                            color = tokens.textPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = tokens.accentPrimary.copy(alpha = 0.5f),
                    containerColor = tokens.surfaceCardAlt,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        tokens.accentPrimary.copy(alpha = 0.12f),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                            .padding(18.dp),
                    ) {
                        Text(
                            text = "NO ACTIVE MISSION — SPARK YOUR FIRE",
                            color = tokens.accentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pick ONE chapter & lock a Parkinson's deadline.",
                            color = tokens.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Don't stare at 75 chapters. Crush one Boss battle at a time to farm Coins and keep your Fire Streak alive.",
                            color = tokens.textSecondary,
                            fontSize = 13.sp,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        TactileGlowButton(
                            text = "CHOOSE CHAPTER CHALLENGE",
                            onClick = { onOpenCampaign(null) },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = tokens.bgDeep,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
            }
        }

        if (expiredContracts.isNotEmpty()) {
            item {
                val (ch, _) = expiredContracts.first()
                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenChallengeSheet(ch.id) },
                    borderColor = tokens.dangerCrimson,
                    containerColor = tokens.dangerCrimson.copy(alpha = 0.1f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = tokens.dangerCrimson,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Deadline Missed: ${ch.title}",
                                color = tokens.dangerCrimson,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = "Tap to re-lock a tighter Parkinson's window & strike back!",
                                color = tokens.textSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        if (ambushQueue.isNotEmpty()) {
            item {
                val target = ambushQueue.first()
                val firstLec = target.lectures.firstOrNull()
                if (firstLec != null) {
                    BouncyGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onStartAmbush(target.id, firstLec.id) },
                        borderColor = tokens.coinGold,
                        containerColor = tokens.coinGold.copy(alpha = 0.08f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = tokens.coinGold,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AMBUSH RECALL QUIZ READY (+85 Coins)",
                                    color = tokens.coinGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = "Defend ${target.title} to lock memory in long-term storage.",
                                    color = tokens.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = tokens.coinGold,
                            )
                        }
                    }
                }
            }
        }

        item {
            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenStore,
                containerColor = tokens.surfaceCard,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = tokens.shieldCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "x${profile.streakShields}",
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = tokens.accentSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "x${profile.timeWarpScrolls}",
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = tokens.coinGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "50/50 x${profile.armorPiercers}",
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }

                    Text(
                        text = if (doubleElixirRemainingMs > 0L) {
                            "2X • ${ParkinsonEngine.formatShortCountdown(doubleElixirRemainingMs)}"
                        } else {
                            "OPEN STORE →"
                        },
                        color = if (doubleElixirRemainingMs > 0L) tokens.successMint else tokens.accentPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        item {
            Text(
                text = "DAILY DISCIPLINE QUESTS",
                color = tokens.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DailyQuestRow(
                    title = "Ignite Today's Spark (Clear 1 Class + Quiz)",
                    rewardCoins = 40,
                    completed = profile.dailyLecturesCleared >= 1,
                )
                DailyQuestRow(
                    title = "Parkinson Speedrunner (Beat Sprint or Blitz)",
                    rewardCoins = 50,
                    completed = profile.dailyBlitzCleared >= 1,
                )
                DailyQuestRow(
                    title = "Memory Guard (Defend 1 Ambush Review)",
                    rewardCoins = 85,
                    completed = profile.dailyAmbushesCleared >= 1,
                )
            }
        }

        if (recommendedStarters.isNotEmpty()) {
            item {
                Text(
                    text = "QUICK-IGNITE CHAPTERS",
                    color = tokens.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recommendedStarters, key = { it.id }) { ch ->
                        BouncyGlassCard(
                            modifier = Modifier.width(210.dp),
                            onClick = { onOpenChallengeSheet(ch.id) },
                            containerColor = tokens.surfaceCard,
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = ch.paperTitle,
                                    color = tokens.accentPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ch.title,
                                    color = tokens.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CoinEmblem(size = 13.dp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "+${ch.baseCoinReward}",
                                            color = tokens.coinGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = "CHALLENGE →",
                                        color = tokens.successMint,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyQuestRow(
    title: String,
    rewardCoins: Int,
    completed: Boolean,
) {
    val tokens = LocalSuperTokens.current
    BouncyGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        borderColor = if (completed) tokens.successMint.copy(alpha = 0.55f) else tokens.borderSubtle,
        containerColor = tokens.surfaceCard,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (completed) tokens.successMint else tokens.textMuted,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = if (completed) tokens.textSecondary else tokens.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoinEmblem(size = 13.dp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (completed) "DONE" else "+$rewardCoins",
                    color = if (completed) tokens.successMint else tokens.coinGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}
