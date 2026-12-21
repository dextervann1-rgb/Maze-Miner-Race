package com.example.engine

import java.util.PriorityQueue
import kotlin.math.abs

/**
 * Deterministic Weighted A* Tactical Pathfinding & Rival AI Brain.
 *
 * Upgrades Rival intelligence & Player Smart-Sonar from unweighted BFS to cost-aware
 * subterranean route planning:
 *  - Exact Traveling-Salesman (TSP) permutation ordering for multi-beacon circuits (<= 5 beacons)
 *  - Integer-packed Weighted A* balancing corridor speed, destructible wall HP, TNT chain value,
 *    sand drifts, and hazard avoidance
 *  - Distinct 4-personality Rival tactical decision profiles (VEX, GOLDIE, MOSS, RUBBLE)
 *    with Golden Rift racing, TNT chain detonations, beacon interception, and live intent telemetry
 */
data class PathingProfile(
    val wallHpCost: Int = 22,
    val maxMineHp: Int = 3,
    val prefersTnt: Boolean = true,
    val avoidHazards: Boolean = true,
    val allowMine: Boolean = true,
    val hasKey: Boolean = false
)

data class WeightedPathResult(
    val steps: List<GridPos>,
    val totalCost: Int,
    val breachedWalls: Int
)

sealed interface RivalDecision {
    val intentLabel: String
    val targetPos: GridPos?

    data class MoveStep(
        val to: GridPos,
        override val intentLabel: String,
        override val targetPos: GridPos? = to
    ) : RivalDecision

    data class BurstStep(
        val intermediate: GridPos,
        val to: GridPos,
        override val intentLabel: String,
        override val targetPos: GridPos? = to
    ) : RivalDecision

    data class MineWall(
        val target: GridPos,
        val power: Int = 1,
        override val intentLabel: String,
        override val targetPos: GridPos? = target
    ) : RivalDecision

    data class DetonateTnt(
        val target: GridPos,
        override val intentLabel: String,
        override val targetPos: GridPos? = target
    ) : RivalDecision

    data class ScanWait(
        override val intentLabel: String = "SCANNING",
        override val targetPos: GridPos? = null
    ) : RivalDecision
}

data class SmartSonarResult(
    val path: List<GridPos>,
    val usesShortcut: Boolean,
    val tilesSaved: Int
)

object TacticalAiEngine {

    private const val COST_OPEN = 10
    private const val COST_SAND = 18
    private const val COST_HAZARD = 34
    private const val IMPASSABLE = -1

    private val DIRS = arrayOf(
        1 to 0,
        -1 to 0,
        0 to 1,
        0 to -1
    )

    /**
     * Exact optimal visiting order for uncaptured Relay Beacons ending at [finishPos].
     * Uses exact permutation search for up to 5 beacons (max 120 permutations -> microseconds)
     * and falls back to nearest-neighbor for larger sets.
     */
    fun findOptimalBeaconOrder(
        from: GridPos,
        uncapturedBeacons: List<GridPos>,
        finishPos: GridPos
    ): List<GridPos> {
        if (uncapturedBeacons.size <= 1) return uncapturedBeacons
        if (uncapturedBeacons.size > 5) {
            val remaining = uncapturedBeacons.toMutableList()
            val ordered = ArrayList<GridPos>(remaining.size)
            var cur = from
            while (remaining.isNotEmpty()) {
                val next = remaining.minBy { abs(it.x - cur.x) + abs(it.y - cur.y) }
                ordered.add(next)
                remaining.remove(next)
                cur = next
            }
            return ordered
        }

        val items = uncapturedBeacons.toTypedArray()
        val used = BooleanArray(items.size)
        val current = ArrayList<GridPos>(items.size)
        var bestCost = Int.MAX_VALUE
        var bestOrder: List<GridPos> = uncapturedBeacons

        fun dfs(prev: GridPos, accCost: Int, depth: Int) {
            if (accCost >= bestCost) return
            if (depth == items.size) {
                val total = accCost + abs(finishPos.x - prev.x) + abs(finishPos.y - prev.y)
                if (total < bestCost) {
                    bestCost = total
                    bestOrder = current.toList()
                }
                return
            }
            for (i in items.indices) {
                if (!used[i]) {
                    used[i] = true
                    val next = items[i]
                    current.add(next)
                    dfs(next, accCost + abs(next.x - prev.x) + abs(next.y - prev.y), depth + 1)
                    current.removeAt(current.lastIndex)
                    used[i] = false
                }
            }
        }

        dfs(from, 0, 0)
        return bestOrder
    }

