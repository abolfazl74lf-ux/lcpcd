package com.example.ui.wellness.labflow

import java.util.LinkedList
import java.util.Queue
import java.util.Random

object LabFlowEngine {

    val MOLECULE_OF_THE_DAY_CATALOG = listOf(
        MoleculeTrivia(
            name = "Caffeine (1,3,7-Trimethylxanthine)",
            formula = "C₈H₁₀N₄O₂",
            molarMass = "194.19 g/mol",
            category = "Purine Alkaloid",
            trivia = "First isolated from green coffee beans by German chemist Friedlieb Ferdinand Runge in 1819 upon suggestion from Johann Wolfgang von Goethe.",
            practicalUse = "CNS stimulant, adenosine receptor antagonist, and staple wet-lab researcher fuel."
        ),
        MoleculeTrivia(
            name = "Aspirin (Acetylsalicylic Acid)",
            formula = "C₉H₈O₄",
            molarMass = "180.16 g/mol",
            category = "Analgesic / NSAID",
            trivia = "Synthesized in 1897 by Felix Hoffmann at Bayer via esterification of salicylic acid with acetic anhydride to reduce gastric irritation.",
            practicalUse = "Irreversible cyclooxygenase (COX-1/2) inhibitor used for analgesia and cardioprotection."
        ),
        MoleculeTrivia(
            name = "Vanillin (4-Hydroxy-3-methoxybenzaldehyde)",
            formula = "C₈H₈O₃",
            molarMass = "152.15 g/mol",
            category = "Phenolic Aldehyde",
            trivia = "First synthesized from coniferin by Ferdinand Tiemann and Wilhelm Haarmann in 1874, founding the synthetic flavor industry.",
            practicalUse = "Primary flavor constituent of vanilla beans and common TLC stain for detecting alcohols and carbonyls."
        ),
        MoleculeTrivia(
            name = "Artemisinin",
            formula = "C₁₅H₂₂O₅",
            molarMass = "282.33 g/mol",
            category = "Sesquiterpene Lactone",
            trivia = "Extracted at low temperatures by Nobel laureate Tu Youyou from Artemisia annua, preserving its heat-sensitive endoperoxide bridge.",
            practicalUse = "Front-line antimalarial medicine generating cytotoxic radical species inside Plasmodium parasites."
        ),
        MoleculeTrivia(
            name = "Indigo Dye",
            formula = "C₁₆H₁₀N₂O₂",
            molarMass = "262.26 g/mol",
            category = "Bis-indole Chromophore",
            trivia = "Adolf von Baeyer determined its chemical structure in 1883, winning the 1905 Nobel Prize for synthetic dye chemistry.",
            practicalUse = "Vat dye renowned worldwide for denim coloring, undergoing reversible reduction to water-soluble leuco-indigo."
        ),
        MoleculeTrivia(
            name = "Dopamine",
            formula = "C₈H₁₁NO₂",
            molarMass = "153.18 g/mol",
            category = "Catecholamine Neurotransmitter",
            trivia = "First synthesized by George Barger and James Ewens in 1910; identified as a distinct neurotransmitter by Arvid Carlsson in 1957.",
            practicalUse = "Regulates reward, motor control, motivation, and the satisfaction of solving lab apparatus puzzles!"
        ),
        MoleculeTrivia(
            name = "Benzene",
            formula = "C₆H₆",
            molarMass = "78.11 g/mol",
            category = "Aromatic Hydrocarbon",
            trivia = "Isolated by Michael Faraday in 1825; August Kekulé famously envisioned its cyclic alternating ring structure in an Ouroboros daydream.",
            practicalUse = "Fundamental precursor in organic synthesis and the quintessential archetype of planar aromaticity."
        )
    )

    fun getMoleculeForDate(dateString: String): MoleculeTrivia {
        val hash = kotlin.math.abs(dateString.hashCode())
        return MOLECULE_OF_THE_DAY_CATALOG[hash % MOLECULE_OF_THE_DAY_CATALOG.size]
    }

    /**
     * Traversal state representation with physical phase and direction tracking
     */
    data class TraversalBranch(
        val row: Int,
        val col: Int,
        val inboundDir: Direction?, // from which direction fluid enters this tile
        val phase: String, // "homogeneous", "organic", "aqueous", "vapor"
        val physicalPhase: PhysicalPhase,
        val path: List<Pair<Int, Int>>
    )

