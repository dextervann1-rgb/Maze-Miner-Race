package com.example.engine

import android.content.Context
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Top-Tier Commercial Studio Upgrade Systems:
 * 1. Cosmetic Miner Skins & Pickaxe Swing Trails (Zero Pay-to-Win)
 * 2. 6 Distinct Signature Act Boss Arena Powers (Levels 5, 10, 15, 20, 26, 32)
 * 3. Seasonal ELO Rating & 6 Competitive League Tiers
 * 4. Rotating Weekend Blitz Live-Ops Events & Milestone Tracks
 * 5. Privacy-First On-Device Funnel & Session Telemetry
 */

// =========================================================================
// 1. COSMETIC WARDROBE (ZERO PAY-TO-WIN)
// =========================================================================

enum class MinerSkin(
    val title: String,
    val subtitle: String,
    val gemCost: Int,
    val helmetLightHex: Long,
    val helmetMidHex: Long,
    val helmetDarkHex: Long,
    val armorHex: Long,
    val visorHex: Long,
    val freeForFounder: Boolean = false
) {
    FORGED_PROSPECTOR(
        title = "Forged Prospector",
        subtitle = "Classic gilded hard hat & cyan headlamp",
        gemCost = 0,
        helmetLightHex = 0xFFFEF08A,
        helmetMidHex = 0xFFF59E0B,
        helmetDarkHex = 0xFFB45309,
        armorHex = 0xFF334155,
        visorHex = 0xFF22D3EE
    ),
    CRYO_VANGUARD(
        title = "Cryo Vanguard",
        subtitle = "Glacial titanium shell & frost visor",
        gemCost = 180,
        helmetLightHex = 0xFFE0F2FE,
        helmetMidHex = 0xFF38BDF8,
        helmetDarkHex = 0xFF0369A1,
        armorHex = 0xFF1E3A5F,
        visorHex = 0xFF7DD3FC
    ),
    PLASMA_RONIN(
        title = "Plasma Ronin",
        subtitle = "Neon amethyst rig with plasma core",
        gemCost = 320,
        helmetLightHex = 0xFFF3E8FF,
        helmetMidHex = 0xFFA855F7,
        helmetDarkHex = 0xFF6B21A8,
        armorHex = 0xFF2E1065,
        visorHex = 0xFF38BDF8
    ),
    EMERALD_DRILLER(
        title = "Emerald Driller",
        subtitle = "Cavern jade carapace & crystal optics",
        gemCost = 260,
        helmetLightHex = 0xFFD1FAE5,
        helmetMidHex = 0xFF10B981,
        helmetDarkHex = 0xFF047857,
        armorHex = 0xFF064E3B,
        visorHex = 0xFF6EE7B7
    ),
    SOLAR_VALKYRIE(
        title = "Solar Valkyrie",
        subtitle = "Molten corona plating & radiant crest",
        gemCost = 450,
        helmetLightHex = 0xFFFEF3C7,
        helmetMidHex = 0xFFFB923C,
        helmetDarkHex = 0xFFC2410C,
        armorHex = 0xFF451A03,
        visorHex = 0xFFFDE047,
        freeForFounder = true
    ),
    VOID_ARCHITECT(
        title = "Void Architect",
        subtitle = "Apex obsidian crown & crimson optics",
        gemCost = 600,
        helmetLightHex = 0xFFE2E8F0,
        helmetMidHex = 0xFF475569,
        helmetDarkHex = 0xFF0F172A,
        armorHex = 0xFF020617,
        visorHex = 0xFFF43F5E,
        freeForFounder = true
    );

    companion object {
        fun fromName(name: String?): MinerSkin =
            entries.find { it.name == name } ?: FORGED_PROSPECTOR
    }
}

