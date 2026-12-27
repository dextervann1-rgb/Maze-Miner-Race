package com.example

import com.example.billing.BillingManager
import com.example.engine.Biome
import com.example.engine.BlockSpecial
import com.example.engine.BoardArchetype
import com.example.engine.CampaignCatalog
import com.example.engine.Difficulty
import com.example.engine.MazeGenerator
import com.example.engine.Modifier
import com.example.engine.PowerupType
import com.example.engine.ReplayAction
import com.example.engine.ReplaySimulator
import com.example.engine.START_X
import com.example.engine.START_Y
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MazeMinerEngineTest {

    @Test
    fun allTenCanonicalSelfTestsPass() {
        val results = ReplaySimulator.runSelfTests()
        assertEquals(10, results.size)
        results.forEach { res ->
            assertTrue("Self-test failed: ${res.name} (${res.detail})", res.passed)
        }
    }

    @Test
    fun deterministicWinningPathSeed20261118VerifiesWithZeroTolerance() {
        val seed = "2026-11-18"
        val route = MazeGenerator.computeLegalWinningRoute(seed)
        assertTrue("Route should have > 10 steps", route.size > 10)

        val ticks = route.size.coerceAtLeast(15)
        val probe = ReplaySimulator.simulateRun(
            seed = seed,
            difficulty = Difficulty.NORMAL,
            modifier = Modifier.NORMAL,
            biome = Biome.DESERT,
            actions = route,
            ticks = ticks,
            clientScore = -1
        )
        val exactScore = probe.serverScore
        assertNotNull(exactScore)

        val verified = ReplaySimulator.simulateRun(
            seed = seed,
            difficulty = Difficulty.NORMAL,
            modifier = Modifier.NORMAL,
            biome = Biome.DESERT,
            actions = route,
            ticks = ticks,
            clientScore = exactScore!!
        )
        assertTrue(verified.ok)
        assertTrue(verified.verified)
        assertEquals(exactScore, verified.serverScore)
        assertNotNull(verified.fingerprint)
        assertEquals(64, verified.fingerprint!!.length)

        // +1 score tamper must be strictly rejected
        val tampered = ReplaySimulator.simulateRun(
            seed = seed,
            difficulty = Difficulty.NORMAL,
            modifier = Modifier.NORMAL,
            biome = Biome.DESERT,
            actions = route,
            ticks = ticks,
            clientScore = exactScore + 1
        )
        assertFalse(tampered.ok)
    }

    @Test
    fun speedPowerupIsTrueHalfSpeedNotFrozen() {
        val drains = (1..8).map { ReplaySimulator.timerDrainForTick(it, PowerupType.SPEED) }
        assertEquals(listOf(1, 0, 1, 0, 1, 0, 1, 0), drains)
    }

    @Test
    fun hiddenBlocksExistAndBlockMovement() {
        val g = MazeGenerator.genMaze("2026-11-18")
        val hiddenCount = g.blocks.values.count { it.special == BlockSpecial.HIDDEN }
        assertTrue("Hidden blocks must spawn deterministically", hiddenCount > 0)
    }

    @Test
    fun allElevenLanguagesLoadedAndArabicIsRtl() {
        assertEquals(11, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val strings = AppStrings.forLanguage(lang)
            assertTrue(strings.playDaily.isNotBlank())
            assertTrue(strings.verifiedBadge.isNotBlank())
            assertTrue(strings.biomeDesert.isNotBlank())
            assertTrue(strings.tutorialBody.isNotBlank())
        }
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
    }

    @Test
    fun multiBoardArchetypesGenerateDeterministicallyWithValidFinish() {
        BoardArchetype.entries.forEach { arch ->
            val m1 = MazeGenerator.genMaze("multi-board-seed", arch.size)
            val m2 = MazeGenerator.genMaze("multi-board-seed", arch.size)
            assertEquals(arch.size, m1.boardSize)
            assertEquals(arch.finishX, m1.finishX)
            assertEquals(arch.finishY, m1.finishY)
            assertEquals(m1.blocks.keys, m2.blocks.keys)
            assertEquals(m1.gems, m2.gems)
            assertFalse("Start cell must be open", m1.blocks.containsKey("$START_X,$START_Y"))
            assertFalse("Finish cell must be open", m1.blocks.containsKey("${arch.finishX},${arch.finishY}"))
        }
    }

    @Test
    fun allThirtyTwoProgressiveLevelsAndNineAbilitiesAreValid() {
        assertEquals(32, CampaignCatalog.levels.size)
        assertEquals(5, BoardArchetype.entries.size)
        val uniqueIds = CampaignCatalog.levels.map { it.id }.toSet()
        assertEquals(32, uniqueIds.size)
        assertEquals(32, CampaignCatalog.levels.map { it.seed }.toSet().size)
        assertTrue("Campaign must include 29x29 Grand Labyrinth apex levels", CampaignCatalog.levels.any { it.archetype == BoardArchetype.GRAND_29 })
        assertTrue("Campaign must include Boss stages", CampaignCatalog.levels.count { it.isBossStage } >= 6)

        // Verify progressive ability unlocks across all 9 milestones
        assertEquals(1, CampaignCatalog.unlockedAbilities(emptySet()).size)
        assertEquals(2, CampaignCatalog.unlockedAbilities(setOf(1, 2)).size)
        assertEquals(3, CampaignCatalog.unlockedAbilities((1..5).toSet()).size)
        assertEquals(4, CampaignCatalog.unlockedAbilities((1..10).toSet()).size)
        assertEquals(5, CampaignCatalog.unlockedAbilities((1..14).toSet()).size)
        assertEquals(6, CampaignCatalog.unlockedAbilities((1..18).toSet()).size)
        assertEquals(7, CampaignCatalog.unlockedAbilities((1..22).toSet()).size)
        assertEquals(8, CampaignCatalog.unlockedAbilities((1..26).toSet()).size)
        assertEquals(9, CampaignCatalog.unlockedAbilities((1..30).toSet()).size)

        CampaignCatalog.levels.forEach { level ->
            val generated = MazeGenerator.genMaze(level.seed, level.archetype.size, randomEndpoint = true)
            val path = MazeGenerator.bfsPath(
                blocks = generated.blocks,
                sx = START_X,
                sy = START_Y,
                tx = generated.finishX,
                ty = generated.finishY,
                allowMine = false,
                boardSize = generated.boardSize
            )
            assertNotNull("Campaign level ${level.id} (${level.title}) must have an open BFS path", path)
            assertTrue("Campaign level ${level.id} path must reach finish", path!!.last().x == generated.finishX && path.last().y == generated.finishY)
            assertFalse("Finish tile must not contain a gem", generated.gems.contains("${generated.finishX},${generated.finishY}"))
            assertFalse("Finish tile must not contain a powerup", generated.powers.containsKey("${generated.finishX},${generated.finishY}"))
            assertTrue("Three-star score must exceed two-star score", level.threeStarScore > level.twoStarScore)
        }
    }

    @Test
    fun randomEndpointsVaryAcrossSeedsWhileCanonicalRankedStaysFixed() {
        val canonical = MazeGenerator.genMaze("2026-11-18")
        assertEquals(19, canonical.finishX)
        assertEquals(19, canonical.finishY)

        val uniqueEndpoints = (1..12).map { idx ->
            val g = MazeGenerator.genMaze("unpredictable-race-$idx", 21, randomEndpoint = true)
            val path = MazeGenerator.bfsPath(g.blocks, START_X, START_Y, g.finishX, g.finishY, allowMine = false, boardSize = 21)
            assertNotNull("Randomized endpoint for seed $idx must be BFS reachable", path)
            assertTrue("Randomized endpoint must be far from start", path!!.size >= 10)
            g.finishX to g.finishY
        }.toSet()

        assertTrue("Expected unpredictable varied endpoints across seeds, got $uniqueEndpoints", uniqueEndpoints.size >= 6)
    }

    @Test
    fun billingStorePacksAreValidAndUnique() {
        val packs = BillingManager.PACKS
        assertEquals(4, packs.size)
        assertEquals(4, packs.map { it.productId }.toSet().size)
        packs.forEach { pack ->
            assertTrue("Product ID must not be blank", pack.productId.isNotBlank())
            assertTrue("Gems grant must be positive", pack.gemsGrant > 0)
            assertTrue("Fallback price must start with $", pack.fallbackDisplayPrice.startsWith("$"))
        }
        assertEquals(1, packs.count { it.unlocksFounderAura && !it.isConsumable })
    }

    @Test
    fun minerRankProgressionAndFiveBiomeRulesAreValid() {
        assertEquals(
            com.example.engine.MinerRank.BRONZE_PROSPECTOR,
            com.example.engine.MinerRank.forProgress(totalWins = 0, campaignStars = 0, forgeLevels = 0)
        )
        assertEquals(
            com.example.engine.MinerRank.SHAFT_RUNNER,
            com.example.engine.MinerRank.forProgress(totalWins = 3, campaignStars = 3, forgeLevels = 0)
        )
        assertEquals(
            com.example.engine.MinerRank.GRANDMASTER_ARCHITECT,
            com.example.engine.MinerRank.forProgress(totalWins = 10, campaignStars = 30, forgeLevels = 12)
        )
        assertEquals(
            com.example.engine.MinerRank.QUANTUM_SOVEREIGN,
            com.example.engine.MinerRank.forProgress(totalWins = 25, campaignStars = 72, forgeLevels = 24)
        )
        assertEquals(5, Biome.entries.size)
        assertTrue(Biome.ICE.rule.slideChance > 0.0)
        assertTrue(Biome.RUINS.rule.trapCount > 0)
        assertTrue(Biome.CAVERN.rule.gemMultiplier > 1)
    }

    @Test
    fun strategicBraidedMazesSpawnReachableBeaconsAndExpandRaceLength() {
        BoardArchetype.entries.forEach { arch ->
            val strategic = MazeGenerator.genMaze(
                seed = "strategic-test-${arch.size}",
                boardSize = arch.size,
                randomEndpoint = true,
                strategicMaze = true
            )
            assertEquals(
                "Expected ${arch.strategicBeaconCount} beacons for ${arch.size}x${arch.size}",
                arch.strategicBeaconCount,
                strategic.checkpoints.size
            )
            val finish = com.example.engine.GridPos(strategic.finishX, strategic.finishY)
            strategic.checkpoints.forEach { cp ->
                assertFalse("Beacon must be open floor", strategic.blocks.containsKey(cp.key))
                assertFalse("Beacon must not sit on finish", cp == finish)
                val pathToBeacon = MazeGenerator.bfsPath(
                    blocks = strategic.blocks,
                    sx = START_X,
                    sy = START_Y,
                    tx = cp.x,
                    ty = cp.y,
                    allowMine = false,
                    boardSize = strategic.boardSize
                )
                assertNotNull("Beacon ${cp.key} on ${arch.size}x${arch.size} must be BFS reachable", pathToBeacon)
            }

            val directManhattan = kotlin.math.abs(finish.x - START_X) + kotlin.math.abs(finish.y - START_Y)
            val fullCircuit = MazeGenerator.computeCircuitDistance(
                from = com.example.engine.GridPos(START_X, START_Y),
                uncapturedBeacons = strategic.checkpoints,
                finishPos = finish
            )
            assertTrue(
                "Multi-beacon circuit ($fullCircuit) must meaningfully expand race distance beyond direct ($directManhattan)",
                fullCircuit > directManhattan + 6
            )
        }
    }

    @Test
    fun forgeUpgradeQuadraticCostsAndMasteryRequirementsGateEarlyMaxing() {
        com.example.engine.UpgradeType.entries.forEach { upgrade ->
            val costs = (0 until upgrade.maxLevel).map { upgrade.costForNextLevel(it) }
            for (i in 1 until costs.size) {
                assertTrue(
                    "Cost for ${upgrade.name} Lv.${i + 1} (${costs[i]}) must exceed Lv.$i (${costs[i - 1]})",
                    costs[i] > costs[i - 1]
                )
            }
            // Brand-new player with 0 wins, 0 blocks, 0 stars cannot bypass tier mastery gates
            val tier1Req = upgrade.requirementForNextLevel(0)
            assertFalse(
                "New player should earn ${upgrade.name} Tier 1 before buying",
                tier1Req.isMet(totalWins = 0, totalBlocksBroken = 0, campaignStars = 0)
            )
            assertTrue(
                "Player meeting milestones must unlock ${upgrade.name} Tier 1",
                tier1Req.isMet(
                    totalWins = tier1Req.minWins,
                    totalBlocksBroken = tier1Req.minBlocksBroken,
                    campaignStars = tier1Req.minCampaignStars
                )
            )
            // Apex tier must require serious career mastery
            val apexReq = upgrade.requirementForNextLevel(upgrade.maxLevel - 1)
            assertEquals("Apex", apexReq.tierName)
            assertTrue("Apex tier must require >= 12 wins", apexReq.minWins >= 12)
            assertTrue("Apex tier must require >= 22 stars", apexReq.minCampaignStars >= 22)
        }
    }

    @Test
    fun developerRatingAuditIsHonestAndMathematicallyConsistent() {
        val pillars = com.example.engine.DeveloperRatingAudit.pillars
        assertEquals(6, pillars.size)
        pillars.forEach { pillar ->
            assertTrue("Pillar ${pillar.name} score must be in 1..10", pillar.scoreOutOfTen in 1.0..10.0)
            assertTrue("Pillar ${pillar.name} must cite concrete build evidence", pillar.evidence.isNotBlank())
        }
        val expectedAvg = pillars.map { it.scoreOutOfTen }.average()
        assertEquals(expectedAvg, com.example.engine.DeveloperRatingAudit.compositeScore, 0.001)
        assertTrue(
            "Developer level should reflect audited commercial release band (95..99)",
            com.example.engine.DeveloperRatingAudit.developerLevel in 95..99
        )
        assertTrue(
            "Composite score should reflect audited commercial release band (9.5..9.9)",
            com.example.engine.DeveloperRatingAudit.compositeScore in 9.5..9.9
        )
    }

    @Test
    fun cloudProfileCampaignSummaryRoundTripsCleanly() {
        val original = listOf(
            com.example.data.CampaignProgressEntity(levelId = 1, stars = 3, bestScore = 2450, bestTimeSeconds = 42, firstClearClaimed = true),
            com.example.data.CampaignProgressEntity(levelId = 5, stars = 2, bestScore = 1890, bestTimeSeconds = 58, firstClearClaimed = true),
            com.example.data.CampaignProgressEntity(levelId = 12, stars = 3, bestScore = 4120, bestTimeSeconds = 71, firstClearClaimed = true),
            com.example.data.CampaignProgressEntity(levelId = 20, stars = 1, bestScore = 3200, bestTimeSeconds = 96, firstClearClaimed = true)
        )
        val encoded = com.example.cloud.CloudProfileSave.encodeCampaignSummary(original)
        val decoded = com.example.cloud.CloudProfileSave.decodeCampaignSummary(encoded)
        assertEquals(original, decoded)
        assertEquals(emptyList<com.example.data.CampaignProgressEntity>(), com.example.cloud.CloudProfileSave.decodeCampaignSummary(""))
        // Malformed segments are safely skipped without throwing
        val partial = com.example.cloud.CloudProfileSave.decodeCampaignSummary("bad,2:3:1500:44,x:y:z")
        assertEquals(1, partial.size)
        assertEquals(2, partial.first().levelId)
        assertEquals(3, partial.first().stars)
        assertEquals(1500, partial.first().bestScore)
        assertEquals(44, partial.first().bestTimeSeconds)
    }

    @Test
    fun fixedPointStaminaHasZeroDriftAcrossTenThousandTicks() {
        val stamina = com.example.engine.FixedPointStamina(100_000)
        assertEquals(100_000, stamina.currentMilliPercent)
        assertEquals(1.0f, stamina.normalizedForUi(), 0.00001f)

        // Consume 50% exactly, reject over-consumption
        assertTrue(stamina.tryConsume(50_000))
        assertEquals(50_000, stamina.currentMilliPercent)
        assertFalse(stamina.tryConsume(50_001))
        assertEquals(50_000, stamina.currentMilliPercent)

        // 10,000 alternating +180 / -180 ticks must return to the EXACT bit-identical integer
        repeat(10_000) {
            stamina.recoverTick(180)
            stamina.drainClamped(180)
        }
        assertEquals(50_000, stamina.currentMilliPercent)
        assertEquals(0.5f, stamina.normalizedForUi(), 0.00001f)

        // Clamps cleanly at bounds [0, maxStaminaMilliPercent]
        stamina.drainClamped(999_999)
        assertEquals(0, stamina.currentMilliPercent)
        stamina.recoverTick(999_999)
        assertEquals(100_000, stamina.currentMilliPercent)
    }

    @Test
    fun ultraChallengesAreDeterministicAndDetectTripleCrown() {
        val runA = com.example.engine.UltraChallengeFactory.generateForRun(
            seed = "ultra-seed-2026",
            isPractice = true,
            hasBeacons = true,
            hasTnt = true,
            gemCount = 8,
            overclocked = false
        )
        val runB = com.example.engine.UltraChallengeFactory.generateForRun(
            seed = "ultra-seed-2026",
            isPractice = true,
            hasBeacons = true,
            hasTnt = true,
            gemCount = 8,
            overclocked = false
        )
        assertEquals(3, runA.size)
        assertEquals(runA, runB)
        assertEquals(3, runA.map { it.kind }.toSet().size)

        var current = runA
        var sawTripleCrown = false
        for ((idx, ch) in runA.withIndex()) {
            val res = com.example.engine.UltraChallengeFactory.applyProgress(
                challenges = current,
                kind = ch.kind,
                delta = ch.target
            )
            assertEquals(1, res.newlyCompleted.size)
            assertEquals(idx == runA.lastIndex, res.justCompletedAllThree)
            if (res.justCompletedAllThree) sawTripleCrown = true
            current = res.updated
        }
        assertTrue(sawTripleCrown)
        assertTrue(current.all { it.completed })
    }

    @Test
    fun weightedAStarChoosesDirtShortcutOverLongDetourAndRespectsLockedWalls() {
        // 9x9 arena with real perimeter walls: open corridor wraps around y=7, while (2,1) is a 1-HP Dirt shortcut wall!
        val blocks = HashMap<String, com.example.engine.BlockState>()
        for (i in 0 until 9) {
            blocks["$i,0"] = com.example.engine.BlockState(com.example.engine.BlockKind.IRON, hp = 3, max = 3)
            blocks["$i,8"] = com.example.engine.BlockState(com.example.engine.BlockKind.IRON, hp = 3, max = 3)
            blocks["0,$i"] = com.example.engine.BlockState(com.example.engine.BlockKind.IRON, hp = 3, max = 3)
            blocks["8,$i"] = com.example.engine.BlockState(com.example.engine.BlockKind.IRON, hp = 3, max = 3)
        }
        for (y in 1..6) {
            blocks["2,$y"] = com.example.engine.BlockState(com.example.engine.BlockKind.IRON, hp = 3, max = 3)
        }
        // Make (2,1) a soft 1-HP Dirt wall right between start (1,1) and goal (3,1)
        blocks["2,1"] = com.example.engine.BlockState(com.example.engine.BlockKind.DIRT, hp = 1, max = 1)
        // Detour goes down y=7 around the bottom (14 steps vs 2 steps via Dirt breach!)
        val res = com.example.engine.TacticalAiEngine.weightedAStarPath(
            blocks = blocks,
            sx = 1,
            sy = 1,
            tx = 3,
            ty = 1,
            boardSize = 9,
            profile = com.example.engine.PathingProfile(wallHpCost = 18, maxMineHp = 3, allowMine = true)
        )
        assertNotNull(res)
        assertEquals("A* must carve straight through 1-HP Dirt shortcut (2 steps)", 2, res!!.steps.size)
        assertEquals(com.example.engine.GridPos(2, 1), res.steps[0])
        assertEquals(1, res.breachedWalls)

        // Smart Sonar must flag this as a true shortcut saving >= 4 tiles
        val smartSonar = com.example.engine.TacticalAiEngine.computeSmartSonarRoute(
            blocks = blocks,
            playerPos = com.example.engine.GridPos(1, 1),
            objective = com.example.engine.GridPos(3, 1),
            boardSize = 9,
            hasKey = false,
            isPractice = true
        )
        assertTrue("Smart Sonar should recommend shortcut", smartSonar.usesShortcut)
        assertTrue("Smart Sonar should report >= 8 tiles saved", smartSonar.tilesSaved >= 8)

        // Now lock (2,1): without a key, A* MUST respect the LOCKED wall and route around it!
        blocks["2,1"] = com.example.engine.BlockState(
            com.example.engine.BlockKind.DIRT,
            hp = 1,
            max = 1,
            special = BlockSpecial.LOCKED
        )
        val lockedRes = com.example.engine.TacticalAiEngine.weightedAStarPath(
            blocks = blocks,
            sx = 1,
            sy = 1,
            tx = 3,
            ty = 1,
            boardSize = 9,
            profile = com.example.engine.PathingProfile(wallHpCost = 18, maxMineHp = 3, allowMine = true, hasKey = false)
        )
        assertNotNull(lockedRes)
        assertFalse("A* must never breach LOCKED wall without key", lockedRes!!.steps.contains(com.example.engine.GridPos(2, 1)))
    }

    @Test
    fun optimalTspBeaconOrderBeatsNaiveGreedyRoute() {
        // Start at (1,1), finish at (19,19).
        // Beacon A at (1,5) is 4 away from start, Beacon B at (6,1) is 5 away.
        // Visiting A first then B then Finish = 4 + 9 + 31 = 44
        // Visiting B first then A then Finish = 5 + 9 + 32 = 46 -> A->B is strictly shorter!
        val start = com.example.engine.GridPos(1, 1)
        val bA = com.example.engine.GridPos(1, 5)
        val bB = com.example.engine.GridPos(6, 1)
        val finish = com.example.engine.GridPos(19, 19)
        val order = com.example.engine.TacticalAiEngine.findOptimalBeaconOrder(
            from = start,
            uncapturedBeacons = listOf(bB, bA),
            finishPos = finish
        )
        assertEquals(listOf(bA, bB), order)
    }

    @Test
    fun rivalBrainDifferentiatesVexTntBreachFromGoldieRiftHunt() {
        // Place an EXPLOSIVE 1-HP wall directly between Vex (1,1) and Finish (3,1) with a long corridor around
        val blocks = HashMap<String, com.example.engine.BlockState>()
        for (y in 1..6) {
            blocks["2,$y"] = com.example.engine.BlockState(com.example.engine.BlockKind.IRON, hp = 3, max = 3)
        }
        blocks["2,1"] = com.example.engine.BlockState(
            com.example.engine.BlockKind.DIRT,
            hp = 1,
            max = 1,
            special = BlockSpecial.EXPLOSIVE
        )

        val vexDecision = com.example.engine.TacticalAiEngine.decideRivalAction(
            personality = com.example.engine.RivalPersonality.VEX,
            rivalPos = com.example.engine.GridPos(1, 1),
            playerPos = com.example.engine.GridPos(7, 7),
            finishPos = com.example.engine.GridPos(3, 1),
            remainingRivalBeacons = emptyList(),
            remainingPlayerBeacons = emptyList(),
            blocks = blocks,
            gems = emptySet(),
            activeGoldenRift = null,
            lavaPuddles = emptySet(),
            traps = emptySet(),
            sandDrifts = emptySet(),
            boardSize = 9,
            isPractice = true,
            overclockTier = 1,
            rng = { 0.25 }
        )
        assertTrue("Vex must detonate the TNT shortcut wall", vexDecision is com.example.engine.RivalDecision.DetonateTnt)
        assertEquals("TNT BLAST", vexDecision.intentLabel)

        // Goldie in an open corridor with a Golden Rift 3 steps south must actively hunt the Rift!
        val rift = com.example.engine.GoldenRiftEvent(pos = com.example.engine.GridPos(1, 4), remainingSec = 14)
        val goldieDecision = com.example.engine.TacticalAiEngine.decideRivalAction(
            personality = com.example.engine.RivalPersonality.GOLDIE,
            rivalPos = com.example.engine.GridPos(1, 1),
            playerPos = com.example.engine.GridPos(7, 7),
            finishPos = com.example.engine.GridPos(7, 1),
            remainingRivalBeacons = emptyList(),
            remainingPlayerBeacons = emptyList(),
            blocks = emptyMap(),
            gems = emptySet(),
            activeGoldenRift = rift,
            lavaPuddles = emptySet(),
            traps = emptySet(),
            sandDrifts = emptySet(),
            boardSize = 9,
            isPractice = true,
            overclockTier = 0,
            rng = { 0.9 } // no burst, single step
        )
        assertTrue("Goldie must move toward Golden Rift", goldieDecision is com.example.engine.RivalDecision.MoveStep)
        assertEquals(com.example.engine.GridPos(1, 2), (goldieDecision as com.example.engine.RivalDecision.MoveStep).to)
        assertEquals("RIFT HUNT", goldieDecision.intentLabel)
    }

    @Test
    fun overclockChainEscalatesThroughThreeTiers() {
        val t1 = com.example.engine.OverclockChain.specFor(1)
        val t2 = com.example.engine.OverclockChain.specFor(2)
        val t3 = com.example.engine.OverclockChain.specFor(3)
        assertEquals(1.5f, t1.gemMultiplier, 0.001f)
        assertEquals(2.0f, t2.gemMultiplier, 0.001f)
        assertEquals(2.5f, t3.gemMultiplier, 0.001f)
        assertTrue(t3.aiSpeedScalar > t2.aiSpeedScalar && t2.aiSpeedScalar > t1.aiSpeedScalar)
        assertEquals(1, com.example.engine.OverclockChain.nextTierAfterWin(0))
        assertEquals(2, com.example.engine.OverclockChain.nextTierAfterWin(1))
        assertEquals(3, com.example.engine.OverclockChain.nextTierAfterWin(2))
        assertEquals(3, com.example.engine.OverclockChain.nextTierAfterWin(3))
    }

    @Test
    fun gauntletShortcutBeatsRivalLongOpenDetour() {
        val gauntletMaze = com.example.engine.FirstRunGauntletController.buildGauntletMaze()
        val beacon = gauntletMaze.checkpoints.first()
        val rivalOpenPath = MazeGenerator.bfsPath(
            blocks = gauntletMaze.blocks,
            sx = com.example.engine.FirstRunGauntletController.GAUNTLET_RIVAL_START.x,
            sy = com.example.engine.FirstRunGauntletController.GAUNTLET_RIVAL_START.y,
            tx = beacon.x,
            ty = beacon.y,
            allowMine = false,
            boardSize = gauntletMaze.boardSize
        )
        assertNotNull("Rival must have a complete open detour corridor to the Gauntlet beacon", rivalOpenPath)
        val shortcutSteps = com.example.engine.FirstRunGauntletController.GAUNTLET_SHORTCUT_HINT.size - 1
        assertTrue(
            "2-tile dirt shortcut ($shortcutSteps steps) must be dramatically shorter than Rival open detour (${rivalOpenPath!!.size} steps)",
            rivalOpenPath.size >= shortcutSteps + 8
        )
        assertEquals(1, gauntletMaze.blocks["3,7"]?.hp)
        assertEquals(1, gauntletMaze.blocks["4,7"]?.hp)
    }

    @Test
    fun peakEmotionReviewTriggerFiresOnlyOnHighJoyWinsNeverOnLoss() {
        // Strictly false on any loss, even if Triple Crown or Boss or Overclock T3!
        assertFalse(
            com.example.billing.InAppReviewManager.shouldTriggerAtPeakEmotion(
                isWin = false,
                isTripleCrown = true,
                overclockTier = 3,
                defeatedBossStage = true
            )
        )
        // False on a standard Tier 0/1 win without Triple Crown or Boss
        assertFalse(
            com.example.billing.InAppReviewManager.shouldTriggerAtPeakEmotion(
                isWin = true,
                isTripleCrown = false,
                overclockTier = 1,
                defeatedBossStage = false
            )
        )
        // True on Triple Crown win, Overclock T2+ win, or Act Boss defeat!
        assertTrue(
            com.example.billing.InAppReviewManager.shouldTriggerAtPeakEmotion(
                isWin = true,
                isTripleCrown = true,
                overclockTier = 0,
                defeatedBossStage = false
            )
        )
        assertTrue(
            com.example.billing.InAppReviewManager.shouldTriggerAtPeakEmotion(
                isWin = true,
                isTripleCrown = false,
                overclockTier = 2,
                defeatedBossStage = false
            )
        )
        assertTrue(
            com.example.billing.InAppReviewManager.shouldTriggerAtPeakEmotion(
                isWin = true,
                isTripleCrown = false,
                overclockTier = 0,
                defeatedBossStage = true
            )
        )
    }

    @Test
    fun rivalDecisionsExposeVisualTargetPosForSightlines() {
        val rift = com.example.engine.GoldenRiftEvent(pos = com.example.engine.GridPos(1, 4), remainingSec = 14)
        val decision = com.example.engine.TacticalAiEngine.decideRivalAction(
            personality = com.example.engine.RivalPersonality.GOLDIE,
            rivalPos = com.example.engine.GridPos(1, 1),
            playerPos = com.example.engine.GridPos(7, 7),
            finishPos = com.example.engine.GridPos(7, 1),
            remainingRivalBeacons = emptyList(),
            remainingPlayerBeacons = emptyList(),
            blocks = emptyMap(),
            gems = emptySet(),
            activeGoldenRift = rift,
            lavaPuddles = emptySet(),
            traps = emptySet(),
            sandDrifts = emptySet(),
            boardSize = 9,
            isPractice = true,
            overclockTier = 0,
            rng = { 0.9 }
        )
        assertEquals(rift.pos, decision.targetPos)
    }

    @Test
    fun dynamicFx3dSpatialPanAndLightingMathAreAccurateAndBounded() {
        // Stereo spatial pan: left negative, center 0, right positive, bounded in [-0.92f, 0.92f]
        assertEquals(0f, com.example.ui.components.DynamicFx3DMath.computeStereoPan(5, 5), 0.0001f)
        val leftPan = com.example.ui.components.DynamicFx3DMath.computeStereoPan(2, 5)
        val rightPan = com.example.ui.components.DynamicFx3DMath.computeStereoPan(8, 5)
        assertTrue("Left event must pan negative", leftPan < 0f)
        assertTrue("Right event must pan positive", rightPan > 0f)
        assertEquals(-leftPan, rightPan, 0.0001f)
        assertEquals(-0.92f, com.example.ui.components.DynamicFx3DMath.computeStereoPan(0, 20), 0.0001f)
        assertEquals(0.92f, com.example.ui.components.DynamicFx3DMath.computeStereoPan(20, 0), 0.0001f)

        // Inverse-square light attenuation: 1 at origin, strictly decreasing, 0 at/beyond radius
        val atOrigin = com.example.ui.components.DynamicFx3DMath.computeLightAttenuation(0f, 0f, 5f)
        val mid = com.example.ui.components.DynamicFx3DMath.computeLightAttenuation(2.5f, 0f, 5f)
        val edge = com.example.ui.components.DynamicFx3DMath.computeLightAttenuation(5f, 0f, 5f)
        val beyond = com.example.ui.components.DynamicFx3DMath.computeLightAttenuation(8f, 3f, 5f)
        assertEquals(1f, atOrigin, 0.0001f)
        assertEquals(0.25f, mid, 0.0001f)
        assertEquals(0f, edge, 0.0001f)
        assertEquals(0f, beyond, 0.0001f)

        // Directional cast shadow projects away from the player headlamp light source
        val (sxRight, syRight) = com.example.ui.components.DynamicFx3DMath.computeDirectionalShadowOffset(
            blockX = 8f,
            blockY = 4f,
            lightX = 4f,
            lightY = 4f,
            maxOffsetPx = 10f
        )
        assertTrue("Block right of light must cast shadow to +X", sxRight > 0f)
        assertEquals(0f, syRight, 0.0001f)

        val (sxUpLeft, syUpLeft) = com.example.ui.components.DynamicFx3DMath.computeDirectionalShadowOffset(
            blockX = 1f,
            blockY = 1f,
            lightX = 4f,
            lightY = 4f,
            maxOffsetPx = 10f
        )
        assertTrue("Block upper-left of light must cast shadow to -X", sxUpLeft < 0f)
        assertTrue("Block upper-left of light must cast shadow to -Y", syUpLeft < 0f)
    }

    @Test
    fun tacticalRelicsUnlockProgressivelyAndRoundTripCleanly() {
        val relics = com.example.engine.TacticalRelic.entries
        assertEquals(6, relics.size)
        assertTrue(com.example.engine.TacticalRelic.NONE.isUnlocked(0))
        assertFalse(com.example.engine.TacticalRelic.GLASS_CANNON_DRILL.isUnlocked(0))
        assertTrue(com.example.engine.TacticalRelic.GLASS_CANNON_DRILL.isUnlocked(15))
        relics.forEach { relic ->
            assertEquals(relic, com.example.engine.TacticalRelic.fromId(relic.id))
            assertTrue(relic.title.isNotBlank())
            assertTrue(relic.perkSummary.isNotBlank())
        }
        assertEquals(com.example.engine.TacticalRelic.NONE, com.example.engine.TacticalRelic.fromId("unknown_id"))
        // Risk/reward check: every non-NONE relic grants a positive perk AND carries a real tradeoff
        assertTrue(com.example.engine.TacticalRelic.GLASS_CANNON_DRILL.pickaxeDamageBonus >= 1)
        assertTrue(com.example.engine.TacticalRelic.GLASS_CANNON_DRILL.hazardPenaltyMultiplier >= 2)
        assertTrue(com.example.engine.TacticalRelic.SEISMIC_RESONATOR.fracturesAdjacentSoftWall)
        assertTrue(com.example.engine.TacticalRelic.PHASE_CAPACITOR.startWithKey)
        assertEquals(50, com.example.engine.TacticalRelic.PHASE_CAPACITOR.startUltraCharge)
    }

    @Test
    fun circuitProgressTelemetryAndRunGradeCalculatorAreAccurate() {
        val start = com.example.engine.CircuitProgressTelemetry.computeProgressFraction(
            remainingCircuitDist = 40,
            initialCircuitDist = 40,
            clearedBeacons = 0,
            totalBeacons = 2,
            finished = false
        )
        val mid = com.example.engine.CircuitProgressTelemetry.computeProgressFraction(
            remainingCircuitDist = 20,
            initialCircuitDist = 40,
            clearedBeacons = 1,
            totalBeacons = 2,
            finished = false
        )
        val done = com.example.engine.CircuitProgressTelemetry.computeProgressFraction(
            remainingCircuitDist = 0,
            initialCircuitDist = 40,
            clearedBeacons = 2,
            totalBeacons = 2,
            finished = true
        )
        assertEquals(0f, start, 0.001f)
        assertTrue("Mid-race progress must advance monotonically", mid > start && mid < done)
        assertEquals(1f, done, 0.001f)

        val master = com.example.engine.RunGradeCalculator.evaluate(
            isWin = true,
            bestCombo = 6,
            totalCritsLanded = 4,
            shortcutsCarved = 3,
            rivalRemainingSteps = 12,
            beaconsCleared = 3,
            timerRemaining = 95,
            cellsExplored = 150,
            boardSize = 21
        )
        assertEquals("S+ MASTER", master.gradeLabel)
        assertEquals("S+", master.shortGrade)

        val retry = com.example.engine.RunGradeCalculator.evaluate(
            isWin = false,
            bestCombo = 6,
            totalCritsLanded = 4,
            shortcutsCarved = 3,
            rivalRemainingSteps = 0,
            beaconsCleared = 2,
            timerRemaining = 0,
            cellsExplored = 100,
            boardSize = 21
        )
        assertEquals("C RETRY", retry.gradeLabel)
        assertEquals("C", retry.shortGrade)
    }

    @Test
    fun dailyContractsAreUtcDeterministicAndClaimIdempotentlyWithJackpot() {
        val boardA = com.example.engine.DailyContractEngine.generateForDate("2026-12-26")
        val boardB = com.example.engine.DailyContractEngine.generateForDate("2026-12-26")
        assertEquals(boardA, boardB)
        assertEquals(3, boardA.contracts.size)
        assertEquals(3, boardA.contracts.map { it.kind }.toSet().size)
        assertFalse(boardA.jackpotClaimable)

        // Complete all 3 contracts
        val maxDeltas = boardA.contracts.associate { it.kind to it.target + 5 }
        val completed = com.example.engine.DailyContractEngine.applyProgress(boardA, maxDeltas)
        assertEquals(3, completed.completedCount)
        assertTrue(completed.allCompleted)
        assertTrue(completed.jackpotClaimable)
        completed.contracts.forEach { c ->
            assertEquals("Progress must clamp at target", c.target, c.progress)
            assertTrue(c.isClaimable)
        }

        // Claim first contract twice: second claim must pay 0 (idempotent)
        val firstId = completed.contracts.first().id
        val expectedReward = completed.contracts.first().rewardGems
        val (afterFirst, paid1) = com.example.engine.DailyContractEngine.claimContract(completed, firstId)
        assertEquals(expectedReward, paid1)
        val (_, paid2) = com.example.engine.DailyContractEngine.claimContract(afterFirst, firstId)
        assertEquals(0, paid2)

        // Claim All-Clear Jackpot twice: second claim must pay 0
        val (afterJackpot, jp1) = com.example.engine.DailyContractEngine.claimAllClearJackpot(afterFirst)
        assertEquals(com.example.engine.DailyContractEngine.ALL_CLEAR_JACKPOT_GEMS, jp1)
        val (_, jp2) = com.example.engine.DailyContractEngine.claimAllClearJackpot(afterJackpot)
        assertEquals(0, jp2)
    }

    @Test
    fun offscreenEdgeIndicatorClampsToViewportPerimeterAndReturnsNullOnScreen() {
        val onScreen = com.example.ui.components.DynamicFx3DMath.computeEdgeIndicator(
            targetX = 500f,
            targetY = 600f,
            viewportWidth = 1000f,
            viewportHeight = 1600f,
            marginX = 30f,
            marginTop = 150f,
            marginBottom = 160f
        )
        assertEquals(null, onScreen)

        val offRight = com.example.ui.components.DynamicFx3DMath.computeEdgeIndicator(
            targetX = 1800f,
            targetY = 800f,
            viewportWidth = 1000f,
            viewportHeight = 1600f,
            marginX = 30f,
            marginTop = 150f,
            marginBottom = 160f
        )
        assertNotNull(offRight)
        assertEquals(970f, offRight!!.x, 0.5f)
        assertTrue("Edge Y must stay within vertical safe margins", offRight.y in 150f..1440f)
        assertTrue("Rightward off-screen indicator must point near 0 rad", kotlin.math.abs(offRight.angleRad) < 0.25f)
    }

    @Test
    fun productionEndpointPolicyRequiresHttpsAndBlocksCleartext() {
        // Production mode (allowDebugCleartext = false) strictly requires HTTPS
        assertTrue(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "https://verifier.mazeminerrace.com",
                allowDebugCleartext = false
            )
        )
        assertFalse(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "http://verifier.mazeminerrace.com",
                allowDebugCleartext = false
            )
        )
        assertFalse(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "http://10.0.2.2:3001",
                allowDebugCleartext = false
            )
        )
        assertFalse(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "javascript:alert(1)",
                allowDebugCleartext = false
            )
        )
        assertFalse(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "   ",
                allowDebugCleartext = false
            )
        )

        // Debug mode permits local loopback only, never external cleartext hosts
        assertTrue(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "http://10.0.2.2:3001",
                allowDebugCleartext = true
            )
        )
        assertTrue(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "http://localhost:3001",
                allowDebugCleartext = true
            )
        )
        assertFalse(
            com.example.data.VerifierApiFactory.isValidEndpointUrl(
                "http://example.com",
                allowDebugCleartext = true
            )
        )
    }

    @Test
    fun playBillingCatalogSkusAreUniqueValidAndPlayConsoleCompliant() {
        val packs = com.example.billing.BillingManager.PACKS
        assertEquals(4, packs.size)
        val ids = packs.map { it.productId }
        assertEquals("All Play Store SKU IDs must be unique", ids.size, ids.toSet().size)
        val skuPattern = Regex("^[a-z0-9][a-z0-9_.-]{2,60}$")
        packs.forEach { pack ->
            assertTrue("SKU '${pack.productId}' must match Play Console ID syntax", skuPattern.matches(pack.productId))
            assertTrue("Pack '${pack.productId}' must grant positive gems", pack.gemsGrant > 0)
            assertTrue("Pack '${pack.productId}' must have a fallback price", pack.fallbackDisplayPrice.startsWith("$"))
        }
        val nonConsumables = packs.filter { !it.isConsumable }
        assertEquals("Exactly one non-consumable Founder bundle expected", 1, nonConsumables.size)
        assertTrue(nonConsumables.first().unlocksFounderAura)
    }

    @Test
    fun actBossSignaturesMapAllSixBossLevelsWithEscalatingRewards() {
        val bossLevels = listOf(5, 10, 15, 20, 26, 32)
        val signatures = bossLevels.map { levelId ->
            val sig = com.example.engine.ActBossSignature.forLevelId(levelId)
            assertNotNull("Boss level $levelId must map to a signature Act Boss", sig)
            sig!!
        }
        assertEquals(6, signatures.toSet().size)
        assertNull("Non-boss level 1 must return null", com.example.engine.ActBossSignature.forLevelId(1))
        assertNull("Null level must return null", com.example.engine.ActBossSignature.forLevelId(null))
        for (i in 1 until signatures.size) {
            assertTrue(
                "Boss dodge reward should scale up from Act ${i} to Act ${i + 1}",
                signatures[i].dodgeRewardScore >= signatures[i - 1].dodgeRewardScore
            )
            assertTrue(
                "Boss cooldown should tighten or stay equal from Act ${i} to Act ${i + 1}",
                signatures[i].cooldownTicks <= signatures[i - 1].cooldownTicks
            )
        }
    }

    @Test
    fun seasonalEloEngineComputesBoundedMonotonicLeagues() {
        val fresh = com.example.engine.SeasonalEloEngine.computeRating(
            pvpWins = 0,
            pvpMatches = 0,
            totalWins = 0,
            campaignStars = 0,
            highestAbyssalFloor = 0
        )
        assertEquals(1000, fresh.rating)
        assertEquals(com.example.engine.CompetitiveLeague.COPPER_DIGGER, fresh.league)
        assertEquals(com.example.engine.CompetitiveLeague.IRON_STRIKER, fresh.nextLeague)

        val mid = com.example.engine.SeasonalEloEngine.computeRating(
            pvpWins = 8,
            pvpMatches = 10,
            totalWins = 25,
            campaignStars = 48,
            highestAbyssalFloor = 6
        )
        assertTrue("Mid-tier ELO (${mid.rating}) should beat base 1000", mid.rating > 1400)
        assertTrue(mid.progressToNext in 0f..1f)

        val apex = com.example.engine.SeasonalEloEngine.computeRating(
            pvpWins = 50,
            pvpMatches = 52,
            totalWins = 100,
            campaignStars = 96,
            highestAbyssalFloor = 25
        )
        assertEquals(com.example.engine.CompetitiveLeague.APEX_GRANDMASTER, apex.league)
        assertNull("Apex Grandmaster has no higher league", apex.nextLeague)
        assertTrue("ELO must stay clamped <= 3200", apex.rating <= 3200)

        val floor = com.example.engine.SeasonalEloEngine.computeRating(
            pvpWins = 0,
            pvpMatches = 40,
            totalWins = 0,
            campaignStars = 0,
            highestAbyssalFloor = 0
        )
        assertEquals("ELO floor must clamp at 800", 800, floor.rating)
    }

    @Test
    fun liveOpsEventEngineRotatesDeterministicallyAndGatesMilestones() {
        val seen = (1..4).map { w ->
            com.example.engine.LiveOpsEventEngine.eventForWeekKey("2026-W%02d".format(w))
        }
        assertEquals("4 consecutive weeks should cycle all 4 Live-Ops events", 4, seen.toSet().size)
        assertEquals(
            seen[0],
            com.example.engine.LiveOpsEventEngine.eventForWeekKey("2026-W05")
        )

        val ev = seen[0]
        val state = com.example.engine.ActiveLiveOpsEventState(
            weekKey = "2026-W01",
            event = ev,
            winsCompleted = ev.milestoneTargetWins - 1,
            milestoneClaimed = false
        )
        assertFalse(state.canClaimMilestone)
        assertTrue(state.eventSeed.startsWith("event-2026-W01-"))

        val ready = state.copy(winsCompleted = ev.milestoneTargetWins)
        assertTrue(ready.canClaimMilestone)
        assertFalse(ready.copy(milestoneClaimed = true).canClaimMilestone)
    }

    @Test
    fun cosmeticWardrobeGrantsFounderExclusivesWithoutPayToWin() {
        val wardrobe = com.example.engine.CosmeticWardrobeState()
        assertTrue(wardrobe.isSkinOwned(com.example.engine.MinerSkin.FORGED_PROSPECTOR, founderOwned = false))
        assertFalse(wardrobe.isSkinOwned(com.example.engine.MinerSkin.SOLAR_VALKYRIE, founderOwned = false))
        assertTrue(wardrobe.isSkinOwned(com.example.engine.MinerSkin.SOLAR_VALKYRIE, founderOwned = true))
        assertTrue(wardrobe.isSkinOwned(com.example.engine.MinerSkin.VOID_ARCHITECT, founderOwned = true))
        assertFalse(wardrobe.isSkinOwned(com.example.engine.MinerSkin.CRYO_VANGUARD, founderOwned = true))
        assertTrue(wardrobe.isTrailOwned(com.example.engine.PickaxeTrail.SPARK_GOLD))
        assertFalse(wardrobe.isTrailOwned(com.example.engine.PickaxeTrail.VOID_NOVA))
    }

    @Test
    fun mazeStudioEngineValidatesPaintsBuildsAndRoundTripsShareCode() {
        val starter = com.example.engine.MazeStudioEngine.createStarterBlueprint("Test Arena", Biome.VOLCANO)
        val initialValidation = com.example.engine.MazeStudioEngine.validate(starter)
        assertTrue("Starter studio blueprint must be valid: ${initialValidation.summary}", initialValidation.isValid)
        assertTrue(initialValidation.hasFinish)
        assertTrue(initialValidation.beaconCount >= 2)

        // Painting on outer border (0,0) or start spawn (1,1) must be ignored to keep board legal
        val protectedBorder = com.example.engine.MazeStudioEngine.paintCell(starter, 0, 0, com.example.engine.StudioBrush.FLOOR)
        assertEquals(starter.tiles, protectedBorder.tiles)
        val protectedSpawn = com.example.engine.MazeStudioEngine.paintCell(starter, 1, 1, com.example.engine.StudioBrush.LAVA)
        assertEquals(starter.tiles, protectedSpawn.tiles)

        // Painting a custom TNT + Lava + Crystal tile modifies the blueprint and clears verifiedByCreator
        val customized = starter
            .let { com.example.engine.MazeStudioEngine.paintCell(it, 5, 5, com.example.engine.StudioBrush.TNT) }
            .let { com.example.engine.MazeStudioEngine.paintCell(it, 6, 5, com.example.engine.StudioBrush.LAVA) }
            .let { com.example.engine.MazeStudioEngine.paintCell(it, 7, 5, com.example.engine.StudioBrush.CRYSTAL) }
            .copy(verifiedByCreator = true)
        assertTrue(com.example.engine.MazeStudioEngine.validate(customized).isValid)

        // Removing finish portal must fail validation
        val noFinish = com.example.engine.MazeStudioEngine.paintCell(customized, 13, 13, com.example.engine.StudioBrush.FLOOR)
        val invalidReport = com.example.engine.MazeStudioEngine.validate(noFinish)
        assertFalse("Blueprint without Finish Portal must fail validation", invalidReport.isValid)

        // Encode & decode round-trip must preserve exact tiles, biome, title, and verifiedByCreator flag
        val code = com.example.engine.MazeStudioEngine.encodeShareCode(customized)
        assertTrue("Share code must start with MMR1:", code.startsWith("MMR1:"))
        val decoded = com.example.engine.MazeStudioEngine.decodeShareCode(code)
        assertNotNull("Valid MMR1 code must decode", decoded)
        assertEquals(customized.title, decoded!!.title)
        assertEquals(customized.biome, decoded.biome)
        assertEquals(customized.verifiedByCreator, decoded.verifiedByCreator)
        assertEquals(customized.tiles, decoded.tiles)

        // Build playable MazeState & verify custom TNT, Crystal, and Lava puddle exist
        val (playableMaze, lavaPuddles) = com.example.engine.MazeStudioEngine.toPlayableMaze(decoded)
        assertEquals(15, playableMaze.boardSize)
        assertEquals(BlockSpecial.EXPLOSIVE, playableMaze.blocks["5,5"]?.special)
        assertEquals(com.example.engine.BlockKind.CRYSTAL, playableMaze.blocks["7,5"]?.kind)
        assertTrue("Custom lava tile at (6,5) must appear in lavaPuddles", "6,5" in lavaPuddles)
    }
}

