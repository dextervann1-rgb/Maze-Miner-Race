package com.example.engine

enum class BoardArchetype(
    val size: Int,
    val label: String,
    val actLabel: String
) {
    SPRINT_15(15, "15×15 Sprint Shaft", "Act I • 15×15"),
    CAVERN_19(19, "19×19 Crystal Cavern", "Act II • 19×19"),
    CLASSIC_21(21, "21×21 Classic Labyrinth", "Act III • 21×21"),
    ABYSSAL_25(25, "25×25 Abyssal Megamine", "Act IV • 25×25"),
    GRAND_29(29, "29×29 Grand Labyrinth", "Apex • 29×29");

    val finishX: Int get() = size - 2
    val finishY: Int get() = size - 2

    val strategicBeaconCount: Int
        get() = when {
            size <= 15 -> 2
            size <= 21 -> 3
            else -> 4
        }
}

/**
 * Progressive Miner Abilities unlocked by clearing Expedition Campaign milestones.
 * Active across all Expedition Campaign & Custom Board runs (Daily Ranked 21x21 remains canonical).
 */
enum class MinerAbility(
    val displayName: String,
    val shortEffect: String,
    val unlockAfterLevel: Int
) {
    QUICK_STEP(
        displayName = "Quick-Step Pathing",
        shortEffect = "Tap up to 5 tiles ahead for smooth corridor auto-stepping",
        unlockAfterLevel = 0
    ),
    FEVER_OVERDRIVE(
        displayName = "Fever Overdrive",
        shortEffect = "3×+ mining combo ignites Fever (+1 pickaxe power & molten aura)",
        unlockAfterLevel = 2
    ),
    SEISMIC_BLAST(
        displayName = "Seismic Shockwave",
        shortEffect = "Every 5th broken block blasts all 4 adjacent rock walls",
        unlockAfterLevel = 5
    ),
    AEGIS_START(
        displayName = "Aegis Auto-Shield",
        shortEffect = "Start every Expedition & Board run with 15s Hazard Shield",
        unlockAfterLevel = 10
    ),
    CRYSTAL_MAGNET(
        displayName = "Crystal Magnet & Sonar+",
        shortEffect = "+1 Sonar charge & auto-pulls gems from adjacent corridors",
        unlockAfterLevel = 14
    ),
    MASTER_DRILL(
        displayName = "Master Drill Surge",
        shortEffect = "+1 permanent Pickaxe damage & +15s starting clock on all boards",
        unlockAfterLevel = 18
    ),
    PLASMA_SIPHON(
        displayName = "Plasma Core Siphon",
        shortEffect = "+30% ULTRA Core charge gain from Crits, Shortcuts, Beacons & Gems",
        unlockAfterLevel = 22
    ),
    PHASE_TREADS(
        displayName = "Phase-Lock Treads",
        shortEffect = "Zero Arctic Ice slip & 50% Ruins trap stamina mitigation",
        unlockAfterLevel = 26
    ),
    RIFT_RESONANCE(
        displayName = "Rift Resonance Array",
        shortEffect = "+6s Golden Rift duration, +15💎 Rift bonus & +10% Overclock yield",
        unlockAfterLevel = 30
    )
}

data class CampaignLevel(
    val id: Int,
    val title: String,
    val subtitle: String,
    val seed: String,
    val archetype: BoardArchetype,
    val biome: Biome,
    val modifier: Modifier,
    val difficulty: Difficulty,
    val rival: RivalPersonality,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val firstClearGems: Int,
    val unlocksAbility: MinerAbility? = null,
    val isBossStage: Boolean = false
)

object CampaignCatalog {

    const val TOTAL_LEVELS: Int = 32
    const val MAX_STARS: Int = TOTAL_LEVELS * 3