enum class PickaxeTrail(
    val title: String,
    val subtitle: String,
    val gemCost: Int,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    SPARK_GOLD(
        title = "Spark Gold",
        subtitle = "Forged amber strike sparks & dash dust",
        gemCost = 0,
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFFFEF08A
    ),
    CRYO_PRISM(
        title = "Cryo Prism",
        subtitle = "Icy diamond shard swing & frost afterimage",
        gemCost = 150,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE0F2FE
    ),
    MAGMA_ARC(
        title = "Magma Arc",
        subtitle = "Volcanic ember ribbon & molten wake",
        gemCost = 240,
        primaryHex = 0xFFF97316,
        secondaryHex = 0xFFEF4444
    ),
    PLASMA_NEON(
        title = "Plasma Neon",
        subtitle = "Hyper-cyan laser slash & electric echoes",
        gemCost = 340,
        primaryHex = 0xFF22D3EE,
        secondaryHex = 0xFFA855F7
    ),
    VOID_NOVA(
        title = "Void Nova",
        subtitle = "Astral crimson-violet singularity trail",
        gemCost = 500,
        primaryHex = 0xFFE11D48,
        secondaryHex = 0xFFC084FC
    );

    companion object {
        fun fromName(name: String?): PickaxeTrail =
            entries.find { it.name == name } ?: SPARK_GOLD
    }
}

data class CosmeticWardrobeState(
    val equippedSkin: MinerSkin = MinerSkin.FORGED_PROSPECTOR,
    val equippedTrail: PickaxeTrail = PickaxeTrail.SPARK_GOLD,
    val ownedSkins: Set<MinerSkin> = setOf(MinerSkin.FORGED_PROSPECTOR),
    val ownedTrails: Set<PickaxeTrail> = setOf(PickaxeTrail.SPARK_GOLD)
) {
    fun isSkinOwned(skin: MinerSkin, founderOwned: Boolean): Boolean =
        skin.gemCost == 0 || skin in ownedSkins || (founderOwned && skin.freeForFounder)

    fun isTrailOwned(trail: PickaxeTrail): Boolean =
        trail.gemCost == 0 || trail in ownedTrails
}

// =========================================================================
// 2. 6 SIGNATURE ACT BOSS POWERS
// =========================================================================

enum class ActBossSignature(
    val actNumber: Int,
    val bossLevelId: Int,
    val bossName: String,
    val abilityName: String,
    val warningBanner: String,
    val dodgeRewardScore: Int,
    val dodgeUltraGain: Int,
    val cooldownTicks: Int
) {
    EMBER_WARDEN(
        actNumber = 1,
        bossLevelId = 5,
        bossName = "Ember Warden",
        abilityName = "Cinder Seal",
        warningBanner = "🔥 EMBER WARDEN: Cinder Seal incoming (3s) — dodge to earn +75 & shatter-TNT!",
        dodgeRewardScore = 75,
        dodgeUltraGain = 10,
        cooldownTicks = 14
    ),
    CALDERA_TITAN(
        actNumber = 2,
        bossLevelId = 10,
        bossName = "Caldera Titan",
        abilityName = "Magma Fissure",
        warningBanner = "🌋 CALDERA TITAN: Magma Fissure rupturing (3s) — step clear or shield!",
        dodgeRewardScore = 85,
        dodgeUltraGain = 12,
        cooldownTicks = 13
    ),
    CRYO_SENTINEL(
        actNumber = 3,
        bossLevelId = 15,
        bossName = "Cryo Sentinel",
        abilityName = "Permafrost Lock",
        warningBanner = "❄️ CRYO SENTINEL: Permafrost Lock charging (3s) — evade for +95 & stamina surge!",
        dodgeRewardScore = 95,
        dodgeUltraGain = 12,
        cooldownTicks = 13
    ),
    SANDSTORM_COLOSSUS(
        actNumber = 4,
        bossLevelId = 20,
        bossName = "Sandstorm Colossus",
        abilityName = "Dune Collapse",
        warningBanner = "🌪️ SANDSTORM COLOSSUS: Dune Collapse inbound (3s) — sweep drifts with Surge!",
        dodgeRewardScore = 100,
        dodgeUltraGain = 14,
        cooldownTicks = 12
    ),
    RELIC_WARDEN(
        actNumber = 5,
        bossLevelId = 26,
        bossName = "Relic Warden",
        abilityName = "Arcane Snare",
        warningBanner = "🔮 RELIC WARDEN: Arcane Snare arming (3s) — sidestep runes for +110!",
        dodgeRewardScore = 110,
        dodgeUltraGain = 15,
        cooldownTicks = 12
    ),
    VOID_ARCHITECT(
        actNumber = 6,
        bossLevelId = 32,
        bossName = "Void Architect",
        abilityName = "Labyrinth Shift",
        warningBanner = "🕳️ VOID ARCHITECT: Labyrinth Shift imminent (3s) — exploit fractured seams!",
        dodgeRewardScore = 125,
        dodgeUltraGain = 18,
        cooldownTicks = 11
    );

    companion object {
        fun forLevelId(levelId: Int?): ActBossSignature? =
            if (levelId == null) null else entries.find { it.bossLevelId == levelId }
    }
}

