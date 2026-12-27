package com.example

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.credentials.CredentialManager
import com.example.billing.InAppReviewManager
import com.example.cloud.AuthScreen
import com.example.cloud.CloudRepository
import com.example.cloud.CloudUiState
import com.example.cloud.CommunityMazeSeed
import com.example.cloud.GuestModePrefs
import com.example.cloud.PvpRoomStatus
import com.example.cloud.authStateFlow
import com.example.cloud.deleteFirebaseUserAccount
import com.example.cloud.onGoogleSignInClicked
import com.example.cloud.signOutFromGoogle
import com.example.engine.CampaignCatalog
import com.example.engine.DeterministicRng
import com.example.engine.LiveBalanceConfig
import com.example.engine.Replay16BitCodec
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.HowToPlayGuideOverlay
import com.example.ui.screens.HubScreen
import com.example.ui.screens.LanguageSelectorOverlay
import com.example.ui.screens.LaunchScreen
import com.example.ui.screens.MazeStudioScreen
import com.example.ui.theme.ForgedGold
import com.example.ui.theme.MazeMinerTheme
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.AppScreen
import com.example.viewmodel.CloudArenaViewModel
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.HubTab
import com.example.viewmodel.RaceStatus
import com.example.viewmodel.todayUtcSeed
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        configureFullScreenImmersiveWindow()

        setContent {
            MazeMinerTheme {
                MazeMinerAuthGate(
                    activity = this,
                    gameViewModel = viewModel
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersively()
        }
    }

    private fun configureFullScreenImmersiveWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val highestMode = display?.supportedModes?.maxByOrNull { it.refreshRate }
            if (highestMode != null) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = highestMode.modeId
                }
            }
        }
        hideSystemBarsImmersively()
    }

    private fun hideSystemBarsImmersively() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

/**
 * Navigation-Level Auth Gate:
 * Ensures zero Firestore queries or listeners attach before Google Sign-In resolves,
 * while allowing instant local-only Guest Mode backed exclusively by Room SQLite.
 */
@Composable
private fun MazeMinerAuthGate(
    activity: Activity,
    gameViewModel: GameViewModel
) {
    val context = LocalContext.current
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isGuestMode by remember { mutableStateOf(GuestModePrefs.isGuestEnabled(context)) }

    // Automatically exit guest flag as soon as Google Sign-In succeeds
    LaunchedEffect(user?.uid) {
        if (user != null && isGuestMode) {
            GuestModePrefs.setGuestEnabled(context, false)
            isGuestMode = false
        }
    }

    if (user == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {
                GuestModePrefs.setGuestEnabled(context, false)
                isGuestMode = false
            },
            onContinueAsGuest = {
                GuestModePrefs.setGuestEnabled(context, true)
                isGuestMode = true
            }
        )
    } else if (user == null) {
        // Local-only Guest Mode: zero CloudArenaViewModel / zero Firestore reads or writes
        key("guest_local_session") {
            MazeMinerRoot(
                activity = activity,
                isGuest = true,
                currentUserId = "",
                currentUserDisplayName = "Guest Miner",
                viewModel = gameViewModel,
                cloudViewModel = null,
                onExitGuestToAuth = {
                    GuestModePrefs.setGuestEnabled(context, false)
                    isGuestMode = false
                }
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName?.trim()?.take(40)?.ifBlank { "Miner" } ?: "Miner"
        key(uid) {
            val cloudViewModel: CloudArenaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CloudArenaViewModel(
                            repository = CloudRepository(db),
                            currentUserId = uid,
                            displayName = displayName
                        )
                    }
                }
            )
            MazeMinerRoot(
                activity = activity,
                isGuest = false,
                currentUserId = uid,
                currentUserDisplayName = displayName,
                viewModel = gameViewModel,
                cloudViewModel = cloudViewModel,
                onExitGuestToAuth = {}
            )
        }
    }
}

