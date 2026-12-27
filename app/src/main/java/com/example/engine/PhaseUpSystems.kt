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

enum class DailyContractKind {
    PRECISION_CRITS,
    SHORTCUT_BREACHES,
    WALLS_BROKEN,
    BEACONS_SYNCED,
    GEMS_COLLECTED,
    RACE_VICTORIES
}

data class DailyContract(
    val id: String,
    val kind: DailyContractKind,
    val title: String,
    val subtitle: String,
    val target: Int,
    val progress: Int = 0,
    val rewardGems: Int,
    val claimed: Boolean = false
) {
    val isCompleted: Boolean get() = progress >= target
    val isClaimable: Boolean get() = isCompleted && !claimed
}

data class DailyContractBoardState(
    val dateKey: String,
    val contracts: List<DailyContract>,
    val jackpotClaimed: Boolean = false
) {
    val allCompleted: Boolean get() = contracts.isNotEmpty() && contracts.all { it.isCompleted }
    val jackpotClaimable: Boolean get() = allCompleted && !jackpotClaimed
    val completedCount: Int get() = contracts.count { it.isCompleted }
    val claimableCount: Int get() = contracts.count { it.isClaimable } + if (jackpotClaimable) 1 else 0
}

/**
 * Deterministic UTC-date-seeded Daily Tactical Contracts:
 * Generates 3 unique rotating daily objectives + a +100 Gem All-Clear Jackpot.
 */
object DailyContractEngine {
    const val ALL_CLEAR_JACKPOT_GEMS = 100

    private data class Template(
        val kind: DailyContractKind,
        val title: String,
        val subtitle: String,
        val target: Int,
        val rewardGems: Int
    )

    private val pool = listOf(
        Template(
            kind = DailyContractKind.PRECISION_CRITS,
            title = "Precision Striker",
            subtitle = "Land 5 timed Precision Crits",
            target = 5,
            rewardGems = 45
        ),
        Template(
            kind = DailyContractKind.SHORTCUT_BREACHES,
            title = "Shortcut Architect",
            subtitle = "Carve 3 wall shortcuts",
            target = 3,
            rewardGems = 55
        ),
        Template(
            kind = DailyContractKind.WALLS_BROKEN,
            title = "Tunnel Breaker",
            subtitle = "Shatter 25 subterranean walls",
            target = 25,
            rewardGems = 40
        ),
        Template(
            kind = DailyContractKind.BEACONS_SYNCED,
            title = "Relay Specialist",
            subtitle = "Sync 6 Quadrant Relay Beacons",
            target = 6,
            rewardGems = 50
        ),
        Template(
            kind = DailyContractKind.GEMS_COLLECTED,
            title = "Vein Prospector",
            subtitle = "Collect 15 maze gems",
            target = 15,
            rewardGems = 45
        ),
        Template(
            kind = DailyContractKind.RACE_VICTORIES,
            title = "Apex Victor",
            subtitle = "Win 2 circuit races today",
            target = 2,
            rewardGems = 65
        )
    )

    fun generateForDate(dateKey: String): DailyContractBoardState {
        val hash = DeterministicRng.fnv1aHash("daily_contracts|$dateKey").toInt() and 0x7FFFFFFF
        val indices = pool.indices.toMutableList()
        val chosen = ArrayList<DailyContract>(3)
        var cursor = hash
        repeat(3) { slot ->
            val pickIdx = (cursor % indices.size).coerceIn(0, indices.lastIndex)
            val tmpl = pool[indices.removeAt(pickIdx)]
            chosen.add(
                DailyContract(
                    id = "${dateKey}_c${slot}_${tmpl.kind.name.lowercase()}",
                    kind = tmpl.kind,
                    title = tmpl.title,
                    subtitle = tmpl.subtitle,
                    target = tmpl.target,
                    rewardGems = tmpl.rewardGems
                )
            )
            cursor = (cursor / 7) + 17 * (slot + 1)
        }
        return DailyContractBoardState(dateKey = dateKey, contracts = chosen)
    }

    fun applyProgress(
        board: DailyContractBoardState,
        deltas: Map<DailyContractKind, Int>
    ): DailyContractBoardState {
        if (deltas.isEmpty()) return board
        val updated = board.contracts.map { c ->
            val d = deltas[c.kind] ?: 0
            if (d <= 0) c else c.copy(progress = (c.progress + d).coerceAtMost(c.target))
        }
        return board.copy(contracts = updated)
    }

    fun claimContract(board: DailyContractBoardState, contractId: String): Pair<DailyContractBoardState, Int> {
        var payout = 0
        val updated = board.contracts.map { c ->
            if (c.id == contractId && c.isClaimable) {
                payout = c.rewardGems
                c.copy(claimed = true)
            } else {
                c
            }
        }
        return board.copy(contracts = updated) to payout
    }

    fun claimAllClearJackpot(board: DailyContractBoardState): Pair<DailyContractBoardState, Int> {
        if (!board.jackpotClaimable) return board to 0
        return board.copy(jackpotClaimed = true) to ALL_CLEAR_JACKPOT_GEMS
    }
}

object DailyContractPrefs {
    private const val PREFS_NAME = "maze_miner_daily_contracts"
    private const val KEY_DATE = "contract_date"
    private const val KEY_JACKPOT = "jackpot_claimed"

    fun loadForDate(context: Context, dateKey: String): DailyContractBoardState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val base = DailyContractEngine.generateForDate(dateKey)
        if (prefs.getString(KEY_DATE, null) != dateKey) {
            save(context, base)
            return base
        }
        val restored = base.contracts.map { c ->
            c.copy(
                progress = prefs.getInt("prog_${c.id}", 0).coerceIn(0, c.target),
                claimed = prefs.getBoolean("claim_${c.id}", false)
            )
        }
        return base.copy(
            contracts = restored,
            jackpotClaimed = prefs.getBoolean(KEY_JACKPOT, false)
        )
    }

    fun save(context: Context, board: DailyContractBoardState) {
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .putString(KEY_DATE, board.dateKey)
            .putBoolean(KEY_JACKPOT, board.jackpotClaimed)
        board.contracts.forEach { c ->
            editor.putInt("prog_${c.id}", c.progress)
            editor.putBoolean("claim_${c.id}", c.claimed)
        }
        editor.apply()
    }
}