    /**
     * Deterministic Weighted A* pathfinder over packed integer coordinates.
     * Prices open corridors vs. wall breaches (with TNT bonus discount), sand drifts, and hazards.
     */
    fun weightedAStarPath(
        blocks: Map<String, BlockState>,
        sx: Int,
        sy: Int,
        tx: Int,
        ty: Int,
        boardSize: Int,
        profile: PathingProfile = PathingProfile(),
        lavaPuddles: Set<String> = emptySet(),
        traps: Set<String> = emptySet(),
        sandDrifts: Set<String> = emptySet()
    ): WeightedPathResult? {
        if (sx !in 0 until boardSize || sy !in 0 until boardSize) return null
        if (tx !in 0 until boardSize || ty !in 0 until boardSize) return null
        if (sx == tx && sy == ty) return WeightedPathResult(emptyList(), 0, 0)

        val totalCells = boardSize * boardSize
        val cellCosts = IntArray(totalCells) { COST_OPEN }
        val isWallCell = BooleanArray(totalCells)

        // Precompute flat integer cost table once so the A* inner loop does zero string allocations
        for (i in 0 until boardSize) {
            // Outer perimeter border is always solid impassable bedrock
            cellCosts[i] = IMPASSABLE
            cellCosts[(boardSize - 1) * boardSize + i] = IMPASSABLE
            cellCosts[i * boardSize] = IMPASSABLE
            cellCosts[i * boardSize + (boardSize - 1)] = IMPASSABLE
        }

        for ((key, block) in blocks) {
            val comma = key.indexOf(',')
            if (comma <= 0) continue
            val bx = key.substring(0, comma).toIntOrNull() ?: continue
            val by = key.substring(comma + 1).toIntOrNull() ?: continue
            if (bx !in 1 until boardSize - 1 || by !in 1 until boardSize - 1) continue
            val idx = by * boardSize + bx
            isWallCell[idx] = true
            val isTarget = (bx == tx && by == ty)
            if (!profile.allowMine && !isTarget) {
                cellCosts[idx] = IMPASSABLE
                continue
            }
            if (block.special == BlockSpecial.LOCKED && !profile.hasKey) {
                cellCosts[idx] = IMPASSABLE
                continue
            }
            if (block.hp > profile.maxMineHp && !isTarget) {
                cellCosts[idx] = IMPASSABLE
                continue
            }
            var cost = COST_OPEN + (block.hp.coerceAtLeast(1) * profile.wallHpCost)
            if (block.special == BlockSpecial.EXPLOSIVE && profile.prefersTnt) {
                // TNT blasts clear 4 neighbors too — strongly incentivize detonating it!
                cost = (cost * 55) / 100
            } else if (block.special == BlockSpecial.LAVA && profile.avoidHazards) {
                cost += 24
            } else if (block.special == BlockSpecial.ICE) {
                // Ice blocks grant +5s time bonus when broken
                cost = (cost * 82) / 100
            }
            cellCosts[idx] = cost.coerceAtLeast(COST_OPEN + 2)
        }

        for (k in sandDrifts) {
            val idx = parsePackedIndex(k, boardSize) ?: continue
            if (!isWallCell[idx] && cellCosts[idx] != IMPASSABLE) {
                cellCosts[idx] = COST_SAND
            }
        }
        if (profile.avoidHazards) {
            for (k in lavaPuddles) {
                val idx = parsePackedIndex(k, boardSize) ?: continue
                if (!isWallCell[idx] && cellCosts[idx] != IMPASSABLE) {
                    cellCosts[idx] = COST_HAZARD
                }
            }
            for (k in traps) {
                val idx = parsePackedIndex(k, boardSize) ?: continue
                if (!isWallCell[idx] && cellCosts[idx] != IMPASSABLE) {
                    cellCosts[idx] = COST_HAZARD
                }
            }
        }

        val startIdx = sy * boardSize + sx
        val goalIdx = ty * boardSize + tx
        val gScore = IntArray(totalCells) { Int.MAX_VALUE }
        val cameFrom = IntArray(totalCells) { -1 }
        val closed = BooleanArray(totalCells)

        // Packed Long in PriorityQueue: upper 32 bits = fScore, lower 32 bits = cellIndex
        val openSet = PriorityQueue<Long>()
        gScore[startIdx] = 0
        val startH = (abs(tx - sx) + abs(ty - sy)) * COST_OPEN
        openSet.add((startH.toLong() shl 32) or (startIdx.toLong() and 0xFFFFFFFFL))

        while (openSet.isNotEmpty()) {
            val packed = openSet.poll() ?: break
            val curIdx = (packed and 0xFFFFFFFFL).toInt()
            if (closed[curIdx]) continue
            if (curIdx == goalIdx) {
                val rev = ArrayList<GridPos>()
                var node = goalIdx
                var breaches = 0
                while (node != startIdx && node != -1) {
                    if (isWallCell[node]) breaches++
                    rev.add(GridPos(node % boardSize, node / boardSize))
                    node = cameFrom[node]
                }
                rev.reverse()
                return WeightedPathResult(
                    steps = rev,
                    totalCost = gScore[goalIdx],
                    breachedWalls = breaches
                )
            }
            closed[curIdx] = true
            val cx = curIdx % boardSize
            val cy = curIdx / boardSize
            val curG = gScore[curIdx]

            for ((dx, dy) in DIRS) {
                val nx = cx + dx
                val ny = cy + dy
                if (nx !in 0 until boardSize || ny !in 0 until boardSize) continue
                val nIdx = ny * boardSize + nx
                if (closed[nIdx]) continue
                val stepCost = cellCosts[nIdx]
                if (stepCost == IMPASSABLE) continue

                val tentativeG = curG + stepCost
                if (tentativeG < gScore[nIdx]) {
                    cameFrom[nIdx] = curIdx
                    gScore[nIdx] = tentativeG
                    val h = (abs(tx - nx) + abs(ty - ny)) * COST_OPEN
                    val f = tentativeG + h
                    openSet.add((f.toLong() shl 32) or (nIdx.toLong() and 0xFFFFFFFFL))
                }
            }
        }
        return null
    }