@Composable
private fun MazeMinerRoot(
    activity: Activity,
    isGuest: Boolean,
    currentUserId: String,
    currentUserDisplayName: String,
    viewModel: GameViewModel,
    cloudViewModel: CloudArenaViewModel?,
    onExitGuestToAuth: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val campaignProgress by viewModel.campaignProgress.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()

    val cloudProfileState = if (cloudViewModel != null) {
        cloudViewModel.cloudProfileState.collectAsStateWithLifecycle().value
    } else {
        CloudUiState.Success(null)
    }
    val openPvpRoomsState = if (cloudViewModel != null) {
        cloudViewModel.openPvpRoomsState.collectAsStateWithLifecycle().value
    } else {
        CloudUiState.Success(emptyList())
    }
    val communitySeedsState = if (cloudViewModel != null) {
        cloudViewModel.communitySeedsState.collectAsStateWithLifecycle().value
    } else {
        CloudUiState.Success(emptyList())
    }
    val dailyGhostsState = if (cloudViewModel != null) {
        cloudViewModel.dailyGhostsState.collectAsStateWithLifecycle().value
    } else {
        CloudUiState.Success(emptyList())
    }
    val abyssalLeaderboardState = if (cloudViewModel != null) {
        cloudViewModel.abyssalLeaderboardState.collectAsStateWithLifecycle().value
    } else {
        CloudUiState.Success(emptyList())
    }
    val liveBalanceConfig = if (cloudViewModel != null) {
        cloudViewModel.liveBalanceConfig.collectAsStateWithLifecycle().value
    } else {
        LiveBalanceConfig()
    }
    val activePvpRoom = if (cloudViewModel != null) {
        cloudViewModel.activePvpRoom.collectAsStateWithLifecycle().value
    } else {
        null
    }
    val isCloudSyncing = if (cloudViewModel != null) {
        cloudViewModel.isSyncing.collectAsStateWithLifecycle().value
    } else {
        false
    }
    val cloudStatusMsg = if (cloudViewModel != null) {
        cloudViewModel.statusMessage.collectAsStateWithLifecycle().value
    } else {
        null
    }

    var localAuthToast by remember { mutableStateOf<String?>(null) }
    var isUpgradingFromGuest by remember { mutableStateOf(false) }

    LaunchedEffect(localAuthToast) {
        if (localAuthToast != null) {
            kotlinx.coroutines.delay(3200L)
            localAuthToast = null
        }
    }

    val triggerGoogleUpgrade: () -> Unit = {
        if (!isUpgradingFromGuest) {
            isUpgradingFromGuest = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isUpgradingFromGuest = false
                    localAuthToast = "Signed in with Google! Syncing local progress to Cloud..."
                },
                onAuthError = { msg ->
                    isUpgradingFromGuest = false
                    localAuthToast = msg
                },
                scope = scope,
                onAuthCancelled = {
                    isUpgradingFromGuest = false
                }
            )
        }
    }

    var initialCloudSyncDone by remember(currentUserId) { mutableStateOf(false) }
    var launchedPvpRoomId by remember(currentUserId) { mutableStateOf<String?>(null) }
    var finalizedPvpRoomId by remember(currentUserId) { mutableStateOf<String?>(null) }
    var lastSubmittedGhostKey by remember(currentUserId) { mutableStateOf<String?>(null) }
    var lastSubmittedAbyssKey by remember(currentUserId) { mutableStateOf<String?>(null) }

    // Sync Live-Ops remote balance tuning into GameViewModel in real time
    LaunchedEffect(liveBalanceConfig) {
        viewModel.updateLiveBalanceConfig(liveBalanceConfig)
    }

    // Initial silent cross-device cloud save merge on sign-in (authenticated only)
    LaunchedEffect(cloudViewModel, currentUserId, profile.id) {
        val cvm = cloudViewModel ?: return@LaunchedEffect
        if (!initialCloudSyncDone) {
            initialCloudSyncDone = true
            cvm.syncCloudProfile(
                localProfile = profile,
                localCampaign = campaignProgress,
                silent = true
            ) { merged ->
                viewModel.applyCloudMergedSave(merged)
            }
        }
    }

    // Auto-launch Live PvP match when hosted/joined room turns ACTIVE and sync opponent telemetry
    LaunchedEffect(activePvpRoom) {
        val room = activePvpRoom ?: return@LaunchedEffect
        if (currentUserId.isBlank()) return@LaunchedEffect
        if (room.parsedStatus() == PvpRoomStatus.ACTIVE) {
            if (launchedPvpRoomId != room.id && uiState.liveRace?.pvpRoomId != room.id) {
                launchedPvpRoomId = room.id
                viewModel.startPvpRace(room, currentUserId)
            } else {
                viewModel.syncLivePvpOpponentState(room, currentUserId)
            }
        } else if (room.parsedStatus() == PvpRoomStatus.FINISHED) {
            viewModel.syncLivePvpOpponentState(room, currentUserId)
        }
    }

    // Push live player coordinates/score/beacons & match completion to Firestore during Live PvP
    val liveRace = uiState.liveRace
    LaunchedEffect(
        cloudViewModel,
        liveRace?.pvpRoomId,
        liveRace?.playerPos,
        liveRace?.score,
        liveRace?.playerCheckpointsCleared?.size,
        liveRace?.status
    ) {
        val cvm = cloudViewModel ?: return@LaunchedEffect
        val lr = liveRace ?: return@LaunchedEffect
        val roomId = lr.pvpRoomId ?: return@LaunchedEffect
        if (lr.status == RaceStatus.PLAYING) {
            cvm.pushLivePvpTelemetry(
                roomId = roomId,
                asHost = lr.pvpAsHost,
                x = lr.playerPos.x,
                y = lr.playerPos.y,
                score = lr.score,
                beacons = lr.playerCheckpointsCleared.size
            )
        } else if (finalizedPvpRoomId != roomId) {
            finalizedPvpRoomId = roomId
            val wonMatch = lr.status == RaceStatus.WON
            if (wonMatch) {
                cvm.finishLivePvpMatch(
                    roomId = roomId,
                    asHost = lr.pvpAsHost,
                    x = lr.playerPos.x,
                    y = lr.playerPos.y,
                    score = lr.score,
                    beacons = lr.playerCheckpointsCleared.size
                )
            }
            cvm.syncCloudProfile(
                localProfile = profile,
                localCampaign = campaignProgress,
                pvpWinDelta = if (wonMatch) 1 else 0,
                pvpMatchDelta = 1,
                silent = true
            ) { merged ->
                viewModel.applyCloudMergedSave(merged)
            }
        }
    }

    // Auto-backup Cloud Save & upload Daily Ranked PB Ghosts / Abyssal Depth runs on finish
    LaunchedEffect(cloudViewModel, liveRace?.status, liveRace?.compressedReplay16Bit, liveRace?.abyssalFingerprint) {
        val cvm = cloudViewModel ?: return@LaunchedEffect
        val lr = liveRace ?: return@LaunchedEffect
        if (lr.status != RaceStatus.PLAYING && lr.pvpRoomId == null) {
            cvm.syncCloudProfile(
                localProfile = profile,
                localCampaign = campaignProgress,
                silent = true
            ) { merged ->
                viewModel.applyCloudMergedSave(merged)
            }

            if (lr.status == RaceStatus.WON) {
                val replay16 = lr.compressedReplay16Bit
                if (!lr.isPractice && !lr.isGauntlet && lr.campaignLevelId == null && lr.abyssalFloor == null && !replay16.isNullOrBlank()) {
                    val dateKey = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(lr.seed)) lr.seed else todayUtcSeed()
                    val ghostSubmissionKey = "$dateKey|${lr.score}|${lr.clearTimeMs}|${replay16.hashCode()}"
                    if (lastSubmittedGhostKey != ghostSubmissionKey) {
                        lastSubmittedGhostKey = ghostSubmissionKey
                        val safeClearMs = lr.clearTimeMs.coerceAtLeast(1000L)
                        val fingerprint = Replay16BitCodec.computeSha256Fingerprint(
                            seed = DeterministicRng.fnv1aHash(lr.seed).toLong(),
                            score = lr.score,
                            clearTimeMs = safeClearMs,
                            base64Replay = replay16
                        )
                        cvm.submitDailyRankedGhost(
                            dateKey = dateKey,
                            score = lr.score,
                            clearTimeMs = safeClearMs,
                            sha256Fingerprint = fingerprint,
                            compressedInputs = replay16
                        )
                    }
                }

                val floor = lr.abyssalFloor
                val rootSeed = lr.abyssalRootSeed
                val abyssFp = lr.abyssalFingerprint
                if (floor != null && rootSeed != null && !abyssFp.isNullOrBlank()) {
                    val abyssKey = "$rootSeed|$floor|${lr.abyssalCumulativeScore}"
                    if (lastSubmittedAbyssKey != abyssKey) {
                        lastSubmittedAbyssKey = abyssKey
                        cvm.submitAbyssalRun(
                            highestFloor = floor,
                            totalScore = lr.abyssalCumulativeScore,
                            runRootSeed = rootSeed,
                            runFingerprint = abyssFp
                        )
                    }
                }
            }
        }
    }

    // Trigger native Google Play In-App Review ONLY at peak positive emotion:
    // Triple Crown (3/3 challenges), Overclock T2/T3 victory, or Act Boss defeat — NEVER on loss or menu!
    var lastReviewedRunKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(liveRace?.status, liveRace?.seed, liveRace?.tickCount) {
        val lr = liveRace ?: return@LaunchedEffect
        val runKey = "${lr.seed}|${lr.tickCount}|${lr.status.name}"
        if (lr.status == RaceStatus.WON && lastReviewedRunKey != runKey) {
            val tripleCrown = lr.runChallenges.isNotEmpty() && lr.runChallenges.all { it.completed }
            val bossDefeated = lr.campaignLevelId?.let { CampaignCatalog.byId(it)?.isBossStage == true } ?: false
            if (InAppReviewManager.shouldTriggerAtPeakEmotion(
                    isWin = true,
                    isTripleCrown = tripleCrown,
                    overclockTier = lr.overclockTier,
                    defeatedBossStage = bossDefeated
                )
            ) {
                lastReviewedRunKey = runKey
                InAppReviewManager.maybeRequestPeakEmotionReview(
                    activity = activity,
                    isWin = true,
                    isTripleCrown = tripleCrown,
                    overclockTier = lr.overclockTier,
                    defeatedBossStage = bossDefeated
                )
            }
        }
    }

    // Surface CloudArenaViewModel status messages inside the unified toast pill
    LaunchedEffect(cloudStatusMsg) {
        if (cloudStatusMsg == null) return@LaunchedEffect
        kotlinx.coroutines.delay(3200L)
        cloudViewModel?.consumeStatusMessage()
    }

    val currentLang = AppLanguage.fromCode(profile.languageCode)
    val strings = AppStrings.forLanguage(currentLang)
    val layoutDir = if (currentLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Keep screen awake during active full-screen gameplay
    DisposableEffect(uiState.screen) {
        if (uiState.screen == AppScreen.PLAYING) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Auto-pause active race & soundtrack on background, resume cleanly on foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.onLifecyclePause()
                Lifecycle.Event.ON_RESUME -> viewModel.onLifecycleResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val clearedLevelIds = remember(campaignProgress) {
        campaignProgress.filter { it.stars > 0 }.map { it.levelId }.toSet()
    }
    val featuredCommunitySeed = remember(communitySeedsState) {
        val topOnline = (communitySeedsState as? CloudUiState.Success)
            ?.data
            ?.maxByOrNull { it.upvotes * 10L + it.playsCount }
        topOnline ?: weeklyDevPickCommunitySeed()
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState.screen) {
                AppScreen.LAUNCH -> LaunchScreen(
                    strings = strings,
                    currentLanguage = currentLang,
                    profile = profile,
                    campaignProgress = campaignProgress,
                    dailySeed = uiState.seedInput,
                    isGuest = isGuest,
                    featuredCommunitySeed = featuredCommunitySeed,
                    dailyContracts = uiState.dailyContracts,
                    onSignInWithGoogle = triggerGoogleUpgrade,
                    onPlayExpedition = viewModel::startNextPlayableCampaignLevel,
                    onQuickPlayBoard = viewModel::startBoardQuickPlay,
                    onPlayDaily = { viewModel.startRace(practice = false) },
                    onPlayGauntlet = viewModel::startFirstRunGauntlet,
                    onPlayAbyssal = { viewModel.startAbyssalDescent() },
                    onPlayFeaturedSeed = { seed ->
                        if (seed.id.isNotBlank()) cloudViewModel?.onPlayCommunitySeed(seed)
                        viewModel.startCommunitySeedRace(seed)
                    },
                    onOpenDailyContracts = { viewModel.openHub(HubTab.RANKS) },
                    onOpenHub = { viewModel.openHub(HubTab.RACE) },
                    onOpenLanguages = { viewModel.setLanguageSheetVisible(true) },
                    onOpenTutorial = { viewModel.setTutorialVisible(true) }
                )

                AppScreen.PLAYING -> {
                    val live = uiState.liveRace
                    if (live != null) {
                        GamePlayScreen(
                            race = live,
                            profile = profile,
                            strings = strings,
                            clearedLevelIds = clearedLevelIds,
                            onCellTapped = viewModel::onBoardCellTapped,
                            onMove = viewModel::tryMove,
                            onMineTarget = viewModel::mineTarget,
                            onMinerSurge = viewModel::triggerMinerSurge,
                            onTriggerUltra = viewModel::triggerUltraOverdrive,
                            onSonar = viewModel::triggerSonar,
                            onCycleZoom = viewModel::cycleZoom,
                            onToggleFullMap = viewModel::toggleFullMap,
                            onTogglePause = viewModel::togglePause,
                            onToggleSound = viewModel::toggleSound,
                            onToggleMusic = viewModel::toggleMusic,
                            ultraHdFx = uiState.ultraHdFxEnabled,
                            onToggleUltraHdFx = viewModel::toggleUltraHdFx,
                            highContrastMode = uiState.highContrastMode,
                            onToggleHighContrast = viewModel::toggleHighContrastMode,
                            equippedSkin = uiState.wardrobe.equippedSkin,
                            equippedTrail = uiState.wardrobe.equippedTrail,
                            onPlayAgain = viewModel::replayCurrentRace,
                            onRaceTheirGhost = viewModel::raceTheirGhost,
                            onNextRace = viewModel::startNextRace,
                            onOverclockNextRace = viewModel::startOverclockedNextRace,
                            onOpenTutorial = { viewModel.setTutorialVisible(true) },
                            onExitToHub = {
                                if (live.pvpRoomId != null) {
                                    cloudViewModel?.leaveActivePvpRoom()
                                    launchedPvpRoomId = null
                                    viewModel.openHub(HubTab.CLOUD)
                                } else {
                                    viewModel.openHub(HubTab.RACE)
                                }
                            }
                        )
                    } else {
                        viewModel.returnToLaunch()
                    }
                }

                AppScreen.STUDIO -> MazeStudioScreen(
                    initialBlueprint = uiState.studioBlueprint,
                    savedMazes = uiState.savedCustomMazes,
                    onBlueprintChange = viewModel::updateStudioBlueprint,
                    onSaveMaze = viewModel::saveStudioBlueprint,
                    onPlayCustomMaze = viewModel::startCustomStudioMaze,
                    onImportCode = viewModel::importStudioCode,
                    onClose = viewModel::closeMazeStudio
                )

                AppScreen.HUB -> HubScreen(
                    uiState = uiState,
                    profile = profile,
                    leaderboard = leaderboard,
                    campaignProgress = campaignProgress,
                    billingState = billingState,
                    strings = strings,
                    currentLanguage = currentLang,
                    onSelectTab = viewModel::selectHubTab,
                    onBackToLaunch = viewModel::returnToLaunch,
                    onSeedChange = viewModel::setSeedInput,
                    onTodaySeed = viewModel::useTodaySeed,
                    onSelectDifficulty = viewModel::setDifficulty,
                    onSelectRival = viewModel::setRival,
                    onSelectArchetype = viewModel::setBoardArchetype,
                    onSelectBiomeOverride = viewModel::setBiomeOverride,
                    onSelectRelic = viewModel::selectRelic,
                    onQuickPlayBoard = viewModel::startBoardQuickPlay,
                    onPlayRanked = { viewModel.startRace(practice = false) },
                    onPlayPractice = { viewModel.startRace(practice = true) },
                    onPlayLiveOpsEvent = viewModel::startLiveOpsEventRace,
                    onClaimLiveOpsMilestone = viewModel::claimLiveOpsMilestone,
                    onOpenMazeStudio = viewModel::openMazeStudio,
                    onStartCampaignLevel = viewModel::startCampaignLevel,
                    onBuyUpgrade = viewModel::buyUpgrade,
                    onBuyStorePack = { pack -> viewModel.launchPackPurchase(activity, pack) },
                    onRestorePurchases = viewModel::restoreStorePurchases,
                    onSelectSkin = viewModel::unlockOrEquipSkin,
                    onSelectTrail = viewModel::unlockOrEquipTrail,
                    onOpenDailyChest = viewModel::openDailyChest,
                    onClaimSkillVault = viewModel::claimDailySkillVault,
                    onClaimQuests = viewModel::claimDailyQuests,
                    onRunSelfTests = viewModel::runEngineSelfTests,
                    onClearBoard = viewModel::clearLeaderboard,
                    onClaimDailyContract = viewModel::claimDailyContract,
                    onClaimDailyJackpot = viewModel::claimDailyContractJackpot,
                    onReplayLeaderboardSeed = viewModel::playRankedSeed,
                    onSelectLanguage = viewModel::setLanguage,
                    onToggleSound = viewModel::toggleSound,
                    onToggleMusic = viewModel::toggleMusic,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onToggleDpad = viewModel::toggleShowDpad,
                    ultraHdFxEnabled = uiState.ultraHdFxEnabled,
                    onToggleUltraHdFx = viewModel::toggleUltraHdFx,
                    highContrastMode = uiState.highContrastMode,
                    onToggleHighContrast = viewModel::toggleHighContrastMode,
                    onDeleteAccountOrResetData = {
                        if (isGuest) {
                            viewModel.resetLocalProgress {
                                localAuthToast = "Local save data reset."
                            }
                        } else {
                            cloudViewModel?.leaveActivePvpRoom()
                            val cvm = cloudViewModel
                            if (cvm != null) {
                                cvm.deleteCloudAccountData { cloudResult ->
                                    viewModel.resetLocalProgress {
                                        deleteFirebaseUserAccount(
                                            context = context,
                                            scope = scope,
                                            onDeleted = {
                                                localAuthToast = if (cloudResult.isSuccess) {
                                                    "Account, cloud saves, and local data permanently deleted."
                                                } else {
                                                    "Local save and account deleted."
                                                }
                                            },
                                            onRequiresRecentLogin = { msg -> localAuthToast = msg },
                                            onError = { msg -> localAuthToast = msg }
                                        )
                                    }
                                }
                            } else {
                                viewModel.resetLocalProgress {
                                    deleteFirebaseUserAccount(
                                        context = context,
                                        scope = scope,
                                        onDeleted = { localAuthToast = "Account and local data permanently deleted." },
                                        onRequiresRecentLogin = { msg -> localAuthToast = msg },
                                        onError = { msg -> localAuthToast = msg }
                                    )
                                }
                            }
                        }
                    },
                    onTestServer = viewModel::checkRemoteServerHealth,
                    onOpenTutorial = { viewModel.setTutorialVisible(true) },
                    isGuest = isGuest,
                    isSigningIn = isUpgradingFromGuest,
                    onSignInWithGoogle = triggerGoogleUpgrade,
                    currentUserId = currentUserId,
                    currentUserDisplayName = currentUserDisplayName,
                    cloudProfileState = cloudProfileState,
                    openPvpRoomsState = openPvpRoomsState,
                    communitySeedsState = communitySeedsState,
                    dailyGhostsState = dailyGhostsState,
                    abyssalLeaderboardState = abyssalLeaderboardState,
                    liveBalanceConfig = liveBalanceConfig,
                    activePvpRoom = activePvpRoom,
                    isCloudSyncing = isCloudSyncing,
                    onSyncCloudNow = {
                        cloudViewModel?.syncCloudProfile(
                            localProfile = profile,
                            localCampaign = campaignProgress,
                            silent = false
                        ) { merged ->
                            viewModel.applyCloudMergedSave(merged)
                        }
                    },
                    onSignOut = {
                        if (isGuest) {
                            onExitGuestToAuth()
                        } else {
                            cloudViewModel?.leaveActivePvpRoom()
                            signOutFromGoogle(context = context, scope = scope)
                        }
                    },
                    onQuickMatchPvp = { seed, biome, size, diff ->
                        cloudViewModel?.quickMatchPvp(seed, biome, size, diff)
                    },
                    onHostPvpRoom = { seed, biome, size, diff ->
                        cloudViewModel?.hostPvpRoom(seed, biome, size, diff)
                    },
                    onJoinPvpRoom = { room -> cloudViewModel?.joinPvpRoom(room) },
                    onJoinPvpByCode = { code -> cloudViewModel?.joinPvpRoomByCode(code) },
                    onCancelWaitingRoom = { cloudViewModel?.cancelActiveWaitingRoom() },
                    onLaunchActivePvpMatch = { room ->
                        launchedPvpRoomId = room.id
                        viewModel.startPvpRace(room, currentUserId)
                    },
                    onStartAbyssalDescent = { viewModel.startAbyssalDescent() },
                    onPlayDailyGhost = { ghost -> viewModel.startDailyWithGhost(ghost) },
                    onPublishCommunitySeed = { title, seed, biome, size, diff, strategic, onDone ->
                        cloudViewModel?.publishCommunitySeed(
                            title = title,
                            seed = seed,
                            biome = biome,
                            boardSize = size,
                            difficulty = diff,
                            strategicMaze = strategic,
                            bestScore = uiState.liveRace?.score ?: 0,
                            onPublished = onDone
                        )
                    },
                    onPlayCommunitySeed = { seed ->
                        cloudViewModel?.onPlayCommunitySeed(seed)
                        viewModel.startCommunitySeedRace(seed)
                    },
                    onUpvoteCommunitySeed = { seed -> cloudViewModel?.upvoteCommunitySeed(seed) },
                    onDeleteCommunitySeed = { seed -> cloudViewModel?.deleteCommunitySeed(seed) }
                )
            }

            if (uiState.showLanguageSheet) {
                LanguageSelectorOverlay(
                    strings = strings,
                    currentLanguage = currentLang,
                    onSelect = viewModel::setLanguage,
                    onDismiss = { viewModel.setLanguageSheetVisible(false) }
                )
            }

            if (uiState.showTutorialModal) {
                HowToPlayGuideOverlay(
                    strings = strings,
                    onDismiss = { viewModel.setTutorialVisible(false) }
                )
            }

            // Floating Toast Feedback Pill (Unified local + cloud notifications)
            val activeToast = uiState.toastMessage ?: localAuthToast ?: cloudStatusMsg
            AnimatedVisibility(
                visible = activeToast != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ForgedGold),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = activeToast.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private fun weeklyDevPickCommunitySeed(): CommunityMazeSeed {
    val weekIndex = (java.util.Calendar.getInstance().get(java.util.Calendar.WEEK_OF_YEAR)) % 4
    return when (weekIndex) {
        0 -> CommunityMazeSeed(
            id = "",
            authorName = "Dev Pick",
            title = "Obsidian Shortcut Gauntlet",
            seed = "devpick-obsidian-21",
            biome = "VOLCANO",
            boardSize = 21L,
            difficulty = "NORMAL",
            strategicMaze = true
        )
        1 -> CommunityMazeSeed(
            id = "",
            authorName = "Dev Pick",
            title = "Crystal Split Vault",
            seed = "devpick-crystal-21",
            biome = "CAVERN",
            boardSize = 21L,
            difficulty = "NORMAL",
            strategicMaze = true
        )
        2 -> CommunityMazeSeed(
            id = "",
            authorName = "Dev Pick",
            title = "Glacier Express Relay",
            seed = "devpick-glacier-19",
            biome = "ICE",
            boardSize = 19L,
            difficulty = "NORMAL",
            strategicMaze = true
        )
        else -> CommunityMazeSeed(
            id = "",
            authorName = "Dev Pick",
            title = "Sunken Relic Labyrinth",
            seed = "devpick-relic-25",
            biome = "RUINS",
            boardSize = 25L,
            difficulty = "HARD",
            strategicMaze = true
        )
    }
}
