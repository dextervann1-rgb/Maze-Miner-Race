package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldGem
import com.example.ui.theme.ForgedGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.RivalCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LiveRaceState
import kotlin.math.roundToInt

/**
 * Interactive Post-Race Top-Down Route Heatmap & Replay Scrubber:
 * Plots remaining maze walls, Relay Beacons, Finish Portal, Player's Gold Trail,
 * and AI Rival's Crimson Trail so players can scrub 0%..100% to analyze shortcut wins & losses!
 */
@Composable
fun PostRaceRouteAnalyzer(
    race: LiveRaceState,
    modifier: Modifier = Modifier
) {
    var scrubFraction by remember(race.seed, race.tickCount) { mutableFloatStateOf(1f) }
    val pTrail = race.myTrail
    val rTrail = race.rivalTrail
    val pVisibleCount = ((pTrail.size - 1) * scrubFraction).roundToInt().coerceIn(0, (pTrail.size - 1).coerceAtLeast(0))
    val rVisibleCount = ((rTrail.size - 1) * scrubFraction).roundToInt().coerceIn(0, (rTrail.size - 1).coerceAtLeast(0))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianDeep,
        border = BorderStroke(1.dp, CrystalCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("postrun_route_analyzer")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📊 TACTICAL ROUTE ANALYZER",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = CrystalCyan
                )
                Text(
                    text = "${(scrubFraction * 100f).roundToInt()}% REPLAY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ForgedGold
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                val n = race.boardSize.coerceAtLeast(5)
                val cell = (size.width / n).coerceAtLeast(1f)

                // Dark subterranean floor
                drawRect(color = Color(0xFF0A0D16), size = size)

                // Remaining maze walls
                race.blocks.forEach { (key, _) ->
                    val comma = key.indexOf(',')
                    if (comma > 0) {
                        val bx = key.substring(0, comma).toIntOrNull() ?: return@forEach
                        val by = key.substring(comma + 1).toIntOrNull() ?: return@forEach
                        drawRect(
                            color = Color(0xFF283148),
                            topLeft = Offset(bx * cell, by * cell),
                            size = Size(cell - 0.5f, cell - 0.5f)
                        )
                    }
                }

                // Relay Beacons (Cyan)
                race.checkpoints.forEach { cp ->
                    drawCircle(
                        color = CrystalCyan,
                        radius = (cell * 0.34f).coerceAtLeast(2.5f),
                        center = Offset((cp.x + 0.5f) * cell, (cp.y + 0.5f) * cell)
                    )
                }

                // Finish Portal (Emerald)
                drawCircle(
                    color = EmeraldGem,
                    radius = (cell * 0.42f).coerceAtLeast(3.5f),
                    center = Offset((race.finishPos.x + 0.5f) * cell, (race.finishPos.y + 0.5f) * cell)
                )

                // Rival Trail (Crimson)
                if (rTrail.size > 1 && rVisibleCount > 0) {
                    val strokeW = (cell * 0.24f).coerceAtLeast(2f)
                    for (i in 0 until rVisibleCount) {
                        val a = rTrail[i]
                        val b = rTrail[i + 1]
                        drawLine(
                            color = RivalCrimson.copy(alpha = 0.85f),
                            start = Offset((a.x + 0.5f) * cell, (a.y + 0.5f) * cell),
                            end = Offset((b.x + 0.5f) * cell, (b.y + 0.5f) * cell),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
                rTrail.getOrNull(rVisibleCount)?.let { head ->
                    drawCircle(
                        color = RivalCrimson,
                        radius = (cell * 0.38f).coerceAtLeast(3f),
                        center = Offset((head.x + 0.5f) * cell, (head.y + 0.5f) * cell)
                    )
                }

                // Player Trail (Forged Gold)
                if (pTrail.size > 1 && pVisibleCount > 0) {
                    val strokeW = (cell * 0.28f).coerceAtLeast(2.4f)
                    for (i in 0 until pVisibleCount) {
                        val a = pTrail[i]
                        val b = pTrail[i + 1]
                        drawLine(
                            color = ForgedGold.copy(alpha = 0.94f),
                            start = Offset((a.x + 0.5f) * cell, (a.y + 0.5f) * cell),
                            end = Offset((b.x + 0.5f) * cell, (b.y + 0.5f) * cell),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
                pTrail.getOrNull(pVisibleCount)?.let { head ->
                    drawCircle(
                        color = Color.White,
                        radius = (cell * 0.44f).coerceAtLeast(3.8f),
                        center = Offset((head.x + 0.5f) * cell, (head.y + 0.5f) * cell)
                    )
                    drawCircle(
                        color = ForgedGold,
                        radius = (cell * 0.32f).coerceAtLeast(2.8f),
                        center = Offset((head.x + 0.5f) * cell, (head.y + 0.5f) * cell)
                    )
                }
            }

            Slider(
                value = scrubFraction,
                onValueChange = { scrubFraction = it.coerceIn(0f, 1f) },
                colors = SliderDefaults.colors(
                    thumbColor = ForgedGold,
                    activeTrackColor = CrystalCyan,
                    inactiveTrackColor = ObsidianBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("postrun_route_scrubber")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("🟡 You (${pTrail.size} steps)", style = MaterialTheme.typography.labelSmall, color = ForgedGold)
                Text("🔴 Rival (${rTrail.size} steps)", style = MaterialTheme.typography.labelSmall, color = RivalCrimson)
                Text("🔵 Beacons • 🟢 Exit", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text(
                text = "Scrub the timeline to spot shortcut divergences vs the AI rival.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
