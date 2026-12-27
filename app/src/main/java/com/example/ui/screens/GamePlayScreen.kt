package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfileEntity
import com.example.engine.CampaignCatalog
import com.example.engine.CircuitProgressTelemetry
import com.example.engine.ENGINE_VERSION
import com.example.engine.GauntletStep
import com.example.engine.MazeGenerator
import com.example.engine.MinerRank
import com.example.engine.OverclockChain
import com.example.engine.PowerupType
import com.example.engine.RunGradeCalculator
import com.example.engine.TacticalRelic
import com.example.engine.UpgradeType
import com.example.engine.VerificationSource
import com.example.i18n.AppStrings
import com.example.i18n.LocalizedStrings
import com.example.ui.components.BottomMapAndUltraDeck
import com.example.ui.components.MazeCanvas
import com.example.ui.components.PostRaceRouteAnalyzer
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldGem
import com.example.ui.theme.ForgedGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RivalCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import com.example.viewmodel.LiveRaceState
import com.example.viewmodel.RaceStatus
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GamePlayScreen(
    race: LiveRaceState,
    profile: PlayerProfileEntity,
    strings: LocalizedStrings,
    clearedLevelIds: Set<Int> = emptySet(),
    ultraHdFx: Boolean = true,
    onToggleUltraHdFx: () -> Unit = {},
    highContrastMode: Boolean = false,
    onToggleHighContrast: () -> Unit = {},
    equippedSkin: com.example.engine.MinerSkin = com.example.engine.MinerSkin.FORGED_PROSPECTOR,
    equippedTrail: com.example.engine.PickaxeTrail = com.example.engine.PickaxeTrail.SPARK_GOLD,
    onCellTapped: (Int, Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onMineTarget: () -> Unit,
    onMinerSurge: () -> Unit,
    onTriggerUltra: () -> Unit,
    onSonar: () -> Unit,
    onCycleZoom: () -> Unit,
    onToggleFullMap: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onPlayAgain: () -> Unit,
    onRaceTheirGhost: () -> Unit = onPlayAgain,
    onNextRace: () -> Unit,
    onOverclockNextRace: () -> Unit,
    onOpenTutorial: () -> Unit,
    onExitToHub: () -> Unit
) {
    BackHandler {
        if (race.status == RaceStatus.PLAYING && !race.paused) {
            onTogglePause()
        } else {
            onExitToHub()
        }
    }

    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(race.seed, race.status) {
        if (race.status == RaceStatus.PLAYING) {
            runCatching { focusRequester.requestFocus() }
        }
    }
    val distToFinish = MazeGenerator.computeCircuitDistance(
        from = race.playerPos,
        uncapturedBeacons = race.remainingPlayerCheckpoints,
        finishPos = race.finishPos
    )
    val rivalDist = MazeGenerator.computeCircuitDistance(
        from = race.rivalPos,
        uncapturedBeacons = race.remainingRivalCheckpoints,
        finishPos = race.finishPos
    )

    // Full-screen immersive game surface with Hardware Keyboard & Gamepad Support (WASD/Arrows/D-Pad/ABXY)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (race.status != RaceStatus.PLAYING) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.Escape, Key.P, Key.ButtonStart -> {
                        onTogglePause()
                        true
                    }
                    else -> {
                        if (race.paused) return@onPreviewKeyEvent false
                        when (ev.key) {
                            Key.W, Key.DirectionUp -> { onMove(0, -1); true }
                            Key.S, Key.DirectionDown -> { onMove(0, 1); true }
                            Key.A, Key.DirectionLeft -> { onMove(-1, 0); true }
                            Key.D, Key.DirectionRight -> { onMove(1, 0); true }
                            Key.Spacebar, Key.Enter, Key.ButtonA -> { onMineTarget(); true }
                            Key.ShiftLeft, Key.ShiftRight, Key.ButtonX -> { onMinerSurge(); true }
                            Key.E, Key.ButtonY -> { onTriggerUltra(); true }
                            Key.Q, Key.ButtonB -> { onSonar(); true }
                            Key.M, Key.Tab, Key.ButtonSelect -> { onToggleFullMap(); true }
                            Key.Z -> { onCycleZoom(); true }
                            else -> false
                        }
                    }
                }
            }
    ) {
        MazeCanvas(
            race = race,
            founderAura = profile.founderPackOwned,
            ultraHdFx = ultraHdFx,
            highContrastMode = highContrastMode,
            equippedSkin = equippedSkin,
            equippedTrail = equippedTrail,
            onCellTapped = onCellTapped,
            onSwipeDirection = onMove,
            onToggleFullMap = onToggleFullMap,
            modifier = Modifier.fillMaxSize()
        )

        // Floating Translucent Top HUD Overlay (Cutout-safe on notched/foldable displays)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .windowInsetsPadding(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Exit, Stage/Biome Title, Music/SFX/Pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        IconButton(
                            onClick = onExitToHub,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gameplay_exit_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.exitRun,
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianCard.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            val ocSpec = OverclockChain.specFor(race.overclockTier)
                            val titleText = when {
                                race.isGauntlet -> "⛏️ FIRST-RUN GAUNTLET • 15×15"
                                race.overclockTier > 0 -> "${ocSpec.badge} • ${race.biome.wireName} (${race.boardSize}×${race.boardSize})"
                                race.abyssalFloor != null -> "🕳️ ABYSSAL FLOOR ${race.abyssalFloor} • ${race.biome.wireName} (${race.boardSize}×${race.boardSize})"
                                race.pvpRoomCode != null -> "⚡ PVP ${race.pvpRoomCode} • ${race.biome.wireName}"
                                race.ghostRacerName != null -> "👻 DAILY vs ${race.ghostRacerName} • ${race.biome.wireName}"
                                race.campaignTitle != null -> "Lv.${race.campaignLevelId} ${race.campaignTitle} (${race.boardSize}×${race.boardSize})"
                                else -> "${race.biome.wireName} • ${race.seed}"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    race.isGauntlet || race.overclockTier > 0 -> ForgedGold
                                    race.abyssalFloor != null -> CrystalCyan
                                    race.pvpRoomCode != null || race.ghostRacerName != null -> CrystalCyan
                                    else -> TextPrimary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val scoreEdge = (race.score / 250).coerceAtMost(4)
                            val lead2Delta = (rivalDist - distToFinish) + if (race.isPractice) scoreEdge else 0
                            val raceStatusLabel = when {
                                race.isGauntlet -> race.gauntletStep.iconCue.ifBlank { "COMPLETED" }
                                lead2Delta > 0 -> "LEAD +$lead2Delta"
                                lead2Delta < 0 -> "BEHIND $lead2Delta"
                                else -> "TIED"
                            }
                            val beaconSummary = if (race.checkpoints.isNotEmpty()) {
                                if (race.portalUnlocked) "🔓 OPEN"
                                else "⚡ ${race.playerCheckpointsCleared.size}/${race.checkpoints.size}"
                            } else {
                                "🏁 $distToFinish"
                            }
                            val rivalDisplay = when {
                                race.isGauntlet -> "🎓 TRAINING"
                                race.pvpOpponentName != null -> "⚔️ ${race.pvpOpponentName}"
                                race.ghostRacerName != null -> "👻 ${race.ghostRacerName}"
                                else -> "🤖 ${race.rivalPersonality.wireName} [${race.rivalIntentLabel}]"
                            }
                            Text(
                                text = "$rivalDisplay • $raceStatusLabel • $beaconSummary",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (race.isGauntlet) ForgedGold else if (lead2Delta >= 0) EmeraldGem else RivalCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("hud_rival_lead_status")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gameplay_music_button")
                        ) {
                            Icon(
                                if (profile.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                contentDescription = "Toggle Music",
                                tint = if (profile.musicEnabled) CrystalCyan else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gameplay_sound_button")
                        ) {
                            Icon(
                                if (profile.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp
                                else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = strings.soundLabel,
                                tint = if (profile.soundEnabled) ForgedGold else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gameplay_pause_button")
                        ) {
                            Icon(
                                if (race.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (race.paused) strings.resume else strings.pause,
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Translucent 4-Stat Telemetry HUD (with Monospace Digital Countdown & Danger Alert)
            val mins = (race.timer.coerceAtLeast(0)) / 60
            val secs = (race.timer.coerceAtLeast(0)) % 60
            val formattedClock = "%02d:%02d".format(mins, secs)
            val timerDanger = race.timer <= 15
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HudMetricCard(
                    label = strings.score,
                    value = "${race.score}",
                    accent = ForgedGold,
                    modifier = Modifier.weight(1f)
                )
                HudMetricCard(
                    label = if (race.activePower == PowerupType.SPEED) strings.speedHalfTag else strings.time,
                    value = formattedClock,
                    accent = if (timerDanger) RivalCrimson else ForgedGold,
                    borderAccent = if (timerDanger) RivalCrimson else ForgedGold.copy(alpha = 0.65f),
                    useMono = true,
                    modifier = Modifier
                        .weight(1.08f)
                        .testTag("hud_countdown_timer")
                )
                HudMetricCard(
                    label = strings.gems,
                    value = "${profile.gems}",
                    accent = EmeraldGem,
                    modifier = Modifier.weight(0.92f)
                )
                HudMetricCard(
                    label = if (race.feverRemainingSec > 0) "🔥 5×" else if (race.overdriveActive) "🔥 OVER" else strings.combo,
                    value = "x${race.combo}",
                    accent = if (race.feverRemainingSec > 0) Color(0xFFFFEA00) else if (race.overdriveActive) Color(0xFFFB923C) else ForgedGold,
                    borderAccent = if (race.feverRemainingSec > 0) Color(0xFFFFEA00) else null,
                    modifier = Modifier.weight(0.9f)
                )
            }

            if (race.isGauntlet && race.gauntletStep != GauntletStep.COMPLETED) {
                val stepNum = (race.gauntletStep.ordinal + 1).coerceAtMost(5)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ForgedGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.2.dp, ForgedGold),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("gauntlet_diegetic_cue")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "STEP $stepNum/5",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Black
                            ),
                            color = CrystalCyan
                        )
                        Text(
                            text = race.gauntletStep.iconCue,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ForgedGold
                        )
                    }
                }
            } else if (race.status == RaceStatus.PLAYING) {
                // Unmistakable Live Win-Condition Mission Strip: always tells the player HOW TO WIN!
                val obj = race.nextPlayerObjective
                val objSteps = abs(obj.x - race.playerPos.x) + abs(obj.y - race.playerPos.y)
                val opponentName = race.pvpOpponentName ?: race.ghostRacerName ?: race.rivalPersonality.wireName
                val rivalThreat = rivalDist <= 5 && race.portalUnlocked
                val missionColor = when {
                    rivalThreat -> RivalCrimson
                    race.portalUnlocked -> EmeraldGem
                    else -> ForgedGold
                }
                val missionText = when {
                    rivalThreat -> "🚨 $opponentName $rivalDist TILES FROM WIN — CARVE SHORTCUT!"
                    race.portalUnlocked -> "🎯 WIN: Reach 🏁 Exit Portal ($objSteps tiles) before $opponentName!"
                    else -> "🎯 WIN: Sync ⚡ Beacons (${race.playerCheckpointsCleared.size}/${race.checkpoints.size}) → 🏁 Exit before $opponentName"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = missionColor.copy(alpha = if (rivalThreat) 0.22f else 0.14f),
                    border = BorderStroke(1.dp, missionColor.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hud_win_objective_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = missionText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = missionColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (race.activeRelic != TacticalRelic.NONE) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = race.activeRelic.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = ForgedGold
                            )
                        } else if (race.shortcutsCarved > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✂️ ${race.shortcutsCarved}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = CrystalCyan
                            )
                        }
                    }
                }

                // Live Circuit Telemetry Progress Track (Player Gold vs Rival Crimson 0% -> 100%)
                val playerProg = CircuitProgressTelemetry.computeProgressFraction(
                    remainingCircuitDist = distToFinish,
                    initialCircuitDist = race.totalCircuitSpan,
                    clearedBeacons = race.playerCheckpointsCleared.size,
                    totalBeacons = race.checkpoints.size,
                    finished = race.status == RaceStatus.WON
                )
                val rivalProg = CircuitProgressTelemetry.computeProgressFraction(
                    remainingCircuitDist = rivalDist,
                    initialCircuitDist = race.totalCircuitSpan,
                    clearedBeacons = race.rivalCheckpointsCleared.size,
                    totalBeacons = race.checkpoints.size,
                    finished = race.status == RaceStatus.LOST && rivalDist <= 0
                )
                LiveCircuitRaceTrackBar(
                    playerFraction = playerProg,
                    rivalFraction = rivalProg,
                    totalBeacons = race.checkpoints.size
                )
            }

            // Row 3: Translucent Stamina, Powerup & Live Fever 5x Charge Strip
            val feverActiveNow = race.isPractice && race.feverRemainingSec > 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard.copy(alpha = 0.84f),
                border = BorderStroke(
                    1.dp,
                    if (feverActiveNow) Color(0xFFFFEA00) else ObsidianBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = strings.stamina,
                            tint = if (race.stamina < 25) RivalCrimson else EmeraldGem,
                            modifier = Modifier.size(16.dp)
                        )
                        LinearProgressIndicator(
                            progress = { (race.stamina / 100.0).toFloat().coerceIn(0f, 1f) },
                            color = if (race.stamina < 25) RivalCrimson else EmeraldGem,
                            trackColor = ObsidianDeep,
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = "${race.stamina.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )

                        if (race.hasKey) {
                            Icon(
                                Icons.Filled.VpnKey,
                                contentDescription = "Key",
                                tint = ForgedGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        val powerText = race.activePower?.let { p ->
                            val rem = (race.powerUntilTick - race.tickCount).coerceAtLeast(0)
                            "${AppStrings.powerupBadge(p)} ${rem}s"
                        } ?: strings.noPowerup
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (race.activePower != null) CrystalCyan.copy(alpha = 0.22f) else ObsidianDeep.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = powerText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (race.activePower != null) CrystalCyan else TextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Live Gradient Fever 5x Meter (introduced cleanly from Campaign Lv.2+ / Quick-Play / Gauntlet)
                    if (race.critMechanicsEnabled) {
                        val feverFrac = if (feverActiveNow) {
                            (race.feverRemainingSec / 10f).coerceIn(0f, 1f)
                        } else {
                            (race.feverCharge / 100f).coerceIn(0f, 1f)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hud_fever_bar")
                        ) {
                            Text(
                                text = if (feverActiveNow) "🔥 FEVER 5× • ${race.feverRemainingSec}s"
                                else "FEVER ${race.feverCharge}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (feverActiveNow) Color(0xFFFFEA00) else ForgedGold
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ObsidianDeep)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(feverFrac)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFFF59E0B),
                                                    Color(0xFFFF3B30),
                                                    Color(0xFFFFEA00)
                                                )
                                            )
                                        )
                                )
                            }
                        }

                        // Timed Combo Decay Meter (mining within 3s sustains chain & accelerates Fever)
                        if (race.combo > 0) {
                            val comboFrac = if (feverActiveNow) 1f else (race.comboTimerTicks / 3f).coerceIn(0f, 1f)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hud_combo_decay_bar")
                            ) {
                                Text(
                                    text = "COMBO x${race.combo} • +FEVER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (feverActiveNow) Color(0xFFFFEA00) else CrystalCyan
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(ObsidianDeep)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(comboFrac)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = if (feverActiveNow) {
                                                        listOf(ForgedGold, Color(0xFFFFEA00))
                                                    } else {
                                                        listOf(CrystalCyan, ForgedGold)
                                                    }
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Act Boss Telegraphed Seismic Shockwave Banner
            if (race.bossPulseTarget != null && race.bossPulseTicksLeft > 0 && race.status == RaceStatus.PLAYING) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RivalCrimson.copy(alpha = 0.90f),
                    border = BorderStroke(1.2.dp, ForgedGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hud_boss_pulse_warning")
                ) {
                    val bossAbilityTitle = (race.bossAbilityLabel ?: "BOSS SEISMIC PULSE").uppercase()
                    Text(
                        text = "⚠️ $bossAbilityTitle IN ${race.bossPulseTicksLeft}s — DODGE FOR BONUS & +ULTRA!",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Row 4: Live Head-to-Head Multi-Leg Circuit Progress Track with Relay Beacon Milestones
            val totalSpan = race.totalCircuitSpan.coerceAtLeast(1).toFloat()
            val playerProgress = (1f - (distToFinish / totalSpan)).coerceIn(0f, 1f)
            val rivalProgress = (1f - (rivalDist / totalSpan)).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianCard.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, if (race.portalUnlocked) EmeraldGem.copy(alpha = 0.45f) else ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_race_progress_track")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "YOU ${(playerProgress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ForgedGold
                    )
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                    ) {
                        val cy = size.height / 2f
                        drawLine(
                            color = ObsidianDeep,
                            start = androidx.compose.ui.geometry.Offset(6f, cy),
                            end = androidx.compose.ui.geometry.Offset(size.width - 6f, cy),
                            strokeWidth = 6f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        val trackW = (size.width - 12f).coerceAtLeast(1f)
                        drawLine(
                            color = (if (race.portalUnlocked) EmeraldGem else CrystalCyan).copy(alpha = 0.58f),
                            start = androidx.compose.ui.geometry.Offset(6f, cy),
                            end = androidx.compose.ui.geometry.Offset(6f + trackW * playerProgress, cy),
                            strokeWidth = 6f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        // Relay Beacon milestone markers spaced evenly across the circuit track
                        val cpTotal = race.checkpoints.size
                        val cpCleared = race.playerCheckpointsCleared.size
                        for (i in 1..cpTotal) {
                            val frac = i.toFloat() / (cpTotal + 1).toFloat()
                            val mx = 6f + trackW * frac
                            val isSynced = i <= cpCleared
                            drawCircle(
                                color = if (isSynced) EmeraldGem else ForgedGold,
                                radius = if (isSynced) 3.4f else 4.0f,
                                center = androidx.compose.ui.geometry.Offset(mx, cy)
                            )
                        }
                        // Finish portal flag (Amber when sealed, Emerald when unlocked)
                        drawCircle(
                            color = if (race.portalUnlocked) EmeraldGem else Color(0xFFF59E0B),
                            radius = 4.6f,
                            center = androidx.compose.ui.geometry.Offset(size.width - 6f, cy)
                        )
                        // Rival crimson marker
                        drawCircle(
                            color = RivalCrimson,
                            radius = 4.5f,
                            center = androidx.compose.ui.geometry.Offset(6f + trackW * rivalProgress, cy)
                        )
                        // Player gold marker on top
                        drawCircle(
                            color = ForgedGold,
                            radius = 5.3f,
                            center = androidx.compose.ui.geometry.Offset(6f + trackW * playerProgress, cy)
                        )
                    }
                    Text(
                        text = "${race.rivalPersonality.wireName.uppercase()} ${(rivalProgress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RivalCrimson
                    )
                }
            }
        }

        // Floating Bottom Tactile Controls Deck (Mini-Map + Challenges + ULTRA Core + Action Bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .navigationBarsPadding()
                .windowInsetsPadding(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Bottom-Anchored Full Labyrinth Mini-Map + Live Run Challenges & ULTRA Plasma Core
            if (race.status == RaceStatus.PLAYING && !race.paused) {
                BottomMapAndUltraDeck(
                    race = race,
                    onToggleFullMap = onToggleFullMap,
                    onTriggerUltra = onTriggerUltra
                )
            }

            // Zero-Modal Level 1 FTUE Contextual Coach Pill
            if (race.campaignLevelId == 1 && race.status == RaceStatus.PLAYING && !race.paused) {
                val ftueHint = when {
                    race.myTrail.size <= 2 ->
                        "Swipe or tap an open corridor to move • Follow the gold/green compass arrow"
                    race.brokenCount == 0 ->
                        "Tap an adjacent soft rock or press MINE to carve a faster shortcut"
                    race.checkpoints.isNotEmpty() && !race.portalUnlocked ->
                        "Sync the glowing Relay Beacon to unseal the Exit Portal!"
                    else -> null
                }
                if (ftueHint != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianCard.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, CrystalCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("level1_ftue_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TipsAndUpdates,
                                contentDescription = null,
                                tint = ForgedGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = ftueHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dynamic Interactive MINE Button: telegraphs target rock HP, TNT blast, or Precision Crit readiness!
                val frontPos = com.example.engine.GridPos(
                    race.playerPos.x + race.facingDir.x,
                    race.playerPos.y + race.facingDir.y
                )
                val activeTargetPos = race.targetBlock
                    ?.takeIf { abs(it.x - race.playerPos.x) + abs(it.y - race.playerPos.y) == 1 && race.blocks.containsKey(it.key) }
                    ?: frontPos.takeIf { race.blocks.containsKey(it.key) }
                val activeTargetBlock = activeTargetPos?.let { race.blocks[it.key] }
                val isCritWindowLive = androidx.compose.runtime.produceState(
                    initialValue = false,
                    key1 = race.critTargetPos,
                    key2 = race.critWindowEndMs
                ) {
                    val target = race.critTargetPos
                    if (!race.isPractice || target == null || race.critWindowEndMs <= 0L) {
                        value = false
                    } else {
                        val now = System.currentTimeMillis()
                        val waitOpen = (race.critWindowStartMs - now).coerceAtLeast(0L)
                        if (waitOpen > 0L) kotlinx.coroutines.delay(waitOpen)
                        val remaining = (race.critWindowEndMs - System.currentTimeMillis()).coerceAtLeast(0L)
                        if (remaining > 0L) {
                            value = true
                            kotlinx.coroutines.delay(remaining)
                        }
                        value = false
                    }
                }.value
                val critPrimed = isCritWindowLive && activeTargetPos != null && race.critTargetPos == activeTargetPos
                val mineAccent = when {
                    critPrimed -> Color(0xFFFFEA00)
                    activeTargetBlock?.special == com.example.engine.BlockSpecial.EXPLOSIVE -> Color(0xFFFB923C)
                    race.feverRemainingSec > 0 -> Color(0xFFFFEA00)
                    else -> ForgedGold
                }
                val mineLabel = when {
                    critPrimed -> "⚡ CRIT! (${activeTargetBlock?.hp ?: 1}HP)"
                    activeTargetBlock?.special == com.example.engine.BlockSpecial.EXPLOSIVE -> "💥 BLAST TNT!"
                    activeTargetBlock != null -> "⛏ ${activeTargetBlock.kind.name} (${activeTargetBlock.hp}HP)"
                    else -> strings.mineAction
                }
                OutlinedButton(
                    onClick = onMineTarget,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (critPrimed) 2.2.dp else 1.8.dp,
                        mineAccent
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (critPrimed) Color(0xFFFFEA00).copy(alpha = 0.22f) else ObsidianCard.copy(alpha = 0.92f),
                        contentColor = mineAccent
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1.24f)
                        .testTag("mine_button")
                ) {
                    Icon(
                        Icons.Filled.Construction,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mineLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (race.surgeMechanicsEnabled) {
                    val surgeReady = race.surgeCooldownTicks == 0 && race.stamina >= 18.0
                    val surgeAccent = when {
                        surgeReady && race.feverRemainingSec > 0 -> Color(0xFFFFEA00)
                        surgeReady -> CrystalCyan
                        else -> TextMuted
                    }
                    OutlinedButton(
                        onClick = onMinerSurge,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.6.dp,
                            if (surgeReady) surgeAccent else ObsidianBorder
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (surgeReady) CrystalCyan.copy(alpha = 0.16f) else ObsidianCard.copy(alpha = 0.90f),
                            contentColor = surgeAccent
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1.06f)
                            .testTag("surge_button")
                    ) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = "Kinetic Surge",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (race.surgeCooldownTicks == 0) "SURGE" else "${race.surgeCooldownTicks}s",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1
                        )
                    }
                }

                if (race.sonarMechanicsEnabled) {
                    OutlinedButton(
                        onClick = onSonar,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.6.dp,
                            if (race.sonarCharges > 0) CrystalCyan else ObsidianBorder
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianCard.copy(alpha = 0.90f),
                            contentColor = if (race.sonarCharges > 0) CrystalCyan else TextMuted
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .testTag("sonar_button")
                    ) {
                        Icon(
                            Icons.Filled.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (race.isPractice) "${race.sonarCharges}" else "${strings.sonarAction} (${race.sonarCharges})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }

                val isFullMap = race.viewSize >= race.boardSize
                OutlinedButton(
                    onClick = onCycleZoom,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (isFullMap) 1.8.dp else 1.4.dp,
                        if (isFullMap) CrystalCyan else ObsidianBorder
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isFullMap) CrystalCyan.copy(alpha = 0.22f) else ObsidianCard.copy(alpha = 0.90f),
                        contentColor = if (isFullMap) CrystalCyan else TextPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                    modifier = Modifier.testTag("zoom_button")
                ) {
                    Icon(
                        Icons.Filled.ZoomIn,
                        contentDescription = strings.zoom,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = if (isFullMap) "MAP" else "${race.viewSize}×${race.viewSize}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }

            if (profile.showDpad) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DpadButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        desc = "Move Left",
                        tag = "dpad_left",
                        onClick = { onMove(-1, 0) },
                        modifier = Modifier.weight(1f)
                    )
                    DpadButton(
                        icon = Icons.Filled.KeyboardArrowUp,
                        desc = "Move Up",
                        tag = "dpad_up",
                        onClick = { onMove(0, -1) },
                        modifier = Modifier.weight(1f)
                    )
                    DpadButton(
                        icon = Icons.Filled.KeyboardArrowDown,
                        desc = "Move Down",
                        tag = "dpad_down",
                        onClick = { onMove(0, 1) },
                        modifier = Modifier.weight(1f)
                    )
                    DpadButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        desc = "Move Right",
                        tag = "dpad_right",
                        onClick = { onMove(1, 0) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Pause Modal Overlay
        if (race.paused && race.status == RaceStatus.PLAYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianDeep.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ForgedGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.pause,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ForgedGold
                        )
                        Button(
                            onClick = onTogglePause,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForgedGold,
                                contentColor = ObsidianDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resume_button")
                        ) {
                            Text(strings.resume, style = MaterialTheme.typography.titleSmall)
                        }
                        Button(
                            onClick = onNextRace,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldGem,
                                contentColor = ObsidianDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pause_next_race_button")
                        ) {
                            Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = race.campaignLevelId?.let { id ->
                                    if (CampaignCatalog.byId(id + 1) != null) "NEXT RACE (Lv.${id + 1})" else "NEXT RACE"
                                } ?: "NEXT RACE",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleUltraHdFx,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (ultraHdFx) ForgedGold.copy(alpha = 0.75f) else ObsidianBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pause_toggle_3d_hd_fx_button")
                        ) {
                            Text(
                                text = if (ultraHdFx) "✨ 3D HD Dynamic FX: ON" else "⚡ Mode: Performance 120Hz",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (ultraHdFx) ForgedGold else TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleHighContrast,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (highContrastMode) CrystalCyan.copy(alpha = 0.8f) else ObsidianBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pause_toggle_high_contrast_button")
                        ) {
                            Text(
                                text = if (highContrastMode) "👁️ High-Contrast Symbols: ON" else "👁️ High-Contrast Symbols: OFF",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (highContrastMode) CrystalCyan else TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenTutorial,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, CrystalCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pause_guide_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = CrystalCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("FIELD MANUAL / GUIDE", color = CrystalCyan, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onPlayAgain,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.playAgain, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onExitToHub,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.exitRun, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Victory / Loss Result & Verified Receipt Overlay
        if (race.status != RaceStatus.PLAYING) {
            PostRunModal(
                race = race,
                profile = profile,
                strings = strings,
                clearedLevelIds = clearedLevelIds,
                onPlayAgain = onPlayAgain,
                onRaceTheirGhost = onRaceTheirGhost,
                onNextRace = onNextRace,
                onOverclockNextRace = onOverclockNextRace,
                onShare = {
                    val v = race.lastVerifyResult
                    val bd = race.lastBreakdown
                    val rivalRem = MazeGenerator.computeCircuitDistance(
                        from = race.rivalPos,
                        uncapturedBeacons = race.remainingRivalCheckpoints,
                        finishPos = race.finishPos
                    )
                    val grade = RunGradeCalculator.evaluate(
                        isWin = race.status == RaceStatus.WON,
                        bestCombo = bd?.bestCombo ?: race.bestCombo,
                        totalCritsLanded = race.totalCritsLanded,
                        shortcutsCarved = race.shortcutsCarved,
                        rivalRemainingSteps = rivalRem,
                        beaconsCleared = race.playerCheckpointsCleared.size,
                        timerRemaining = race.timer,
                        cellsExplored = bd?.cellsExplored ?: race.explored.size,
                        boardSize = race.boardSize
                    )
                    val crownTag = if (race.runChallenges.isNotEmpty() && race.runChallenges.all { it.completed }) " 🏆TRIPLE CROWN" else ""
                    val relicTag = if (race.activeRelic != TacticalRelic.NONE) " | Relic: ${race.activeRelic.title}" else ""
                    val shareText = "⛏️ Maze Miner Race v$ENGINE_VERSION | Rank ${grade.gradeLabel}$crownTag\n" +
                        "Seed: ${race.seed} (${race.boardSize}×${race.boardSize} ${race.biome.wireName}) | Score: ${race.score}$relicTag\n" +
                        "Crits: ${race.totalCritsLanded}⚡ • Shortcuts: ${race.shortcutsCarved}✂️ | " +
                        "${if (v?.verified == true) "VERIFIED #${v.rank ?: 1} (${v.fingerprint?.take(12) ?: "-"})" else "Expedition"}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, strings.shareResult))
                },
                onExitToHub = onExitToHub
            )
        }
    }
}

@Composable
private fun HudMetricCard(
    label: String,
    value: String,
    accent: Color,
    borderAccent: Color? = null,
    useMono: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCard.copy(alpha = 0.86f),
        border = BorderStroke(
            if (borderAccent != null) 1.5.dp else 1.dp,
            borderAccent ?: ObsidianBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = if (useMono) MonoFontFamily else MaterialTheme.typography.titleSmall.fontFamily
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DpadButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianElevated.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
            .height(50.dp)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = TextPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun PostRunModal(
    race: LiveRaceState,
    profile: PlayerProfileEntity,
    strings: LocalizedStrings,
    clearedLevelIds: Set<Int>,
    onPlayAgain: () -> Unit,
    onRaceTheirGhost: () -> Unit,
    onNextRace: () -> Unit,
    onOverclockNextRace: () -> Unit,
    onShare: () -> Unit,
    onExitToHub: () -> Unit
) {
    val isWin = race.status == RaceStatus.WON
    val verify = race.lastVerifyResult
    val breakdown = race.lastBreakdown
    val nextCampaignLevel = race.campaignLevelId?.let { CampaignCatalog.byId(it + 1) }
    val nextRaceLabel = when {
        nextCampaignLevel != null -> "NEXT RACE • Lv.${nextCampaignLevel.id}"
        else -> "NEXT RACE • NEW MAZE"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianCard,
            border = BorderStroke(
                1.5.dp,
                if (isWin) ForgedGold.copy(alpha = 0.6f) else RivalCrimson.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isWin) Icons.Filled.EmojiEvents else Icons.Filled.Timer,
                    contentDescription = null,
                    tint = if (isWin) ForgedGold else RivalCrimson,
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = if (isWin) strings.winTitle else strings.loseTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (isWin) ForgedGold else RivalCrimson
                )

                // Campaign 1-3 Stars Showcase
                if (isWin && race.campaignLevelId != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = if (i <= race.starsEarned) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Star $i",
                                tint = if (i <= race.starsEarned) ForgedGold else TextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    if (race.firstClearGemsEarned > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EmeraldGem.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, EmeraldGem.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "FIRST CLEAR BONUS +${race.firstClearGemsEarned} 💎",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldGem,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    race.newlyUnlockedAbility?.let { unlocked ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrystalCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CrystalCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("postrun_ability_unlocked_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "⚡ NEW ABILITY UNLOCKED: ${unlocked.displayName.uppercase()}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CrystalCyan
                                )
                                Text(
                                    text = unlocked.shortEffect,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                if (!isWin && race.loseReason != null) {
                    Text(
                        text = race.loseReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    val coachTip = when {
                        race.timer <= 0 ->
                            "Tactical Tip: Break ❄️ Ice blocks (+5s), chain Precision Crits (⚡) to save 50% stamina, and use SURGE along straightaways."
                        race.rivalPersonality == com.example.engine.RivalPersonality.VEX ->
                            "Counter Vex: Vex drills straight through walls—detonate 💥 TNT chains and time ⚡ Precision Crits to out-carve him to the Beacons."
                        race.rivalPersonality == com.example.engine.RivalPersonality.GOLDIE ->
                            "Counter Goldie: Goldie dashes 2 tiles down open halls—carve soft Dirt/Stone walls for ✂️ Shortcuts instead of chasing her around loops."
                        race.rivalPersonality == com.example.engine.RivalPersonality.MOSS ->
                            "Counter Moss: Sync your nearest ⚡ Beacon early (+12s +25 Stamina) and fire SURGE to pull ahead before the Portal unseals."
                        else ->
                            "Counter Rubble: Follow the golden ⚡ edge pin and carve 1-HP Dirt seams whenever the corridor loops away from your target."
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrystalCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, CrystalCyan.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("postrun_coach_tip")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TipsAndUpdates,
                                contentDescription = null,
                                tint = CrystalCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = coachTip,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // Cryptographic Verification Receipt Banner
                if (isWin && verify != null) {
                    val badgeColor = when (verify.source) {
                        VerificationSource.REMOTE_SERVER, VerificationSource.CANONICAL_LOCAL_SQLITE -> EmeraldGem
                        VerificationSource.PRACTICE_UNRANKED -> CrystalCyan
                        VerificationSource.REJECTED -> RivalCrimson
                    }
                    val badgeText = when (verify.source) {
                        VerificationSource.REMOTE_SERVER -> strings.serverVerifiedBadge
                        VerificationSource.CANONICAL_LOCAL_SQLITE -> strings.verifiedBadge
                        VerificationSource.PRACTICE_UNRANKED ->
                            race.campaignTitle?.let { "EXPEDITION • Lv.${race.campaignLevelId} $it" }
                                ?: strings.practiceBadge
                        VerificationSource.REJECTED -> "${strings.rejectedBadge}: ${verify.reason ?: ""}"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = badgeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verify_receipt_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = badgeText + (verify.rank?.let { " • #$it" } ?: ""),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeColor
                                )
                            }
                            if (verify.fingerprint != null) {
                                Text(
                                    text = "SHA-256: ${verify.fingerprint.take(24)}…",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                if (breakdown != null) {
                    val rivalRemAtFinish = MazeGenerator.computeCircuitDistance(
                        from = race.rivalPos,
                        uncapturedBeacons = race.remainingRivalCheckpoints,
                        finishPos = race.finishPos
                    )
                    val gradeReport = RunGradeCalculator.evaluate(
                        isWin = isWin,
                        bestCombo = breakdown.bestCombo,
                        totalCritsLanded = race.totalCritsLanded,
                        shortcutsCarved = race.shortcutsCarved,
                        rivalRemainingSteps = rivalRemAtFinish,
                        beaconsCleared = race.playerCheckpointsCleared.size,
                        timerRemaining = race.timer,
                        cellsExplored = breakdown.cellsExplored,
                        boardSize = race.boardSize
                    )
                    val exploredPct = gradeReport.exploredPct
                    val gradeLabel = gradeReport.gradeLabel
                    val gradeColor = when {
                        gradeLabel.startsWith("S+") -> Color(0xFFFFEA00)
                        gradeLabel.startsWith("S") -> ForgedGold
                        gradeLabel.startsWith("A") -> EmeraldGem
                        gradeLabel.startsWith("B") -> CrystalCyan
                        else -> RivalCrimson
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianDeep,
                        border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("postrun_telemetry_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.scoreBreakdown,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ForgedGold
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = gradeColor.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, gradeColor)
                                ) {
                                    Text(
                                        text = "RANK $gradeLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = gradeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            BreakdownRow(strings.score, "${breakdown.totalScore}")
                            BreakdownRow("Base + Time Bonus", "${breakdown.baseScore} + ${breakdown.timeBonus}")
                            if (race.checkpoints.isNotEmpty()) {
                                BreakdownRow(
                                    "Relay Beacons Synced",
                                    "${race.playerCheckpointsCleared.size}/${race.checkpoints.size} (Rival ${race.rivalCheckpointsCleared.size}/${race.checkpoints.size})"
                                )
                            }
                            BreakdownRow(
                                "Rival Margin (${race.rivalPersonality.wireName})",
                                if (isWin) "+$rivalRemAtFinish steps ahead" else "Outraced"
                            )
                            BreakdownRow("Precision Crits / Shortcuts", "${race.totalCritsLanded} ⚡ / ${race.shortcutsCarved} ✂️")
                            if (race.runChallenges.isNotEmpty()) {
                                val doneCh = race.runChallenges.count { it.completed }
                                val chSuffix = if (doneCh == race.runChallenges.size) " 🏆 TRIPLE CROWN" else ""
                                BreakdownRow("Run Challenges", "$doneCh/${race.runChallenges.size} (+${race.challengeGemsEarned} 💎)$chSuffix")
                            }
                            if (race.riftsClaimed > 0 || race.rivalRiftsStolen > 0) {
                                BreakdownRow(
                                    "Golden Rifts (You / Rival)",
                                    "${race.riftsClaimed} ✨ / ${race.rivalRiftsStolen} 🤖"
                                )
                            }
                            if (race.overclockTier > 0) {
                                val spec = OverclockChain.specFor(race.overclockTier)
                                BreakdownRow("Overclock Tier", "${spec.badge} (${String.format("%.1f", race.abyssalGemMultiplier)}× 💎)")
                            }
                            if (isWin && profile.streak > 1) {
                                val pct = (profile.streak.coerceAtMost(5) * 10)
                                BreakdownRow("Win Streak Multiplier", "🔥 ${profile.streak}× Streak (+$pct% 💎)")
                            }
                            BreakdownRow(strings.gems, "${breakdown.gemsCollected} (+${breakdown.walletGemsEarned} 💎)")
                            BreakdownRow("Blocks / Best Combo", "${breakdown.blocksBroken} / x${breakdown.bestCombo}")
                            BreakdownRow("Time / Maze Explored", "${breakdown.elapsedTicks}s / ${breakdown.cellsExplored} ($exploredPct%)")
                            if (race.activeRelic != TacticalRelic.NONE) {
                                val fracSuffix = if (race.relicFracturesTriggered > 0) " (${race.relicFracturesTriggered} fractures)" else ""
                                BreakdownRow("Tactical Relic", "${race.activeRelic.title}$fracSuffix")
                            }
                            BreakdownRow("Board / Biome", "${race.boardSize}×${race.boardSize} • ${race.biome.wireName}")
                        }
                    }
                }

                // Expandable Interactive Top-Down Route Heatmap & Replay Scrubber
                if (race.myTrail.size > 1) {
                    var showRouteAnalyzer by remember(race.seed, race.tickCount) { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = { showRouteAnalyzer = !showRouteAnalyzer },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrystalCyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("postrun_toggle_route_analyzer")
                    ) {
                        Text(
                            text = if (showRouteAnalyzer) "Hide Tactical Route Analyzer" else "📊 Inspect Route Heatmap & Replay",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CrystalCyan
                        )
                    }
                    if (showRouteAnalyzer) {
                        PostRaceRouteAnalyzer(race = race)
                    }
                }

                // Persistent "Next Unlock" Milestone Preview Card with visual progress bar (shown on both wins & losses!)
                val effectiveCleared = if (isWin && race.campaignLevelId != null) {
                    clearedLevelIds + race.campaignLevelId
                } else {
                    clearedLevelIds
                }
                val nextAbilityLevel = CampaignCatalog.levels
                    .firstOrNull { it.unlocksAbility != null && it.id !in effectiveCleared }
                val nextUpgradeGoal = UpgradeType.entries
                    .filter { profile.levelFor(it) < it.maxLevel }
                    .minByOrNull { it.costForNextLevel(profile.levelFor(it)) }
                val milestoneTitle: String
                val milestoneSubtitle: String
                val milestoneFraction: Float
                val milestoneCountLabel: String
                when {
                    nextAbilityLevel?.unlocksAbility != null -> {
                        val targetId = nextAbilityLevel.id
                        val clearedBefore = effectiveCleared.count { it <= targetId }
                        val levelsAway = (targetId - clearedBefore).coerceAtLeast(1)
                        milestoneTitle = "NEXT UNLOCK • ${nextAbilityLevel.unlocksAbility.displayName.uppercase()}"
                        milestoneSubtitle = if (levelsAway == 1) {
                            "1 win away (Clear Lv.$targetId) — ${nextAbilityLevel.unlocksAbility.shortEffect}"
                        } else {
                            "$levelsAway wins away (Reach Lv.$targetId) — ${nextAbilityLevel.unlocksAbility.shortEffect}"
                        }
                        milestoneFraction = (clearedBefore.toFloat() / targetId.toFloat()).coerceIn(0.08f, 1f)
                        milestoneCountLabel = "$clearedBefore/$targetId"
                    }
                    nextUpgradeGoal != null -> {
                        val lvl = profile.levelFor(nextUpgradeGoal)
                        val cost = nextUpgradeGoal.costForNextLevel(lvl).coerceAtLeast(1)
                        val remainingGems = (cost - profile.gems).coerceAtLeast(0)
                        val name = AppStrings.upgradeName(strings, nextUpgradeGoal)
                        milestoneTitle = if (remainingGems == 0) "FORGE READY • $name Lv.${lvl + 1}" else "NEXT FORGE • $name Lv.${lvl + 1}"
                        milestoneSubtitle = if (remainingGems == 0) {
                            "Enough Gems! Visit the Forge to upgrade now."
                        } else {
                            "$remainingGems💎 away from unlocking $name Lv.${lvl + 1}"
                        }
                        milestoneFraction = (profile.gems.toFloat() / cost.toFloat()).coerceIn(0.06f, 1f)
                        milestoneCountLabel = "${profile.gems.coerceAtMost(cost)}/$cost💎"
                    }
                    else -> {
                        val forgeLvls = profile.pickLevel + profile.lanternLevel + profile.staminaLevel +
                            profile.sonarLevel + profile.harvesterLevel + profile.shieldLevel
                        val estStars = effectiveCleared.size * 2
                        val power = MinerRank.powerPoints(profile.totalWins, estStars, forgeLvls)
                        val curRank = MinerRank.forProgress(profile.totalWins, estStars, forgeLvls)
                        val nextRank = MinerRank.nextRank(curRank)
                        milestoneTitle = nextRank?.let { "NEXT RANK • ${it.title.uppercase()}" } ?: "APEX MASTER ACHIEVED"
                        milestoneSubtitle = nextRank?.let {
                            val leftPts = (it.minPowerPoints - power).coerceAtLeast(1)
                            "$leftPts career pts away from ${it.badge} ${it.title}"
                        } ?: "All Forge Gear & Abilities Maxed • Push Singularity T3 Overclock!"
                        milestoneFraction = nextRank?.let {
                            (power.toFloat() / it.minPowerPoints.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                        } ?: 1f
                        milestoneCountLabel = nextRank?.let { "$power/${it.minPowerPoints}" } ?: "MAX"
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrystalCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, CrystalCyan.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("postrun_next_milestone_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚡ $milestoneTitle",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = CrystalCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = milestoneCountLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ForgedGold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { milestoneFraction },
                            color = CrystalCyan,
                            trackColor = ObsidianDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = milestoneSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // One-Tap Ghost Revenge on Losses: race the winning Rival/Ghost trail on the exact same seed!
                val canGhostRevenge = !isWin &&
                    !race.isGauntlet &&
                    race.pvpRoomId == null &&
                    (race.rivalTrail.size >= 2 || race.ghostFrames.isNotEmpty())
                if (canGhostRevenge) {
                    Button(
                        onClick = onRaceTheirGhost,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrystalCyan,
                            contentColor = ObsidianDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("postrun_ghost_revenge_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (race.wasCloseLoss) "👻 SO CLOSE! RACE THEIR GHOST" else "👻 RACE THEIR GHOST",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                        )
                    }
                }

                // Always-available prominent Next Race button (Campaign next level OR fresh randomized maze & endpoint)
                Button(
                    onClick = onNextRace,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGem,
                        contentColor = ObsidianDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("postrun_next_race_button")
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = nextRaceLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                if (isWin && !race.isGauntlet && race.pvpRoomId == null) {
                    val nextOcTier = OverclockChain.nextTierAfterWin(race.overclockTier)
                    val nextOcSpec = OverclockChain.specFor(nextOcTier)
                    val ocBonusPct = ((nextOcSpec.gemMultiplier - 1f) * 100f).roundToInt()
                    OutlinedButton(
                        onClick = onOverclockNextRace,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.8.dp, Color(0xFFFFEA00)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFFFEA00).copy(alpha = 0.16f),
                            contentColor = Color(0xFFFFEA00)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("postrun_overclock_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${nextOcSpec.badge} (+${ocBonusPct}% 💎)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                        )
                    }
                }

                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForgedGold,
                        contentColor = ObsidianDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("postrun_play_again_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.playAgain, style = MaterialTheme.typography.titleSmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isWin) {
                        OutlinedButton(
                            onClick = onShare,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.shareResult, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onExitToHub,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.openHub, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun LiveCircuitRaceTrackBar(
    playerFraction: Float,
    rivalFraction: Float,
    totalBeacons: Int
) {
    val pFrac = playerFraction.coerceIn(0f, 1f)
    val rFrac = rivalFraction.coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianCard.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hud_live_circuit_track")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "START",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = TextMuted
            )
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(12.dp)
            ) {
                val cy = size.height * 0.5f
                val pad = 6f
                val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
                // Base rail
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(pad, cy),
                    end = Offset(pad + trackW, cy),
                    strokeWidth = 4f
                )
                // Player gold progress fill
                drawLine(
                    color = ForgedGold.copy(alpha = 0.82f),
                    start = Offset(pad, cy),
                    end = Offset(pad + trackW * pFrac, cy),
                    strokeWidth = 4f
                )
                // Beacon milestone ticks
                if (totalBeacons > 0) {
                    for (i in 1..totalBeacons) {
                        val bx = pad + trackW * (i.toFloat() / (totalBeacons + 1).toFloat())
                        drawCircle(
                            color = CrystalCyan.copy(alpha = 0.75f),
                            radius = 2.6f,
                            center = Offset(bx, cy)
                        )
                    }
                }
                // Rival marker (crimson dot)
                val rx = pad + trackW * rFrac
                drawCircle(color = Color.White, radius = 5.4f, center = Offset(rx, cy))
                drawCircle(color = RivalCrimson, radius = 4.0f, center = Offset(rx, cy))
                // Player marker (forged gold dot on top)
                val px = pad + trackW * pFrac
                drawCircle(color = Color.White, radius = 6.2f, center = Offset(px, cy))
                drawCircle(color = ForgedGold, radius = 4.6f, center = Offset(px, cy))
            }
            Text(
                text = "${(pFrac * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Black),
                color = ForgedGold
            )
        }
    }
}
