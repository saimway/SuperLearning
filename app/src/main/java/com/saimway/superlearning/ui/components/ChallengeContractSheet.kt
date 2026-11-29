package com.saimway.superlearning.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.ChallengeTier
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeContractSheet(
    chapter: ChapterSpec,
    lectureCount: Int,
    totalMinutes: Int,
    onDismiss: () -> Unit,
    onIgnite: (ChallengeTier) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTier by remember(chapter.id) { mutableStateOf(ChallengeTier.LOCK_IN) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.bgElevated,
        contentColor = tokens.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.accentPrimary.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${chapter.paperTitle} • CH ${chapter.chapterNumber}",
                        color = tokens.accentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Text(
                    text = "$lectureCount Classes • ~${totalMinutes}m",
                    color = tokens.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = chapter.title,
                color = tokens.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "Boss Target: ${chapter.bossName} (${lectureCount.coerceAtLeast(1) * 100} HP)",
                color = tokens.fireFlame,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Choose Your Parkinson's Law Deadline",
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Work shrinks to fit a tight deadline. Tighter windows pay way more Coins & XP.",
                color = tokens.textSecondary,
                fontSize = 12.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            ChallengeTier.entries.forEach { tier ->
                val hours = remember(chapter.id, lectureCount, totalMinutes, tier) {
                    ParkinsonEngine.hoursForTier(chapter, tier)
                }
                val isSelected = selectedTier == tier
                val tierAccent = when (tier) {
                    ChallengeTier.BLITZ -> tokens.dangerCrimson
                    ChallengeTier.LOCK_IN -> tokens.accentPrimary
                    ChallengeTier.SIEGE -> tokens.successMint
                }
                val rewardCoins = (chapter.baseCoinReward * tier.multiplier).toInt()

                BouncyGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    onClick = { selectedTier = tier },
                    cornerRadius = 16.dp,
                    borderColor = if (isSelected) tierAccent else tokens.borderSubtle,
                    containerColor = if (isSelected) tierAccent.copy(alpha = 0.12f) else tokens.surfaceCard,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = tierAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${tier.title} (${ParkinsonEngine.formatDurationHours(hours)})",
                                    color = tokens.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tier.subtitle,
                                color = tokens.textSecondary,
                                fontSize = 11.sp,
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tierAccent.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "${tier.multiplier}x",
                                    color = tierAccent,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoinEmblem(size = 13.dp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "+$rewardCoins",
                                    color = tokens.coinGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.dangerCrimson.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, tokens.dangerCrimson.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = tokens.fireFlame,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Stakes: Finish all lectures + quizzes before 00:00:00 to claim full Coin bounty. Miss the clock and the Boss heals 25% HP!",
                        color = tokens.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TactileGlowButton(
                text = "LOCK IN CHALLENGE",
                onClick = { onIgnite(selectedTier) },
                modifier = Modifier.fillMaxWidth(),
                accentColor = when (selectedTier) {
                    ChallengeTier.BLITZ -> tokens.dangerCrimson
                    ChallengeTier.LOCK_IN -> tokens.accentPrimary
                    ChallengeTier.SIEGE -> tokens.successMint
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}