    val levels: List<CampaignLevel> = listOf(
        // Act I — Sprint Shafts (15×15) — Levels 1–5
        CampaignLevel(
            id = 1,
            title = "Sunlit Quarry",
            subtitle = "Fast 15×15 warm-up shaft",
            seed = "campaign-01-sunlit",
            archetype = BoardArchetype.SPRINT_15,
            biome = Biome.DESERT,
            modifier = Modifier.NORMAL,
            difficulty = Difficulty.EASY,
            rival = RivalPersonality.MOSS,
            twoStarScore = 400,
            threeStarScore = 470,
            firstClearGems = 30
        ),
        CampaignLevel(
            id = 2,
            title = "Frostline Tunnel",
            subtitle = "Ice slides & unlocks Fever Overdrive",
            seed = "campaign-02-frostline",
            archetype = BoardArchetype.SPRINT_15,
            biome = Biome.ICE,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.EASY,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 430,
            threeStarScore = 510,
            firstClearGems = 35,
            unlocksAbility = MinerAbility.FEVER_OVERDRIVE
        ),
        CampaignLevel(
            id = 3,
            title = "Glowing Grotto",
            subtitle = "Double-value Cavern gems",
            seed = "campaign-03-grotto",
            archetype = BoardArchetype.SPRINT_15,
            biome = Biome.CAVERN,
            modifier = Modifier.NORMAL,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 460,
            threeStarScore = 550,
            firstClearGems = 40
        ),
        CampaignLevel(
            id = 4,
            title = "Sunken Pillars",
            subtitle = "Navigate Ruins traps at sprint speed",
            seed = "campaign-04-pillars",
            archetype = BoardArchetype.SPRINT_15,
            biome = Biome.RUINS,
            modifier = Modifier.MINING_X2,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 450,
            threeStarScore = 540,
            firstClearGems = 45
        ),
        CampaignLevel(
            id = 5,
            title = "Ember Chute",
            subtitle = "Act I Boss — unlocks Seismic Shockwave",
            seed = "campaign-05-emberchute",
            archetype = BoardArchetype.SPRINT_15,
            biome = Biome.VOLCANO,
            modifier = Modifier.HEAT_WAVE,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.VEX,
            twoStarScore = 470,
            threeStarScore = 560,
            firstClearGems = 55,
            unlocksAbility = MinerAbility.SEISMIC_BLAST,
            isBossStage = true
        ),

        // Act II — Crystal Caverns (19×19) — Levels 6–10
        CampaignLevel(
            id = 6,
            title = "Sapphire Seam",
            subtitle = "19×19 crystal corridors & double gems",
            seed = "campaign-06-sapphire",
            archetype = BoardArchetype.CAVERN_19,
            biome = Biome.CAVERN,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 450,
            threeStarScore = 550,
            firstClearGems = 55
        ),
        CampaignLevel(
            id = 7,
            title = "Sandstorm Cut",
            subtitle = "Mid-scale desert endurance race",
            seed = "campaign-07-sandstorm",
            archetype = BoardArchetype.CAVERN_19,
            biome = Biome.DESERT,
            modifier = Modifier.NORMAL,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 460,
            threeStarScore = 560,
            firstClearGems = 60
        ),
        CampaignLevel(
            id = 8,
            title = "Cryo Fissure",
            subtitle = "19×19 frozen slides & rapid mining",
            seed = "campaign-08-cryo",
            archetype = BoardArchetype.CAVERN_19,
            biome = Biome.ICE,
            modifier = Modifier.MINING_X2,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.VEX,
            twoStarScore = 470,
            threeStarScore = 575,
            firstClearGems = 65
        ),
        CampaignLevel(
            id = 9,
            title = "Obelisk Vault",
            subtitle = "Low-vision ancient ruin labyrinth",
            seed = "campaign-09-obelisk",
            archetype = BoardArchetype.CAVERN_19,
            biome = Biome.RUINS,
            modifier = Modifier.DARKNESS,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 480,
            threeStarScore = 590,
            firstClearGems = 70
        ),
        CampaignLevel(
            id = 10,
            title = "Caldera Forge",
            subtitle = "Act II Boss — unlocks Aegis Auto-Shield",
            seed = "campaign-10-caldera",
            archetype = BoardArchetype.CAVERN_19,
            biome = Biome.VOLCANO,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 490,
            threeStarScore = 605,
            firstClearGems = 80,
            unlocksAbility = MinerAbility.AEGIS_START,
            isBossStage = true
        ),

        // Act III — Classic Labyrinths (21×21 Canonical) — Levels 11–15
        CampaignLevel(
            id = 11,
            title = "Cinder Drift",
            subtitle = "Classic 21×21 volcanic heat race",
            seed = "campaign-05-cinder",
            archetype = BoardArchetype.CLASSIC_21,
            biome = Biome.VOLCANO,
            modifier = Modifier.NORMAL,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 440,
            threeStarScore = 540,
            firstClearGems = 80
        ),
        CampaignLevel(
            id = 12,
            title = "Dune Mirage",
            subtitle = "Low vision + desert stamina drain",
            seed = "campaign-06-mirage",
            archetype = BoardArchetype.CLASSIC_21,
            biome = Biome.DESERT,
            modifier = Modifier.DARKNESS,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 460,
            threeStarScore = 560,
            firstClearGems = 85
        ),
        CampaignLevel(
            id = 13,
            title = "Glacier Vault",
            subtitle = "Slippery ice corridors vs Vex",
            seed = "campaign-07-glacier",
            archetype = BoardArchetype.CLASSIC_21,
            biome = Biome.ICE,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.VEX,
            twoStarScore = 480,
            threeStarScore = 590,
            firstClearGems = 90
        ),
        CampaignLevel(
            id = 14,
            title = "Crystal Sanctum",
            subtitle = "No-Sonar cavern — unlocks Crystal Magnet",
            seed = "campaign-08-sanctum",
            archetype = BoardArchetype.CLASSIC_21,
            biome = Biome.CAVERN,
            modifier = Modifier.NO_SONAR,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 500,
            threeStarScore = 620,
            firstClearGems = 95,
            unlocksAbility = MinerAbility.CRYSTAL_MAGNET
        ),
        CampaignLevel(
            id = 15,
            title = "Magma Core",
            subtitle = "Act III Boss — Heat Wave sprint",
            seed = "campaign-10-magmacore",
            archetype = BoardArchetype.CLASSIC_21,
            biome = Biome.VOLCANO,
            modifier = Modifier.HEAT_WAVE,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 510,
            threeStarScore = 630,
            firstClearGems = 105,
            isBossStage = true
        ),

        // Act IV — Abyssal Megamines (25×25) — Levels 16–20
        CampaignLevel(
            id = 16,
            title = "Obsidian Trench",
            subtitle = "Massive 25×25 deep cavern expedition",
            seed = "campaign-11-trench",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.CAVERN,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 520,
            threeStarScore = 660,
            firstClearGems = 110
        ),
        CampaignLevel(
            id = 17,
            title = "Permafrost Spire",
            subtitle = "25×25 high-speed ice labyrinth",
            seed = "campaign-12-permafrost",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.ICE,
            modifier = Modifier.MINING_X2,
            difficulty = Difficulty.NORMAL,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 530,
            threeStarScore = 670,
            firstClearGems = 115
        ),
        CampaignLevel(
            id = 18,
            title = "Scorpion Abyss",
            subtitle = "Darkness marathon — unlocks Master Drill",
            seed = "campaign-13-scorpion",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.DESERT,
            modifier = Modifier.DARKNESS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 540,
            threeStarScore = 680,
            firstClearGems = 125,
            unlocksAbility = MinerAbility.MASTER_DRILL
        ),
        CampaignLevel(
            id = 19,
            title = "Relic Labyrinth",
            subtitle = "Trap-laden ancient 25×25 ruins",
            seed = "campaign-14-relic",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.RUINS,
            modifier = Modifier.NO_SONAR,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 560,
            threeStarScore = 700,
            firstClearGems = 135
        ),
        CampaignLevel(
            id = 20,
            title = "Crown of the Deep",
            subtitle = "Act IV Boss — 25×25 Volcanic Gauntlet",
            seed = "campaign-15-crown",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.VOLCANO,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 600,
            threeStarScore = 760,
            firstClearGems = 180,
            isBossStage = true
        ),

        // Act V — Rival Boss Sanctums (25×25 Tactical Showdowns) — Levels 21–26
        CampaignLevel(
            id = 21,
            title = "Moss's Relay Citadel",
            subtitle = "TSP Beacon interception duel vs Moss",
            seed = "campaign-21-moss-citadel",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.RUINS,
            modifier = Modifier.NORMAL,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.MOSS,
            twoStarScore = 620,
            threeStarScore = 780,
            firstClearGems = 150
        ),
        CampaignLevel(
            id = 22,
            title = "Prism Reactor Shaft",
            subtitle = "High-yield cavern — unlocks Plasma Siphon",
            seed = "campaign-22-prism-reactor",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.CAVERN,
            modifier = Modifier.MINING_X2,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 640,
            threeStarScore = 810,
            firstClearGems = 160,
            unlocksAbility = MinerAbility.PLASMA_SIPHON
        ),
        CampaignLevel(
            id = 23,
            title = "Rubble's Blast Quarry",
            subtitle = "Volatile TNT corridors vs Rubble",
            seed = "campaign-23-rubble-blast",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.DESERT,
            modifier = Modifier.HEAT_WAVE,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 650,
            threeStarScore = 825,
            firstClearGems = 165
        ),
        CampaignLevel(
            id = 24,
            title = "Goldie's Rift Sprint",
            subtitle = "Rival Boss — Outrace Goldie for Golden Rifts",
            seed = "campaign-24-goldie-sprint",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.ICE,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 670,
            threeStarScore = 850,
            firstClearGems = 180,
            isBossStage = true
        ),
        CampaignLevel(
            id = 25,
            title = "Blackout Catacombs",
            subtitle = "No-Sonar darkness trial in deep Ruins",
            seed = "campaign-25-blackout",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.RUINS,
            modifier = Modifier.DARKNESS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 685,
            threeStarScore = 870,
            firstClearGems = 185
        ),
        CampaignLevel(
            id = 26,
            title = "Absolute Zero Vault",
            subtitle = "Act V Boss — unlocks Phase-Lock Treads",
            seed = "campaign-26-absolute-zero",
            archetype = BoardArchetype.ABYSSAL_25,
            biome = Biome.ICE,
            modifier = Modifier.NO_SONAR,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 700,
            threeStarScore = 890,
            firstClearGems = 210,
            unlocksAbility = MinerAbility.PHASE_TREADS,
            isBossStage = true
        ),

        // Act VI — Grandmaster Apex Gauntlet (29×29 Grand Labyrinths) — Levels 27–32
        CampaignLevel(
            id = 27,
            title = "Titan's Gorge",
            subtitle = "First 29×29 Grand Labyrinth • 4 Beacons",
            seed = "campaign-27-titans-gorge",
            archetype = BoardArchetype.GRAND_29,
            biome = Biome.DESERT,
            modifier = Modifier.NORMAL,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.RUBBLE,
            twoStarScore = 740,
            threeStarScore = 940,
            firstClearGems = 210
        ),
        CampaignLevel(
            id = 28,
            title = "Bioluminescent Depths",
            subtitle = "29×29 Crystal megacircuit vs Goldie",
            seed = "campaign-28-biolum-depths",
            archetype = BoardArchetype.GRAND_29,
            biome = Biome.CAVERN,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.GOLDIE,
            twoStarScore = 760,
            threeStarScore = 970,
            firstClearGems = 225
        ),
        CampaignLevel(
            id = 29,
            title = "Cryo Leviathan",
            subtitle = "29×29 Arctic endurance marathon",
            seed = "campaign-29-cryo-leviathan",
            archetype = BoardArchetype.GRAND_29,
            biome = Biome.ICE,
            modifier = Modifier.MINING_X2,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.MOSS,
            twoStarScore = 780,
            threeStarScore = 995,
            firstClearGems = 240
        ),
        CampaignLevel(
            id = 30,
            title = "Rift Nexus Sanctum",
            subtitle = "Grand Boss — unlocks Rift Resonance Array",
            seed = "campaign-30-rift-nexus",
            archetype = BoardArchetype.GRAND_29,
            biome = Biome.RUINS,
            modifier = Modifier.HEAT_WAVE,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 810,
            threeStarScore = 1040,
            firstClearGems = 275,
            unlocksAbility = MinerAbility.RIFT_RESONANCE,
            isBossStage = true
        ),
        CampaignLevel(
            id = 31,
            title = "Eclipse Caldera",
            subtitle = "29×29 Volcanic Darkness crucible",
            seed = "campaign-31-eclipse-caldera",
            archetype = BoardArchetype.GRAND_29,
            biome = Biome.VOLCANO,
            modifier = Modifier.DARKNESS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 840,
            threeStarScore = 1080,
            firstClearGems = 290
        ),
        CampaignLevel(
            id = 32,
            title = "Singularity Core",
            subtitle = "Apex Finale — Ultimate 29×29 Grandmaster Trial",
            seed = "campaign-32-singularity-core",
            archetype = BoardArchetype.GRAND_29,
            biome = Biome.VOLCANO,
            modifier = Modifier.DOUBLE_GEMS,
            difficulty = Difficulty.HARD,
            rival = RivalPersonality.VEX,
            twoStarScore = 900,
            threeStarScore = 1150,
            firstClearGems = 400,
            isBossStage = true
        )
    )

