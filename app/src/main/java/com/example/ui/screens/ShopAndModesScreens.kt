package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Skateboarding
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.CityTourStage
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.PowerUpType
import com.example.game.model.StoreOffer
import com.example.ui.MetroDashUiState
import com.example.ui.components.ArcadeActionButton
import com.example.ui.components.OverlayScreenContainer
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MetroCoral
import com.example.ui.theme.MetroCoralDeep
import com.example.ui.theme.MetroCyan
import com.example.ui.theme.MetroCyanDeep
import com.example.ui.theme.MetroGold
import com.example.ui.theme.MetroGoldDeep
import com.example.ui.theme.MetroMint
import com.example.ui.theme.MetroMintDeep
import com.example.ui.theme.MetroViolet
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MutedBlueGrey

@Composable
fun ShopScreen(
    state: MetroDashUiState,
    onUpgradePowerUp: (PowerUpType) -> Unit,
    onBuyBoards: (Int, Int) -> Unit,
    onBuyKeys: (Int, Int) -> Unit,
    onRedeemOffer: (StoreOffer) -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Upgrades, 1=Gear, 2=Store

    OverlayScreenContainer(
        title = "METRO SHOP",
        subtitle = "Upgrade power-ups, refill gear & coin bundles",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose
    ) {
        // Generated Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.2.dp, MetroGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shop_vault_banner),
                contentDescription = "Metro Shop Vault Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(MidnightInk.copy(alpha = 0.86f), Color.Transparent)
                        )
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text("POWER-UP VAULT", style = MaterialTheme.typography.headlineMedium, color = MetroGold)
                    Text("Boost durations up to Level 5", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Tab Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShopTabChip("Power-Ups", selectedTab == 0, Modifier.weight(1f), "tab_shop_powerups") { selectedTab = 0 }
            ShopTabChip("Boost Gear", selectedTab == 1, Modifier.weight(1f), "tab_shop_gear") { selectedTab = 1 }
            ShopTabChip("Store & Ads", selectedTab == 2, Modifier.weight(1f), "tab_shop_store") { selectedTab = 2 }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    items(PowerUpType.entries, key = { it.id }) { type ->
                        val level = state.powerUpUpgrades[type.id] ?: 1
                        val cost = type.upgradeCost(level)
                        val accent = Color(type.accentHex)
                        val dur = type.durationForLevel(level)

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MidnightCard,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accent.copy(alpha = 0.2f))
                                        .border(1.2.dp, accent, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = type.title, tint = accent)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${type.title}  •  Lv.$level", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                    Text(type.description, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                                    Spacer(Modifier.height(6.dp))
                                    // 5-bar upgrade pips
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        for (pip in 1..5) {
                                            Box(
                                                modifier = Modifier
                                                    .width(22.dp)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(if (pip <= level) accent else MidnightSurface)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("${dur}s", style = MaterialTheme.typography.labelSmall, color = accent)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                ArcadeActionButton(
                                    text = if (level >= 5) "MAX" else "$cost",
                                    onClick = { onUpgradePowerUp(type) },
                                    enabled = level < 5,
                                    topColor = MetroGold,
                                    bottomColor = MetroGoldDeep,
                                    modifier = Modifier.width(96.dp),
                                    tag = "upgrade_powerup_${type.id}"
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        ConsumableRowCard(
                            title = "Hoverboard 5-Pack",
                            subtitle = "Stock: ${state.profile.hoverboardCharges} • Surf & survive impacts",
                            priceLabel = "450c",
                            accent = MetroCyan,
                            icon = Icons.Default.Skateboarding,
                            tag = "buy_board_5pack"
                        ) { onBuyBoards(5, 450) }
                    }
                    item {
                        ConsumableRowCard(
                            title = "Hoverboard 15-Pack",
                            subtitle = "Best coin value for endless streak surfers",
                            priceLabel = "1200c",
                            accent = MetroMint,
                            icon = Icons.Default.Skateboarding,
                            tag = "buy_board_15pack"
                        ) { onBuyBoards(15, 1200) }
                    }
                    item {
                        ConsumableRowCard(
                            title = "Revive Key x3",
                            subtitle = "Owned: ${state.profile.keys} • Instant crash recovery",
                            priceLabel = "900c",
                            accent = MetroGold,
                            icon = Icons.Default.Key,
                            tag = "buy_keys_3pack"
                        ) { onBuyKeys(3, 900) }
                    }
                    item {
                        ConsumableRowCard(
                            title = "Revive Key Vault x10",
                            subtitle = "Keep marathon runs alive across all districts",
                            priceLabel = "2500c",
                            accent = MetroViolet,
                            icon = Icons.Default.Shield,
                            tag = "buy_keys_10pack"
                        ) { onBuyKeys(10, 2500) }
                    }
                }

                else -> {
                    items(GameCatalog.storeOffers, key = { it.id }) { offer ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MidnightCard,
                            border = BorderStroke(1.2.dp, offer.accentColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(offer.accentColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (offer.isRewardedAd) Icons.Default.VideoLibrary else Icons.Default.ShoppingBag,
                                        contentDescription = offer.title,
                                        tint = offer.accentColor
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(offer.badge, style = MaterialTheme.typography.labelSmall, color = offer.accentColor)
                                    Text(offer.title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                    Text(offer.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                                }
                                Spacer(Modifier.width(8.dp))
                                ArcadeActionButton(
                                    text = if (state.adBusy) "..." else offer.priceLabel,
                                    onClick = { onRedeemOffer(offer) },
                                    enabled = !state.adBusy,
                                    topColor = offer.accentColor,
                                    bottomColor = offer.accentColor.copy(alpha = 0.72f),
                                    modifier = Modifier.width(124.dp),
                                    tag = "store_offer_${offer.id}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsumableRowCard(
    title: String,
    subtitle: String,
    priceLabel: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onBuy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
            }
            Spacer(Modifier.width(8.dp))
            ArcadeActionButton(
                text = priceLabel,
                onClick = onBuy,
                topColor = MetroGold,
                bottomColor = MetroGoldDeep,
                modifier = Modifier.width(96.dp),
                tag = tag
            )
        }
    }
}

@Composable
private fun ShopTabChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MetroCyan else MidnightCard,
        border = BorderStroke(1.dp, if (selected) CrispWhite else GlassBorder)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MidnightInk else CrispWhite
            )
        }
    }
}

@Composable
fun ModesAndDistrictsScreen(
    state: MetroDashUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectOrBuyDistrict: (String) -> Unit,
    onStartTourStage: (CityTourStage) -> Unit,
    onLaunchSelected: () -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Game Modes, 1 = 7 City Districts, 2 = City Tour 14 Stages

    OverlayScreenContainer(
        title = "MODES & DISTRICTS",
        subtitle = "4 game modes • 7 original 3D city worlds",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose
    ) {
        // City Tour Artwork Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.2.dp, MetroCyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_city_tour_banner),
                contentDescription = "City Tour Skyline Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(MidnightInk.copy(alpha = 0.86f), Color.Transparent)
                        )
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text("WORLD METRO LINES", style = MaterialTheme.typography.headlineMedium, color = MetroCyan)
                    Text("Tour Progress: ${state.profile.completedTourStage} / ${GameCatalog.cityTourStages.size} Stages", style = MaterialTheme.typography.bodyMedium, color = CrispWhite)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShopTabChip("Game Modes", tab == 0, Modifier.weight(1f), "tab_modes") { tab = 0 }
            ShopTabChip("7 Districts", tab == 1, Modifier.weight(1f), "tab_districts") { tab = 1 }
            ShopTabChip("City Tour", tab == 2, Modifier.weight(1f), "tab_tour") { tab = 2 }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            when (tab) {
                0 -> {
                    items(GameMode.entries) { mode ->
                        val selected = state.selectedMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_card_${mode.name}"),
                            shape = RoundedCornerShape(20.dp),
                            color = MidnightCard,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MetroMint else GlassBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.badge, style = MaterialTheme.typography.labelSmall, color = MetroGold)
                                    Text(mode.title, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                                }
                                Spacer(Modifier.width(10.dp))
                                ArcadeActionButton(
                                    text = if (selected) "PLAY" else "SELECT",
                                    onClick = {
                                        onSelectMode(mode)
                                        if (selected) onLaunchSelected()
                                    },
                                    topColor = if (selected) MetroMint else MetroCyan,
                                    bottomColor = if (selected) MetroMintDeep else MetroCyanDeep,
                                    icon = if (selected) Icons.Default.PlayArrow else null,
                                    modifier = Modifier.width(110.dp),
                                    tag = "mode_action_${mode.name}"
                                )
                            }
                        }
                    }
                }

                1 -> {
                    items(GameCatalog.districts, key = { it.id }) { district ->
                        val unlocked = district.unlockCost == 0 || state.unlockedKeys.contains("district:${district.id}")
                        val active = state.profile.selectedDistrictId == district.id

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MidnightCard,
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) district.accentColor else GlassBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(district.accentColor.copy(alpha = 0.24f))
                                        .border(1.5.dp, district.accentColor, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                        contentDescription = district.name,
                                        tint = district.accentColor
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(district.name, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                                    Text(district.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                                }
                                Spacer(Modifier.width(8.dp))
                                ArcadeActionButton(
                                    text = when {
                                        active -> "ACTIVE"
                                        unlocked -> "SELECT"
                                        else -> "${district.unlockCost}"
                                    },
                                    onClick = { onSelectOrBuyDistrict(district.id) },
                                    enabled = !active,
                                    topColor = when {
                                        active -> MetroMint
                                        unlocked -> MetroCyan
                                        else -> MetroCoral
                                    },
                                    bottomColor = when {
                                        active -> MetroMintDeep
                                        unlocked -> MetroCyanDeep
                                        else -> MetroCoralDeep
                                    },
                                    contentColor = if (!unlocked) CrispWhite else MidnightInk,
                                    modifier = Modifier.width(106.dp),
                                    tag = "district_action_${district.id}"
                                )
                            }
                        }
                    }
                }

                else -> {
                    items(GameCatalog.cityTourStages, key = { it.stageNumber }) { stage ->
                        val completed = stage.stageNumber <= state.profile.completedTourStage
                        val unlocked = stage.stageNumber <= state.profile.completedTourStage + 1
                        val district = GameCatalog.districtById(stage.districtId)

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MidnightCard,
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = when {
                                    completed -> MetroMint.copy(alpha = 0.65f)
                                    unlocked -> district.accentColor.copy(alpha = 0.7f)
                                    else -> GlassBorder
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (completed) MetroMint.copy(alpha = 0.22f) else MidnightSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${stage.stageNumber}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (completed) MetroMint else CrispWhite
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stage.title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                    Text(
                                        text = "${district.name} • Goal: ${stage.targetValue} ${stage.goalType.unitLabel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedBlueGrey
                                    )
                                    Text(
                                        text = "Reward: +${stage.rewardCoins} coins • +${stage.rewardXp} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MetroGold
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                ArcadeActionButton(
                                    text = when {
                                        completed -> "REPLAY"
                                        unlocked -> "RACE"
                                        else -> "LOCKED"
                                    },
                                    onClick = { onStartTourStage(stage) },
                                    enabled = unlocked,
                                    topColor = if (completed) MetroCyan else MetroMint,
                                    bottomColor = if (completed) MetroCyanDeep else MetroMintDeep,
                                    modifier = Modifier.width(102.dp),
                                    tag = "tour_stage_${stage.stageNumber}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
