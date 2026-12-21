package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.Biome
import com.example.engine.BlockSpecial
import com.example.engine.BlockState
import com.example.engine.RunChallenge
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldGem
import com.example.ui.theme.ForgedGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MysticAmethyst
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RivalCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TileIce
import com.example.ui.theme.VolcanicOrange
import com.example.viewmodel.LiveRaceState

private fun packMiniCoord(x: Int, y: Int): Int = ((x and 0xFFFF) shl 16) or (y and 0xFFFF)

private fun parseMiniCoord(key: String): Int? {
    val comma = key.indexOf(',')
    if (comma <= 0) return null
    val x = key.substring(0, comma).toIntOrNull() ?: return null
    val y = key.substring(comma + 1).toIntOrNull() ?: return null
    return packMiniCoord(x, y)
}

/**
 * Bottom-Anchored Tactical Radar Mini-Map + Live Run Challenges & ULTRA Overdrive Deck.
 * Keeps the upper playfield completely clear while keeping the full labyrinth map and
 * active tactical contracts right under the player's thumbs!
 */
@Composable
fun BottomMapAndUltraDeck(
    race: LiveRaceState,
    onToggleFullMap: () -> Unit,
    onTriggerUltra: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        TacticalBottomMiniMap(
            race = race,
            onToggleFullMap = onToggleFullMap,
            modifier = Modifier.size(114.dp)
        )

        LiveChallengesAndUltraPanel(
            race = race,
            onTriggerUltra = onTriggerUltra,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun TacticalBottomMiniMap(
    race: LiveRaceState,
    onToggleFullMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFullMap = race.viewSize >= race.boardSize
    val biomeAccent = when (race.biome) {
        Biome.DESERT -> ForgedGold
        Biome.ICE -> TileIce
        Biome.VOLCANO -> VolcanicOrange
        Biome.CAVERN -> CrystalCyan
        Biome.RUINS -> MysticAmethyst
    }
    val blocksByCoord = remember(race.blocks) {
        HashMap<Int, BlockState>(race.blocks.size * 2).apply {
            race.blocks.forEach { (k, v) -> parseMiniCoord(k)?.let { put(it, v) } }
        }
    }
    val exploredPacked = remember(race.explored) {
        HashSet<Int>(race.explored.size * 2).apply {
            race.explored.forEach { k -> parseMiniCoord(k)?.let { add(it) } }
        }
    }
    val hiddenRevealedPacked = remember(race.hiddenRevealed) {
        HashSet<Int>(race.hiddenRevealed.size * 2).apply {
            race.hiddenRevealed.forEach { k -> parseMiniCoord(k)?.let { add(it) } }
        }
    }
    val gemCoords = remember(race.gems) {
        race.gems.mapNotNull { k ->
            val comma = k.indexOf(',')
            if (comma <= 0) null
            else {
                val x = k.substring(0, comma).toIntOrNull()
                val y = k.substring(comma + 1).toIntOrNull()
                if (x != null && y != null) Pair(x, y) else null
            }
        }
    }
    val scratchPath = remember { Path() }
    val inf = rememberInfiniteTransition(label = "bottom_minimap_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "minimap_blink"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianDeep.copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (isFullMap) 2.dp else 1.5.dp,
            color = if (isFullMap) CrystalCyan else biomeAccent.copy(alpha = 0.75f)
        ),
        shadowElevation = 6.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleFullMap)
            .semantics { contentDescription = if (isFullMap) "Collapse Full Map" else "Expand Full Map" }
            .testTag("bottom_tactical_minimap")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val mapSide = minOf(size.width, size.height)
                val originX = (size.width - mapSide) / 2f
                val originY = (size.height - mapSide) / 2f
                val cell = mapSide / race.boardSize.toFloat()
                val cellDrawSize = Size(cell.coerceAtLeast(1.4f), cell.coerceAtLeast(1.4f))

                // Full labyrinth grid: bright open corridors, crisp dark walls, orange TNT shortcuts
                for (gy in 0 until race.boardSize) {
                    val py = originY + gy * cell
                    for (gx in 0 until race.boardSize) {
                        val px = originX + gx * cell
                        val coordKey = packMiniCoord(gx, gy)
                        val block = blocksByCoord[coordKey]
                        val isDisguisedHidden = block != null &&
                            block.special == BlockSpecial.HIDDEN &&
                            coordKey !in hiddenRevealedPacked
                        val explored = coordKey in exploredPacked
                        val tileColor = when {
                            block == null || isDisguisedHidden -> {
                                if (explored) Color(0xFFE2E8F0).copy(alpha = 0.62f)
                                else Color(0xFF94A3B8).copy(alpha = 0.40f)
                            }
                            block.special == BlockSpecial.EXPLOSIVE -> VolcanicOrange.copy(alpha = 0.92f)
                            block.special == BlockSpecial.LOCKED -> ForgedGold.copy(alpha = 0.78f)
                            else -> Color(0xFF1E293B).copy(alpha = 0.92f)
                        }
                        drawRect(
                            color = tileColor,
                            topLeft = Offset(px, py),
                            size = cellDrawSize
                        )
                    }
                }

                // Active camera viewport box when zoomed in
                if (!isFullMap) {
                    val halfView = race.viewSize / 2f
                    val vx = (originX + (race.playerPos.x - halfView + 0.5f) * cell).coerceIn(originX, originX + mapSide)
                    val vy = (originY + (race.playerPos.y - halfView + 0.5f) * cell).coerceIn(originY, originY + mapSide)
                    val vr = (originX + (race.playerPos.x + halfView + 0.5f) * cell).coerceIn(originX, originX + mapSide)
                    val vb = (originY + (race.playerPos.y + halfView + 0.5f) * cell).coerceIn(originY, originY + mapSide)
                    drawRect(
                        color = CrystalCyan.copy(alpha = 0.62f),
                        topLeft = Offset(vx, vy),
                        size = Size((vr - vx).coerceAtLeast(4f), (vb - vy).coerceAtLeast(4f)),
                        style = Stroke(width = 1.4f)
                    )
                }

                // Gems
                for ((gx, gy) in gemCoords) {
                    drawCircle(
                        color = CrystalCyan,
                        radius = (cell * 0.44f).coerceAtLeast(1.8f),
                        center = Offset(originX + (gx + 0.5f) * cell, originY + (gy + 0.5f) * cell)
                    )
                }

                // Active Golden Rift Vein Event Marker (pulsing electric gold ring)
                race.activeGoldenRift?.let { rift ->
                    val rx = originX + (rift.pos.x + 0.5f) * cell
                    val ry = originY + (rift.pos.y + 0.5f) * cell
                    drawCircle(
                        color = Color(0xFFFFEA00).copy(alpha = 0.45f * pulse),
                        radius = (cell * 1.65f).coerceAtLeast(5.2f) * pulse,
                        center = Offset(rx, ry)
                    )
                    drawCircle(
                        color = Color(0xFFFFEA00),
                        radius = (cell * 0.95f).coerceAtLeast(3.2f),
                        center = Offset(rx, ry)
                    )
                }

                // Relay Beacons
                for (cp in race.checkpoints) {
                    val cx = originX + (cp.x + 0.5f) * cell
                    val cy = originY + (cp.y + 0.5f) * cell
                    val cleared = cp.key in race.playerCheckpointsCleared
                    if (cleared) {
                        drawCircle(
                            color = EmeraldGem.copy(alpha = 0.9f),
                            radius = (cell * 0.65f).coerceAtLeast(2.4f),
                            center = Offset(cx, cy)
                        )
                    } else {
                        val r = (cell * 1.15f).coerceAtLeast(4.0f) * (0.90f + 0.14f * pulse)
                        scratchPath.rewind()
                        scratchPath.moveTo(cx, cy - r)
                        scratchPath.lineTo(cx + r * 0.85f, cy)
                        scratchPath.lineTo(cx, cy + r)
                        scratchPath.lineTo(cx - r * 0.85f, cy)
                        scratchPath.close()
                        drawPath(scratchPath, color = ForgedGold)
                    }
                }

                // Finish Portal
                drawCircle(
                    color = (if (race.portalUnlocked) EmeraldGem else VolcanicOrange).copy(alpha = 0.96f * pulse),
                    radius = (cell * 1.12f).coerceAtLeast(3.6f),
                    center = Offset(
                        originX + (race.finishPos.x + 0.5f) * cell,
                        originY + (race.finishPos.y + 0.5f) * cell
                    )
                )

                // Rival AI blip (also visible in Gauntlet so player sees Moss taking the long detour!)
                drawCircle(
                    color = RivalCrimson.copy(alpha = 0.95f),
                    radius = (cell * 0.95f).coerceAtLeast(3.2f),
                    center = Offset(
                        originX + (race.rivalPos.x + 0.5f) * cell,
                        originY + (race.rivalPos.y + 0.5f) * cell
                    )
                )

                // Player blip
                val px = originX + (race.playerPos.x + 0.5f) * cell
                val py = originY + (race.playerPos.y + 0.5f) * cell
                drawCircle(
                    color = Color.White,
                    radius = (cell * 1.20f).coerceAtLeast(4.0f),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = ForgedGold,
                    radius = (cell * 0.85f).coerceAtLeast(2.8f),
                    center = Offset(px, py)
                )
            }

            // Crisp micro-badge at bottom of mini-map indicating 1-tap Full Map toggle
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color = ObsidianDeep.copy(alpha = 0.82f),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = null,
                        tint = if (isFullMap) CrystalCyan else ForgedGold,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = if (isFullMap) "FULL" else "MAP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = MonoFontFamily
                        ),
                        color = if (isFullMap) CrystalCyan else TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveChallengesAndUltraPanel(
    race: LiveRaceState,
    onTriggerUltra: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = race.runChallenges.count { it.completed }
    val allComplete = race.runChallenges.isNotEmpty() && completedCount == race.runChallenges.size
    val ultraReady = race.isPractice && race.ultraCharge >= 100
    val ultraFrac = (race.ultraCharge / 100f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Active Golden Rift Event Banner (urgent high-value world event!)
        race.activeGoldenRift?.let { rift ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFEA00).copy(alpha = 0.18f),
                border = BorderStroke(1.2.dp, Color(0xFFFFEA00)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("golden_rift_event_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "✨ GOLDEN RIFT (+${rift.rewardGems}💎)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = Color(0xFFFFEA00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${rift.remainingSec}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White
                    )
                }
            }
        }

        // Live 3-Contract Run Challenges Card
        if (race.runChallenges.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianCard.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = if (allComplete) 1.4.dp else 1.dp,
                    color = if (allComplete) ForgedGold else ObsidianBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_challenges_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (allComplete) "🏆 TRIPLE CROWN!" else "RUN CHALLENGES",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = if (allComplete) ForgedGold else CrystalCyan,
                            maxLines = 1
                        )
                        Text(
                            text = if (race.isOverclocked) {
                                "⚡${String.format(java.util.Locale.US, "%.1f", race.abyssalGemMultiplier)}× • $completedCount/${race.runChallenges.size}"
                            } else {
                                "$completedCount/${race.runChallenges.size}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (allComplete) EmeraldGem else ForgedGold
                        )
                    }
                    race.runChallenges.forEach { ch ->
                        ChallengeMiniRow(ch)
                    }
                }
            }
        }

        // ULTRA PLASMA DRILL OVERDRIVE Trigger & Charge Bar (Unlocks at Lv.4+ / Quick-Play / Abyssal)
        if (race.ultraMechanicsEnabled) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (ultraReady) CrystalCyan.copy(alpha = 0.24f) else ObsidianCard.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = if (ultraReady) 1.8.dp else 1.dp,
                    color = if (ultraReady) Color(0xFFFFEA00) else CrystalCyan.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = ultraReady, onClick = onTriggerUltra)
                    .testTag("ultra_overdrive_button")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Live progress fill behind label
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ultraFrac)
                            .height(34.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (ultraReady) {
                                        listOf(
                                            CrystalCyan.copy(alpha = 0.48f),
                                            ForgedGold.copy(alpha = 0.46f)
                                        )
                                    } else {
                                        listOf(
                                            CrystalCyan.copy(alpha = 0.22f),
                                            MysticAmethyst.copy(alpha = 0.24f)
                                        )
                                    }
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Ultra Plasma Drill",
                                tint = if (ultraReady) Color(0xFFFFEA00) else CrystalCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (ultraReady) "FIRE ULTRA BEAM!" else "ULTRA CORE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = if (ultraReady) Color(0xFFFFEA00) else TextPrimary,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = if (ultraReady) "READY ⚡" else "${race.ultraCharge}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (ultraReady) Color.White else CrystalCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeMiniRow(challenge: RunChallenge) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (challenge.completed) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Challenge completed",
                tint = EmeraldGem,
                modifier = Modifier.size(13.dp)
            )
        } else {
            Text(
                text = challenge.icon,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Text(
            text = challenge.title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (challenge.completed) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (challenge.completed) EmeraldGem else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ObsidianDeep)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(challenge.fraction)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (challenge.completed) EmeraldGem else ForgedGold)
            )
        }
        Text(
            text = if (challenge.completed) "+${challenge.rewardGems}💎" else "${challenge.clampedProgress}/${challenge.target}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = if (challenge.completed) EmeraldGem else TextMuted
        )
    }
}
