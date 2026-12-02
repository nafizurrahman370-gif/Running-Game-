package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.engine.PlayPhase
import com.example.game.render.MetroGLSurfaceView
import com.example.ui.MetroDashViewModel
import com.example.ui.OverlayScreen
import com.example.ui.components.ArcadeActionButton
import com.example.ui.screens.CharacterSelectionScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.GameOverOverlay
import com.example.ui.screens.GameplayHudOverlay
import com.example.ui.screens.HomeOverlay
import com.example.ui.screens.HoverboardSelectionScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MissionsAndAchievementsScreen
import com.example.ui.screens.ModesAndDistrictsScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.RevivePromptOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MetroCyan
import com.example.ui.theme.MetroCyanDeep
import com.example.ui.theme.MetroGold
import com.example.ui.theme.MetroDashTheme
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MutedBlueGrey

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MetroDashTheme {
                MetroDashApp()
            }
        }
    }
}

@Composable
fun MetroDashApp(
    viewModel: MetroDashViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glSurfaceView = remember {
        MetroGLSurfaceView(context, viewModel.gameManager)
    }
    glSurfaceView.swipeSensitivity = state.profile.controlSensitivity

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glSurfaceView.onResume()
                    if (viewModel.uiState.value.profile.musicEnabled) {
                        viewModel.audioManager.startMusic()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (viewModel.gameManager.phase == PlayPhase.PLAYING) {
                        viewModel.gameManager.pauseGame()
                    }
                    glSurfaceView.onPause()
                    viewModel.audioManager.stopMusic()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed hardware-accelerated 60 FPS OpenGL ES 2.0 3D World
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )

        // Primary Phase UI Layer
        when (state.hud.phase) {
            PlayPhase.HOME_PREVIEW -> {
                if (state.overlay == OverlayScreen.NONE) {
                    HomeOverlay(
                        state = state,
                        onPlay = { viewModel.startSelectedGame() },
                        onOpenOverlay = { viewModel.openOverlay(it) }
                    )
                }
            }

            PlayPhase.PLAYING -> {
                GameplayHudOverlay(
                    state = state,
                    onPause = { viewModel.gameManager.pauseGame() },
                    onTriggerHoverboard = { viewModel.triggerHoverboardFromHud() }
                )
            }

            PlayPhase.PAUSED -> {
                GameplayHudOverlay(
                    state = state,
                    onPause = { viewModel.gameManager.resumeGame() },
                    onTriggerHoverboard = {}
                )
                PauseOverlay(
                    onResume = { viewModel.gameManager.resumeGame() },
                    onRestart = { viewModel.restartCurrentRun() },
                    onHome = { viewModel.goHomeFromRun() }
                )
            }

            PlayPhase.REVIVE_PROMPT -> {
                RevivePromptOverlay(
                    keysAvailable = state.profile.keys,
                    adBusy = state.adBusy,
                    onReviveKey = { viewModel.reviveWithKey() },
                    onReviveAd = { viewModel.reviveWithRewardedAd() },
                    onSkip = { viewModel.skipRevive() }
                )
            }

            PlayPhase.GAME_OVER -> {
                if (state.overlay == OverlayScreen.NONE) {
                    GameOverOverlay(
                        state = state,
                        onDoubleCoins = { viewModel.claimDoubleCoinsBonus() },
                        onPlayAgain = { viewModel.restartCurrentRun() },
                        onHome = { viewModel.goHomeFromRun() },
                        onOpenShop = { viewModel.openOverlay(OverlayScreen.SHOP) }
                    )
                }
            }
        }

        // Sub-Screen Overlays (Characters, Boards, Shop, Missions, Modes/Districts, Ranks, Daily, Settings)
        when (state.overlay) {
            OverlayScreen.NONE -> Unit
            OverlayScreen.CHARACTERS -> CharacterSelectionScreen(
                state = state,
                onSelectOrBuyCharacter = viewModel::selectOrBuyCharacter,
                onSelectOrBuyOutfit = viewModel::selectOrBuyOutfit,
                onUpgradeCharacter = viewModel::upgradeCharacter,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.HOVERBOARDS -> HoverboardSelectionScreen(
                state = state,
                onSelectOrBuyBoard = viewModel::selectOrBuyHoverboard,
                onBuyBoardPack = viewModel::buyHoverboardCharges,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.SHOP -> ShopScreen(
                state = state,
                onUpgradePowerUp = viewModel::upgradePowerUp,
                onBuyBoards = viewModel::buyHoverboardCharges,
                onBuyKeys = viewModel::buyReviveKeys,
                onRedeemOffer = viewModel::redeemStoreOffer,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.MISSIONS -> MissionsAndAchievementsScreen(
                state = state,
                onClaimMission = viewModel::claimMission,
                onClaimAchievement = viewModel::claimAchievement,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.MODES_DISTRICTS -> ModesAndDistrictsScreen(
                state = state,
                onSelectMode = viewModel::selectMode,
                onSelectOrBuyDistrict = viewModel::selectOrBuyDistrict,
                onStartTourStage = viewModel::startTourStage,
                onLaunchSelected = viewModel::startSelectedGame,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.LEADERBOARD -> LeaderboardScreen(
                state = state,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.DAILY_REWARDS -> DailyRewardsScreen(
                state = state,
                onClaimDailyReward = viewModel::claimDailyReward,
                onClose = viewModel::closeOverlay
            )
            OverlayScreen.SETTINGS -> SettingsScreen(
                state = state,
                onUpdateAudio = viewModel::updateAudioSettings,
                onUpdateGraphics = viewModel::updateGraphicsQuality,
                onUpdateSensitivity = viewModel::updateSensitivity,
                onUpdateInterstitials = viewModel::updateInterstitialPreference,
                onClose = viewModel::closeOverlay
            )
        }

        // Optional Post-Run Interstitial Slot (only shown between runs when user enabled it)
        if (state.interstitialPromptVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightInk.copy(alpha = 0.86f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.5.dp, MetroGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("OPTIONAL AD SLOT", style = MaterialTheme.typography.labelLarge, color = MetroGold)
                        Spacer(Modifier.height(6.dp))
                        Text("Sponsored Intermission", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Non-intrusive post-run AdMob interstitial placement (never shown during active runs).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedBlueGrey
                        )
                        Spacer(Modifier.height(16.dp))
                        ArcadeActionButton(
                            text = "CONTINUE",
                            onClick = viewModel::dismissInterstitialPrompt,
                            topColor = MetroCyan,
                            bottomColor = MetroCyanDeep,
                            tag = "interstitial_continue_button"
                        )
                    }
                }
            }
        }

        // Crisp Arcade Toast Feedback Banner
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MidnightInk.copy(alpha = 0.94f),
                border = BorderStroke(1.2.dp, MetroGold)
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MetroGold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
