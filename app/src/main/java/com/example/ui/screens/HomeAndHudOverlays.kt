package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Skateboarding
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SaveRepository
import com.example.game.engine.PlayPhase
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.ui.MetroDashUiState
import com.example.ui.OverlayScreen
import com.example.ui.components.ArcadeActionButton
import com.example.ui.components.CurrencyPill
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MetroCoral
import com.example.ui.theme.MetroCoralDeep
import com.example.ui.theme.MetroCyan
import com.example.ui.theme.MetroCyanDeep
import com.example.ui.theme.MetroGold
import com.example.ui.theme.MetroGoldDeep
import com.example.ui.theme.MetroMagenta
import com.example.ui.theme.MetroMint
import com.example.ui.theme.MetroMintDeep
import com.example.ui.theme.MetroViolet
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MutedBlueGrey

@Composable
fun HomeOverlay(
    state: MetroDashUiState,
    onPlay: () -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit
) {
    val district = GameCatalog.districtById(state.profile.selectedDistrictId)
    val character = GameCatalog.characterById(state.profile.selectedCharacterId)
    val (xpCur, xpNeed) = SaveRepository.xpProgressInCurrentLevel(state.profile.xp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD bar: Level + Currencies + Daily Gift + Settings
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Player Level Pill
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MidnightInk.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, MetroCyan.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MetroCyan),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${state.profile.level}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MidnightInk
                                )
                            }
                            Spacer(Modifier.width(7.dp))
                            Column {
                                Text(
                                    text = "LV.${state.profile.level}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrispWhite
                                )
                                LinearProgressIndicator(
                                    progress = { (xpCur.toFloat() / xpNeed.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MetroGold,
                                    trackColor = MidnightCard
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyPill(
                            value = "${state.profile.coins}",
                            icon = Icons.Default.MonetizationOn,
                            iconTint = MetroGold
                        )
                        CurrencyPill(
                            value = "${state.profile.keys}",
                            icon = Icons.Default.Key,
                            iconTint = MetroCyan
                        )
                        Box {
                            IconButton(
                                onClick = { onOpenOverlay(OverlayScreen.DAILY_REWARDS) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MidnightInk.copy(alpha = 0.82f))
                                    .border(1.dp, MetroGold.copy(alpha = 0.6f), CircleShape)
                                    .testTag("daily_rewards_button")
                            ) {
                                Icon(Icons.Default.CardGiftcard, contentDescription = "Daily Rewards", tint = MetroGold)
                            }
                            if (state.canClaimDailyReward) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(DangerRed)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onOpenOverlay(OverlayScreen.SETTINGS) },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MidnightInk.copy(alpha = 0.82f))
                                .border(1.dp, GlassBorder, CircleShape)
                                .testTag("settings_button")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = CrispWhite)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Stylized Game Title Emblem
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "METRO DASH",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                        color = CrispWhite
                    )
                    Spacer(Modifier.height(6.dp))
                    // Tappable District & Mode Selector Pill
                    Surface(
                        modifier = Modifier
                            .clickable { onOpenOverlay(OverlayScreen.MODES_DISTRICTS) }
                            .testTag("district_mode_pill"),
                        shape = RoundedCornerShape(50),
                        color = MidnightInk.copy(alpha = 0.78f),
                        border = BorderStroke(1.2.dp, district.accentColor.copy(alpha = 0.8f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = district.accentColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${district.name}  •  ${state.selectedMode.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite
                            )
                        }
                    }
                    if (state.profile.highScore > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "BEST SCORE: ${state.profile.highScore}  •  ${character.name.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetroGold
                        )
                    }
                }
            }

            // Bottom Action Deck (leaving center wide open for the live 3D Runner showcase!)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Swipe to dodge • Double tap for Hoverboard",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispWhite.copy(alpha = 0.88f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MidnightInk.copy(alpha = 0.62f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                )
                Spacer(Modifier.height(12.dp))

                ArcadeActionButton(
                    text = "TAP TO PLAY",
                    onClick = onPlay,
                    topColor = MetroMint,
                    bottomColor = MetroMintDeep,
                    contentColor = MidnightInk,
                    icon = Icons.Default.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(60.dp),
                    tag = "play_button"
                )

                Spacer(Modifier.height(14.dp))

                // 6-item sleek arcade dock
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MidnightInk.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        HomeDockItem("Runners", Icons.Default.Person, MetroCyan, tag = "dock_runners") {
                            onOpenOverlay(OverlayScreen.CHARACTERS)
                        }
                        HomeDockItem("Boards", Icons.Default.Skateboarding, MetroCoral, tag = "dock_boards") {
                            onOpenOverlay(OverlayScreen.HOVERBOARDS)
                        }
                        HomeDockItem("Shop", Icons.Default.ShoppingCart, MetroGold, tag = "dock_shop") {
                            onOpenOverlay(OverlayScreen.SHOP)
                        }
                        HomeDockItem(
                            label = "Missions",
                            icon = Icons.Default.Flag,
                            tint = MetroMint,
                            badgeCount = state.claimableRewardsCount,
                            tag = "dock_missions"
                        ) {
                            onOpenOverlay(OverlayScreen.MISSIONS)
                        }
                        HomeDockItem("Modes", Icons.Default.Map, MetroViolet, tag = "dock_modes") {
                            onOpenOverlay(OverlayScreen.MODES_DISTRICTS)
                        }
                        HomeDockItem("Ranks", Icons.Default.Leaderboard, MetroMagenta, tag = "dock_ranks") {
                            onOpenOverlay(OverlayScreen.LEADERBOARD)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDockItem(
    label: String,
    icon: ImageVector,
    tint: Color,
    badgeCount: Int = 0,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tint.copy(alpha = 0.18f))
                        .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                }
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(DangerRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$badgeCount",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CrispWhite
            )
        }
    }
}

