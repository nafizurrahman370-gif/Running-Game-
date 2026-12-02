package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Skateboarding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.model.GameCatalog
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
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MutedBlueGrey

@Composable
fun CharacterSelectionScreen(
    state: MetroDashUiState,
    onSelectOrBuyCharacter: (String) -> Unit,
    onSelectOrBuyOutfit: (String, String) -> Unit,
    onUpgradeCharacter: (String) -> Unit,
    onClose: () -> Unit
) {
    var inspectedCharId by remember(state.profile.selectedCharacterId) {
        mutableStateOf(state.profile.selectedCharacterId)
    }
    val inspected = GameCatalog.characterById(inspectedCharId)
    val isUnlocked = state.unlockedKeys.contains("char:${inspected.id}")
    val isEquipped = state.profile.selectedCharacterId == inspected.id
    val charLevel = state.characterUpgrades[inspected.id] ?: 1
    val upgradeCost = charLevel * 900

    OverlayScreenContainer(
        title = "RUNNERS",
        subtitle = "8 original runners • outfits & upgrades",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose,
        transparentTopHeightDp = 160
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            // Character Horizontal Roster Strip
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(GameCatalog.characters, key = { it.id }) { spec ->
                        val unlocked = state.unlockedKeys.contains("char:${spec.id}")
                        val selected = spec.id == inspected.id
                        val equipped = spec.id == state.profile.selectedCharacterId
                        val accent = spec.outfits.first().accentColor

                        Surface(
                            modifier = Modifier
                                .width(102.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    inspectedCharId = spec.id
                                    if (unlocked) onSelectOrBuyCharacter(spec.id)
                                }
                                .testTag("character_card_${spec.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) MidnightCard else MidnightSurface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accent else GlassBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.22f))
                                        .border(1.5.dp, accent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Default.Person else Icons.Default.Lock,
                                        contentDescription = spec.name,
                                        tint = if (unlocked) accent else MutedBlueGrey,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = spec.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        equipped -> "EQUIPPED"
                                        unlocked -> "OWNED"
                                        else -> "${spec.price}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        equipped -> MetroMint
                                        unlocked -> MetroCyan
                                        else -> MetroGold
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Inspected Character Detail Card
            item {
                val accent = inspected.outfits.first().accentColor
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MidnightCard,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inspected.name, style = MaterialTheme.typography.headlineMedium, color = CrispWhite)
                                Text("${inspected.role} • ${inspected.bonusLabel}", style = MaterialTheme.typography.labelLarge, color = accent)
                            }
                            if (isUnlocked) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MetroGold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, MetroGold.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "LV.$charLevel / 5",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MetroGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(inspected.bio, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)

                        Spacer(Modifier.height(14.dp))
                        Text("OUTFITS", style = MaterialTheme.typography.labelSmall, color = MutedBlueGrey)
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            inspected.outfits.forEach { outfit ->
                                val outfitOwned = outfit.price == 0 || state.unlockedKeys.contains("outfit:${outfit.id}")
                                val outfitActive = isEquipped && state.profile.selectedOutfitId == outfit.id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectOrBuyOutfit(inspected.id, outfit.id) }
                                        .testTag("outfit_${outfit.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (outfitActive) outfit.accentColor.copy(alpha = 0.22f) else MidnightSurface,
                                    border = BorderStroke(
                                        width = if (outfitActive) 1.8.dp else 1.dp,
                                        color = if (outfitActive) outfit.accentColor else GlassBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(outfit.accentColor)
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = outfit.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrispWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                outfitActive -> "ACTIVE"
                                                outfitOwned -> "SELECT"
                                                else -> "${outfit.price}c"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (outfitOwned) MetroMint else MetroGold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isUnlocked) {
                                ArcadeActionButton(
                                    text = "UNLOCK FOR ${inspected.price} COINS",
                                    onClick = { onSelectOrBuyCharacter(inspected.id) },
                                    topColor = MetroGold,
                                    bottomColor = MetroGoldDeep,
                                    contentColor = MidnightInk,
                                    icon = Icons.Default.MonetizationOn,
                                    modifier = Modifier.fillMaxWidth(),
                                    tag = "unlock_character_button"
                                )
                            } else {
                                if (!isEquipped) {
                                    ArcadeActionButton(
                                        text = "EQUIP",
                                        onClick = { onSelectOrBuyCharacter(inspected.id) },
                                        topColor = MetroMint,
                                        bottomColor = MetroMintDeep,
                                        icon = Icons.Default.CheckCircle,
                                        modifier = Modifier.weight(1f),
                                        tag = "equip_character_button"
                                    )
                                }
                                ArcadeActionButton(
                                    text = if (charLevel >= 5) "MAX LEVEL" else "UPGRADE ($upgradeCost)",
                                    onClick = { onUpgradeCharacter(inspected.id) },
                                    enabled = charLevel < 5,
                                    topColor = MetroCyan,
                                    bottomColor = MetroCyanDeep,
                                    icon = Icons.Default.ArrowUpward,
                                    modifier = Modifier.weight(1f),
                                    tag = "upgrade_character_button"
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
fun HoverboardSelectionScreen(
    state: MetroDashUiState,
    onSelectOrBuyBoard: (String) -> Unit,
    onBuyBoardPack: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    OverlayScreenContainer(
        title = "HOVERBOARDS",
        subtitle = "Double-tap during runs to surf & absorb crashes",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose,
        transparentTopHeightDp = 110
    ) {
        // Charge Refill Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightCard,
            border = BorderStroke(1.2.dp, MetroCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Skateboarding, contentDescription = null, tint = MetroCyan, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("BOARD STOCK: ${state.profile.hoverboardCharges}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("Double-tap mid-run to activate", style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                    }
                }
                ArcadeActionButton(
                    text = "+3 (300c)",
                    onClick = { onBuyBoardPack(3, 300) },
                    topColor = MetroGold,
                    bottomColor = MetroGoldDeep,
                    modifier = Modifier.width(118.dp),
                    tag = "buy_boards_quick_button"
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(GameCatalog.hoverboards, key = { it.id }) { board ->
                val unlocked = board.price == 0 || state.unlockedKeys.contains("board:${board.id}")
                val equipped = state.profile.selectedHoverboardId == board.id

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MidnightCard,
                    border = BorderStroke(
                        width = if (equipped) 2.dp else 1.dp,
                        color = if (equipped) board.accentColor else GlassBorder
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
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(board.accentColor.copy(alpha = 0.22f))
                                .border(1.5.dp, board.accentColor, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Default.Bolt else Icons.Default.Lock,
                                contentDescription = board.name,
                                tint = board.accentColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(board.name, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                            Text(board.tagline, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = board.accentColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = board.perk.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = board.accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        ArcadeActionButton(
                            text = when {
                                equipped -> "EQUIPPED"
                                unlocked -> "EQUIP"
                                else -> "${board.price}"
                            },
                            onClick = { onSelectOrBuyBoard(board.id) },
                            enabled = !equipped,
                            topColor = when {
                                equipped -> MetroMint
                                unlocked -> MetroCyan
                                else -> MetroCoral
                            },
                            bottomColor = when {
                                equipped -> MetroMintDeep
                                unlocked -> MetroCyanDeep
                                else -> MetroCoralDeep
                            },
                            contentColor = if (!unlocked) CrispWhite else MidnightInk,
                            modifier = Modifier.width(114.dp),
                            tag = "board_action_${board.id}"
                        )
                    }
                }
            }
        }
    }
}
