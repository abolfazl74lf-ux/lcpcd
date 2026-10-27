package com.example.ui.wellness.labflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabFlowEngineTest {

    @Test
    fun testBuiltInLevelsAreLoaded() {
        val levels = LabFlowEngine.getBuiltInLevels()
        assertEquals(6, levels.size)
        assertTrue(levels.all { it.tiles.isNotEmpty() })
        assertTrue(levels.all { it.parRotations > 0 })
        assertTrue(levels.all { it.chemicalTarget.isNotEmpty() })
    }

    @Test
    fun testLevel1CanBeSolvedWithSolutionMap() {
        val levels = LabFlowEngine.getBuiltInLevels()
        val level1 = levels.first()
        val solutionRotations = level1.solutionRotations

        // Orient tiles according to solution
        val solvedTiles = level1.tiles.map { tile ->
            val solRot = solutionRotations["${tile.row}_${tile.col}"] ?: tile.rotation
            tile.copy(rotation = solRot)
        }

        val grid2D = List(level1.rows) { r ->
            List(level1.cols) { c ->
                solvedTiles.find { it.row == r && it.col == c }
                    ?: GridTile("${r}_$c", r, c, TileType.EMPTY)
            }
        }

        val result = LabFlowEngine.validateAndTraceFlow(
            grid = grid2D,
            rows = level1.rows,
            cols = level1.cols,
            level = level1,
            rotations = level1.parRotations,
            elapsedSeconds = 15
        )

        assertTrue("Level 1 should flow successfully with solution configuration", result.isSuccess)
        assertTrue(result.productReached)
        assertEquals(3, result.starsEarned)
        assertTrue(result.yieldPercent >= 90.0)
        assertTrue(result.purityPercent >= 90.0)
    }

    @Test
    fun testDailyPuzzleGeneration() {
        val puzzle1 = LabFlowEngine.generateDailyPuzzle("2026-09-21")
        val puzzle2 = LabFlowEngine.generateDailyPuzzle("2026-09-21")
        val puzzle3 = LabFlowEngine.generateDailyPuzzle("2026-09-22")

        // Deterministic on same date
        assertEquals(puzzle1.title, puzzle2.title)
        assertEquals(puzzle1.tiles.size, puzzle2.tiles.size)

        // Trivia lookup
        val molecule = LabFlowEngine.getMoleculeForDate("2026-09-21")
        assertNotNull(molecule)
        assertTrue(molecule.formula.isNotEmpty())
    }

    @Test
    fun testRushPuzzleGeneration() {
        val rushRound1 = LabFlowEngine.generateRushPuzzle(1)
        assertEquals(4, rushRound1.rows)
        assertEquals(4, rushRound1.cols)
        assertTrue(rushRound1.tiles.isNotEmpty())

        val rushRound5 = LabFlowEngine.generateRushPuzzle(5)
        assertEquals(4, rushRound5.rows)
        assertEquals(4, rushRound5.cols)
    }

    @Test
    fun testGlasswareEncyclopedia() {
        val encyclopedia = LabFlowEngine.getGlasswareEncyclopedia()
        assertTrue(encyclopedia.size >= 8)
        assertTrue(encyclopedia.any { it.name.contains("Vigreux") })
        assertTrue(encyclopedia.any { it.name.contains("Condenser") })
        assertTrue(encyclopedia.any { it.name.contains("Separatory") })
    }

    @Test
    fun testHintFinderReturnsTileNeedingRotation() {
        val levels = LabFlowEngine.getBuiltInLevels()
        val level1 = levels.first()

        val grid2D = List(level1.rows) { r ->
            List(level1.cols) { c ->
                level1.tiles.find { it.row == r && it.col == c }
                    ?: GridTile("${r}_$c", r, c, TileType.EMPTY)
            }
        }

        val hint = LabFlowEngine.findHintTile(grid2D, level1)
        assertNotNull("Hint should identify a tile needing rotation", hint)
    }
}