// =========================================================================
// 3. SEASONAL ELO RATING & COMPETITIVE LEAGUES
// =========================================================================

enum class CompetitiveLeague(
    val title: String,
    val badge: String,
    val minElo: Int,
    val accentHex: Long,
    val seasonRewardText: String
) {
    COPPER_DIGGER("Copper Digger", "COPPER", 0, 0xFFD97706, "+50 💎 Season Crate"),
    IRON_STRIKER("Iron Striker", "IRON", 1100, 0xFF94A3B8, "+120 💎 + Iron Crest"),
    CRYSTAL_VANGUARD("Crystal Vanguard", "CRYSTAL", 1250, 0xFF22D3EE, "+250 💎 + Cryo Aura"),
    OBSIDIAN_MASTER("Obsidian Master", "OBSIDIAN", 1450, 0xFFA855F7, "+450 💎 + Plasma Crest"),
    MYTHRIL_ACE("Mythril Ace", "MYTHRIL", 1700, 0xFF10B981, "+750 💎 + Mythril Halo"),
    APEX_GRANDMASTER("Apex Grandmaster", "APEX GM", 2000, 0xFFF59E0B, "+1,500 💎 + Apex Crown");

    companion object {
        fun forElo(elo: Int): CompetitiveLeague =
            entries.lastOrNull { elo >= it.minElo } ?: COPPER_DIGGER
    }
}

data class SeasonalEloSummary(
    val seasonName: String,
    val rating: Int,
    val league: CompetitiveLeague,
    val nextLeague: CompetitiveLeague?,
    val progressToNext: Float
)

object SeasonalEloEngine {
    const val BASE_ELO: Int = 1000

    fun currentSeasonLabel(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val quarter = (calendar.get(Calendar.MONTH) / 3) + 1
        return "Season $year-Q$quarter"
    }

