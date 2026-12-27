package com.example.ui.components

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.engine.Biome
import com.example.engine.BlockKind
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldGem
import com.example.ui.theme.ForgedGold
import com.example.ui.theme.MysticAmethyst
import com.example.ui.theme.RivalCrimson
import com.example.ui.theme.TileCrystalLight
import com.example.ui.theme.TileDirtLight
import com.example.ui.theme.TileGambleLight
import com.example.ui.theme.TileIronLight
import com.example.ui.theme.TileStoneLight
import com.example.ui.theme.VolcanicOrange
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * User-configurable graphics quality preset for the 3D HD Dynamic FX renderer.
 */
enum class GraphicsQualityMode(val label: String) {
    ULTRA_3D_HD("3D HD Dynamic FX"),
    BALANCED_120HZ("Performance 120Hz")
}

object GraphicsQualityPrefs {
    private const val PREFS_NAME = "maze_miner_graphics_prefs"
    private const val KEY_ULTRA_HD = "ultra_3d_hd_fx"

    fun isUltraHdEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ULTRA_HD, true)

    fun setUltraHdEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ULTRA_HD, enabled)
            .apply()
    }
}

/**
 * Pure deterministic 3D spatial math helpers (verified by unit tests):
 * - Equal-distance inverse-square point-light attenuation
 * - Stereo spatial pan calculation [-1f..+1f] for 3D positional audio
 */
object DynamicFx3DMath {
    fun computeLightAttenuation(dx: Float, dy: Float, radius: Float): Float {
        if (radius <= 0f) return 0f
        val dist = hypot(dx, dy)
        if (dist >= radius) return 0f
        val linear = (1f - dist / radius).coerceIn(0f, 1f)
        return linear * linear
    }

    fun computeStereoPan(sourceX: Int, listenerX: Int, spanTiles: Float = 6f): Float {
        if (spanTiles <= 0f) return 0f
        return ((sourceX - listenerX) / spanTiles).coerceIn(-0.92f, 0.92f)
    }

    fun computeDirectionalShadowOffset(
        blockX: Float,
        blockY: Float,
        lightX: Float,
        lightY: Float,
        maxOffsetPx: Float
    ): Pair<Float, Float> {
        val vx = blockX - lightX
        val vy = blockY - lightY
        val len = sqrt(vx * vx + vy * vy)
        if (len < 0.001f) return 0f to (maxOffsetPx * 0.45f)
        val clamped = (len / 4.5f).coerceIn(0.28f, 1.0f)
        val scale = (maxOffsetPx * clamped) / len
        return (vx * scale) to (vy * scale)
    }

    data class EdgeIndicatorPos(val x: Float, val y: Float, val angleRad: Float)

    /**
     * Computes screen-perimeter intersection point + heading angle when a world entity lies outside
     * the visible viewport. Returns null if the entity is already visible on screen.
     */
    fun computeEdgeIndicator(
        targetX: Float,
        targetY: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        marginX: Float,
        marginTop: Float,
        marginBottom: Float
    ): EdgeIndicatorPos? {
        if (viewportWidth <= marginX * 2f || viewportHeight <= (marginTop + marginBottom)) return null
        if (targetX in marginX..(viewportWidth - marginX) &&
            targetY in marginTop..(viewportHeight - marginBottom)
        ) {
            return null
        }
        val cx = viewportWidth * 0.5f
        val cy = (marginTop + (viewportHeight - marginBottom)) * 0.5f
        val dx = targetX - cx
        val dy = targetY - cy
        if (abs(dx) < 0.001f && abs(dy) < 0.001f) return null
        val halfW = (viewportWidth * 0.5f - marginX).coerceAtLeast(10f)
        val halfH = ((viewportHeight - marginTop - marginBottom) * 0.5f).coerceAtLeast(10f)
        val tx = if (abs(dx) > 0.001f) halfW / abs(dx) else Float.MAX_VALUE
        val ty = if (abs(dy) > 0.001f) halfH / abs(dy) else Float.MAX_VALUE
        val t = kotlin.math.min(tx, ty)
        val ix = (cx + dx * t).coerceIn(marginX, viewportWidth - marginX)
        val iy = (cy + dy * t).coerceIn(marginTop, viewportHeight - marginBottom)
        val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat()
        return EdgeIndicatorPos(ix, iy, angle)
    }
}

