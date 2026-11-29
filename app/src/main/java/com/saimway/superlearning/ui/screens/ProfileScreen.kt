package com.saimway.superlearning.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.StoreCatalog
import com.saimway.superlearning.data.model.SubjectGroup
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.LiquidProgressBar
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun ProfileScreen(
    snapshot: SuperLearningSnapshot,
    nowEpochMs: Long,
    onSyncRemoteCurriculum: (String) -> Unit,
    onExportProgress: () -> String,
    onStartAmbush: (chapterId: String, lectureId: String) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val context = LocalContext.current
    val profile = snapshot.appState.profile
    val chapters = snapshot.catalog.chapters
    val progressMap = snapshot.appState.chapterProgress
    val rank = remember(profile.xp) { ParkinsonEngine.calculateRank(profile.xp) }

    var remoteUrl by remember(profile.remoteCurriculumUrl) { mutableStateOf(profile.remoteCurriculumUrl) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val ambushDue = remember(chapters, progressMap, nowEpochMs) {
        chapters.filter { ch ->
            val p = progressMap[ch.id]
            p != null && ParkinsonEngine.isAmbushDue(p, nowEpochMs)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = tokens.accentPrimary.copy(alpha = 0.6f),
                containerColor = tokens.surfaceCardAlt,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(tokens.accentPrimary, tokens.accentSecondary))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = rank.rankCode,
                                color = tokens.bgDeep,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rank.rankTitle} • Level ${rank.level}",
                                color = tokens.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = StoreCatalog.titleLabel(profile.equippedTitleId),
                                color = tokens.accentPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "XP: ${rank.currentLevelXp} / ${rank.nextLevelXp} (Total ${profile.xp})",
                                color = tokens.textSecondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LiquidProgressBar(
                        progress = rank.currentLevelXp.toFloat() / rank.nextLevelXp.toFloat(),
                        fillColor = tokens.accentPrimary,
                        height = 9.dp,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatMiniCard("Best Fire", "${profile.bestStreakDays}d", tokens.fireFlame, Modifier.weight(1f))
                StatMiniCard("Focus Mins", "${profile.totalStudyMinutes}m", tokens.accentPrimary, Modifier.weight(1f))
                StatMiniCard(
                    "Conquered",
                    "${progressMap.values.count { it.status == ContractStatus.CONQUERED }}/${chapters.size}",
                    tokens.successMint,
                    Modifier.weight(1f),
                )
            }
        }

        item {
            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = tokens.surfaceCard,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "PCMB SUBJECT CONQUEST",
                        color = tokens.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    )
                    SubjectGroup.entries.forEach { subj ->
                        val subjCh = chapters.filter { it.subjectGroup == subj }
                        val done = subjCh.count { progressMap[it.id]?.status == ContractStatus.CONQUERED }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(subj.displayName, color = tokens.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("$done / ${subjCh.size}", color = tokens.accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            LiquidProgressBar(
                                progress = if (subjCh.isEmpty()) 0f else done.toFloat() / subjCh.size.toFloat(),
                                fillColor = when (subj) {
                                    SubjectGroup.PHYSICS -> tokens.accentPrimary
                                    SubjectGroup.CHEMISTRY -> tokens.fireFlame
                                    SubjectGroup.MATH -> tokens.accentSecondary
                                    SubjectGroup.BIOLOGY -> tokens.successMint
                                },
                                height = 8.dp,
                            )
                        }
                    }
                }
            }
        }

        if (ambushDue.isNotEmpty()) {
            item {
                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = tokens.coinGold.copy(alpha = 0.6f),
                    containerColor = tokens.surfaceCard,
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.coinGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SPACED REPETITION AMBUSHES (${ambushDue.size})",
                                color = tokens.coinGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        ambushDue.take(3).forEach { ch ->
                            val lec = ch.lectures.firstOrNull()
                            if (lec != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(ch.title, color = tokens.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    OutlinedButton(
                                        onClick = { onStartAmbush(ch.id, lec.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, tokens.coinGold),
                                    ) {
                                        Text("Defend", color = tokens.coinGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = tokens.surfaceCard,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "CLOUD SYLLABUS SYNC & BACKUP",
                        color = tokens.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "Optionally host a custom curriculum.json on GitHub Raw to sync all 75 Drive playlists & extra quizzes in 1 tap without rebuilding the APK.",
                        color = tokens.textMuted,
                        fontSize = 11.sp,
                    )
                    OutlinedTextField(
                        value = remoteUrl,
                        onValueChange = { remoteUrl = it },
                        placeholder = { Text("https://raw.githubusercontent.com/.../curriculum.json", fontSize = 11.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onSyncRemoteCurriculum(remoteUrl) },
                            enabled = remoteUrl.startsWith("https://"),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Sync JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val data = onExportProgress()
                                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                manager.setPrimaryClip(ClipData.newPlainText("SuperLearning Backup", data))
                                copiedFeedback = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (copiedFeedback) "Copied!" else "Copy Backup",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSuperTokens.current
    BouncyGlassCard(
        modifier = modifier,
        containerColor = tokens.surfaceCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = label,
                color = tokens.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