    /**
     * Deterministic competitive rating derived from PvP performance, verified career wins,
     * campaign mastery, and Abyssal Depth floor clears.
     */
    fun computeRating(
        pvpWins: Int,
        pvpMatches: Int,
        totalWins: Int,
        campaignStars: Int,
        highestAbyssalFloor: Int
    ): SeasonalEloSummary {
        val pvpLosses = (pvpMatches - pvpWins).coerceAtLeast(0)
        val pvpDelta = (pvpWins * 34) - (pvpLosses * 16)
        val campaignBonus = (campaignStars * 3).coerceAtMost(288)
        val rankedBonus = (totalWins * 6).coerceAtMost(360)
        val abyssalBonus = (highestAbyssalFloor * 14).coerceAtMost(280)
        val rating = (BASE_ELO + pvpDelta + campaignBonus + rankedBonus + abyssalBonus).coerceIn(800, 3200)
        val league = CompetitiveLeague.forElo(rating)
        val idx = CompetitiveLeague.entries.indexOf(league)
        val next = CompetitiveLeague.entries.getOrNull(idx + 1)
        val progress = if (next == null) {
            1f
        } else {
            val span = (next.minElo - league.minElo).coerceAtLeast(1)
            ((rating - league.minElo).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
        return SeasonalEloSummary(
            seasonName = currentSeasonLabel(),
            rating = rating,
            league = league,
            nextLeague = next,
            progressToNext = progress
        )
    }
}

// =========================================================================
// 4. ROTATING WEEKEND BLITZ LIVE-OPS EVENTS
// =========================================================================

enum class LiveOpsEventType(
    val title: String,
    val subtitle: String,
    val biome: Biome,
    val modifier: Modifier,
    val archetype: BoardArchetype,
    val difficulty: Difficulty,
    val rival: RivalPersonality,
    val gemMultiplier: Float,
    val milestoneTargetWins: Int,
    val milestoneRewardGems: Int,
    val badge: String
) {
    TNT_MAYHEM_BLITZ(
        title = "TNT Mayhem Blitz",
        subtitle = "Chain-blast fortified volcanic shafts for 1.5× Gems!",
        biome = Biome.VOLCANO,
        modifier = Modifier.MINING_X2,
        archetype = BoardArchetype.CAVERN_19,
        difficulty = Difficulty.NORMAL,
        rival = RivalPersonality.VEX,
        gemMultiplier = 1.5f,
        milestoneTargetWins = 3,
        milestoneRewardGems = 160,
        badge = "1.5× GEMS"
    ),
    CAVERN_GEM_RUSH(
        title = "Cavern 2× Gem Rush",
        subtitle = "Bioluminescent vault loaded with double crystal seams",
        biome = Biome.CAVERN,
        modifier = Modifier.DOUBLE_GEMS,
        archetype = BoardArchetype.CLASSIC_21,
        difficulty = Difficulty.NORMAL,
        rival = RivalPersonality.GOLDIE,
        gemMultiplier = 1.75f,
        milestoneTargetWins = 3,
        milestoneRewardGems = 180,
        badge = "2× CRYSTALS"
    ),
    LIGHTS_OUT_SPRINT(
        title = "Lights-Out Sprint",
        subtitle = "Tight darkness corridors — trust your Sonar & instincts",
        biome = Biome.RUINS,
        modifier = Modifier.DARKNESS,
        archetype = BoardArchetype.SPRINT_15,
        difficulty = Difficulty.HARD,
        rival = RivalPersonality.RUBBLE,
        gemMultiplier = 1.6f,
        milestoneTargetWins = 3,
        milestoneRewardGems = 200,
        badge = "HIGH STAKES"
    ),
    ARCTIC_DRIFT_RALLY(
        title = "Arctic Drift Rally",
        subtitle = "High-momentum ice corridors with rapid stamina regen",
        biome = Biome.ICE,
        modifier = Modifier.HEAT_WAVE,
        archetype = BoardArchetype.CAVERN_19,
        difficulty = Difficulty.NORMAL,
        rival = RivalPersonality.MOSS,
        gemMultiplier = 1.5f,
        milestoneTargetWins = 3,
        milestoneRewardGems = 150,
        badge = "SPEED BLITZ"
    )
}

data class ActiveLiveOpsEventState(
    val weekKey: String,
    val event: LiveOpsEventType,
    val winsCompleted: Int = 0,
    val milestoneClaimed: Boolean = false
) {
    val eventSeed: String
        get() = "event-$weekKey-${event.name.lowercase(Locale.US)}"

    val canClaimMilestone: Boolean
        get() = !milestoneClaimed && winsCompleted >= event.milestoneTargetWins
}

object LiveOpsEventEngine {
    fun currentWeekKey(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val week = calendar.get(Calendar.WEEK_OF_YEAR)
        return "%04d-W%02d".format(Locale.US, year, week)
    }

    fun eventForWeekKey(weekKey: String): LiveOpsEventType {
        val weekNum = weekKey.substringAfter("-W", "1").toIntOrNull() ?: 1
        val entries = LiveOpsEventType.entries
        return entries[(weekNum - 1).coerceAtLeast(0) % entries.size]
    }
}

// =========================================================================
// 5. PRIVACY-FIRST LOCAL FUNNEL & PERFORMANCE TELEMETRY
// =========================================================================

data class LaunchTelemetrySnapshot(
    val sessionsStarted: Int = 0,
    val racesStarted: Int = 0,
    val racesWon: Int = 0,
    val totalCritsLanded: Int = 0,
    val customMazesPlayed: Int = 0,
    val liveOpsWins: Int = 0,
    val pvpMatchesPlayed: Int = 0,
    val bossDodgesLanded: Int = 0
) {
    val winRatePercent: Int
        get() = if (racesStarted <= 0) 0 else ((racesWon * 100f) / racesStarted.toFloat()).roundToInt().coerceIn(0, 100)
}

// =========================================================================
// UNIFIED PREFS PERSISTENCE FOR COSMETICS, LIVE-OPS & TELEMETRY
// =========================================================================

object NextLevelPrefs {
    private const val PREFS_NAME = "maze_miner_next_level_prefs"
    private const val KEY_EQUIPPED_SKIN = "equipped_skin"
    private const val KEY_EQUIPPED_TRAIL = "equipped_trail"
    private const val KEY_OWNED_SKINS = "owned_skins_csv"
    private const val KEY_OWNED_TRAILS = "owned_trails_csv"
    private const val KEY_EVENT_WEEK = "liveops_week_key"
    private const val KEY_EVENT_WINS = "liveops_wins"
    private const val KEY_EVENT_CLAIMED = "liveops_claimed"

    private const val KEY_TEL_SESSIONS = "tel_sessions"
    private const val KEY_TEL_RACES = "tel_races"
    private const val KEY_TEL_WINS = "tel_wins"
    private const val KEY_TEL_CRITS = "tel_crits"
    private const val KEY_TEL_CUSTOM_MAZES = "tel_custom_mazes"
    private const val KEY_TEL_EVENT_WINS = "tel_event_wins"
    private const val KEY_TEL_PVP = "tel_pvp"
    private const val KEY_TEL_BOSS_DODGES = "tel_boss_dodges"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWardrobe(context: Context): CosmeticWardrobeState {
        val p = prefs(context)
        val skin = MinerSkin.fromName(p.getString(KEY_EQUIPPED_SKIN, null))
        val trail = PickaxeTrail.fromName(p.getString(KEY_EQUIPPED_TRAIL, null))
        val ownedSkins = p.getString(KEY_OWNED_SKINS, "")
            .orEmpty()
            .split(",")
            .mapNotNull { name -> MinerSkin.entries.find { it.name == name } }
            .toMutableSet()
            .apply { add(MinerSkin.FORGED_PROSPECTOR) }
        val ownedTrails = p.getString(KEY_OWNED_TRAILS, "")
            .orEmpty()
            .split(",")
            .mapNotNull { name -> PickaxeTrail.entries.find { it.name == name } }
            .toMutableSet()
            .apply { add(PickaxeTrail.SPARK_GOLD) }
        return CosmeticWardrobeState(
            equippedSkin = skin,
            equippedTrail = trail,
            ownedSkins = ownedSkins,
            ownedTrails = ownedTrails
        )
    }

    fun saveWardrobe(context: Context, state: CosmeticWardrobeState) {
        prefs(context).edit()
            .putString(KEY_EQUIPPED_SKIN, state.equippedSkin.name)
            .putString(KEY_EQUIPPED_TRAIL, state.equippedTrail.name)
            .putString(KEY_OWNED_SKINS, state.ownedSkins.joinToString(",") { it.name })
            .putString(KEY_OWNED_TRAILS, state.ownedTrails.joinToString(",") { it.name })
            .apply()
    }

    fun loadLiveOpsEvent(context: Context, weekKey: String = LiveOpsEventEngine.currentWeekKey()): ActiveLiveOpsEventState {
        val p = prefs(context)
        val event = LiveOpsEventEngine.eventForWeekKey(weekKey)
        val storedWeek = p.getString(KEY_EVENT_WEEK, "")
        return if (storedWeek == weekKey) {
            ActiveLiveOpsEventState(
                weekKey = weekKey,
                event = event,
                winsCompleted = p.getInt(KEY_EVENT_WINS, 0).coerceAtLeast(0),
                milestoneClaimed = p.getBoolean(KEY_EVENT_CLAIMED, false)
            )
        } else {
            ActiveLiveOpsEventState(weekKey = weekKey, event = event)
        }
    }

    fun saveLiveOpsEvent(context: Context, state: ActiveLiveOpsEventState) {
        prefs(context).edit()
            .putString(KEY_EVENT_WEEK, state.weekKey)
            .putInt(KEY_EVENT_WINS, state.winsCompleted)
            .putBoolean(KEY_EVENT_CLAIMED, state.milestoneClaimed)
            .apply()
    }

    fun loadTelemetry(context: Context): LaunchTelemetrySnapshot {
        val p = prefs(context)
        return LaunchTelemetrySnapshot(
            sessionsStarted = p.getInt(KEY_TEL_SESSIONS, 0),
            racesStarted = p.getInt(KEY_TEL_RACES, 0),
            racesWon = p.getInt(KEY_TEL_WINS, 0),
            totalCritsLanded = p.getInt(KEY_TEL_CRITS, 0),
            customMazesPlayed = p.getInt(KEY_TEL_CUSTOM_MAZES, 0),
            liveOpsWins = p.getInt(KEY_TEL_EVENT_WINS, 0),
            pvpMatchesPlayed = p.getInt(KEY_TEL_PVP, 0),
            bossDodgesLanded = p.getInt(KEY_TEL_BOSS_DODGES, 0)
        )
    }

    fun recordTelemetryDelta(
        context: Context,
        sessions: Int = 0,
        races: Int = 0,
        wins: Int = 0,
        crits: Int = 0,
        customMazes: Int = 0,
        eventWins: Int = 0,
        pvpMatches: Int = 0,
        bossDodges: Int = 0
    ): LaunchTelemetrySnapshot {
        val cur = loadTelemetry(context)
        val updated = LaunchTelemetrySnapshot(
            sessionsStarted = max(0, cur.sessionsStarted + sessions),
            racesStarted = max(0, cur.racesStarted + races),
            racesWon = max(0, cur.racesWon + wins),
            totalCritsLanded = max(0, cur.totalCritsLanded + crits),
            customMazesPlayed = max(0, cur.customMazesPlayed + customMazes),
            liveOpsWins = max(0, cur.liveOpsWins + eventWins),
            pvpMatchesPlayed = max(0, cur.pvpMatchesPlayed + pvpMatches),
            bossDodgesLanded = max(0, cur.bossDodgesLanded + bossDodges)
        )
        prefs(context).edit()
            .putInt(KEY_TEL_SESSIONS, updated.sessionsStarted)
            .putInt(KEY_TEL_RACES, updated.racesStarted)
            .putInt(KEY_TEL_WINS, updated.racesWon)
            .putInt(KEY_TEL_CRITS, updated.totalCritsLanded)
            .putInt(KEY_TEL_CUSTOM_MAZES, updated.customMazesPlayed)
            .putInt(KEY_TEL_EVENT_WINS, updated.liveOpsWins)
            .putInt(KEY_TEL_PVP, updated.pvpMatchesPlayed)
            .putInt(KEY_TEL_BOSS_DODGES, updated.bossDodgesLanded)
            .apply()
        return updated
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
