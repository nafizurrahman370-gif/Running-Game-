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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.ui.MetroDashUiState
import com.example.ui.components.ArcadeActionButton
import com.example.ui.components.OverlayScreenContainer
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MetroCoral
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
fun MissionsAndAchievementsScreen(
    state: MetroDashUiState,
    onClaimMission: (String) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Missions, 1 = Achievements

    OverlayScreenContainer(
        title = "MISSIONS & GOALS",
        subtitle = "Complete goals for coins, XP & revive keys",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabPill("Active Missions", tab == 0, Modifier.weight(1f), "tab_missions") { tab = 0 }
            TabPill("Achievements", tab == 1, Modifier.weight(1f), "tab_achievements") { tab = 1 }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            if (tab == 0) {
                items(state.missions, key = { it.id }) { m ->
                    val ready = !m.claimed && m.progress >= m.target
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MidnightCard,
                        border = BorderStroke(1.2.dp, if (ready) MetroMint else GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Spacer(Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { (m.progress.toFloat() / m.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (ready || m.claimed) MetroMint else MetroCyan,
                                    trackColor = MidnightSurface
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = "${m.progress} / ${m.target}  •  +${m.rewardCoins}c  +${m.rewardXp} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MetroGold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            ArcadeActionButton(
                                text = when {
                                    m.claimed -> "DONE"
                                    ready -> "CLAIM"
                                    else -> "ACTIVE"
                                },
                                onClick = { onClaimMission(m.id) },
                                enabled = ready,
                                topColor = MetroMint,
                                bottomColor = MetroMintDeep,
                                modifier = Modifier.width(96.dp),
                                tag = "claim_mission_${m.id}"
                            )
                        }
                    }
                }
            } else {
                items(state.achievements, key = { it.id }) { a ->
                    val ready = !a.claimed && a.progress >= a.target
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MidnightCard,
                        border = BorderStroke(1.2.dp, if (ready) MetroGold else GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (ready || a.claimed) MetroGold else MutedBlueGrey,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text(a.description, style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                                Spacer(Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { (a.progress.toFloat() / a.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MetroGold,
                                    trackColor = MidnightSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${a.progress}/${a.target} • +${a.rewardCoins}c +${a.rewardKeys} Keys",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MetroCyan
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            ArcadeActionButton(
                                text = when {
                                    a.claimed -> "DONE"
                                    ready -> "CLAIM"
                                    else -> "LOCKED"
                                },
                                onClick = { onClaimAchievement(a.id) },
                                enabled = ready,
                                topColor = MetroGold,
                                bottomColor = MetroGoldDeep,
                                modifier = Modifier.width(96.dp),
                                tag = "claim_ach_${a.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(
    state: MetroDashUiState,
    onClose: () -> Unit
) {
    OverlayScreenContainer(
        title = "METRO RANKS",
        subtitle = "Local high-score leaderboard (100% offline)",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose
    ) {
        // Player lifetime summary banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightCard,
            border = BorderStroke(1.2.dp, MetroCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MiniStat("BEST SCORE", "${state.profile.highScore}", MetroGold)
                MiniStat("TOTAL RUNS", "${state.profile.totalRuns}", MetroCyan)
                MiniStat("DISTANCE", "${state.profile.totalDistanceMeters}m", MetroMint)
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            itemsIndexed(state.leaderboard, key = { _, item -> item.id }) { index, entry ->
                val rank = index + 1
                val medalColor = when (rank) {
                    1 -> MetroGold
                    2 -> Color(0xFFD6E0F5)
                    3 -> MetroCoral
                    else -> MutedBlueGrey
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (entry.isPlayer) MetroCyan.copy(alpha = 0.16f) else MidnightCard,
                    border = BorderStroke(1.dp, if (entry.isPlayer) MetroCyan else GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(medalColor.copy(alpha = 0.2f))
                                .border(1.2.dp, medalColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("#$rank", style = MaterialTheme.typography.labelMedium, color = medalColor)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.playerName, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text("${entry.distance}m • ${entry.mode.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = MutedBlueGrey)
                        }
                        Text("${entry.score}", style = MaterialTheme.typography.titleLarge, color = MetroGold)
                    }
                }
            }
        }
    }
}

@Composable
fun DailyRewardsScreen(
    state: MetroDashUiState,
    onClaimDailyReward: () -> Unit,
    onClose: () -> Unit
) {
    OverlayScreenContainer(
        title = "DAILY REWARDS",
        subtitle = "Check in daily for escalating coin & key jackpots",
        coins = state.profile.coins,
        keys = state.profile.keys,
        onClose = onClose
    ) {
        val streak = state.profile.dailyRewardStreak
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(GameCatalog.dailyRewardSchedule) { idx, (dayLabel, rewardCoins) ->
                val dayNum = idx + 1
                val claimed = dayNum <= streak && !state.canClaimDailyReward || dayNum < streak
                val isToday = (dayNum == (streak % 7) + 1 && state.canClaimDailyReward)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isToday) MetroGold.copy(alpha = 0.16f) else MidnightCard,
                    border = BorderStroke(1.2.dp, if (isToday) MetroGold else GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (claimed) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = if (claimed) MetroMint else MetroGold
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(dayLabel, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text(
                                    text = if (dayNum == 7) "+$rewardCoins Coins + 3 Revive Keys!" else "+$rewardCoins Coins + 1 Key",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MetroGold
                                )
                            }
                        }
                        Text(
                            text = when {
                                claimed -> "CLAIMED"
                                isToday -> "READY!"
                                else -> "UPCOMING"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                claimed -> MetroMint
                                isToday -> MetroGold
                                else -> MutedBlueGrey
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ArcadeActionButton(
            text = if (state.canClaimDailyReward) "CLAIM TODAY'S REWARD" else "ALREADY CLAIMED TODAY",
            onClick = onClaimDailyReward,
            enabled = state.canClaimDailyReward,
            topColor = MetroGold,
            bottomColor = MetroGoldDeep,
            icon = Icons.Default.CardGiftcard,
            modifier = Modifier.fillMaxWidth(),
            tag = "claim_daily_reward_button"
        )
    }
}

@Composable
fun SettingsScreen(
    state: MetroDashUiState,
    onUpdateAudio: (Boolean, Boolean, Float, Float) -> Unit,
    onUpdateGraphics: (Int) -> Unit,
    onUpdateSensitivity: (Float) -> Unit,
    onUpdateInterstitials: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val p = state.profile
    OverlayScreenContainer(
        title = "SETTINGS",
        subtitle = "Audio, 3D performance, controls & offline mode",
        coins = p.coins,
        keys = p.keys,
        onClose = onClose
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Audio Section
            item {
                SettingsCard(title = "AUDIO & SOUNDTRACK", icon = Icons.Default.VolumeUp) {
                    SettingToggleRow("Background Music", p.musicEnabled) {
                        onUpdateAudio(it, p.sfxEnabled, p.musicVolume, p.sfxVolume)
                    }
                    Slider(
                        value = p.musicVolume,
                        onValueChange = { onUpdateAudio(p.musicEnabled, p.sfxEnabled, it, p.sfxVolume) },
                        colors = SliderDefaults.colors(thumbColor = MetroCyan, activeTrackColor = MetroCyan)
                    )
                    SettingToggleRow("Sound Effects & Haptics", p.sfxEnabled) {
                        onUpdateAudio(p.musicEnabled, it, p.musicVolume, p.sfxVolume)
                    }
                    Slider(
                        value = p.sfxVolume,
                        onValueChange = { onUpdateAudio(p.musicEnabled, p.sfxEnabled, p.musicVolume, it) },
                        colors = SliderDefaults.colors(thumbColor = MetroGold, activeTrackColor = MetroGold)
                    )
                }
            }

            // Graphics Quality Section
            item {
                SettingsCard(title = "3D GRAPHICS QUALITY", icon = Icons.Default.Tune) {
                    Text(
                        text = "Optimize draw distance, shadows & particles for your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedBlueGrey
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GraphicsQuality.entries.forEachIndexed { idx, q ->
                            val selected = p.graphicsQualityIndex == idx
                            TabPill(
                                label = q.name,
                                selected = selected,
                                modifier = Modifier.weight(1f),
                                tag = "graphics_${q.name.lowercase()}"
                            ) { onUpdateGraphics(idx) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Swipe Sensitivity: ${String.format("%.1fx", p.controlSensitivity)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispWhite
                    )
                    Slider(
                        value = p.controlSensitivity,
                        onValueChange = onUpdateSensitivity,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = MetroMint, activeTrackColor = MetroMint)
                    )
                }
            }

            // Offline & Optional Ad Pacing
            item {
                SettingsCard(title = "OFFLINE & AD PREFERENCES", icon = Icons.Default.OfflinePin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("100% Offline Gameplay & Local Save", style = MaterialTheme.typography.titleMedium, color = MetroMint)
                            Text("All progress is stored locally in Room database.", style = MaterialTheme.typography.bodyMedium, color = MutedBlueGrey)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow("Optional Post-Run Interstitials (Never In-Run)", p.interstitialsEnabled) {
                        onUpdateInterstitials(it)
                    }
                }
            }

            // Controls Cheat Sheet
            item {
                SettingsCard(title = "CONTROLS GUIDE", icon = Icons.Default.CheckCircle) {
                    Text(
                        text = "• Swipe Left / Right: Switch between 3 lanes\n" +
                            "• Swipe Up: Jump over barriers & onto train roofs\n" +
                            "• Swipe Down: Slide under overhead signs / fast-fall slam\n" +
                            "• Double Tap (or BOARD button): Activate Hoverboard",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MetroCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = MetroCyan)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = CrispWhite, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MidnightInk, checkedTrackColor = MetroMint)
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedBlueGrey)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}

@Composable
private fun TabPill(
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
        color = if (selected) MetroCyan else MidnightSurface,
        border = BorderStroke(1.dp, if (selected) CrispWhite else GlassBorder)
    ) {
        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MidnightInk else CrispWhite
            )
        }
    }
}