/**
 * 3D HD Dynamic FX Engine — zero per-frame allocations (reuses caller's scratchPath).
 * Renders volumetric biome god-rays, directional cast block shadows, real-time headlamp
 * specular bevels, glowing point-light floor bounce, gravity-arcing 3D faceted debris,
 * kinetic fever speedlines, and telegraphed Act Boss seismic rings.
 */
object DynamicFx3DRenderer {

    /**
     * Parallax subterranean volumetric light shafts & atmospheric depth beams.
     */
    fun DrawScope.draw3DParallaxGodRays(
        biome: Biome,
        camX: Float,
        camY: Float,
        phase: Float,
        pulse: Float,
        scratchPath: Path
    ) {
        val rayColor = when (biome) {
            Biome.DESERT -> Color(0xFFFFD166)
            Biome.ICE -> Color(0xFF7DD3FC)
            Biome.VOLCANO -> Color(0xFFFF7A33)
            Biome.CAVERN -> Color(0xFF38F9D7)
            Biome.RUINS -> Color(0xFFC084FC)
        }
        val parallaxX = (camX * 14f) % (size.width * 0.35f + 1f)
        val parallaxY = (camY * 8f) % (size.height * 0.25f + 1f)
        val rayCount = 4
        for (i in 0 until rayCount) {
            val baseX = ((size.width * (0.14f + i * 0.26f) - parallaxX * 0.35f) + size.width * 2f) % (size.width * 1.25f) - size.width * 0.12f
            val sway = sin((phase * 2.0 * PI + i * 1.45)).toFloat() * (size.width * 0.035f)
            val topX = baseX + sway
            val topWidth = size.width * (0.065f + (i % 2) * 0.03f)
            val botSpread = size.width * 0.19f
            val rayAlpha = (0.055f + 0.032f * pulse) * (if (i % 2 == 0) 1f else 0.78f)
            scratchPath.rewind()
            scratchPath.moveTo(topX, -20f - parallaxY * 0.15f)
            scratchPath.lineTo(topX + topWidth, -20f - parallaxY * 0.15f)
            scratchPath.lineTo(topX + topWidth + botSpread, size.height + 20f)
            scratchPath.lineTo(topX + botSpread * 0.38f, size.height + 20f)
            scratchPath.close()
            drawPath(
                path = scratchPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        rayColor.copy(alpha = rayAlpha),
                        rayColor.copy(alpha = rayAlpha * 0.35f),
                        Color.Transparent
                    )
                )
            )
        }
    }

    /**
     * Real-time directional cast shadow + 3D dynamic specular rim bevel on blocks relative to the
     * player's moving headlamp position. Zero Path/String allocations.
     */
    fun DrawScope.draw3DDynamicBlockLighting(
        gx: Int,
        gy: Int,
        playerX: Float,
        playerY: Float,
        topLeft: Offset,
        rectSize: Size,
        visionRadius: Int,
        alpha: Float,
        pulse: Float,
        blockKind: BlockKind,
        scratchPath: Path
    ) {
        val dx = gx - playerX
        val dy = gy - playerY
        val atten = DynamicFx3DMath.computeLightAttenuation(dx, dy, (visionRadius + 1.5f).coerceAtLeast(3.5f))
        if (atten <= 0.03f) return

        val w = rectSize.width
        val h = rectSize.height
        val (shX, shY) = DynamicFx3DMath.computeDirectionalShadowOffset(
            blockX = gx.toFloat(),
            blockY = gy.toFloat(),
            lightX = playerX,
            lightY = playerY,
            maxOffsetPx = w * 0.24f
        )

        // 3D Projected Ground Shadow Extrusion cast away from miner's headlamp
        val shadowAlpha = (0.34f * atten * alpha).coerceIn(0f, 0.38f)
        scratchPath.rewind()
        scratchPath.moveTo(topLeft.x + w * 0.08f, topLeft.y + h * 0.12f)
        scratchPath.lineTo(topLeft.x + w * 0.94f, topLeft.y + h * 0.12f)
        scratchPath.lineTo(topLeft.x + w * 0.94f + shX, topLeft.y + h * 0.96f + shY)
        scratchPath.lineTo(topLeft.x + w * 0.08f + shX, topLeft.y + h * 0.96f + shY)
        scratchPath.close()
        drawPath(
            path = scratchPath,
            color = Color(0xFF04070D).copy(alpha = shadowAlpha)
        )

        // Specular 3D Rim Highlight on the exact edge facing the miner's headlamp
        val rimTint = when (blockKind) {
            BlockKind.CRYSTAL -> TileCrystalLight
            BlockKind.GAMBLE -> TileGambleLight
            BlockKind.IRON -> TileIronLight
            BlockKind.STONE -> TileStoneLight
            BlockKind.DIRT -> TileDirtLight
        }
        val rimAlpha = ((0.22f + 0.52f * atten) * (0.85f + 0.15f * pulse) * alpha).coerceIn(0f, 0.78f)
        val strokeW = (w * 0.055f).coerceAtLeast(1.8f)

        if (dy > 0.2f) {
            // Light is above -> illuminate top 3D bevel edge
            drawLine(
                color = rimTint.copy(alpha = rimAlpha),
                start = Offset(topLeft.x + w * 0.12f, topLeft.y + strokeW * 0.6f),
                end = Offset(topLeft.x + w * 0.88f, topLeft.y + strokeW * 0.6f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        } else if (dy < -0.2f) {
            // Light is below -> illuminate bottom face lip
            drawLine(
                color = rimTint.copy(alpha = rimAlpha * 0.85f),
                start = Offset(topLeft.x + w * 0.14f, topLeft.y + h - strokeW * 0.6f),
                end = Offset(topLeft.x + w * 0.86f, topLeft.y + h - strokeW * 0.6f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
        if (dx > 0.2f) {
            // Light is to the left -> illuminate left 3D bevel edge
            drawLine(
                color = rimTint.copy(alpha = rimAlpha),
                start = Offset(topLeft.x + strokeW * 0.6f, topLeft.y + h * 0.12f),
                end = Offset(topLeft.x + strokeW * 0.6f, topLeft.y + h * 0.86f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        } else if (dx < -0.2f) {
            // Light is to the right -> illuminate right 3D bevel edge
            drawLine(
                color = rimTint.copy(alpha = rimAlpha),
                start = Offset(topLeft.x + w - strokeW * 0.6f, topLeft.y + h * 0.12f),
                end = Offset(topLeft.x + w - strokeW * 0.6f, topLeft.y + h * 0.86f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }

    /**
     * Soft 3D bloom & floor point-light reflection emitted by glowing map elements
     * (Lava puddles, Relay Beacons, Golden Rifts, Finish Portal, Crystal blocks).
     */
    fun DrawScope.draw3DPointLightGlow(
        center: Offset,
        radius: Float,
        color: Color,
        intensity: Float
    ) {
        val clamped = intensity.coerceIn(0f, 1f)
        if (clamped <= 0.02f || radius <= 2f) return
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.42f * clamped),
                    color.copy(alpha = 0.16f * clamped),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }

    /**
     * Gravity-arcing 3D-faceted tumbling rock & crystal shatter shards with individual ground
     * shadows, specular highlights, and dynamic heat-bloom flash on impact.
     */
    fun DrawScope.draw3DFacetedPhysicsDebris(
        origin: Offset,
        cellSize: Float,
        hitAnimValue: Float,
        broke: Boolean,
        exploded: Boolean,
        kind: BlockKind?,
        scratchPath: Path
    ) {
        if (hitAnimValue <= 0.02f) return
        val progress = (1f - hitAnimValue).coerceIn(0f, 1f)
        val baseColor = when (kind) {
            BlockKind.DIRT -> TileDirtLight
            BlockKind.STONE -> TileStoneLight
            BlockKind.IRON -> TileIronLight
            BlockKind.CRYSTAL -> CrystalCyan
            BlockKind.GAMBLE -> ForgedGold
            null -> ForgedGold
        }
        val highlightColor = when (kind) {
            BlockKind.CRYSTAL -> Color.White
            BlockKind.GAMBLE -> Color(0xFFFFF59D)
            else -> ForgedGold
        }

        // Core volumetric impact bloom flash (fades rapidly in first 35%)
        val flashAlpha = (hitAnimValue * hitAnimValue * (if (exploded) 0.72f else 0.48f)).coerceIn(0f, 0.8f)
        val flashRadius = cellSize * (if (exploded) 1.35f else 0.72f) * (0.65f + 0.55f * progress)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = flashAlpha),
                    highlightColor.copy(alpha = flashAlpha * 0.65f),
                    Color.Transparent
                ),
                center = origin,
                radius = flashRadius
            ),
            radius = flashRadius,
            center = origin
        )

        // 3D tumbling shards with parabolic Z-height arc + cast ground shadow
        val shardCount = when {
            exploded -> 18
            broke -> 14
            else -> 8
        }
        val maxSpread = cellSize * (if (exploded) 1.65f else if (broke) 0.98f else 0.58f)
        for (i in 0 until shardCount) {
            val angle = (i * (2.0 * PI / shardCount)) + (i % 3) * 0.21
            val speedFactor = 0.62f + (i % 4) * 0.16f
            val dist = maxSpread * speedFactor * progress
            val groundX = origin.x + (cos(angle) * dist).toFloat()
            val groundY = origin.y + (sin(angle) * dist).toFloat()

            // Parabolic 3D Z-elevation arc: launches upward then drops under gravity
            val zPeak = cellSize * (0.34f + (i % 3) * 0.14f) * (if (exploded) 1.35f else 1f)
            val zHeight = (4f * progress * (1f - progress) * zPeak).coerceAtLeast(0f)
            val drawX = groundX
            val drawY = groundY - zHeight

            val shardR = cellSize * (0.068f + (i % 3) * 0.028f) * (0.55f + 0.45f * hitAnimValue)
            val rot = progress * (if (i % 2 == 0) 6.5f else -6.5f) + i * 0.9f
            val cosR = cos(rot)
            val sinR = sin(rot)

            // Ground shadow beneath airborne 3D shard
            val shadowScale = (1f - (zHeight / (cellSize * 0.9f))).coerceIn(0.35f, 1f)
            drawOval(
                color = Color.Black.copy(alpha = 0.35f * hitAnimValue * shadowScale),
                topLeft = Offset(groundX - shardR * 0.9f * shadowScale, groundY - shardR * 0.42f * shadowScale),
                size = Size(shardR * 1.8f * shadowScale, shardR * 0.85f * shadowScale)
            )

            // 3D Faceted Diamond/Polygon Shard (dark body + specular facet)
            scratchPath.rewind()
            scratchPath.moveTo(drawX + cosR * shardR * 1.25f, drawY + sinR * shardR * 1.25f)
            scratchPath.lineTo(drawX - sinR * shardR * 0.78f, drawY + cosR * shardR * 0.78f)
            scratchPath.lineTo(drawX - cosR * shardR * 1.05f, drawY - sinR * shardR * 1.05f)
            scratchPath.lineTo(drawX + sinR * shardR * 0.62f, drawY - cosR * shardR * 0.62f)
            scratchPath.close()

            val shardTint = if (i % 3 == 0) highlightColor else baseColor
            drawPath(scratchPath, color = shardTint.copy(alpha = hitAnimValue.coerceIn(0f, 0.95f)))
            drawPath(
                scratchPath,
                color = Color.White.copy(alpha = (hitAnimValue * 0.65f).coerceIn(0f, 0.72f)),
                style = Stroke(width = 1.2f)
            )
        }
    }

    /**
     * High-velocity radial depth speedlines around the viewport edges during 5x Fever,
     * Kinetic Surge, or Speed Overdrive for tactile arcade velocity feel.
     */
    fun DrawScope.draw3DKineticSpeedlines(
        intensity: Float,
        phase: Float,
        accent: Color
    ) {
        val clamped = intensity.coerceIn(0f, 1f)
        if (clamped <= 0.04f) return
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = hypot(cx, cy)
        val lineCount = 22
        for (i in 0 until lineCount) {
            val ang = (i.toFloat() / lineCount) * (2f * PI.toFloat()) + phase * 0.55f
            val jitter = ((i * 37) % 10) / 10f
            val startR = maxR * (0.64f + 0.12f * jitter)
            val endR = maxR * 1.04f
            val cosA = cos(ang)
            val sinA = sin(ang)
            val lineAlpha = (0.14f + 0.24f * clamped) * (0.55f + 0.45f * sin(phase * 12f + i).coerceAtLeast(0f))
            drawLine(
                color = accent.copy(alpha = lineAlpha.coerceIn(0f, 0.45f)),
                start = Offset(cx + cosA * startR, cy + sinA * startR),
                end = Offset(cx + cosA * endR, cy + sinA * endR),
                strokeWidth = (2.0f + (i % 3) * 1.1f) * clamped,
                cap = StrokeCap.Round
            )
        }
    }

    /**
     * Telegraphed 3D Seismic Shockwave Ring charged by Act Boss Rivals (Levels 5, 10, 15, 20, 26, 32).
     * Clearly shows the incoming impact zone & countdown ring so players can dodge or counter with Crit/Surge.
     */
    fun DrawScope.draw3DBossSeismicTelegraph(
        targetCenter: Offset,
        cellSize: Float,
        countdownFraction: Float, // 1f -> 0f as impact nears
        pulse: Float
    ) {
        val frac = countdownFraction.coerceIn(0f, 1f)
        val outerR = cellSize * 1.35f
        val closingR = cellSize * (0.28f + 1.07f * frac)
        val dangerColor = if (frac < 0.35f) Color(0xFFFFEA00) else RivalCrimson

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    dangerColor.copy(alpha = 0.26f + 0.18f * (1f - frac)),
                    VolcanicOrange.copy(alpha = 0.16f * pulse),
                    Color.Transparent
                ),
                center = targetCenter,
                radius = outerR
            ),
            radius = outerR,
            center = targetCenter
        )
        // Outer danger boundary
        drawCircle(
            color = RivalCrimson.copy(alpha = 0.78f * pulse),
            radius = outerR,
            center = targetCenter,
            style = Stroke(width = (cellSize * 0.055f).coerceAtLeast(2.2f))
        )
        // Closing timing ring
        drawCircle(
            color = dangerColor.copy(alpha = 0.94f),
            radius = closingR,
            center = targetCenter,
            style = Stroke(width = (cellSize * 0.068f).coerceAtLeast(2.6f))
        )
        // Inner crosshair lock
        val cross = cellSize * 0.28f
        drawLine(
            color = Color.White.copy(alpha = 0.88f),
            start = Offset(targetCenter.x - cross, targetCenter.y),
            end = Offset(targetCenter.x + cross, targetCenter.y),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.88f),
            start = Offset(targetCenter.x, targetCenter.y - cross),
            end = Offset(targetCenter.x, targetCenter.y + cross),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
    }

    /**
     * Subtle chromatic glow accent for active Kinetic Chain Flow (3+ rapid breaks) or Biome Resonance.
     */
    fun DrawScope.draw3DChainFlowAura(
        playerCenter: Offset,
        cellSize: Float,
        chainCount: Int,
        orbitAngle: Float,
        pulse: Float
    ) {
        if (chainCount < 3) return
        val intensity = ((chainCount - 2) / 4f).coerceIn(0.35f, 1f)
        val auraColor = if (chainCount >= 5) ForgedGold else EmeraldGem
        val orbitR = cellSize * (0.56f + 0.05f * pulse)
        drawCircle(
            color = auraColor.copy(alpha = 0.42f * intensity * pulse),
            radius = orbitR,
            center = playerCenter,
            style = Stroke(width = (cellSize * 0.048f).coerceAtLeast(2f))
        )
        // 3 orbiting 3D kinetic sparks around the miner
        for (k in 0 until 3) {
            val a = orbitAngle * 1.9f + k * (2f * PI.toFloat() / 3f)
            val sx = playerCenter.x + cos(a) * orbitR
            val sy = playerCenter.y + sin(a) * orbitR
            drawCircle(
                color = Color.White.copy(alpha = 0.88f * intensity),
                radius = (cellSize * 0.065f).coerceAtLeast(2.4f),
                center = Offset(sx, sy)
            )
            drawCircle(
                color = auraColor.copy(alpha = 0.45f * intensity),
                radius = (cellSize * 0.13f).coerceAtLeast(4.5f),
                center = Offset(sx, sy)
            )
        }
    }

    /**
     * Crisp radial chromatic impact vignette on ULTRA Plasma Beam & Chain TNT detonations.
     */
    fun DrawScope.draw3DChromaticImpactFlash(
        intensity: Float,
        accent: Color
    ) {
        if (intensity <= 0.03f) return
        val clamped = intensity.coerceIn(0f, 1f)
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = kotlin.math.max(size.width, size.height) * 0.72f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.55f to Color.Transparent,
                    0.85f to accent.copy(alpha = 0.24f * clamped),
                    1.0f to Color.White.copy(alpha = 0.34f * clamped)
                ),
                center = Offset(cx, cy),
                radius = r
            ),
            size = size
        )
    }

    /**
     * High-Contrast / Colorblind Geometric Accessibility Overlay (zero per-frame allocations).
     * Draws distinct shape-coded outlines for Player (double circle), Rival (bold diamond),
     * and Target Objective (crosshair square) so all entities remain unmistakable at 120Hz.
     */
    fun DrawScope.drawHighContrastEntityMarkers(
        playerCenter: Offset,
        rivalCenter: Offset,
        objectiveCenter: Offset,
        cellSize: Float,
        scratchPath: Path
    ) {
        val strokePx = (cellSize * 0.075f).coerceAtLeast(2.6f)
        // Player: Bold high-contrast white/gold double ring
        drawCircle(
            color = Color.White,
            radius = cellSize * 0.46f,
            center = playerCenter,
            style = Stroke(width = strokePx)
        )
        // Rival: Distinct bold diamond outline (shape-differentiated from player circle)
        val dr = cellSize * 0.48f
        scratchPath.reset()
        scratchPath.moveTo(rivalCenter.x, rivalCenter.y - dr)
        scratchPath.lineTo(rivalCenter.x + dr, rivalCenter.y)
        scratchPath.lineTo(rivalCenter.x, rivalCenter.y + dr)
        scratchPath.lineTo(rivalCenter.x - dr, rivalCenter.y)
        scratchPath.close()
        drawPath(
            path = scratchPath,
            color = Color(0xFFFFE600),
            style = Stroke(width = strokePx)
        )
        // Objective: High-contrast square target bracket if on screen
        if (objectiveCenter.x in -cellSize..(size.width + cellSize) &&
            objectiveCenter.y in -cellSize..(size.height + cellSize)
        ) {
            val half = cellSize * 0.44f
            drawRect(
                color = Color.White,
                topLeft = Offset(objectiveCenter.x - half, objectiveCenter.y - half),
                size = Size(half * 2f, half * 2f),
                style = Stroke(width = strokePx)
            )
        }
    }

    /**
     * Sleek glowing 3D screen-perimeter directional chevron for off-screen Beacons, Portals, or Rival threats.
     */
    fun DrawScope.draw3DOffscreenEdgeChevron(
        edge: DynamicFx3DMath.EdgeIndicatorPos,
        accent: Color,
        pulse: Float,
        scratchPath: Path
    ) {
        val r = 13f + 2f * pulse
        val cosA = cos(edge.angleRad)
        val sinA = sin(edge.angleRad)
        val tipX = edge.x + cosA * r
        val tipY = edge.y + sinA * r
        val backX = edge.x - cosA * (r * 0.65f)
        val backY = edge.y - sinA * (r * 0.65f)
        val perpX = -sinA * (r * 0.68f)
        val perpY = cosA * (r * 0.68f)

        // Outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.48f * pulse), Color.Transparent),
                center = Offset(edge.x, edge.y),
                radius = r * 2.1f
            ),
            radius = r * 2.1f,
            center = Offset(edge.x, edge.y)
        )
        // Faceted chevron arrow
        scratchPath.reset()
        scratchPath.moveTo(tipX, tipY)
        scratchPath.lineTo(backX + perpX, backY + perpY)
        scratchPath.lineTo(edge.x - cosA * (r * 0.2f), edge.y - sinA * (r * 0.2f))
        scratchPath.lineTo(backX - perpX, backY - perpY)
        scratchPath.close()
        drawPath(path = scratchPath, color = accent.copy(alpha = 0.94f))
        drawPath(
            path = scratchPath,
            color = Color.White.copy(alpha = 0.85f),
            style = Stroke(width = 1.6f)
        )
    }

    fun biomeAccentColor(biome: Biome): Color = when (biome) {
        Biome.DESERT -> ForgedGold
        Biome.ICE -> CrystalCyan
        Biome.VOLCANO -> VolcanicOrange
        Biome.CAVERN -> EmeraldGem
        Biome.RUINS -> MysticAmethyst
    }
}