@Composable
fun GameplayHudOverlay(
    state: MetroDashUiState,
    onPause: () -> Unit,
    onTriggerHoverboard: () -> Unit
) {
    val hud = state.hud
    BackHandler(enabled = hud.phase == PlayPhase.PLAYING, onBack = onPause)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Top HUD Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Pause + Mode Timer / Tour Progress
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MidnightInk.copy(alpha = 0.78f))
                        .border(1.2.dp, GlassBorder, CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause", tint = CrispWhite)
                }

                if (hud.mode == GameMode.TIME_TRIAL) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (hud.timeTrialRemainingSec < 10f) DangerRed.copy(alpha = 0.88f) else MidnightInk.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = String.format("%.1fs", hud.timeTrialRemainingSec),
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispWhite
                            )
                        }
                    }
                } else if (hud.mode == GameMode.CITY_TOUR && hud.tourGoalLabel.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MidnightInk.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, if (hud.tourCompleted) MetroMint else MetroCyan)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = hud.tourGoalLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.tourCompleted) MetroMint else CrispWhite
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { hud.tourProgress },
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (hud.tourCompleted) MetroMint else MetroCyan,
                                trackColor = MidnightCard
                            )
                        }
                    }
                }
            }

            // Right: Score + Multiplier + Coins + Distance
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MidnightInk.copy(alpha = 0.82f),
                    border = BorderStroke(1.2.dp, MetroCyan.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "x${hud.multiplier}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetroGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MetroGold.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = String.format("%06d", hud.score),
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispWhite
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyPill(value = "${hud.coins}", icon = Icons.Default.MonetizationOn, iconTint = MetroGold)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MidnightInk.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Text(
                            text = "${hud.distanceMeters}m • ${hud.speedKmh}km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedBlueGrey,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Dynamic Action Banner
        AnimatedVisibility(
            visible = hud.bannerMessage != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 74.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MidnightInk.copy(alpha = 0.88f),
                border = BorderStroke(1.5.dp, MetroGold)
            ) {
                Text(
                    text = hud.bannerMessage.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MetroGold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        // Active Power-Up Countdown Stack (Left Edge)
        if (hud.activePowerUps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(top = 40.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hud.activePowerUps.forEach { active ->
                    val accent = Color(active.type.accentHex)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MidnightInk.copy(alpha = 0.84f),
                        border = BorderStroke(1.2.dp, accent)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "${active.type.shortLabel} ${String.format("%.1fs", active.remainingSec)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { (active.remainingSec / active.maxSec).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accent,
                                trackColor = MidnightCard
                            )
                        }
                    }
                }
            }
        }

        // Quick-Tap Hoverboard Activation Button (Bottom-Left)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onTriggerHoverboard)
                .testTag("hud_hoverboard_button"),
            shape = RoundedCornerShape(18.dp),
            color = MidnightInk.copy(alpha = 0.84f),
            border = BorderStroke(1.5.dp, MetroCyan)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Skateboarding, contentDescription = "Activate Hoverboard", tint = MetroCyan, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(7.dp))
                Column {
                    Text("BOARD", style = MaterialTheme.typography.labelSmall, color = MetroCyan)
                    Text("${hud.hoverboardCharges} left", style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler(onBack = onResume)
    ModalOverlayCard(title = "PAUSED", subtitle = "Catch your breath on the tracks") {
        ArcadeActionButton(
            text = "RESUME RUN",
            onClick = onResume,
            topColor = MetroMint,
            bottomColor = MetroMintDeep,
            icon = Icons.Default.PlayArrow,
            tag = "pause_resume_button"
        )
        Spacer(Modifier.height(10.dp))
        ArcadeActionButton(
            text = "RESTART",
            onClick = onRestart,
            topColor = MetroCyan,
            bottomColor = MetroCyanDeep,
            icon = Icons.Default.Refresh,
            tag = "pause_restart_button"
        )
        Spacer(Modifier.height(10.dp))
        ArcadeActionButton(
            text = "RETURN HOME",
            onClick = onHome,
            topColor = MetroCoral,
            bottomColor = MetroCoralDeep,
            contentColor = CrispWhite,
            icon = Icons.Default.Home,
            tag = "pause_home_button"
        )
    }
}

@Composable
fun RevivePromptOverlay(
    keysAvailable: Int,
    adBusy: Boolean,
    onReviveKey: () -> Unit,
    onReviveAd: () -> Unit,
    onSkip: () -> Unit
) {
    BackHandler(onBack = onSkip)
    ModalOverlayCard(title = "SAVE ME!", subtitle = "Clear nearby trains & keep your streak alive") {
        ArcadeActionButton(
            text = "REVIVE (1 KEY • HAVE $keysAvailable)",
            onClick = onReviveKey,
            enabled = keysAvailable > 0 && !adBusy,
            topColor = MetroCyan,
            bottomColor = MetroCyanDeep,
            icon = Icons.Default.Key,
            tag = "revive_key_button"
        )
        Spacer(Modifier.height(10.dp))
        ArcadeActionButton(
            text = if (adBusy) "LOADING REWARD..." else "FREE REVIVE (REWARDED AD)",
            onClick = onReviveAd,
            enabled = !adBusy,
            topColor = MetroMint,
            bottomColor = MetroMintDeep,
            icon = Icons.Default.VideoLibrary,
            tag = "revive_ad_button"
        )
        Spacer(Modifier.height(10.dp))
        ArcadeActionButton(
            text = "END RUN",
            onClick = onSkip,
            enabled = !adBusy,
            topColor = MidnightCard,
            bottomColor = MidnightSurface,
            contentColor = MutedBlueGrey,
            tag = "revive_skip_button"
        )
    }
}

@Composable
fun GameOverOverlay(
    state: MetroDashUiState,
    onDoubleCoins: () -> Unit,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    onOpenShop: () -> Unit
) {
    val hud = state.hud
    BackHandler(onBack = onHome)
    ModalOverlayCard(
        title = if (hud.isNewHighScore) "NEW HIGH SCORE!" else "RUN COMPLETE",
        subtitle = "${hud.mode.title} • ${GameCatalog.districtById(state.profile.selectedDistrictId).name}"
    ) {
        if (hud.isNewHighScore) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MetroGold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("PERSONAL RECORD!", style = MaterialTheme.typography.titleMedium, color = MetroGold)
            }
        }

        // Stats Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("SCORE", "${hud.score}", MetroCyan, Modifier.weight(1f))
            StatTile("COINS", "+${hud.coins}", MetroGold, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("DISTANCE", "${hud.distanceMeters}m", MetroMint, Modifier.weight(1f))
            StatTile("XP GAINED", "+${hud.lastEarnedXp}", MetroViolet, Modifier.weight(1f))
        }

        if (hud.coins > 0 && !hud.doubleCoinsClaimed) {
            Spacer(Modifier.height(12.dp))
            ArcadeActionButton(
                text = if (state.adBusy) "CLAIMING..." else "2X COINS BONUS (+${hud.coins})",
                onClick = onDoubleCoins,
                enabled = !state.adBusy,
                topColor = MetroGold,
                bottomColor = MetroGoldDeep,
                contentColor = MidnightInk,
                icon = Icons.Default.VideoLibrary,
                tag = "double_coins_button"
            )
        }

        Spacer(Modifier.height(12.dp))
        ArcadeActionButton(
            text = "PLAY AGAIN",
            onClick = onPlayAgain,
            topColor = MetroMint,
            bottomColor = MetroMintDeep,
            icon = Icons.Default.Refresh,
            tag = "gameover_restart_button"
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ArcadeActionButton(
                text = "SHOP",
                onClick = onOpenShop,
                topColor = MetroCyan,
                bottomColor = MetroCyanDeep,
                icon = Icons.Default.ShoppingCart,
                modifier = Modifier.weight(1f),
                tag = "gameover_shop_button"
            )
            ArcadeActionButton(
                text = "HOME",
                onClick = onHome,
                topColor = MetroCoral,
                bottomColor = MetroCoralDeep,
                contentColor = CrispWhite,
                icon = Icons.Default.Home,
                modifier = Modifier.weight(1f),
                tag = "gameover_home_button"
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedBlueGrey)
            Spacer(Modifier.height(3.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        }
    }
}

@Composable
private fun ModalOverlayCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightInk.copy(alpha = 0.72f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(28.dp),
            color = MidnightSurface,
            border = BorderStroke(1.5.dp, MetroCyan.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = CrispWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedBlueGrey,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                content()
            }
        }
    }
}
