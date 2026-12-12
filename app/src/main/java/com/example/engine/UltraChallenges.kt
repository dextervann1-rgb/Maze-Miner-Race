package com.example.engine

/**
 * ULTRA Gameplay Systems:
 * - Deterministic per-run 3-tier Tactical Challenges (Bounty Contracts)
 * - Dynamic Golden Rift Vein subterranean events
 * - Seismic Ultra Overdrive 3-tile Plasma Drill Beam FX state
 */
enum class ChallengeKind {
    PRECISION_CRITS,
    SHORTCUT_BREACH,
    GEM_HARVEST,
    ROCK_SHATTER,
    COMBO_CHAIN,
    TNT_DETONATE,
    BEACON_FIRST,
    SURGE_BLITZ,
    RIFT_CAPTURE
}

data class RunChallenge(
    val id: String,
    val kind: ChallengeKind,
    val icon: String,
    val title: String,
    val target: Int,
    val progress: Int = 0,
    val rewardGems: Int = 15,
    val rewardScore: Int = 150,
    val completed: Boolean = false
) {
    val clampedProgress: Int get() = progress.coerceIn(0, target)
    val fraction: Float get() = if (target <= 0) 1f else (clampedProgress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

data class GoldenRiftEvent(
    val pos: GridPos,
    val remainingSec: Int,
    val totalSec: Int = 16,
    val rewardGems: Int = 25,
    val rewardScore: Int = 250
)

data class UltraBeamFx(
    val origin: GridPos,
    val dir: GridPos,
    val length: Int,
    val pulseTick: Long
)

data class ChallengeProgressUpdate(
    val updated: List<RunChallenge>,
    val newlyCompleted: List<RunChallenge>,
    val justCompletedAllThree: Boolean
)

object UltraChallengeFactory {

    /**
     * Deterministically generates 3 complementary, high-skill tactical challenges for a run.
     */
    fun generateForRun(
        seed: String,
        isPractice: Boolean,
        hasBeacons: Boolean,
        hasTnt: Boolean,
        gemCount: Int,
        overclocked: Boolean = false
    ): List<RunChallenge> {
        val rng = DeterministicRng.mulberry(DeterministicRng.fnv1aHash("$seed|ultra_challenges|$isPractice|$overclocked"))
        val rewardBonus = if (overclocked) 10 else 0
        val scoreBonus = if (overclocked) 100 else 0

        val pool = ArrayList<RunChallenge>()
        if (isPractice) {
            pool.add(
                RunChallenge(
                    id = "crit",
                    kind = ChallengeKind.PRECISION_CRITS,
                    icon = "⚡",
                    title = "Precision Crits",
                    target = if (overclocked) 3 else 2,
                    rewardGems = 18 + rewardBonus,
                    rewardScore = 180 + scoreBonus
                )
            )
            pool.add(
                RunChallenge(
                    id = "surge",
                    kind = ChallengeKind.SURGE_BLITZ,
                    icon = "💨",
                    title = "Kinetic Surge",
                    target = 2,
                    rewardGems = 15 + rewardBonus,
                    rewardScore = 150 + scoreBonus
                )
            )
        }
        pool.add(
            RunChallenge(
                id = "shortcut",
                kind = ChallengeKind.SHORTCUT_BREACH,
                icon = "✂️",
                title = "Carve Shortcut",
                target = 1,
                rewardGems = 20 + rewardBonus,
                rewardScore = 200 + scoreBonus
            )
        )
        if (gemCount >= 3) {
            pool.add(
                RunChallenge(
                    id = "gems",
                    kind = ChallengeKind.GEM_HARVEST,
                    icon = "💎",
                    title = "Gem Harvest",
                    target = if (gemCount >= 6) 4 else 3,
                    rewardGems = 15 + rewardBonus,
                    rewardScore = 160 + scoreBonus
                )
            )
        }
        pool.add(
            RunChallenge(
                id = "shatter",
                kind = ChallengeKind.ROCK_SHATTER,
                icon = "⛏️",
                title = "Shatter Rocks",
                target = if (overclocked) 8 else 6,
                rewardGems = 15 + rewardBonus,
                rewardScore = 150 + scoreBonus
            )
        )
        pool.add(
            RunChallenge(
                id = "combo",
                kind = ChallengeKind.COMBO_CHAIN,
                icon = "🔥",
                title = "Mining Combo",
                target = if (overclocked) 6 else 4,
                rewardGems = 16 + rewardBonus,
                rewardScore = 175 + scoreBonus
            )
        )
        if (hasTnt) {
            pool.add(
                RunChallenge(
                    id = "tnt",
                    kind = ChallengeKind.TNT_DETONATE,
                    icon = "💥",
                    title = "Blast TNT",
                    target = 1,
                    rewardGems = 18 + rewardBonus,
                    rewardScore = 180 + scoreBonus
                )
            )
        }
        if (hasBeacons) {
            pool.add(
                RunChallenge(
                    id = "beacon",
                    kind = ChallengeKind.BEACON_FIRST,
                    icon = "📡",
                    title = "First to Beacon",
                    target = 1,
                    rewardGems = 20 + rewardBonus,
                    rewardScore = 200 + scoreBonus
                )
            )
        }

        // Deterministic Fisher-Yates shuffle to select 3 diverse challenges
        for (i in pool.lastIndex downTo 1) {
            val j = (rng() * (i + 1)).toInt().coerceIn(0, i)
            val tmp = pool[i]
            pool[i] = pool[j]
            pool[j] = tmp
        }
        return pool.take(3)
    }

    /**
     * Advances progress on matching challenges and detects fresh completions + 3/3 Triple Crown.
     */
    fun applyProgress(
        challenges: List<RunChallenge>,
        kind: ChallengeKind,
        delta: Int = 0,
        absoluteValue: Int? = null
    ): ChallengeProgressUpdate {
        if (challenges.isEmpty()) {
            return ChallengeProgressUpdate(challenges, emptyList(), false)
        }
        val wasAllDone = challenges.all { it.completed }
        val newlyCompleted = ArrayList<RunChallenge>(1)
        val updated = challenges.map { ch ->
            if (ch.kind != kind || ch.completed) {
                ch
            } else {
                val nextProg = if (absoluteValue != null) {
                    maxOf(ch.progress, absoluteValue)
                } else {
                    ch.progress + delta
                }.coerceAtMost(ch.target)
                val nowDone = nextProg >= ch.target
                val nextCh = ch.copy(progress = nextProg, completed = nowDone)
                if (nowDone) newlyCompleted.add(nextCh)
                nextCh
            }
        }
        val nowAllDone = updated.isNotEmpty() && updated.all { it.completed }
        return ChallengeProgressUpdate(
            updated = updated,
            newlyCompleted = newlyCompleted,
            justCompletedAllThree = !wasAllDone && nowAllDone
        )
    }
}