    fun byId(id: Int): CampaignLevel? = levels.find { it.id == id }

    fun unlockedAbilities(clearedLevelIds: Set<Int>): Set<MinerAbility> {
        val clearedCount = clearedLevelIds.size
        return MinerAbility.entries.filter { ability ->
            ability.unlockAfterLevel == 0 ||
                ability.unlockAfterLevel in clearedLevelIds ||
                clearedCount >= ability.unlockAfterLevel
        }.toSet()
    }

    fun nextRecommendedLevel(clearedLevelIds: Set<Int>): CampaignLevel {
        return levels.firstOrNull { it.id !in clearedLevelIds } ?: levels.last()
    }

    fun nextLockedAbility(clearedLevelIds: Set<Int>): MinerAbility? {
        val unlocked = unlockedAbilities(clearedLevelIds)
        return MinerAbility.entries.firstOrNull { it !in unlocked }
    }
}

/**
 * Career Mastery Rank tiers reflecting overall progression across wins, campaign stars, and Forge gear.
 */
enum class MinerRank(
    val title: String,
    val badge: String,
    val minPowerPoints: Int
) {
    BRONZE_PROSPECTOR("Bronze Prospector", "TIER I", 0),
    SHAFT_RUNNER("Shaft Runner", "TIER II", 12),
    CRYSTAL_HUNTER("Crystal Hunter", "TIER III", 30),
    ABYSSAL_VETERAN("Abyssal Veteran", "TIER IV", 55),
    OBSIDIAN_LEGEND("Obsidian Legend", "TIER V", 85),
    GRANDMASTER_ARCHITECT("Grandmaster Architect", "TIER VI", 120),
    SOLAR_OVERLORD("Solar Overlord", "TIER VII", 185),
    QUANTUM_SOVEREIGN("Quantum Sovereign", "APEX TIER", 260);

    companion object {
        fun powerPoints(totalWins: Int, campaignStars: Int, forgeLevels: Int): Int {
            return (totalWins * 4) + (campaignStars * 2) + (forgeLevels * 2)
        }

        fun forProgress(totalWins: Int, campaignStars: Int, forgeLevels: Int): MinerRank {
            val power = powerPoints(totalWins, campaignStars, forgeLevels)
            return entries.lastOrNull { power >= it.minPowerPoints } ?: BRONZE_PROSPECTOR
        }

        fun nextRank(current: MinerRank): MinerRank? {
            val idx = entries.indexOf(current)
            return entries.getOrNull(idx + 1)
        }
    }
}