    /**
     * Player Smart-Sonar Pathfinder: compares open-corridor route vs. Weighted A* wall-breaching
     * shortcut route. If carving 1-2 soft walls saves >= 4 tiles, highlights the true shortcut!
     */
    fun computeSmartSonarRoute(
        blocks: Map<String, BlockState>,
        playerPos: GridPos,
        objective: GridPos,
        boardSize: Int,
        hasKey: Boolean,
        isPractice: Boolean,
        lavaPuddles: Set<String> = emptySet(),
        traps: Set<String> = emptySet(),
        sandDrifts: Set<String> = emptySet()
    ): SmartSonarResult {
        val openPath = weightedAStarPath(
            blocks = blocks,
            sx = playerPos.x,
            sy = playerPos.y,
            tx = objective.x,
            ty = objective.y,
            boardSize = boardSize,
            profile = PathingProfile(
                allowMine = false,
                avoidHazards = false,
                hasKey = hasKey
            )
        )?.steps
        if (!isPractice) {
            val fallback = openPath ?: MazeGenerator.bfsPath(
                blocks = blocks,
                sx = playerPos.x,
                sy = playerPos.y,
                tx = objective.x,
                ty = objective.y,
                allowMine = true,
                boardSize = boardSize
            ) ?: emptyList()
            return SmartSonarResult(path = fallback, usesShortcut = false, tilesSaved = 0)
        }

        val smartAStar = weightedAStarPath(
            blocks = blocks,
            sx = playerPos.x,
            sy = playerPos.y,
            tx = objective.x,
            ty = objective.y,
            boardSize = boardSize,
            profile = PathingProfile(
                wallHpCost = 18,
                maxMineHp = 3,
                prefersTnt = true,
                avoidHazards = true,
                allowMine = true,
                hasKey = hasKey
            ),
            lavaPuddles = lavaPuddles,
            traps = traps,
            sandDrifts = sandDrifts
        )

        if (smartAStar != null && openPath != null) {
            val saved = openPath.size - smartAStar.steps.size
            if (smartAStar.breachedWalls > 0 && saved >= 4) {
                return SmartSonarResult(
                    path = smartAStar.steps,
                    usesShortcut = true,
                    tilesSaved = saved
                )
            }
        }
        val chosen = openPath ?: smartAStar?.steps ?: emptyList()
        return SmartSonarResult(
            path = chosen,
            usesShortcut = openPath == null && (smartAStar?.breachedWalls ?: 0) > 0,
            tilesSaved = 0
        )
    }

