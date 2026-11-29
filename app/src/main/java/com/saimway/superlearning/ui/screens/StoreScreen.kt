package com.saimway.superlearning.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.saimway.superlearning.data.model.StoreCatalog
import com.saimway.superlearning.data.model.StoreItemCategory
import com.saimway.superlearning.data.model.StoreItemSpec
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.CoinEmblem
import com.saimway.superlearning.ui.components.RollingCounterText
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun StoreScreen(
    snapshot: SuperLearningSnapshot,
    nowEpochMs: Long,
    onBuyOrEquip: (String) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val profile = snapshot.appState.profile
    var selectedCategory by remember { mutableStateOf(StoreItemCategory.CONSUMABLE) }

    val itemsInCategory = remember(selectedCategory) {
        StoreCatalog.items.filter { it.category == selectedCategory }
    }
    val doubleRemaining = (profile.doubleBoosterUntilEpochMs - nowEpochMs).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = tokens.coinGold.copy(alpha = 0.5f),
                containerColor = tokens.surfaceCardAlt,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "THE ARMORY & VAULT",
                            color = tokens.coinGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = "Spend Coins on real power-ups & skins",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                        )
                        if (doubleRemaining > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "2X ELIXIR ACTIVE • ${ParkinsonEngine.formatShortCountdown(doubleRemaining)}",
                                color = tokens.successMint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoinEmblem(size = 26.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        RollingCounterText(
                            targetValue = profile.coins,
                            color = tokens.coinGold,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoreItemCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    val bg by animateColorAsState(if (active) tokens.accentPrimary else tokens.surfaceCard, label = "catBg")
                    val fg by animateColorAsState(if (active) tokens.bgDeep else tokens.textSecondary, label = "catFg")

                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.dp, if (active) tokens.accentPrimary else tokens.borderSubtle),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when (cat) {
                                    StoreItemCategory.CONSUMABLE -> "Power-Ups"
                                    StoreItemCategory.THEME -> "HUD Skins"
                                    StoreItemCategory.TITLE -> "Titles"
                                },
                                color = fg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(itemsInCategory, key = { it.id }) { item ->
                val isOwned = when (item.category) {
                    StoreItemCategory.THEME -> item.id in profile.unlockedThemeIds
                    StoreItemCategory.TITLE -> item.id in profile.unlockedTitleIds
                    StoreItemCategory.CONSUMABLE -> false
                }
                val isEquipped = when (item.category) {
                    StoreItemCategory.THEME -> profile.equippedThemeId == item.id
                    StoreItemCategory.TITLE -> profile.equippedTitleId == item.id
                    StoreItemCategory.CONSUMABLE -> false
                }
                val ownedCount = when (item.id) {
                    StoreCatalog.ITEM_STREAK_SHIELD -> profile.streakShields
                    StoreCatalog.ITEM_TIME_WARP -> profile.timeWarpScrolls
                    StoreCatalog.ITEM_ARMOR_PIERCER -> profile.armorPiercers
                    else -> 0
                }

                StoreItemCard(
                    item = item,
                    userCoins = profile.coins,
                    isOwned = isOwned,
                    isEquipped = isEquipped,
                    ownedCount = ownedCount,
                    onAction = { onBuyOrEquip(item.id) },
                )
            }
        }
    }
}

@Composable
private fun StoreItemCard(
    item: StoreItemSpec,
    userCoins: Int,
    isOwned: Boolean,
    isEquipped: Boolean,
    ownedCount: Int,
    onAction: () -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val canAfford = userCoins >= item.costCoins

    BouncyGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = when {
            isEquipped -> tokens.successMint
            isOwned -> tokens.accentPrimary.copy(alpha = 0.6f)
            else -> tokens.borderSubtle
        },
        containerColor = tokens.surfaceCard,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceCardAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (item.category) {
                            StoreItemCategory.THEME -> ThemeSwatchDots(item.id)
                            StoreItemCategory.TITLE -> Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = tokens.coinGold)
                            StoreItemCategory.CONSUMABLE -> Icon(
                                imageVector = when (item.id) {
                                    StoreCatalog.ITEM_STREAK_SHIELD -> Icons.Rounded.Shield
                                    StoreCatalog.ITEM_TIME_WARP -> Icons.Rounded.Timer
                                    else -> Icons.Rounded.Bolt
                                },
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = item.name,
                                color = tokens.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tokens.accentPrimary.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = item.badgeTag,
                                    color = tokens.accentPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            if (item.category == StoreItemCategory.CONSUMABLE && ownedCount > 0) {
                                Text(
                                    text = "In Bag: x$ownedCount",
                                    color = tokens.successMint,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.description,
                color = tokens.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isOwned) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoinEmblem(size = 16.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${item.costCoins} Coins",
                            color = if (canAfford) tokens.coinGold else tokens.dangerCrimson,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tokens.successMint, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isEquipped) "Currently Equipped" else "Unlocked",
                            color = tokens.successMint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Button(
                    onClick = onAction,
                    enabled = if (isOwned) !isEquipped else canAfford,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOwned) tokens.accentPrimary else tokens.coinGold,
                        contentColor = tokens.bgDeep,
                    ),
                ) {
                    Text(
                        text = when {
                            isEquipped -> "EQUIPPED"
                            isOwned -> "EQUIP"
                            else -> "BUY"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchDots(themeId: String) {
    val (c1, c2) = when (themeId) {
        StoreCatalog.THEME_CRIMSON -> Color(0xFFFF2E63) to Color(0xFFFFD54F)
        StoreCatalog.THEME_EMERALD -> Color(0xFF00FFA3) to Color(0xFF18FFFF)
        StoreCatalog.THEME_SOLAR -> Color(0xFFFFD740) to Color(0xFFFF6D00)
        else -> Color(0xFF00E5FF) to Color(0xFF7C4DFF)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(c1)
                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(c2)
                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
        )
    }
}
