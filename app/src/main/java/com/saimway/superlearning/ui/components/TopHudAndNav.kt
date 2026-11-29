package com.saimway.superlearning.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.StoreCatalog
import com.saimway.superlearning.data.model.UserProfileState
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.AppRoute
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun TopCommandHud(
    profile: UserProfileState,
    nowEpochMs: Long,
    onCoinsClick: () -> Unit,
    onRankClick: () -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val rank = remember(profile.xp) { ParkinsonEngine.calculateRank(profile.xp) }
    val titleText = remember(profile.equippedTitleId) { StoreCatalog.titleLabel(profile.equippedTitleId) }
    val doubleActive = profile.doubleBoosterUntilEpochMs > nowEpochMs

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onRankClick)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(tokens.accentPrimary, tokens.accentSecondary)),
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = rank.rankCode,
                    color = tokens.bgDeep,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "SuperLearning • Lv.${rank.level}",
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = titleText,
                    color = tokens.accentPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (profile.streakShields > 0) tokens.shieldCyan.copy(alpha = 0.45f) else tokens.borderSubtle,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedFireOrb(
                        streakDays = profile.streakDays,
                        hasShield = profile.streakShields > 0,
                        size = 22.dp,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${profile.streakDays}d",
                        color = if (profile.streakDays > 0) tokens.fireFlame else tokens.textMuted,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                    )
                    if (profile.streakShields > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Shields",
                            tint = tokens.shieldCyan,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            Surface(
                onClick = onCoinsClick,
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceCard,
                border = BorderStroke(1.dp, tokens.coinGold.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoinEmblem(size = 18.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    RollingCounterText(
                        targetValue = profile.coins,
                        color = tokens.coinGold,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                    )
                    if (doubleActive) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(tokens.successMint.copy(alpha = 0.22f))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "2X",
                                color = tokens.successMint,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class NavTabSpec(
    val label: String,
    val icon: ImageVector,
    val route: AppRoute,
    val match: (AppRoute) -> Boolean,
)

@Composable
fun FloatingDockNavBar(
    currentRoute: AppRoute,
    onSelect: (AppRoute) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val haptic = LocalHapticFeedback.current

    val tabs = remember {
        listOf(
            NavTabSpec("Command", Icons.Rounded.Home, AppRoute.Home) { it is AppRoute.Home },
            NavTabSpec("75 Chapters", Icons.Rounded.Map, AppRoute.Campaign()) { it is AppRoute.Campaign },
            NavTabSpec("Store", Icons.Rounded.Storefront, AppRoute.Store) { it is AppRoute.Store },
            NavTabSpec("Arsenal", Icons.Rounded.Person, AppRoute.Profile) { it is AppRoute.Profile },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tokens.bgElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, tokens.borderSubtle),
            tonalElevation = 8.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = tab.match(currentRoute)
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.04f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "navScale",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) tokens.accentPrimary else tokens.textMuted,
                        label = "navTint",
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) tokens.accentPrimary.copy(alpha = 0.14f) else Color.Transparent,
                        label = "navBg",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(pillBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(tab.route)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
