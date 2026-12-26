package com.example.engine

import android.content.Context
import kotlin.math.roundToInt

/**
 * Skill-unlocked risk/reward buildcrafting Relics for Practice, 32-Stage Campaign,
 * Abyssal Descent, and Overclock runs.
 * Strictly disabled in Canonical Daily Ranked so SHA-256 replay verification stays 100% equal-stats.
 */
enum class TacticalRelic(
    val id: String,
    val title: String,
    val badge: String,
    val unlockWins: Int,
    val perkSummary: String,
    val tradeoffSummary: String,
    val pickaxeDamageBonus: Int = 0,
    val ultraChargeMultiplier: Float = 1.0f,
    val maxStaminaCap: Double = 100.0,
    val gemMultiplierBonus: Float = 0.0f,
    val rivalSpeedMultiplier: Float = 1.0f,
    val startUltraCharge: Int = 0,
    val startWithKey: Boolean = false,
    val fracturesAdjacentSoftWall: Boolean = false,
    val hazardPenaltyMultiplier: Int = 1,
    val scoreMultiplier: Float = 1.0f
) {
    NONE(
        id = "none",
        title = "Standard Kit",
        badge = "⚖️ BALANCED",
        unlockWins = 0,
        perkSummary = "Pure stock balance with zero trade-offs",
        tradeoffSummary = "No modifiers"
    ),
    KINETIC_CORE(
        id = "kinetic_core",
        title = "Kinetic Overdrive Core",
        badge = "⚡ +30% ULTRA",
        unlockWins = 1,
        perkSummary = "+30% ULTRA & Surge charge rate",
        tradeoffSummary = "Max Stamina capped at 85",
        ultraChargeMultiplier = 1.30f,
        maxStaminaCap = 85.0
    ),
    SEISMIC_RESONATOR(
        id = "seismic_resonator",
        title = "Seismic Resonator",
        badge = "💥 FRACTURE",
        unlockWins = 3,
        perkSummary = "Breaking a wall cracks 1 adjacent soft wall (1 dmg)",
        tradeoffSummary = "Rival moves +4% faster",
        rivalSpeedMultiplier = 1.04f,
        fracturesAdjacentSoftWall = true
    ),
    PRISM_GREED_LENS(
        id = "prism_greed",
        title = "Prism Greed Lens",
        badge = "💎 +40% GEMS",
        unlockWins = 6,
        perkSummary = "+40% Gem payout on wins & pickups",
        tradeoffSummary = "Rival moves +8% faster",
        gemMultiplierBonus = 0.40f,
        rivalSpeedMultiplier = 1.08f
    ),
    PHASE_CAPACITOR(
        id = "phase_capacitor",
        title = "Phase Capacitor",
        badge = "🔑 50% ULTRA",
        unlockWins = 10,
        perkSummary = "Start with 50% ULTRA charge + 1 Phase Key",
        tradeoffSummary = "Max Stamina capped at 90",
        maxStaminaCap = 90.0,
        startUltraCharge = 50,
        startWithKey = true
    ),
    GLASS_CANNON_DRILL(
        id = "glass_cannon",
        title = "Glass Cannon Drill",
        badge = "🔥 +1 DMG",
        unlockWins = 15,
        perkSummary = "+1 Pickaxe dmg (1-shots Stone) & +35% Score",
        tradeoffSummary = "Hazards deal 2× timer penalty",
        pickaxeDamageBonus = 1,
        hazardPenaltyMultiplier = 2,
        scoreMultiplier = 1.35f
    );

    fun isUnlocked(totalWins: Int): Boolean = totalWins >= unlockWins

    companion object {
        fun fromId(id: String?): TacticalRelic =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

object PhaseUpPrefs {
    private const val PREFS_NAME = "maze_miner_phase_up_prefs"
    private const val KEY_RELIC = "equipped_tactical_relic"
    private const val KEY_HIGH_CONTRAST = "high_contrast_symbols"

    fun getEquippedRelic(context: Context): TacticalRelic {
        val id = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RELIC, TacticalRelic.NONE.id)
        return TacticalRelic.fromId(id)
    }

    fun setEquippedRelic(context: Context, relic: TacticalRelic) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RELIC, relic.id)
            .apply()
    }

    fun isHighContrastEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIGH_CONTRAST, false)

    fun setHighContrastEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HIGH_CONTRAST, enabled)
            .apply()
    }
}

/**
 * Normalized 0f..1f live circuit race progress for the Top HUD telemetry track.
 */
object CircuitProgressTelemetry {
    fun computeProgressFraction(
        remainingCircuitDist: Int,
        initialCircuitDist: Int,
        clearedBeacons: Int,
        totalBeacons: Int,
        finished: Boolean
    ): Float {
        if (finished) return 1f
        val safeInitial = initialCircuitDist.coerceAtLeast(1)
        val distProgress = (1f - (remainingCircuitDist.toFloat() / safeInitial.toFloat())).coerceIn(0f, 0.96f)
        if (totalBeacons <= 0) return distProgress
        val beaconWeight = (clearedBeacons.toFloat() / totalBeacons.toFloat()).coerceIn(0f, 1f)
        return ((distProgress * 0.65f) + (beaconWeight * 0.35f)).coerceIn(0f, 0.98f)
    }
}

data class RunGradeReport(
    val gradeLabel: String,
    val shortGrade: String,
    val efficiencyScore: Int,
    val exploredPct: Int
)

/**
 * Deterministic post-race grade calculation shared by the Telemetry Card and Share Victory Card.
 */
object RunGradeCalculator {
    fun evaluate(
        isWin: Boolean,
        bestCombo: Int,
        totalCritsLanded: Int,
        shortcutsCarved: Int,
        rivalRemainingSteps: Int,
        beaconsCleared: Int,
        timerRemaining: Int,
        cellsExplored: Int,
        boardSize: Int
    ): RunGradeReport {
        val totalBoardCells = (boardSize * boardSize).coerceAtLeast(1)
        val exploredPct = ((cellsExplored * 100f) / totalBoardCells).roundToInt().coerceIn(1, 100)
        val efficiencyScore = (if (isWin) 40 else 0) +
            (bestCombo * 3).coerceAtMost(18) +
            (totalCritsLanded * 3).coerceAtMost(12) +
            (shortcutsCarved * 4).coerceAtMost(12) +
            (rivalRemainingSteps * 2).coerceAtMost(22) +
            (beaconsCleared * 5).coerceAtMost(20) +
            (if (timerRemaining >= 80) 14 else if (timerRemaining >= 40) 7 else 0)
        val (label, short) = when {
            isWin && efficiencyScore >= 96 -> "S+ MASTER" to "S+"
            isWin && efficiencyScore >= 80 -> "S APEX" to "S"
            isWin && efficiencyScore >= 64 -> "A TACTICIAN" to "A"
            isWin -> "B MINER" to "B"
            else -> "C RETRY" to "C"
        }
        return RunGradeReport(
            gradeLabel = label,
            shortGrade = short,
            efficiencyScore = efficiencyScore,
            exploredPct = exploredPct
        )
    }
}