    /**
     * Simulates fluid traversal from SOURCE_FLASK / FLASK_HEATED through the grid
     * enforcing realistic fluid dynamics, phase buoyancy, gravity, and multiple branching solutions.
     */
    fun validateAndTraceFlow(
        grid: List<List<GridTile>>,
        rows: Int,
        cols: Int,
        level: PuzzleLevel? = null,
        rotations: Int = 0,
        elapsedSeconds: Int = 0
    ): FlowResult {
        // 1. Locate heating source flask (SOURCE_FLASK or FLASK_HEATED)
        var sourcePos: Pair<Int, Int>? = null
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val t = grid[r][c].type
                if (t == TileType.SOURCE_FLASK || t == TileType.FLASK_HEATED) {
                    sourcePos = Pair(r, c)
                    break
                }
            }
            if (sourcePos != null) break
        }

        if (sourcePos == null) {
            return FlowResult(
                isSuccess = false,
                isLeak = true,
                failureType = FailureType.LEAK_DISCONNECTED,
                leakReason = "No heated boiling flask installed in the apparatus."
            )
        }

        // Count required targets on the board
        var hasProductTarget = false
        var hasWasteTarget = false
        var hasReceiverFlask = false
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val t = grid[r][c].type
                if (t == TileType.TARGET_PRODUCT) hasProductTarget = true
                if (t == TileType.TARGET_WASTE) hasWasteTarget = true
                if (t == TileType.FLASK_RECEIVER) hasReceiverFlask = true
            }
        }

        val queue: Queue<TraversalBranch> = LinkedList()
        val visitedJunctions = mutableSetOf<Triple<Int, Int, Direction>>() // row, col, outDir
        val globalPath = mutableListOf<Pair<Int, Int>>()
        globalPath.add(sourcePos)

        val sourceTile = grid[sourcePos.first][sourcePos.second]
        val sourcePorts = sourceTile.activePorts()

        val isHeatedVaporSource = sourceTile.type == TileType.FLASK_HEATED

        for (outDir in sourcePorts) {
            val nr = sourcePos.first + dirDeltaR(outDir)
            val nc = sourcePos.second + dirDeltaC(outDir)
            if (nr !in 0 until rows || nc !in 0 until cols) continue

            queue.add(
                TraversalBranch(
                    row = nr,
                    col = nc,
                    inboundDir = outDir.opposite(),
                    phase = if (isHeatedVaporSource) "vapor" else "homogeneous",
                    physicalPhase = if (isHeatedVaporSource) PhysicalPhase.VAPOR else PhysicalPhase.LIQUID_HOMO,
                    path = listOf(sourcePos)
                )
            )
        }

        var productReached = false
        var wasteReached = false
        var receiverReached = false
        var usedVigreux = false
        var usedVacuumAdapter = false
        var hasExhaustOrOpenTarget = false

        while (!queue.isEmpty()) {
            val branch = queue.poll() ?: break
            val r = branch.row
            val c = branch.col
            val inDir = branch.inboundDir ?: continue
            val currentPhysicalPhase = branch.physicalPhase

            // 1. Check bounds
            if (r !in 0 until rows || c !in 0 until cols) {
                val lastPos = branch.path.lastOrNull() ?: sourcePos
                return FlowResult(
                    isSuccess = false,
                    isLeak = true,
                    failureType = FailureType.LEAK_DISCONNECTED,
                    leakTilePos = lastPos,
                    leakReason = "Chemical stream discharged outside apparatus perimeter!",
                    connectedPath = globalPath
                )
            }

            val tile = grid[r][c]

            // 2. Check empty slot
            if (tile.type == TileType.EMPTY) {
                val lastPos = branch.path.lastOrNull() ?: Pair(r, c)
                return FlowResult(
                    isSuccess = false,
                    isLeak = true,
                    failureType = FailureType.LEAK_DISCONNECTED,
                    leakTilePos = Pair(r, c),
                    leakReason = "Joint disconnected! Reagents pouring onto empty bench space at [$r, $c].",
                    connectedPath = globalPath
                )
            }

            // 3. Check if tile has matching inbound port
            val openPorts = tile.activePorts()
            if (!openPorts.contains(inDir)) {
                return FlowResult(
                    isSuccess = false,
                    isLeak = true,
                    failureType = FailureType.LEAK_MISMATCHED_JOINT,
                    leakTilePos = Pair(r, c),
                    leakReason = "Mismatched ground-glass joint at [$r, $c]. Inbound stream blocked!",
                    connectedPath = globalPath
                )
            }

            val newPath = branch.path + Pair(r, c)
            if (!globalPath.contains(Pair(r, c))) {
                globalPath.add(Pair(r, c))
            }

            // Track special glassware features
            if (tile.type == TileType.VIGREUX_COLUMN) {
                usedVigreux = true
            }
            if (tile.type == TileType.VACUUM_ADAPTER) {
                usedVacuumAdapter = true
            }

            // 4. Check targets
            if (tile.type == TileType.TARGET_PRODUCT) {
                productReached = true
                hasExhaustOrOpenTarget = true
                continue
            }

            if (tile.type == TileType.TARGET_WASTE) {
                wasteReached = true
                hasExhaustOrOpenTarget = true
                continue
            }

            if (tile.type == TileType.FLASK_RECEIVER) {
                receiverReached = true
                hasExhaustOrOpenTarget = true
                continue
            }

            // 5. Check Condenser Phase Change (Vapor in -> Condensation -> Pure Liquid strictly downward)
            if (tile.type == TileType.CONDENSER_LIEBIG) {
                // Must enter from top or side depending on orientation
                // Output from condenser is pure liquid flowing strictly downward via gravity
                val candidateOutlets = openPorts.filter { it != inDir }
                if (candidateOutlets.isEmpty()) {
                    return FlowResult(
                        isSuccess = false,
                        isLeak = true,
                        failureType = FailureType.LEAK_DISCONNECTED,
                        leakTilePos = Pair(r, c),
                        leakReason = "Liebig Condenser outlet blocked at [$r, $c]!",
                        connectedPath = globalPath
                    )
                }

                for (outDir in candidateOutlets) {
                    val key = Triple(r, c, outDir)
                    if (visitedJunctions.contains(key)) continue
                    visitedJunctions.add(key)

                    val nr = r + dirDeltaR(outDir)
                    val nc = c + dirDeltaC(outDir)

                    // Condensed liquid flows out
                    queue.add(
                        TraversalBranch(
                            row = nr,
                            col = nc,
                            inboundDir = outDir.opposite(),
                            phase = "homogeneous",
                            physicalPhase = PhysicalPhase.LIQUID_HOMO,
                            path = newPath
                        )
                    )
                }
                continue
            }

            // 6. Check Peristaltic Pump (Forces liquid upward against gravity)
            if (tile.type == TileType.PUMP_PERISTALTIC) {
                val candidateOutlets = openPorts.filter { it != inDir }
                for (outDir in candidateOutlets) {
                    val key = Triple(r, c, outDir)
                    if (visitedJunctions.contains(key)) continue
                    visitedJunctions.add(key)

                    val nr = r + dirDeltaR(outDir)
                    val nc = c + dirDeltaC(outDir)
                    queue.add(
                        TraversalBranch(
                            row = nr,
                            col = nc,
                            inboundDir = outDir.opposite(),
                            phase = branch.phase,
                            physicalPhase = PhysicalPhase.LIQUID_HOMO,
                            path = newPath
                        )
                    )
                }
                continue
            }

            // 7. Check Separatory Funnel logic
            if (tile.type == TileType.SEP_FUNNEL) {
                val steps = (tile.rotation / 90) % 4
                fun rotateDir(d: Direction): Direction {
                    var cur = d
                    repeat(steps) { cur = cur.rotateClockwise() }
                    return cur
                }

                val expectedInlet = rotateDir(Direction.N)
                if (inDir != expectedInlet) {
                    return FlowResult(
                        isSuccess = false,
                        isLeak = true,
                        failureType = FailureType.CONDENSER_INLET_INVALID,
                        leakTilePos = Pair(r, c),
                        leakReason = "Inlet inverted on Separatory Funnel! Fluid must enter through the top neck.",
                        connectedPath = globalPath
                    )
                }

                val heavyPort = rotateDir(Direction.S)
                val lightPort = rotateDir(Direction.E)

                val hr = r + dirDeltaR(heavyPort)
                val hc = c + dirDeltaC(heavyPort)
                queue.add(
                    TraversalBranch(
                        row = hr,
                        col = hc,
                        inboundDir = heavyPort.opposite(),
                        phase = "aqueous",
                        physicalPhase = PhysicalPhase.LIQUID_AQUEOUS,
                        path = newPath
                    )
                )

                val lr = r + dirDeltaR(lightPort)
                val lc = c + dirDeltaC(lightPort)
                queue.add(
                    TraversalBranch(
                        row = lr,
                        col = lc,
                        inboundDir = lightPort.opposite(),
                        phase = "organic",
                        physicalPhase = PhysicalPhase.LIQUID_ORGANIC,
                        path = newPath
                    )
                )
                continue
            }

            // 8. General Glassware Routing with Physics Rules:
            // - LIQUID GRAVITY RULE: Liquids MUST flow horizontally (dy == 0) or downwards (dy > 0).
            //   Flowing liquid upwards (dy < 0, outDir == Direction.N) is ONLY valid through PERISTALTIC_PUMP.
            // - VAPOR BUOYANCY RULE: Vapors MUST rise vertically or horizontally/diagonally (dy <= 0).
            //   Vapors CANNOT travel straight downwards (dy > 0, outDir == Direction.S) unless drawn by VACUUM_ADAPTER.
            val candidateOutlets = openPorts.filter { it != inDir }
            if (candidateOutlets.isEmpty()) {
                return FlowResult(
                    isSuccess = false,
                    isLeak = true,
                    failureType = FailureType.LEAK_DISCONNECTED,
                    leakTilePos = Pair(r, c),
                    leakReason = "Dead-end glassware fitting at [$r, $c]! Stream cannot proceed.",
                    connectedPath = globalPath
                )
            }

            for (outDir in candidateOutlets) {
                val deltaR = dirDeltaR(outDir)

                // Physics check 1: Liquid Gravity Rule (only in strict campaign puzzles)
                val isLiquid = currentPhysicalPhase != PhysicalPhase.VAPOR
                if (level != null && level.hasSepFunnel && isLiquid && deltaR < 0 && tile.type != TileType.PUMP_PERISTALTIC) {
                    return FlowResult(
                        isSuccess = false,
                        isLeak = true,
                        failureType = FailureType.LIQUID_STAGNATION_FLOODING,
                        leakTilePos = Pair(r, c),
                        leakReason = "Liquid Stagnation & Flooding! Liquid cannot flow upward against gravity without a Peristaltic Pump at [$r, $c].",
                        connectedPath = globalPath
                    )
                }

                // Physics check 2: Vapor Buoyancy Rule (only in strict campaign puzzles)
                if (level != null && level.hasSepFunnel && currentPhysicalPhase == PhysicalPhase.VAPOR && deltaR > 0 && tile.type != TileType.VACUUM_ADAPTER) {
                    return FlowResult(
                        isSuccess = false,
                        isLeak = true,
                        failureType = FailureType.VAPOR_BUOYANCY_VIOLATION,
                        leakTilePos = Pair(r, c),
                        leakReason = "Vapor Buoyancy Violation! Rising hot vapor cannot flow downwards into fitting at [$r, $c] without a Vacuum Adapter.",
                        connectedPath = globalPath
                    )
                }

                val key = Triple(r, c, outDir)
                if (visitedJunctions.contains(key)) continue
                visitedJunctions.add(key)

                val nr = r + deltaR
                val nc = c + dirDeltaC(outDir)
                queue.add(
                    TraversalBranch(
                        row = nr,
                        col = nc,
                        inboundDir = outDir.opposite(),
                        phase = branch.phase,
                        physicalPhase = currentPhysicalPhase,
                        path = newPath
                    )
                )
            }
        }

        // Safety & Atmosphere Check:
        // A heated closed-loop system with no exhaust/ventilation will build pressure and fail with OVERPRESSURE_BURST.
        if (!hasExhaustOrOpenTarget) {
            val burstPos = globalPath.lastOrNull() ?: sourcePos
            return FlowResult(
                isSuccess = false,
                isLeak = true,
                failureType = FailureType.OVERPRESSURE_BURST,
                leakTilePos = burstPos,
                leakReason = "OVERPRESSURE BURST! Closed-loop heated apparatus with no exhaust or collection flask built hazardous pressure.",
                connectedPath = globalPath
            )
        }

        // Evaluate success criteria
        val targetsSatisfied = when {
            hasProductTarget && hasWasteTarget -> productReached && wasteReached
            hasProductTarget -> productReached
            hasReceiverFlask -> receiverReached
            else -> wasteReached
        }

        if (targetsSatisfied) {
            // Calculate Multi-Path Scoring
            val pathType = when {
                usedVigreux -> PathType.HIGH_PURITY
                usedVacuumAdapter -> PathType.ENERGY_SAVER_VACUUM
                else -> PathType.STANDARD
            }
            val purityBonus = if (usedVigreux) 250 else 0
            val speedBonus = if (usedVacuumAdapter) 300 else 0
            val movePenalty = (rotations * 10).coerceAtMost(300)
            val totalScore = (1000 + purityBonus + speedBonus - movePenalty).coerceAtLeast(300)

            val par = level?.parRotations ?: 8
            val yieldPercent = (99.5 - (rotations - par).coerceAtLeast(0) * 2.5).coerceIn(72.0, 99.8)
            val purityPercent = if (usedVigreux) 99.4 else if (usedVacuumAdapter) 97.8 else 95.2

            val starsEarned = when {
                rotations <= par && elapsedSeconds <= 45 -> 3
                rotations <= (par * 1.6).toInt() -> 2
                else -> 1
            }

            return FlowResult(
                isSuccess = true,
                isLeak = false,
                failureType = FailureType.NONE,
                connectedPath = globalPath,
                productReached = productReached || receiverReached,
                wasteReached = wasteReached,
                pathType = pathType,
                purityBonus = purityBonus,
                speedBonus = speedBonus,
                totalScore = totalScore,
                yieldPercent = yieldPercent,
                purityPercent = purityPercent,
                starsEarned = starsEarned
            )
        } else {
            return FlowResult(
                isSuccess = false,
                isLeak = false,
                failureType = FailureType.NONE,
                leakReason = "Stream did not reach all required collection flasks. Adjust connections!",
                connectedPath = globalPath,
                productReached = productReached || receiverReached,
                wasteReached = wasteReached
            )
        }
    }

    private fun dirDeltaR(dir: Direction): Int = when (dir) {
        Direction.UP -> -1
        Direction.DOWN -> 1
        Direction.LEFT, Direction.RIGHT -> 0
    }

    private fun dirDeltaC(dir: Direction): Int = when (dir) {
        Direction.LEFT -> -1
        Direction.RIGHT -> 1
        Direction.UP, Direction.DOWN -> 0
    }

    /**
     * Pre-designed classic laboratory puzzle catalog
     */
    fun getBuiltInLevels(): List<PuzzleLevel> {
        return listOf(
            // Level 1: Simple Distillation (4x4)
            PuzzleLevel(
                id = "lvl_1",
                title = "1. Simple Distillation",
                subtitle = "Boil, condense, and collect ethanol distillate",
                rows = 4,
                cols = 4,
                targetExplanation = "Guide vapor from Source Flask (0,1) through Liebig Condenser into Product Flask (3,3).",
                hasSepFunnel = false,
                parRotations = 6,
                chemicalTarget = "Ethanol Distillate",
                targetFormula = "C₂H₅OH",
                solutionRotations = mapOf(
                    "1_1" to 0,
                    "1_2" to 90,
                    "1_3" to 180,
                    "2_3" to 0
                ),
                tiles = listOf(
                    // Row 0
                    GridTile("0_0", 0, 0, TileType.EMPTY),
                    GridTile("0_1", 0, 1, TileType.SOURCE_FLASK, rotation = 0, locked = true),
                    GridTile("0_2", 0, 2, TileType.EMPTY),
                    GridTile("0_3", 0, 3, TileType.EMPTY),
                    // Row 1
                    GridTile("1_0", 1, 0, TileType.EMPTY),
                    GridTile("1_1", 1, 1, TileType.ELBOW_90, rotation = 90), // needs (N, E) -> rot 0
                    GridTile("1_2", 1, 2, TileType.CONDENSER_LIEBIG, rotation = 90), // (E, W) -> rot 90
                    GridTile("1_3", 1, 3, TileType.ELBOW_90, rotation = 0), // needs (W, S) -> rot 180
                    // Row 2
                    GridTile("2_0", 2, 0, TileType.EMPTY),
                    GridTile("2_1", 2, 1, TileType.EMPTY),
                    GridTile("2_2", 2, 2, TileType.EMPTY),
                    GridTile("2_3", 2, 3, TileType.STRAIGHT_PIPE, rotation = 90), // needs (N, S) -> rot 0
                    // Row 3
                    GridTile("3_0", 3, 0, TileType.EMPTY),
                    GridTile("3_1", 3, 1, TileType.EMPTY),
                    GridTile("3_2", 3, 2, TileType.EMPTY),
                    GridTile("3_3", 3, 3, TileType.TARGET_PRODUCT, rotation = 0, locked = true)
                )
            ),

            // Level 2: Reflux & Drying Trap (4x4)
            PuzzleLevel(
                id = "lvl_2",
                title = "2. Reflux & Moisture Trap",
                subtitle = "Anhydrous protection for moisture-sensitive Grignard reaction",
                rows = 4,
                cols = 4,
                targetExplanation = "Channel stream through Condenser and Desiccant Trap into the dry Product Flask.",
                hasSepFunnel = false,
                parRotations = 6,
                chemicalTarget = "Phenylmagnesium Bromide",
                targetFormula = "C₆H₅MgBr",
                solutionRotations = mapOf(
                    "1_1" to 0,
                    "2_1" to 0,
                    "2_2" to 90,
                    "2_3" to 180
                ),
                tiles = listOf(
                    // Row 0
                    GridTile("0_0", 0, 0, TileType.EMPTY),
                    GridTile("0_1", 0, 1, TileType.SOURCE_FLASK, rotation = 0, locked = true),
                    GridTile("0_2", 0, 2, TileType.EMPTY),
                    GridTile("0_3", 0, 3, TileType.EMPTY),
                    // Row 1
                    GridTile("1_0", 1, 0, TileType.EMPTY),
                    GridTile("1_1", 1, 1, TileType.CONDENSER_LIEBIG, rotation = 90), // needs N,S -> rot 0
                    GridTile("1_2", 1, 2, TileType.EMPTY),
                    GridTile("1_3", 1, 3, TileType.EMPTY),
                    // Row 2
                    GridTile("2_0", 2, 0, TileType.EMPTY),
                    GridTile("2_1", 2, 1, TileType.ELBOW_90, rotation = 180), // needs N,E -> rot 0
                    GridTile("2_2", 2, 2, TileType.DRYING_TUBE_TRAP, rotation = 0), // needs E,W -> rot 90
                    GridTile("2_3", 2, 3, TileType.ELBOW_90, rotation = 90), // needs W,S -> rot 180
                    // Row 3
                    GridTile("3_0", 3, 0, TileType.EMPTY),
                    GridTile("3_1", 3, 1, TileType.EMPTY),
                    GridTile("3_2", 3, 2, TileType.EMPTY),
                    GridTile("3_3", 3, 3, TileType.TARGET_PRODUCT, rotation = 0, locked = true)
                )
            ),

            // Level 3: Liquid-Liquid Extraction with Separatory Funnel (5x5)
            PuzzleLevel(
                id = "lvl_3",
                title = "3. Liquid-Liquid Extraction",
                subtitle = "Partition organic active product from heavy aqueous brine waste",
                rows = 5,
                cols = 5,
                targetExplanation = "Use Separatory Funnel to route Organic Phase (Side) to Product Flask and Aqueous Phase (Bottom) to Waste Flask.",
                hasSepFunnel = true,
                parRotations = 8,
                chemicalTarget = "Caffeine Extract",
                targetFormula = "C₈H₁₀N₄O₂",
                solutionRotations = mapOf(
                    "1_2" to 0,
                    "1_3" to 90,
                    "1_4" to 180,
                    "2_2" to 0,
                    "2_4" to 0,
                    "3_2" to 0
                ),
                tiles = listOf(
                    // Row 0
                    GridTile("0_0", 0, 0, TileType.EMPTY),
                    GridTile("0_1", 0, 1, TileType.EMPTY),
                    GridTile("0_2", 0, 2, TileType.SOURCE_FLASK, rotation = 0, locked = true),
                    GridTile("0_3", 0, 3, TileType.EMPTY),
                    GridTile("0_4", 0, 4, TileType.EMPTY),
                    // Row 1
                    GridTile("1_0", 1, 0, TileType.EMPTY),
                    GridTile("1_1", 1, 1, TileType.EMPTY),
                    GridTile("1_2", 1, 2, TileType.SEP_FUNNEL, rotation = 90), // needs rot 0 (N:in, S:heavy, E:light)
                    GridTile("1_3", 1, 3, TileType.STRAIGHT_PIPE, rotation = 0), // needs rot 90 (E, W)
                    GridTile("1_4", 1, 4, TileType.ELBOW_90, rotation = 270), // needs rot 180 (W, S)
                    // Row 2
                    GridTile("2_0", 2, 0, TileType.EMPTY),
                    GridTile("2_1", 2, 1, TileType.EMPTY),
                    GridTile("2_2", 2, 2, TileType.STRAIGHT_PIPE, rotation = 90), // needs rot 0 (N, S)
                    GridTile("2_3", 2, 3, TileType.EMPTY),
                    GridTile("2_4", 2, 4, TileType.STRAIGHT_PIPE, rotation = 90), // needs rot 0 (N, S)
                    // Row 3
                    GridTile("3_0", 3, 0, TileType.EMPTY),
                    GridTile("3_1", 3, 1, TileType.EMPTY),
                    GridTile("3_2", 3, 2, TileType.STRAIGHT_PIPE, rotation = 90), // needs rot 0 (N, S)
                    GridTile("3_3", 3, 3, TileType.EMPTY),
                    GridTile("3_4", 3, 4, TileType.TARGET_PRODUCT, rotation = 0, locked = true),
                    // Row 4
                    GridTile("4_0", 4, 0, TileType.EMPTY),
                    GridTile("4_1", 4, 1, TileType.EMPTY),
                    GridTile("4_2", 4, 2, TileType.TARGET_WASTE, rotation = 0, locked = true),
                    GridTile("4_3", 4, 3, TileType.EMPTY),
                    GridTile("4_4", 4, 4, TileType.EMPTY)
                )
            ),

            // Level 4: Fractional Distillation & 3-Way Valve (5x5)
            PuzzleLevel(
                id = "lvl_4",
                title = "4. Fractional Distillation & Stopcock",
                subtitle = "Separate low-boiling fore-run from high-purity main distillate",
                rows = 5,
                cols = 5,
                targetExplanation = "Direct stream through Liebig Condenser and 3-Way Stopcock to collect fractions.",
                hasSepFunnel = false,
                parRotations = 8,
                chemicalTarget = "Isoamyl Acetate",
                targetFormula = "C₇H₁₄O₂",
                solutionRotations = mapOf(
                    "1_0" to 0,
                    "2_0" to 0,
                    "2_1" to 180,
                    "2_2" to 90,
                    "2_3" to 180,
                    "3_1" to 0,
                    "3_3" to 0
                ),
                tiles = listOf(
                    // Row 0
                    GridTile("0_0", 0, 0, TileType.SOURCE_FLASK, rotation = 0, locked = true),
                    GridTile("0_1", 0, 1, TileType.EMPTY),
                    GridTile("0_2", 0, 2, TileType.EMPTY),
                    GridTile("0_3", 0, 3, TileType.EMPTY),
                    GridTile("0_4", 0, 4, TileType.EMPTY),
                    // Row 1
                    GridTile("1_0", 1, 0, TileType.CONDENSER_LIEBIG, rotation = 90), // needs rot 0 (N, S)
                    GridTile("1_1", 1, 1, TileType.EMPTY),
                    GridTile("1_2", 1, 2, TileType.EMPTY),
                    GridTile("1_3", 1, 3, TileType.EMPTY),
                    GridTile("1_4", 1, 4, TileType.EMPTY),
                    // Row 2
                    GridTile("2_0", 2, 0, TileType.ELBOW_90, rotation = 270), // needs rot 0 (N, E)
                    GridTile("2_1", 2, 1, TileType.THREE_WAY_STOPCOCK, rotation = 90), // needs (W, E, S) -> rot 180
                    GridTile("2_2", 2, 2, TileType.STRAIGHT_PIPE, rotation = 0), // needs rot 90 (E, W)
                    GridTile("2_3", 2, 3, TileType.ELBOW_90, rotation = 0), // needs rot 180 (W, S)
                    GridTile("2_4", 2, 4, TileType.EMPTY),
                    // Row 3
                    GridTile("3_0", 3, 0, TileType.EMPTY),
                    GridTile("3_1", 3, 1, TileType.STRAIGHT_PIPE, rotation = 90), // needs rot 0 (N, S)
                    GridTile("3_2", 3, 2, TileType.EMPTY),
                    GridTile("3_3", 3, 3, TileType.STRAIGHT_PIPE, rotation = 90), // needs rot 0 (N, S)
                    GridTile("3_4", 3, 4, TileType.EMPTY),
                    // Row 4
                    GridTile("4_0", 4, 0, TileType.EMPTY),
                    GridTile("4_1", 4, 1, TileType.TARGET_WASTE, rotation = 0, locked = true),
                    GridTile("4_2", 4, 2, TileType.EMPTY),
                    GridTile("4_3", 4, 3, TileType.TARGET_PRODUCT, rotation = 0, locked = true),
                    GridTile("4_4", 4, 4, TileType.EMPTY)
                )
            ),

            // Level 5: Physics Dynamics & Multi-Path Apparatus (5x5)
            PuzzleLevel(
                id = "lvl_5",
                title = "5. Physics Dynamics: Multi-Path",
                subtitle = "Choose Standard, High-Purity (+Vigreux), or Vacuum (+Speed) route",
                rows = 5,
                cols = 5,
                targetExplanation = "Heated Flask (4,0) vapor rises up! Choose High Purity (Vigreux at 3,0) or Vacuum Adapter to reach Receiver Flask (4,4). Liquid flows down via gravity.",
                hasSepFunnel = false,
                parRotations = 10,
                chemicalTarget = "Anethole Essence",
                targetFormula = "C₁₀H₁₂O",
                solutionRotations = mapOf(
                    "3_0" to 0,
                    "2_0" to 0,
                    "1_0" to 0,
                    "0_0" to 90,
                    "0_1" to 270,
                    "0_2" to 90,
                    "0_3" to 90,
                    "0_4" to 180,
                    "1_4" to 0,
                    "2_4" to 0,
                    "3_4" to 0
                ),
                tiles = listOf(
                    // Row 0
                    GridTile("0_0", 0, 0, TileType.ELBOW_90, rotation = 180), // (S, E) rot 90
                    GridTile("0_1", 0, 1, TileType.ADAPTER_CLAISEN, rotation = 0), // (S, N, E) -> rot 270
                    GridTile("0_2", 0, 2, TileType.STRAIGHT_PIPE, rotation = 0), // needs rot 90 (W, E)
                    GridTile("0_3", 0, 3, TileType.VACUUM_ADAPTER, rotation = 0), // (N, S, E) -> rot 90
                    GridTile("0_4", 0, 4, TileType.ELBOW_90, rotation = 0), // (W, S) rot 180
                    // Row 1
                    GridTile("1_0", 1, 0, TileType.STRAIGHT_PIPE, rotation = 90), // (N, S) rot 0
                    GridTile("1_1", 1, 1, TileType.EMPTY),
                    GridTile("1_2", 1, 2, TileType.EMPTY),
                    GridTile("1_3", 1, 3, TileType.EMPTY),
                    GridTile("1_4", 1, 4, TileType.CONDENSER_LIEBIG, rotation = 90), // (N, S) rot 0
                    // Row 2
                    GridTile("2_0", 2, 0, TileType.STRAIGHT_PIPE, rotation = 90), // (N, S) rot 0
                    GridTile("2_1", 2, 1, TileType.EMPTY),
                    GridTile("2_2", 2, 2, TileType.PUMP_PERISTALTIC, rotation = 90), // Pump
                    GridTile("2_3", 2, 3, TileType.EMPTY),
                    GridTile("2_4", 2, 4, TileType.STRAIGHT_PIPE, rotation = 0), // (N, S)
                    // Row 3
                    GridTile("3_0", 3, 0, TileType.VIGREUX_COLUMN, rotation = 90), // Fractional column (S, N) rot 0
                    GridTile("3_1", 3, 1, TileType.EMPTY),
                    GridTile("3_2", 3, 2, TileType.EMPTY),
                    GridTile("3_3", 3, 3, TileType.EMPTY),
                    GridTile("3_4", 3, 4, TileType.STRAIGHT_PIPE, rotation = 90), // (N, S)
                    // Row 4
                    GridTile("4_0", 4, 0, TileType.FLASK_HEATED, rotation = 0, locked = true), // Bottom-left heat source
                    GridTile("4_1", 4, 1, TileType.EMPTY),
                    GridTile("4_2", 4, 2, TileType.EMPTY),
                    GridTile("4_3", 4, 3, TileType.EMPTY),
                    GridTile("4_4", 4, 4, TileType.FLASK_RECEIVER, rotation = 0, locked = true) // Bottom-right receiver
                )
            ),

            // Level 6: Total Catalytic Synthesis (5x5) - NEW FEATURE
            PuzzleLevel(
                id = "lvl_6",
                title = "6. Catalytic Multi-Neck Synthesis",
                subtitle = "Dual-fraction setup with Vigreux fractionator, Claisen splitter, and Receiver",
                rows = 5,
                cols = 5,
                targetExplanation = "Ascending vapor from Heated Flask (4,0) rises through Vigreux Column (3,0) into Claisen Splitter (2,0). Route through Vacuum Takeoff into Receiver Flask (4,2) and Liebig Condenser into Product Flask (4,4).",
                hasSepFunnel = false,
                parRotations = 10,
                chemicalTarget = "Esterified Vanillin",
                targetFormula = "C₈H₈O₃",
                solutionRotations = mapOf(
                    "3_0" to 0,
                    "2_0" to 0,
                    "2_1" to 90,
                    "2_2" to 90,
                    "3_2" to 0,
                    "1_0" to 0,
                    "1_1" to 90,
                    "1_2" to 90,
                    "1_3" to 90,
                    "1_4" to 180,
                    "2_4" to 0,
                    "3_4" to 0
                ),
                tiles = listOf(
                    // Row 0
                    GridTile("0_0", 0, 0, TileType.EMPTY),
                    GridTile("0_1", 0, 1, TileType.EMPTY),
                    GridTile("0_2", 0, 2, TileType.EMPTY),
                    GridTile("0_3", 0, 3, TileType.EMPTY),
                    GridTile("0_4", 0, 4, TileType.EMPTY),
                    // Row 1
                    GridTile("1_0", 1, 0, TileType.ELBOW_90, rotation = 180), // needs (S, E) rot 0
                    GridTile("1_1", 1, 1, TileType.STRAIGHT_PIPE, rotation = 0), // needs (W, E) rot 90
                    GridTile("1_2", 1, 2, TileType.CONDENSER_LIEBIG, rotation = 0), // needs (W, E) rot 90
                    GridTile("1_3", 1, 3, TileType.STRAIGHT_PIPE, rotation = 0), // needs (W, E) rot 90
                    GridTile("1_4", 1, 4, TileType.ELBOW_90, rotation = 0), // needs (W, S) rot 180
                    // Row 2
                    GridTile("2_0", 2, 0, TileType.ADAPTER_CLAISEN, rotation = 90), // needs (S:in, N:out, E:out) rot 0
                    GridTile("2_1", 2, 1, TileType.STRAIGHT_PIPE, rotation = 0), // needs (W, E) rot 90
                    GridTile("2_2", 2, 2, TileType.VACUUM_ADAPTER, rotation = 0), // needs (W:in, E:vac, S:out) rot 90
                    GridTile("2_3", 2, 3, TileType.EMPTY),
                    GridTile("2_4", 2, 4, TileType.STRAIGHT_PIPE, rotation = 90), // needs (N, S) rot 0
                    // Row 3
                    GridTile("3_0", 3, 0, TileType.VIGREUX_COLUMN, rotation = 90), // needs (S, N) rot 0
                    GridTile("3_1", 3, 1, TileType.EMPTY),
                    GridTile("3_2", 3, 2, TileType.STRAIGHT_PIPE, rotation = 90), // needs (N, S) rot 0
                    GridTile("3_3", 3, 3, TileType.EMPTY),
                    GridTile("3_4", 3, 4, TileType.STRAIGHT_PIPE, rotation = 90), // needs (N, S) rot 0
                    // Row 4
                    GridTile("4_0", 4, 0, TileType.FLASK_HEATED, rotation = 0, locked = true),
                    GridTile("4_1", 4, 1, TileType.EMPTY),
                    GridTile("4_2", 4, 2, TileType.FLASK_RECEIVER, rotation = 0, locked = true),
                    GridTile("4_3", 4, 3, TileType.EMPTY),
                    GridTile("4_4", 4, 4, TileType.TARGET_PRODUCT, rotation = 0, locked = true)
                )
            )
        )
    }

    /**
     * Generates a deterministic daily puzzle from the date string YYYY-MM-DD.
     */
    fun generateDailyPuzzle(dateString: String): PuzzleLevel {
        val seed = dateString.hashCode().toLong()
        val random = Random(seed)

        val rows = 5
        val cols = 5
        val tiles = mutableListOf<GridTile>()

        val solutionRotations = mutableMapOf<String, Int>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val id = "${r}_$c"
                val tile = when {
                    r == 0 && c == 2 -> GridTile(id, r, c, TileType.SOURCE_FLASK, rotation = 0, locked = true)
                    r == 1 && c == 2 -> {
                        solutionRotations[id] = 0
                        GridTile(id, r, c, TileType.CONDENSER_LIEBIG, rotation = 0)
                    }
                    r == 2 && c == 2 -> {
                        solutionRotations[id] = 0
                        GridTile(id, r, c, TileType.SEP_FUNNEL, rotation = 0)
                    }
                    r == 2 && c == 3 -> {
                        solutionRotations[id] = 90
                        GridTile(id, r, c, TileType.STRAIGHT_PIPE, rotation = 90)
                    }
                    r == 2 && c == 4 -> {
                        solutionRotations[id] = 180
                        GridTile(id, r, c, TileType.ELBOW_90, rotation = 180)
                    }
                    r == 3 && c == 4 -> {
                        solutionRotations[id] = 0
                        GridTile(id, r, c, TileType.DRYING_TUBE_TRAP, rotation = 0)
                    }
                    r == 4 && c == 4 -> GridTile(id, r, c, TileType.TARGET_PRODUCT, rotation = 0, locked = true)

                    r == 3 && c == 2 -> {
                        solutionRotations[id] = 270
                        GridTile(id, r, c, TileType.ELBOW_90, rotation = 270)
                    }
                    r == 3 && c == 1 -> {
                        solutionRotations[id] = 180
                        GridTile(id, r, c, TileType.ELBOW_90, rotation = 180)
                    }
                    r == 4 && c == 1 -> GridTile(id, r, c, TileType.TARGET_WASTE, rotation = 0, locked = true)

                    else -> GridTile(id, r, c, TileType.EMPTY)
                }
                tiles.add(tile)
            }
        }

        val scrambledTiles = tiles.map { tile ->
            if (!tile.locked && tile.type != TileType.EMPTY) {
                val scrambleSteps = 1 + random.nextInt(3)
                val scrambledRot = (solutionRotations[tile.id] ?: 0) + (scrambleSteps * 90)
                tile.copy(rotation = scrambledRot % 360)
            } else {
                tile
            }
        }

        return PuzzleLevel(
            id = "daily_$dateString",
            title = "Daily Synthesis Challenge",
            subtitle = "Challenge for $dateString",
            rows = rows,
            cols = cols,
            tiles = scrambledTiles,
            targetExplanation = "Assemble the apparatus: Purify reaction mixture via Condenser and Separatory Funnel to yield dry organic product and isolate aqueous waste.",
            hasSepFunnel = true,
            parRotations = 10,
            chemicalTarget = "Pure Salicylate",
            targetFormula = "C₇H₆O₃",
            solutionRotations = solutionRotations
        )
    }

    /**
     * Generates a fast 4x4 micro-puzzle for Lab Rush mode.
     */
    fun generateRushPuzzle(round: Int): PuzzleLevel {
        val random = Random(System.currentTimeMillis() + round * 1000L)
        val rows = 4
        val cols = 4
        val tiles = mutableListOf<GridTile>()
        val solutions = mutableMapOf<String, Int>()

        // Variations of fast micro circuits
        val variant = round % 3
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val id = "${r}_$c"
                val tile = when {
                    // Variant 0: Direct vertical drop with condenser
                    variant == 0 -> when {
                        r == 0 && c == 1 -> GridTile(id, r, c, TileType.SOURCE_FLASK, rotation = 0, locked = true)
                        r == 1 && c == 1 -> {
                            solutions[id] = 0
                            GridTile(id, r, c, TileType.CONDENSER_LIEBIG, rotation = (random.nextInt(3) + 1) * 90 % 360)
                        }
                        r == 2 && c == 1 -> {
                            solutions[id] = 0
                            GridTile(id, r, c, TileType.STRAIGHT_PIPE, rotation = 90)
                        }
                        r == 3 && c == 1 -> GridTile(id, r, c, TileType.TARGET_PRODUCT, rotation = 0, locked = true)
                        else -> GridTile(id, r, c, TileType.EMPTY)
                    }
                    // Variant 1: Elbow dog-leg
                    variant == 1 -> when {
                        r == 0 && c == 0 -> GridTile(id, r, c, TileType.SOURCE_FLASK, rotation = 0, locked = true)
                        r == 1 && c == 0 -> {
                            solutions[id] = 0 // (N, E)
                            GridTile(id, r, c, TileType.ELBOW_90, rotation = (random.nextInt(3) + 1) * 90 % 360)
                        }
                        r == 1 && c == 1 -> {
                            solutions[id] = 90 // (W, E)
                            GridTile(id, r, c, TileType.CONDENSER_LIEBIG, rotation = 0)
                        }
                        r == 1 && c == 2 -> {
                            solutions[id] = 180 // (W, S)
                            GridTile(id, r, c, TileType.ELBOW_90, rotation = (random.nextInt(3) + 1) * 90 % 360)
                        }
                        r == 2 && c == 2 -> {
                            solutions[id] = 0 // (N, S)
                            GridTile(id, r, c, TileType.STRAIGHT_PIPE, rotation = 90)
                        }
                        r == 3 && c == 2 -> GridTile(id, r, c, TileType.TARGET_PRODUCT, rotation = 0, locked = true)
                        else -> GridTile(id, r, c, TileType.EMPTY)
                    }
                    // Variant 2: Moisture Trap bypass
                    else -> when {
                        r == 0 && c == 2 -> GridTile(id, r, c, TileType.SOURCE_FLASK, rotation = 0, locked = true)
                        r == 1 && c == 2 -> {
                            solutions[id] = 0
                            GridTile(id, r, c, TileType.CONDENSER_LIEBIG, rotation = 90)
                        }
                        r == 2 && c == 2 -> {
                            solutions[id] = 90 // (W, E) trap
                            GridTile(id, r, c, TileType.DRYING_TUBE_TRAP, rotation = 0)
                        }
                        r == 3 && c == 2 -> GridTile(id, r, c, TileType.TARGET_PRODUCT, rotation = 0, locked = true)
                        else -> GridTile(id, r, c, TileType.EMPTY)
                    }
                }
                tiles.add(tile)
            }
        }

        return PuzzleLevel(
            id = "rush_$round",
            title = "Lab Rush: Circuit #$round",
            subtitle = "+15s on success! Rapid reaction assembly",
            rows = rows,
            cols = cols,
            tiles = tiles,
            targetExplanation = "Quickly align the apparatus before the timer expires!",
            parRotations = 4,
            chemicalTarget = "Reaction Intermediate #$round",
            targetFormula = "R-OH",
            solutionRotations = solutions
        )
    }

    /**
     * Glassware catalog for the interactive encyclopedia
     */
    fun getGlasswareEncyclopedia(): List<GlasswareSpec> = listOf(
        GlasswareSpec(
            type = TileType.FLASK_HEATED,
            name = "Heated Boiling Flask",
            jointSize = "ST 24/40",
            maxTemp = "450°C",
            chemistryRole = "Reaction vessel & vapor generator",
            laboratoryUsage = "Round-bottom borosilicate flask enveloped in an electric heating mantle. Boils reaction mixtures, generating ascending thermal vapors that rise against gravity."
        ),
        GlasswareSpec(
            type = TileType.CONDENSER_LIEBIG,
            name = "Liebig Water Condenser",
            jointSize = "ST 24/40",
            maxTemp = "250°C",
            chemistryRole = "Phase transition (Vapor -> Liquid)",
            laboratoryUsage = "Countercurrent cold water circulating through the outer jacket cools ascending or horizontal vapors, condensing them into a continuous liquid distillate stream that drains downwards via gravity."
        ),
        GlasswareSpec(
            type = TileType.SEP_FUNNEL,
            name = "Separatory Funnel",
            jointSize = "ST 19/26",
            maxTemp = "120°C",
            chemistryRole = "Liquid-liquid biphasic partitioning",
            laboratoryUsage = "Extracts compounds between immiscible organic and aqueous solvents. Denser aqueous phase (brine/water) drains from the bottom stopcock; lighter organic phase is drawn from the upper neck."
        ),
        GlasswareSpec(
            type = TileType.VIGREUX_COLUMN,
            name = "Vigreux Fractionating Column",
            jointSize = "ST 24/40",
            maxTemp = "350°C",
            chemistryRole = "High-efficiency fractional distillation",
            laboratoryUsage = "Features inward-pointing glass indentations that maximize theoretical plates. Repeated micro-condensation and vaporization cycles dramatically boost distillate purity (+Purity Bonus)."
        ),
        GlasswareSpec(
            type = TileType.PUMP_PERISTALTIC,
            name = "Peristaltic Metering Pump",
            jointSize = "PTFE 1/4\" Tubing",
            maxTemp = "85°C",
            chemistryRole = "Positive displacement upward fluid transfer",
            laboratoryUsage = "Rotating rollers squeeze flexible fluoropolymer tubing to mechanically force liquids upward (+Y to -Y) against gravitational stagnation without exposing fluid to pump mechanisms."
        ),
        GlasswareSpec(
            type = TileType.ADAPTER_CLAISEN,
            name = "Claisen Distillation Adapter",
            jointSize = "ST 24/40",
            maxTemp = "300°C",
            chemistryRole = "Multi-neck apparatus splitting",
            laboratoryUsage = "Two-neck branching head allowing simultaneous connection of a fractionating column, addition funnel, or thermometer, preventing violent bumping and entrainment."
        ),
        GlasswareSpec(
            type = TileType.VACUUM_ADAPTER,
            name = "Vacuum Take-Off Adapter",
            jointSize = "ST 24/40",
            maxTemp = "250°C",
            chemistryRole = "Reduced-pressure distillation",
            laboratoryUsage = "Features a serrated hose barb for vacuum line attachment. Depresses ambient boiling points, allowing heat-sensitive reagents to vaporize and flow at lower temperatures (+Speed Bonus)."
        ),
        GlasswareSpec(
            type = TileType.DRYING_TUBE_TRAP,
            name = "Desiccant Drying Tube",
            jointSize = "ST 14/20",
            maxTemp = "150°C",
            chemistryRole = "Atmospheric moisture protection",
            laboratoryUsage = "Packed with anhydrous calcium chloride (CaCl₂) or Drierite with glass wool plugs. Protects moisture-sensitive synthetic reactions (e.g. Grignard reagents) from ambient humidity."
        ),
        GlasswareSpec(
            type = TileType.THREE_WAY_STOPCOCK,
            name = "3-Way PTFE Stopcock",
            jointSize = "ST 19/26",
            maxTemp = "200°C",
            chemistryRole = "Distillate stream redirection",
            laboratoryUsage = "Precision PTFE plug valve that channels flow between fore-run waste collection, bypass reflux, and pure product fraction receivers."
        ),
        GlasswareSpec(
            type = TileType.FLASK_RECEIVER,
            name = "Graduated Receiver Flask",
            jointSize = "ST 24/40",
            maxTemp = "200°C",
            chemistryRole = "Precision distillate collection",
            laboratoryUsage = "Volumetric receiving flask calibrated with volumetric graduation lines to monitor collection rates, meniscus volume, and distillation fractions."
        )
    )

    /**
     * Smart hint solver: Identifies a tile whose rotation is incorrect according to the level's solution.
     */
    fun findHintTile(grid: List<List<GridTile>>, level: PuzzleLevel): Pair<Int, Int>? {
        val solutions = level.solutionRotations
        if (solutions.isNotEmpty()) {
            for ((id, solRot) in solutions) {
                val parts = id.split("_")
                if (parts.size == 2) {
                    val r = parts[0].toIntOrNull() ?: continue
                    val c = parts[1].toIntOrNull() ?: continue
                    val tile = grid.getOrNull(r)?.getOrNull(c) ?: continue
                    if (!tile.locked && tile.type != TileType.EMPTY) {
                        val currentRot = (tile.rotation % 360 + 360) % 360
                        val goalRot = (solRot % 360 + 360) % 360
                        if (currentRot != goalRot) {
                            return Pair(r, c)
                        }
                    }
                }
            }
        }
        return null
    }

    /**
     * Flow Validation Algorithm for "LabFlow: Apparatus Architect" (5x5 grid puzzle)
     * Performs BFS pathfinding starting at HeatFlask [4, 0].
     * Traverses through connected open ports to reach the Receiver [4, 4].
     * Detects leaks (open ports to air, out-of-bounds, mismatched joints) and triggers failure or success.
     */
    fun validateArchitectFlow(grid: List<List<GridCell>>): FlowValidationResult {
        val rows = grid.size
        val cols = if (rows > 0) grid[0].size else 0
        if (rows == 0 || cols == 0) {
            return FlowValidationResult(isSuccess = false, isLeak = true, leakReason = "Grid is uninitialized.")
        }

        // 1. Locate HeatFlask (expected at [4, 0] or anywhere on the board)
        var sourcePos: Pair<Int, Int>? = null
        var receiverPos: Pair<Int, Int>? = null

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val app = grid[r][c].apparatus
                if (app == ApparatusType.HeatFlask && sourcePos == null) sourcePos = Pair(r, c)
                if (app == ApparatusType.Receiver && receiverPos == null) receiverPos = Pair(r, c)
            }
        }

        if (sourcePos == null) {
            return FlowValidationResult(
                isSuccess = false,
                isLeak = true,
                leakReason = "No HeatFlask boiling source installed in the apparatus."
            )
        }

        if (receiverPos == null) {
            return FlowValidationResult(
                isSuccess = false,
                isLeak = true,
                leakReason = "No Receiver collection flask found on the board."
            )
        }

        val sourceCell = grid[sourcePos.first][sourcePos.second]
        val sourcePorts = sourceCell.activePorts()
        if (sourcePorts.isEmpty()) {
            return FlowValidationResult(
                isSuccess = false,
                isLeak = true,
                leakTilePos = sourcePos,
                leakReason = "Heat source flask outlet is blocked or has no active ports!"
            )
        }

        // BFS pathfinding queue
        val queue: Queue<Pair<Int, Int>> = LinkedList()
        val visited = mutableSetOf<Pair<Int, Int>>()
        val parentMap = mutableMapOf<Pair<Int, Int>, Pair<Int, Int>>()
        val orderedConnectedPath = mutableListOf<Pair<Int, Int>>()

        queue.add(sourcePos)
        visited.add(sourcePos)
        orderedConnectedPath.add(sourcePos)

        var receiverReached = false
        var leakPos: Pair<Int, Int>? = null
        var leakReason = ""

        while (!queue.isEmpty()) {
            val currPos = queue.poll() ?: break
            val (cr, cc) = currPos
            val currCell = grid[cr][cc]

            if (currCell.apparatus == ApparatusType.Receiver) {
                receiverReached = true
                // Receiver receives fluid; collection termination
                continue
            }

            val openPorts = currCell.activePorts()
            if (openPorts.isEmpty()) {
                leakPos = currPos
                leakReason = "Dead-end fitting at [$cr, $cc]! Stream cannot proceed."
                break
            }

            for (port in openPorts) {
                val (nr, nc) = when (port) {
                    Direction.UP -> Pair(cr - 1, cc)
                    Direction.DOWN -> Pair(cr + 1, cc)
                    Direction.LEFT -> Pair(cr, cc - 1)
                    Direction.RIGHT -> Pair(cr, cc + 1)
                }

                // Check bounds: venting outside laboratory apparatus
                if (nr !in 0 until rows || nc !in 0 until cols) {
                    leakPos = currPos
                    leakReason = "Stream vented outside apparatus perimeter from [$cr, $cc]!"
                    break
                }

                val nextCell = grid[nr][nc]
                // Check if target slot is empty
                if (nextCell.apparatus == null) {
                    leakPos = Pair(nr, nc)
                    leakReason = "Open joint leaking! Fluid pouring onto empty bench space at [$nr, $nc]."
                    break
                }

                // Check if target cell has corresponding open port facing back
                val expectedInbound = port.opposite()
                val nextPorts = nextCell.activePorts()
                if (!nextPorts.contains(expectedInbound)) {
                    leakPos = Pair(nr, nc)
                    leakReason = "Mismatched joint at [$nr, $nc]! Port does not align with incoming stream from [$cr, $cc]."
                    break
                }

                // Valid joint connection
                val nextPos = Pair(nr, nc)
                if (!visited.contains(nextPos)) {
                    visited.add(nextPos)
                    parentMap[nextPos] = currPos
                    orderedConnectedPath.add(nextPos)
                    queue.add(nextPos)
                }
            }

            if (leakPos != null) break
        }

        if (leakPos != null) {
            return FlowValidationResult(
                isSuccess = false,
                isLeak = true,
                leakTilePos = leakPos,
                leakReason = leakReason,
                connectedPath = orderedConnectedPath,
                visitedCells = visited
            )
        }

        if (!receiverReached) {
            return FlowValidationResult(
                isSuccess = false,
                isLeak = true,
                leakTilePos = orderedConnectedPath.lastOrNull() ?: sourcePos,
                leakReason = "Chemical flow did not reach the collection Receiver flask at [${receiverPos.first}, ${receiverPos.second}]!",
                connectedPath = orderedConnectedPath,
                visitedCells = visited
            )
        }

        // Trace back path from Receiver to HeatFlask
        val path = mutableListOf<Pair<Int, Int>>()
        var curr: Pair<Int, Int>? = receiverPos
        while (curr != null) {
            path.add(0, curr)
            curr = parentMap[curr]
        }

        val finalPath = if (path.firstOrNull() == sourcePos) path else orderedConnectedPath

        return FlowValidationResult(
            isSuccess = true,
            isLeak = false,
            leakTilePos = null,
            leakReason = "",
            connectedPath = finalPath,
            visitedCells = visited,
            totalScore = (1000 + finalPath.size * 60).coerceAtLeast(1000),
            yieldPercent = 98.8,
            starsEarned = 3
        )
    }
}
