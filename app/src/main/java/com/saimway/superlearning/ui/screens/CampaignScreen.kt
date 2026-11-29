package com.saimway.superlearning.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.SubjectGroup
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.CoinEmblem
import com.saimway.superlearning.ui.components.LiquidProgressBar
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun CampaignScreen(
    snapshot: SuperLearningSnapshot,
    nowEpochMs: Long,
    initialSubject: SubjectGroup?,
    onChapterClick: (chapterId: String, hasContract: Boolean) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    var selectedSubject by remember(initialSubject) { mutableStateOf<SubjectGroup?>(initialSubject) }
    var paperFilter by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    val allChapters = snapshot.catalog.chapters
    val progressMap = snapshot.appState.chapterProgress

    val filtered = remember(allChapters, selectedSubject, paperFilter, query) {
        allChapters.filter { ch ->
            val matchSubj = selectedSubject == null || ch.subjectGroup == selectedSubject
            val matchPaper = paperFilter == 0 || ch.paperNumber == paperFilter
            val q = query.trim()
            val matchQuery = q.isEmpty() ||
                ch.title.contains(q, ignoreCase = true) ||
                ch.bossName.contains(q, ignoreCase = true) ||
                ch.paperTitle.contains(q, ignoreCase = true)
            matchSubj && matchPaper && matchQuery
        }
    }

    val conqueredTotal = progressMap.values.count { it.status == ContractStatus.CONQUERED }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "75-CHAPTER CAMPAIGN",
                        color = tokens.accentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "Tap any chapter to accept a challenge",
                        color = tokens.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.surfaceCard,
                    border = BorderStroke(1.dp, tokens.borderSubtle),
                ) {
                    Text(
                        text = "$conqueredTotal / ${allChapters.size}",
                        color = tokens.successMint,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search chapter or boss...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.textMuted)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = tokens.textMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accentPrimary,
                    unfocusedBorderColor = tokens.borderSubtle,
                    focusedContainerColor = tokens.surfaceCard,
                    unfocusedContainerColor = tokens.surfaceCard,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SubjectPillChip(
                    label = "All (${allChapters.size})",
                    icon = Icons.Rounded.Bolt,
                    selected = selectedSubject == null,
                    onClick = { selectedSubject = null },
                )
            }
            items(SubjectGroup.entries) { subj ->
                val count = allChapters.count { it.subjectGroup == subj }
                SubjectPillChip(
                    label = "${subj.displayName} ($count)",
                    icon = subjectIcon(subj),
                    selected = selectedSubject == subj,
                    onClick = { selectedSubject = subj },
                )
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(0 to "All Papers", 1 to "1st Paper", 2 to "2nd Paper").forEach { (paperVal, label) ->
                FilterChip(
                    selected = paperFilter == paperVal,
                    onClick = { paperFilter = paperVal },
                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accentPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = tokens.accentPrimary,
                        containerColor = tokens.surfaceCard,
                        labelColor = tokens.textSecondary,
                    ),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.id }) { chapter ->
                val progress = progressMap[chapter.id]
                val status = progress?.status ?: ContractStatus.AVAILABLE
                val mergedLectures = remember(chapter, snapshot.appState.customLectures) {
                    GameStateReducer.mergedLecturesFor(chapter, snapshot.appState.customLectures)
                }
                val doneLectures = mergedLectures.count {
                    snapshot.appState.lectureProgress[it.id]?.completed == true
                }
                val maxHp = (mergedLectures.size.coerceAtLeast(1) * 100)
                val currentHp = progress?.bossCurrentHp ?: maxHp
                val hasActiveOrDone = status == ContractStatus.ACTIVE || status == ContractStatus.CONQUERED

                val accent = when (status) {
                    ContractStatus.ACTIVE -> tokens.accentPrimary
                    ContractStatus.CONQUERED -> tokens.successMint
                    ContractStatus.EXPIRED_PENALTY -> tokens.dangerCrimson
                    ContractStatus.AVAILABLE -> tokens.borderSubtle
                }

                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onChapterClick(chapter.id, hasActiveOrDone) },
                    borderColor = if (status == ContractStatus.AVAILABLE) tokens.borderSubtle else accent.copy(alpha = 0.7f),
                    containerColor = tokens.surfaceCard,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(tokens.surfaceCardAlt)
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "${chapter.subjectGroup.shortCode}-${chapter.paperNumber} • CH ${chapter.chapterNumber}",
                                        color = tokens.accentPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Text(
                                    text = "$doneLectures/${mergedLectures.size} Classes",
                                    color = tokens.textMuted,
                                    fontSize = 11.sp,
                                )
                            }

                            when (status) {
                                ContractStatus.ACTIVE -> {
                                    val rem = ((progress?.deadlineEpochMs ?: 0L) - nowEpochMs).coerceAtLeast(0L)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = tokens.fireFlame,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = ParkinsonEngine.formatShortCountdown(rem),
                                            color = tokens.fireFlame,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                                ContractStatus.CONQUERED -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = tokens.successMint,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "CONQUERED",
                                            color = tokens.successMint,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                    }
                                }
                                ContractStatus.EXPIRED_PENALTY -> {
                                    Text(
                                        text = "MISSED • RE-CHALLENGE",
                                        color = tokens.dangerCrimson,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                                ContractStatus.AVAILABLE -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CoinEmblem(size = 13.dp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "+${chapter.baseCoinReward}",
                                            color = tokens.coinGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = chapter.title,
                            color = tokens.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Boss: ${chapter.bossName}",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                        )

                        if (status == ContractStatus.ACTIVE || status == ContractStatus.EXPIRED_PENALTY) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LiquidProgressBar(
                                progress = currentHp.toFloat() / maxHp.toFloat(),
                                fillColor = if (status == ContractStatus.ACTIVE) tokens.fireFlame else tokens.dangerCrimson,
                                height = 7.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectPillChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val bg by animateColorAsState(
        if (selected) tokens.accentPrimary else tokens.surfaceCard,
        label = "subjBg",
    )
    val fg by animateColorAsState(
        if (selected) tokens.bgDeep else tokens.textSecondary,
        label = "subjFg",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, if (selected) tokens.accentPrimary else tokens.borderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

private fun subjectIcon(group: SubjectGroup): ImageVector = when (group) {
    SubjectGroup.PHYSICS -> Icons.Rounded.Bolt
    SubjectGroup.CHEMISTRY -> Icons.Rounded.Science
    SubjectGroup.MATH -> Icons.Rounded.Functions
    SubjectGroup.BIOLOGY -> Icons.Rounded.Biotech
}