    /**
     * Core Rival AI Tactical Decision Engine.
     * Evaluates optimal TSP beacon routes, Golden Rift racing, player interception,
     * TNT detonation opportunities, corridor sprints, and shortcut breaching.
     */
    fun decideRivalAction(
        personality: RivalPersonality,
        rivalPos: GridPos,
        playerPos: GridPos,
        finishPos: GridPos,
        remainingRivalBeacons: List<GridPos>,
        remainingPlayerBeacons: List<GridPos>,
        blocks: Map<String, BlockState>,
        gems: Set<String>,
        activeGoldenRift: GoldenRiftEvent?,
        lavaPuddles: Set<String>,
        traps: Set<String>,
        sandDrifts: Set<String>,
        boardSize: Int,
        isPractice: Boolean,
        overclockTier: Int,
        rng: () -> Double
    ): RivalDecision {
        // Compute remaining circuit spans using exact optimal beacon ordering
        val optimalRivalOrder = findOptimalBeaconOrder(rivalPos, remainingRivalBeacons, finishPos)
        val optimalPlayerOrder = findOptimalBeaconOrder(playerPos, remainingPlayerBeacons, finishPos)
        val rivalRemDist = orderedCircuitDistance(rivalPos, optimalRivalOrder, finishPos)
        val playerRemDist = orderedCircuitDistance(playerPos, optimalPlayerOrder, finishPos)

        val rivalTrailing = isPractice && rivalRemDist > playerRemDist + 4
        val rivalWayAhead = isPractice && playerRemDist > rivalRemDist + 12 && overclockTier == 0

        // Competitive rubber-banding grace only on non-Overclock runs when Rival is far ahead
        if (rivalWayAhead && rng() < 0.18) {
            return RivalDecision.ScanWait("HOLDING LEAD")
        }

        // 1. Tactical Target Selection
        var target: GridPos = optimalRivalOrder.firstOrNull() ?: finishPos
        var tacticalIntent = if (optimalRivalOrder.isNotEmpty()) "BEACON RUSH" else "PORTAL DASH"

        // High-priority Golden Rift interception!
        if (isPractice && activeGoldenRift != null) {
            val rivalToRift = abs(activeGoldenRift.pos.x - rivalPos.x) + abs(activeGoldenRift.pos.y - rivalPos.y)
            val playerToRift = abs(activeGoldenRift.pos.x - playerPos.x) + abs(activeGoldenRift.pos.y - playerPos.y)
            val riftThreshold = when (personality) {
                RivalPersonality.GOLDIE -> 12
                RivalPersonality.VEX -> 9
                RivalPersonality.RUBBLE -> 8
                RivalPersonality.MOSS -> 6
            } + overclockTier * 2
            if (rivalToRift <= riftThreshold && (rivalToRift <= playerToRift + 2 || personality == RivalPersonality.GOLDIE)) {
                target = activeGoldenRift.pos
                tacticalIntent = "RIFT HUNT"
            }
        }

        // MOSS & Overclocked Rivals actively try to intercept the player's next beacon if competitive
        if (isPractice && tacticalIntent == "BEACON RUSH" && optimalPlayerOrder.isNotEmpty()) {
            val playerNextBeacon = optimalPlayerOrder.first()
            if (playerNextBeacon in remainingRivalBeacons && playerNextBeacon != target) {
                val distToPlayerBeacon = abs(playerNextBeacon.x - rivalPos.x) + abs(playerNextBeacon.y - rivalPos.y)
                val distToOwnBeacon = abs(target.x - rivalPos.x) + abs(target.y - rivalPos.y)
                val interceptAllowance = if (personality == RivalPersonality.MOSS) 4 else if (overclockTier >= 1) 3 else 0
                if (interceptAllowance > 0 && distToPlayerBeacon <= distToOwnBeacon + interceptAllowance) {
                    target = playerNextBeacon
                    tacticalIntent = "INTERCEPT"
                }
            }
        }

        // GOLDIE opportunistic nearby Gem snipe when not trailing
        if (personality == RivalPersonality.GOLDIE && tacticalIntent != "RIFT HUNT" && !rivalTrailing && gems.isNotEmpty()) {
            var bestGem: GridPos? = null
            var bestDist = Int.MAX_VALUE
            for (gKey in gems) {
                val idx = parsePackedIndex(gKey, boardSize) ?: continue
                val gx = idx % boardSize
                val gy = idx / boardSize
                val d = abs(gx - rivalPos.x) + abs(gy - rivalPos.y)
                if (d < bestDist) {
                    bestDist = d
                    bestGem = GridPos(gx, gy)
                }
            }
            if (bestGem != null && bestDist <= 5) {
                target = bestGem
                tacticalIntent = "GEM SNIPE"
            }
        }

        // 2. Personality-Tuned Weighted A* Profile
        val profile = when (personality) {
            RivalPersonality.VEX -> PathingProfile(
                wallHpCost = if (overclockTier > 0 || rivalTrailing) 12 else 15,
                maxMineHp = if (overclockTier >= 2) 4 else 3,
                prefersTnt = true,
                avoidHazards = false,
                allowMine = isPractice
            )
            RivalPersonality.GOLDIE -> PathingProfile(
                wallHpCost = if (rivalTrailing) 22 else 34,
                maxMineHp = 2,
                prefersTnt = false,
                avoidHazards = true,
                allowMine = isPractice
            )
            RivalPersonality.MOSS -> PathingProfile(
                wallHpCost = if (rivalTrailing || overclockTier > 0) 18 else 24,
                maxMineHp = 3,
                prefersTnt = true,
                avoidHazards = true,
                allowMine = isPractice
            )
            RivalPersonality.RUBBLE -> PathingProfile(
                wallHpCost = if (rivalTrailing) 15 else 20,
                maxMineHp = 3,
                prefersTnt = true,
                avoidHazards = true,
                allowMine = isPractice
            )
        }

        val route = weightedAStarPath(
            blocks = blocks,
            sx = rivalPos.x,
            sy = rivalPos.y,
            tx = target.x,
            ty = target.y,
            boardSize = boardSize,
            profile = profile,
            lavaPuddles = lavaPuddles,
            traps = traps,
            sandDrifts = sandDrifts
        ) ?: weightedAStarPath(
            blocks = blocks,
            sx = rivalPos.x,
            sy = rivalPos.y,
            tx = target.x,
            ty = target.y,
            boardSize = boardSize,
            profile = PathingProfile(wallHpCost = 18, maxMineHp = 4, allowMine = true)
        ) ?: return RivalDecision.ScanWait("REROUTING")

        if (route.steps.isEmpty()) return RivalDecision.ScanWait("ARRIVED")

        // 3. RUBBLE opportunistic tactical flanking feint (only when ahead & non-Overclock)
        if (isPractice && personality == RivalPersonality.RUBBLE && !rivalTrailing && overclockTier == 0 && rng() < 0.08) {
            val openNeighbors = DIRS.mapNotNull { (dx, dy) ->
                val nx = rivalPos.x + dx
                val ny = rivalPos.y + dy
                if (nx in 1 until boardSize - 1 && ny in 1 until boardSize - 1 && !blocks.containsKey("$nx,$ny")) {
                    GridPos(nx, ny)
                } else null
            }
            if (openNeighbors.isNotEmpty()) {
                val feint = openNeighbors[(rng() * openNeighbors.size).toInt().coerceIn(0, openNeighbors.lastIndex)]
                return RivalDecision.MoveStep(feint, "FLANKING")
            }
        }

        val firstStep = route.steps[0]
        val firstBlock = blocks[firstStep.key]

        // 4. Execute Mining / TNT Detonation if next A* optimal step is a destructible wall
        if (firstBlock != null) {
            val strikePower = if (personality == RivalPersonality.VEX && (overclockTier >= 1 || rivalTrailing)) 2 else 1
            return if (firstBlock.special == BlockSpecial.EXPLOSIVE && firstBlock.hp <= strikePower) {
                RivalDecision.DetonateTnt(firstStep, "TNT BLAST", targetPos = firstStep)
            } else {
                RivalDecision.MineWall(
                    target = firstStep,
                    power = strikePower,
                    intentLabel = if (tacticalIntent == "RIFT HUNT") "RIFT BREACH" else "BREACHING",
                    targetPos = firstStep
                )
            }
        }

        // 5. High-Speed Corridor Burst (2-tile dash) for GOLDIE, trailing pursuits, or Overclock tiers!
        val burstChance = when {
            personality == RivalPersonality.GOLDIE -> 0.50 + overclockTier * 0.12
            overclockTier >= 2 -> 0.42
            rivalTrailing || overclockTier == 1 -> 0.30
            else -> 0.0
        }.coerceAtMost(0.85)

        val beaconKeys = remainingRivalBeacons.map { it.key }.toSet()
        val canBurst = isPractice &&
            burstChance > 0.0 &&
            route.steps.size >= 2 &&
            !blocks.containsKey(route.steps[1].key) &&
            firstStep != finishPos &&
            firstStep.key !in beaconKeys &&
            (activeGoldenRift == null || firstStep != activeGoldenRift.pos) &&
            rng() < burstChance

        return if (canBurst) {
            RivalDecision.BurstStep(
                intermediate = firstStep,
                to = route.steps[1],
                intentLabel = if (tacticalIntent == "RIFT HUNT") "RIFT SPRINT" else "SPRINTING",
                targetPos = target
            )
        } else {
            RivalDecision.MoveStep(firstStep, tacticalIntent, targetPos = target)
        }
    }

    private fun orderedCircuitDistance(start: GridPos, orderedBeacons: List<GridPos>, finishPos: GridPos): Int {
        var total = 0
        var cur = start
        for (b in orderedBeacons) {
            total += abs(b.x - cur.x) + abs(b.y - cur.y)
            cur = b
        }
        total += abs(finishPos.x - cur.x) + abs(finishPos.y - cur.y)
        return total
    }

    private fun parsePackedIndex(key: String, boardSize: Int): Int? {
        val comma = key.indexOf(',')
        if (comma <= 0) return null
        val x = key.substring(0, comma).toIntOrNull() ?: return null
        val y = key.substring(comma + 1).toIntOrNull() ?: return null
        if (x !in 0 until boardSize || y !in 0 until boardSize) return null
        return y * boardSize + x
    }
}
