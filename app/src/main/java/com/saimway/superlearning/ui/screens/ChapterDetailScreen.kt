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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.LectureSpec
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.DriveUrlParser
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.LiquidProgressBar
import com.saimway.superlearning.ui.components.ParkinsonCountdownRing
import com.saimway.superlearning.ui.components.TactileGlowButton
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun ChapterDetailScreen(
    chapterId: String,
    snapshot: SuperLearningSnapshot,
    nowEpochMs: Long,
    onBack: () -> Unit,
    onOpenChallengeSheet: (String) -> Unit,
    onApplyTimeWarp: (ChapterSpec) -> Unit,
    onWatchLecture: (chapterId: String, lectureId: String) -> Unit,
    onAttachDriveLink: (lectureId: String, rawUrl: String) -> Unit,
    onAddCustomLecture: (chapter: ChapterSpec, title: String, minutes: Int, driveUrl: String) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val chapter = snapshot.catalog.chapters.firstOrNull { it.id == chapterId }
    if (chapter == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Chapter not found", color = tokens.textPrimary)
        }
        return
    }

    val state = snapshot.appState
    val progress = state.chapterProgress[chapter.id]
    val status = progress?.status ?: ContractStatus.AVAILABLE
    val mergedLectures = remember(chapter, state.customLectures) {
        GameStateReducer.mergedLecturesFor(chapter, state.customLectures)
    }
    val maxHp = mergedLectures.size.coerceAtLeast(1) * 100
    val currentHp = progress?.bossCurrentHp ?: maxHp

    var editingDriveLecture by remember { mutableStateOf<LectureSpec?>(null) }
    var showAddLectureDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = tokens.textPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${chapter.paperTitle} • CH ${chapter.chapterNumber}",
                    color = tokens.accentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = chapter.title,
                    color = tokens.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            OutlinedButton(
                onClick = { showAddLectureDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.6f)),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Class", color = tokens.accentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = when (status) {
                        ContractStatus.ACTIVE -> tokens.accentPrimary
                        ContractStatus.CONQUERED -> tokens.successMint
                        ContractStatus.EXPIRED_PENALTY -> tokens.dangerCrimson
                        ContractStatus.AVAILABLE -> tokens.borderSubtle
                    },
                    containerColor = tokens.surfaceCardAlt,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CHAPTER BOSS",
                                    color = tokens.fireFlame,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                )
                                Text(
                                    text = chapter.bossName,
                                    color = tokens.textPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "HP: $currentHp / $maxHp",
                                    color = tokens.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LiquidProgressBar(
                                    progress = currentHp.toFloat() / maxHp.toFloat(),
                                    fillColor = if (status == ContractStatus.CONQUERED) tokens.successMint else tokens.fireFlame,
                                    height = 10.dp,
                                )
                            }

                            if (status == ContractStatus.ACTIVE && progress != null) {
                                Spacer(modifier = Modifier.width(14.dp))
                                val rem = (progress.deadlineEpochMs - nowEpochMs).coerceAtLeast(0L)
                                val total = (progress.deadlineEpochMs - progress.startedAtEpochMs).coerceAtLeast(1L)
                                ParkinsonCountdownRing(
                                    remainingFraction = rem.toFloat() / total.toFloat(),
                                    countdownText = ParkinsonEngine.formatCountdown(rem),
                                    urgency = ParkinsonEngine.urgencyFor(progress, nowEpochMs),
                                    ringSize = 100.dp,
                                    subLabel = progress.tier.name,
                                )
                            }
                        }

                        if (status == ContractStatus.AVAILABLE || status == ContractStatus.EXPIRED_PENALTY) {
                            Spacer(modifier = Modifier.height(14.dp))
                            TactileGlowButton(
                                text = if (status == ContractStatus.EXPIRED_PENALTY) "RE-LOCK PARKINSON CHALLENGE" else "TAKE PARKINSON CHALLENGE",
                                onClick = { onOpenChallengeSheet(chapter.id) },
                                modifier = Modifier.fillMaxWidth(),
                                accentColor = if (status == ContractStatus.EXPIRED_PENALTY) tokens.dangerCrimson else tokens.accentPrimary,
                                leadingIcon = {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.bgDeep, modifier = Modifier.size(18.dp))
                                },
                            )
                        } else if (status == ContractStatus.ACTIVE && progress != null && !progress.timeWarpUsed) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Time-Warp Scrolls in bag: ${state.profile.timeWarpScrolls}",
                                    color = tokens.textMuted,
                                    fontSize = 11.sp,
                                )
                                Surface(
                                    onClick = { onApplyTimeWarp(chapter) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.accentSecondary.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, tokens.accentSecondary),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = tokens.accentSecondary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Use +12h Warp", color = tokens.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "CLASS MISSIONS (${mergedLectures.size})",
                    color = tokens.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                )
            }

            items(mergedLectures, key = { it.id }) { lecture ->
                val lProg = state.lectureProgress[lecture.id]
                val effectiveDriveId = lProg?.customDriveFileId?.takeIf { it.isNotBlank() } ?: lecture.driveFileId
                val hasDriveVideo = effectiveDriveId.isNotBlank()
                val completed = lProg?.completed == true

                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (completed) tokens.successMint.copy(alpha = 0.6f) else tokens.borderSubtle,
                    containerColor = tokens.surfaceCard,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (completed) tokens.successMint.copy(alpha = 0.2f) else tokens.accentPrimary.copy(alpha = 0.16f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (completed) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tokens.successMint, modifier = Modifier.size(17.dp))
                                    } else {
                                        Text(
                                            text = "${lecture.order}",
                                            color = tokens.accentPrimary,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = lecture.title,
                                        color = tokens.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = buildString {
                                            append("${lecture.durationMinutes} min")
                                            append(" • ${lecture.questions.size} Quiz Qs")
                                            if (completed && lProg != null) {
                                                append(" • Best ${lProg.bestQuizScorePercent}%")
                                            }
                                        },
                                        color = tokens.textMuted,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { editingDriveLecture = lecture },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasDriveVideo) tokens.successMint.copy(alpha = 0.6f) else tokens.borderSubtle,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = if (hasDriveVideo) tokens.successMint else tokens.textSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasDriveVideo) "Drive Linked" else "Link Drive",
                                    color = if (hasDriveVideo) tokens.successMint else tokens.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Button(
                                onClick = { onWatchLecture(chapter.id, lecture.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentPrimary,
                                    contentColor = tokens.bgDeep,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (completed) "Rewatch & Quiz" else "Enter Theater",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingDriveLecture?.let { lec ->
        var rawUrl by remember(lec.id) {
            val currentId = state.lectureProgress[lec.id]?.customDriveFileId?.takeIf { it.isNotBlank() } ?: lec.driveFileId
            mutableStateOf(currentId)
        }
        val parsedId = DriveUrlParser.extractFileId(rawUrl)

        AlertDialog(
            onDismissRequest = { editingDriveLecture = null },
            containerColor = tokens.bgElevated,
            title = {
                Text("Link Google Drive Video", color = tokens.textPrimary, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste any Google Drive share link or File ID for '${lec.title}'. Make sure link access is set to 'Anyone with the link can view'.",
                        color = tokens.textSecondary,
                        fontSize = 12.sp,
                    )
                    OutlinedTextField(
                        value = rawUrl,
                        onValueChange = { rawUrl = it },
                        label = { Text("Drive Link or File ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (parsedId != null) {
                        Text(
                            text = "Detected ID: $parsedId",
                            color = tokens.successMint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAttachDriveLink(lec.id, rawUrl)
                        editingDriveLecture = null
                    },
                    enabled = parsedId != null,
                ) {
                    Text("Save Video Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDriveLecture = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAddLectureDialog) {
        var lecTitle by remember { mutableStateOf("") }
        var durationText by remember { mutableStateOf("50") }
        var driveUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddLectureDialog = false },
            containerColor = tokens.bgElevated,
            title = {
                Text("Add Recorded Class", color = tokens.textPrimary, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = lecTitle,
                        onValueChange = { lecTitle = it },
                        label = { Text("Class Title (e.g. Lecture 04: Numerics)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duration (Minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = driveUrl,
                        onValueChange = { driveUrl = it },
                        label = { Text("Google Drive Link (Optional now)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomLecture(
                            chapter,
                            lecTitle,
                            durationText.toIntOrNull() ?: 45,
                            driveUrl,
                        )
                        showAddLectureDialog = false
                    },
                    enabled = lecTitle.isNotBlank(),
                ) {
                    Text("Add to Chapter")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddLectureDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
