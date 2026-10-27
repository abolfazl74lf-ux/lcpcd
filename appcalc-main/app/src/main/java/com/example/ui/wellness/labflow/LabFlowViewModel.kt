package com.example.ui.wellness.labflow

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class LabFlowUiState(
    val gameMode: LabGameMode = LabGameMode.SANDBOX,
    val currentLevel: PuzzleLevel? = null,
    val currentLevelId: String = "architect_sandbox",
    val levelTitle: String = "LabFlow: Apparatus Architect",
    val levelSubtitle: String = "Connect HeatFlask [4,0] to Receiver [4,4]",
    val targetExplanation: String = "Tap glassware from the palette, then tap empty grid slots to place it. Tap placed glassware to rotate 90° clockwise. Once connected, tap 'Start Flow' to test!",
    val rows: Int = 5,
    val cols: Int = 5,
    val grid: List<List<GridTile>> = emptyList(),
    // Core 5x5 Architect models
    val architectGrid: List<List<GridCell>> = emptyList(),
    val selectedPaletteItem: ApparatusType? = ApparatusType.Pipe,
    val gameStatus: GameStatus = GameStatus.IDLE,
    val failureType: FailureType = FailureType.NONE,
    val leakTilePos: Pair<Int, Int>? = null,
    val leakReason: String = "",
    val pathType: PathType = PathType.STANDARD,
    val purityBonus: Int = 0,
    val speedBonus: Int = 0,
    val totalScore: Int = 1000,
    val yieldPercent: Double = 95.0,
    val purityPercent: Double = 98.0,
    val starsEarned: Int = 0,
    val rotationCount: Int = 0,
    val elapsedSeconds: Int = 0,
    val streakCount: Int = 0,
    val lastCompletedDate: String = "",
    val isDailyCompletedToday: Boolean = false,
    val moleculeOfTheDay: MoleculeTrivia? = null,
    val isAudioEnabled: Boolean = true,
    val selectedLevelIndex: Int = 1, // 1..6 for Campaign, 0 for Daily
    val levelStars: Map<String, Int> = emptyMap(),
    val levelHighScores: Map<String, Int> = emptyMap(),
    val showPortAlignmentHints: Boolean = false,
    val hintHighlightedTile: Pair<Int, Int>? = null,
    val hintMessage: String? = null,
    // Lab Rush Mode state
    val rushRemainingSeconds: Int = 60,
    val rushScore: Int = 0,
    val rushRoundsCleared: Int = 0,
    val isRushActive: Boolean = false,
    val rushGameOver: Boolean = false,
    // Free Sandbox Mode state
    val sandboxSelectedTileType: TileType = TileType.STRAIGHT_PIPE,
    // Handbook Dialog
    val showHandbookDialog: Boolean = false,
    val handbookTab: Int = 0
)

class LabFlowViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("lab_flow_prefs", Context.MODE_PRIVATE)
    private val audio = LabFlowAudioSynthesizer()

    private val _uiState = MutableStateFlow(LabFlowUiState())
    val uiState: StateFlow<LabFlowUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var flowJob: Job? = null
    private var rushCountdownJob: Job? = null

    init {
        loadPersistedStats()
        // Default to Apparatus Architect 5x5 mode for immediate gameplay
        loadSandbox()
    }

    private fun getTodayDateString(): String {
        return try {
            LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: Exception) {
            "2026-09-21"
        }
    }

    private fun loadPersistedStats() {
        val streak = prefs.getInt("lab_flow_streak", 0)
        val lastDate = prefs.getString("lab_flow_last_date", "") ?: ""
        val today = getTodayDateString()
        val isCompletedToday = lastDate == today
        val molecule = LabFlowEngine.getMoleculeForDate(today)

        // Load star ratings & highscores for all levels
        val starsMap = mutableMapOf<String, Int>()
        val highScoresMap = mutableMapOf<String, Int>()
        for (i in 1..6) {
            val lvlId = "lvl_$i"
            starsMap[lvlId] = prefs.getInt("stars_$lvlId", 0)
            highScoresMap[lvlId] = prefs.getInt("highscore_$lvlId", 0)
        }
        starsMap["daily"] = prefs.getInt("stars_daily", 0)

        _uiState.update {
            it.copy(
                streakCount = streak,
                lastCompletedDate = lastDate,
                isDailyCompletedToday = isCompletedToday,
                moleculeOfTheDay = molecule,
                levelStars = starsMap,
                levelHighScores = highScoresMap
            )
        }
    }

    fun setGameMode(mode: LabGameMode) {
        if (_uiState.value.gameMode == mode) return
        resetApparatusState()
        _uiState.update { it.copy(gameMode = mode, hintHighlightedTile = null, hintMessage = null) }

        when (mode) {
            LabGameMode.CAMPAIGN -> loadLevel(1)
            LabGameMode.DAILY -> loadDailyChallenge()
            LabGameMode.LAB_RUSH -> startLabRush()
            LabGameMode.SANDBOX -> loadSandbox()
        }
    }

    fun loadDailyChallenge() {
        resetApparatusState()
        val today = getTodayDateString()
        val puzzle = LabFlowEngine.generateDailyPuzzle(today)
        val molecule = LabFlowEngine.getMoleculeForDate(today)

        val grid2D = List(puzzle.rows) { r ->
            List(puzzle.cols) { c ->
                puzzle.tiles.find { it.row == r && it.col == c }
                    ?: GridTile("${r}_$c", r, c, TileType.EMPTY)
            }
        }

        _uiState.update {
            it.copy(
                gameMode = LabGameMode.DAILY,
                currentLevel = puzzle,
                currentLevelId = puzzle.id,
                levelTitle = puzzle.title,
                levelSubtitle = puzzle.subtitle,
                targetExplanation = puzzle.targetExplanation,
                rows = puzzle.rows,
                cols = puzzle.cols,
                grid = grid2D,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = 0,
                elapsedSeconds = 0,
                moleculeOfTheDay = molecule,
                selectedLevelIndex = 0,
                hintHighlightedTile = null,
                hintMessage = null
            )
        }
        startTimer()
    }

    fun loadLevel(levelIndex: Int) {
        if (levelIndex == 0) {
            loadDailyChallenge()
            return
        }
        resetApparatusState()
        val levels = LabFlowEngine.getBuiltInLevels()
        val lvl = levels.getOrElse(levelIndex - 1) { levels.first() }

        val grid2D = List(lvl.rows) { r ->
            List(lvl.cols) { c ->
                lvl.tiles.find { it.row == r && it.col == c }
                    ?: GridTile("${r}_$c", r, c, TileType.EMPTY)
            }
        }

        _uiState.update {
            it.copy(
                gameMode = LabGameMode.CAMPAIGN,
                currentLevel = lvl,
                currentLevelId = lvl.id,
                levelTitle = lvl.title,
                levelSubtitle = lvl.subtitle,
                targetExplanation = lvl.targetExplanation,
                rows = lvl.rows,
                cols = lvl.cols,
                grid = grid2D,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = 0,
                elapsedSeconds = 0,
                selectedLevelIndex = levelIndex,
                hintHighlightedTile = null,
                hintMessage = null
            )
        }
        startTimer()
    }

    fun loadNextLevel() {
        val nextIdx = _uiState.value.selectedLevelIndex + 1
        if (nextIdx <= 6) {
            loadLevel(nextIdx)
        } else {
            loadLevel(1)
        }
    }

    fun startLabRush() {
        resetApparatusState()
        val puzzle = LabFlowEngine.generateRushPuzzle(1)
        val grid2D = List(puzzle.rows) { r ->
            List(puzzle.cols) { c ->
                puzzle.tiles.find { it.row == r && it.col == c }
                    ?: GridTile("${r}_$c", r, c, TileType.EMPTY)
            }
        }

        _uiState.update {
            it.copy(
                gameMode = LabGameMode.LAB_RUSH,
                currentLevel = puzzle,
                currentLevelId = puzzle.id,
                levelTitle = puzzle.title,
                levelSubtitle = puzzle.subtitle,
                targetExplanation = puzzle.targetExplanation,
                rows = puzzle.rows,
                cols = puzzle.cols,
                grid = grid2D,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = 0,
                elapsedSeconds = 0,
                rushRemainingSeconds = 60,
                rushScore = 0,
                rushRoundsCleared = 0,
                isRushActive = true,
                rushGameOver = false,
                hintHighlightedTile = null,
                hintMessage = null
            )
        }

        rushCountdownJob?.cancel()
        rushCountdownJob = viewModelScope.launch {
            while (_uiState.value.rushRemainingSeconds > 0) {
                delay(1000)
                _uiState.update {
                    val remaining = it.rushRemainingSeconds - 1
                    if (remaining <= 0) {
                        it.copy(rushRemainingSeconds = 0, rushGameOver = true, isRushActive = false)
                    } else {
                        it.copy(rushRemainingSeconds = remaining)
                    }
                }
            }
        }
    }

    fun createDefaultArchitectGrid(): List<List<GridCell>> {
        return List(5) { r ->
            List(5) { c ->
                when {
                    r == 4 && c == 0 -> GridCell(4, 0, ApparatusType.HeatFlask, rotationDegrees = 0, isFixed = true)
                    r == 4 && c == 4 -> GridCell(4, 4, ApparatusType.Receiver, rotationDegrees = 0, isFixed = true)
                    else -> GridCell(r, c, null, rotationDegrees = 0)
                }
            }
        }
    }

    private fun loadSandbox() {
        resetApparatusState()
        val archGrid = createDefaultArchitectGrid()
        val grid2D = archGrid.map { row -> row.map { it.toGridTile() } }

        _uiState.update {
            it.copy(
                gameMode = LabGameMode.SANDBOX,
                currentLevel = null,
                currentLevelId = "architect_sandbox",
                levelTitle = "LabFlow: Apparatus Architect",
                levelSubtitle = "Connect HeatFlask [4,0] to Receiver [4,4]",
                targetExplanation = "Tap glassware from the palette, then tap empty grid slots to place it. Tap placed glassware to rotate 90° clockwise. Once connected, tap 'Start Flow' to test!",
                rows = 5,
                cols = 5,
                grid = grid2D,
                architectGrid = archGrid,
                selectedPaletteItem = it.selectedPaletteItem ?: ApparatusType.Pipe,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = 0,
                elapsedSeconds = 0,
                hintHighlightedTile = null,
                hintMessage = null
            )
        }
    }

    fun selectPaletteItem(apparatus: ApparatusType) {
        _uiState.update {
            it.copy(
                selectedPaletteItem = apparatus,
                sandboxSelectedTileType = apparatus.toTileType()
            )
        }
    }

    fun setSandboxTileType(type: TileType) {
        val app = ApparatusType.fromTileType(type)
        _uiState.update {
            it.copy(
                sandboxSelectedTileType = type,
                selectedPaletteItem = app ?: it.selectedPaletteItem
            )
        }
    }

    fun clearSandbox() {
        resetArchitectGrid()
    }

    fun resetArchitectGrid() {
        flowJob?.cancel()
        val archGrid = createDefaultArchitectGrid()
        val grid2D = archGrid.map { row -> row.map { it.toGridTile() } }
        _uiState.update {
            it.copy(
                architectGrid = archGrid,
                grid = grid2D,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = 0
            )
        }
    }

    fun onArchitectCellClick(x: Int, y: Int) {
        if (_uiState.value.gameStatus == GameStatus.FLOWING) return

        val state = _uiState.value
        val currentArch = state.architectGrid
        if (currentArch.isEmpty() || x !in currentArch.indices || y !in currentArch[0].indices) {
            return
        }

        val cell = currentArch[x][y]
        val paletteItem = state.selectedPaletteItem

        if (state.isAudioEnabled) {
            audio.playClampSnap()
        }

        val updatedArch: List<List<GridCell>>

        if (cell.apparatus == null) {
            // Tap on Empty Cell -> place selected apparatus with 0 degree rotation
            if (paletteItem == null) return
            updatedArch = currentArch.mapIndexed { r, rowList ->
                rowList.mapIndexed { c, item ->
                    if (r == x && c == y) {
                        item.copy(apparatus = paletteItem, rotationDegrees = 0, hasFluid = false, isLeak = false)
                    } else {
                        item.copy(hasFluid = false, isLeak = false)
                    }
                }
            }
        } else {
            // Tap on Occupied Cell -> rotate by adding 90 degrees to rotationDegrees
            updatedArch = currentArch.mapIndexed { r, rowList ->
                rowList.mapIndexed { c, item ->
                    if (r == x && c == y) {
                        item.rotate90().copy(hasFluid = false, isLeak = false)
                    } else {
                        item.copy(hasFluid = false, isLeak = false)
                    }
                }
            }
        }

        val grid2D = updatedArch.map { row -> row.map { it.toGridTile() } }

        _uiState.update {
            it.copy(
                architectGrid = updatedArch,
                grid = grid2D,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = it.rotationCount + 1
            )
        }
    }

    fun onTileClick(row: Int, col: Int) {
        if (_uiState.value.gameStatus == GameStatus.FLOWING) return

        if (_uiState.value.gameMode == LabGameMode.SANDBOX || _uiState.value.architectGrid.isNotEmpty()) {
            onArchitectCellClick(row, col)
            return
        }

        val state = _uiState.value
        val currentGrid = state.grid
        val tile = currentGrid.getOrNull(row)?.getOrNull(col) ?: return

        if (tile.locked || tile.type == TileType.EMPTY) return

        // Audio snap
        if (state.isAudioEnabled) {
            audio.playClampSnap()
        }

        // Rotate tile 90 degrees clockwise and reset fluid states
        val updatedGrid = currentGrid.mapIndexed { r, rowList ->
            rowList.mapIndexed { c, item ->
                if (r == row && c == col) {
                    item.rotatedClockwise().copy(
                        state = item.state.copy(hasFluid = false)
                    )
                } else {
                    item.copy(state = item.state.copy(hasFluid = false))
                }
            }
        }

        // Clear hint highlight if user rotated the hinted tile
        val clearHint = state.hintHighlightedTile == Pair(row, col)

        _uiState.update {
            it.copy(
                grid = updatedGrid,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = "",
                rotationCount = it.rotationCount + 1,
                hintHighlightedTile = if (clearHint) null else it.hintHighlightedTile,
                hintMessage = if (clearHint) null else it.hintMessage
            )
        }
    }

    fun togglePortAlignmentHints() {
        _uiState.update { it.copy(showPortAlignmentHints = !it.showPortAlignmentHints) }
    }

    fun provideHint() {
        val state = _uiState.value
        val level = state.currentLevel
        if (level == null) {
            _uiState.update { it.copy(hintMessage = "Sandbox mode: Connect glassware from flask to receiver.") }
            return
        }

        val hintPos = LabFlowEngine.findHintTile(state.grid, level)
        if (hintPos != null) {
            val tile = state.grid[hintPos.first][hintPos.second]
            _uiState.update {
                it.copy(
                    hintHighlightedTile = hintPos,
                    hintMessage = "Hint: Rotate ${tile.type.displayName} at (${hintPos.first}, ${hintPos.second}) to connect the stream!"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    hintHighlightedTile = null,
                    hintMessage = "All fittings are aligned! Tap 'Start Flow' to synthesize."
                )
            }
        }
    }

    fun openHandbook(tab: Int = 0) {
        _uiState.update { it.copy(showHandbookDialog = true, handbookTab = tab) }
    }

    fun closeHandbook() {
        _uiState.update { it.copy(showHandbookDialog = false) }
    }

    fun startArchitectFlow() {
        val state = _uiState.value
        if (state.gameStatus == GameStatus.FLOWING) return

        flowJob?.cancel()
        _uiState.update { it.copy(gameStatus = GameStatus.FLOWING, leakTilePos = null, leakReason = "") }

        flowJob = viewModelScope.launch {
            val grid = _uiState.value.architectGrid
            val result = LabFlowEngine.validateArchitectFlow(grid)

            // Progressively animate fluid along connected path
            for (stepIndex in result.connectedPath.indices) {
                val pos = result.connectedPath[stepIndex]
                val prevPos = if (stepIndex > 0) result.connectedPath[stepIndex - 1] else null
                val nextPos = if (stepIndex < result.connectedPath.size - 1) result.connectedPath[stepIndex + 1] else null

                val entryDir = if (prevPos != null) {
                    when {
                        pos.first > prevPos.first -> Direction.UP
                        pos.first < prevPos.first -> Direction.DOWN
                        pos.second > prevPos.second -> Direction.LEFT
                        else -> Direction.RIGHT
                    }
                } else null

                val exitDir = if (nextPos != null) {
                    when {
                        nextPos.first > pos.first -> Direction.DOWN
                        nextPos.first < pos.first -> Direction.UP
                        nextPos.second > pos.second -> Direction.RIGHT
                        else -> Direction.LEFT
                    }
                } else null

                if (_uiState.value.isAudioEnabled) {
                    audio.playLiquidDrip()
                }

                _uiState.update { current ->
                    val newArch = current.architectGrid.mapIndexed { r, rowList ->
                        rowList.mapIndexed { c, cell ->
                            if (r == pos.first && c == pos.second) {
                                cell.copy(hasFluid = true, isLeak = false)
                            } else cell
                        }
                    }
                    val newTiles = current.grid.mapIndexed { r, rowList ->
                        rowList.mapIndexed { c, tile ->
                            if (r == pos.first && c == pos.second) {
                                tile.copy(
                                    state = tile.state.copy(
                                        hasFluid = true,
                                        entryDirection = entryDir,
                                        exitDirection = exitDir
                                    )
                                )
                            } else tile
                        }
                    }
                    current.copy(architectGrid = newArch, grid = newTiles)
                }
                delay(220)
            }

            if (result.isSuccess) {
                if (_uiState.value.isAudioEnabled) {
                    audio.playSuccessChime()
                }
                _uiState.update {
                    it.copy(
                        gameStatus = GameStatus.SUCCESS,
                        failureType = FailureType.NONE,
                        totalScore = result.totalScore,
                        yieldPercent = result.yieldPercent,
                        starsEarned = result.starsEarned,
                        leakTilePos = null,
                        leakReason = ""
                    )
                }
            } else {
                if (_uiState.value.isAudioEnabled) {
                    audio.playLeakWarning()
                }
                val leakPos = result.leakTilePos
                _uiState.update { current ->
                    val newArch = current.architectGrid.mapIndexed { r, rowList ->
                        rowList.mapIndexed { c, cell ->
                            if (leakPos != null && r == leakPos.first && c == leakPos.second) {
                                cell.copy(isLeak = true)
                            } else cell
                        }
                    }
                    current.copy(
                        architectGrid = newArch,
                        gameStatus = GameStatus.LEAK_DETECTED,
                        leakTilePos = leakPos,
                        leakReason = result.leakReason
                    )
                }
            }
        }
    }

    fun drainArchitectFlow() {
        flowJob?.cancel()
        val clearedArch = _uiState.value.architectGrid.map { rowList ->
            rowList.map { it.copy(hasFluid = false, isLeak = false) }
        }
        val clearedTiles = _uiState.value.grid.map { rowList ->
            rowList.map { it.copy(state = it.state.copy(hasFluid = false)) }
        }
        _uiState.update {
            it.copy(
                architectGrid = clearedArch,
                grid = clearedTiles,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = ""
            )
        }
    }

    fun startFlowSimulation() {
        if (_uiState.value.gameMode == LabGameMode.SANDBOX || _uiState.value.architectGrid.isNotEmpty()) {
            startArchitectFlow()
            return
        }

        val state = _uiState.value
        if (state.gameStatus == GameStatus.FLOWING) return

        flowJob?.cancel()
        _uiState.update { it.copy(gameStatus = GameStatus.FLOWING, leakTilePos = null, leakReason = "") }

        flowJob = viewModelScope.launch {
            val grid = _uiState.value.grid
            val rows = _uiState.value.rows
            val cols = _uiState.value.cols
            val lvl = _uiState.value.currentLevel
            val rotations = _uiState.value.rotationCount
            val elapsed = _uiState.value.elapsedSeconds

            val flowResult = LabFlowEngine.validateAndTraceFlow(
                grid = grid,
                rows = rows,
                cols = cols,
                level = lvl,
                rotations = rotations,
                elapsedSeconds = elapsed
            )

            // Animate progressive flow step-by-step through connected path
            val path = flowResult.connectedPath
            for (stepIndex in path.indices) {
                val pos = path[stepIndex]
                val prevPos = if (stepIndex > 0) path[stepIndex - 1] else null
                val nextPos = if (stepIndex < path.size - 1) path[stepIndex + 1] else null

                val entryDir = if (prevPos != null) {
                    when {
                        pos.first > prevPos.first -> Direction.N
                        pos.first < prevPos.first -> Direction.S
                        pos.second > prevPos.second -> Direction.W
                        else -> Direction.E
                    }
                } else null

                val exitDir = if (nextPos != null) {
                    when {
                        nextPos.first > pos.first -> Direction.S
                        nextPos.first < pos.first -> Direction.N
                        nextPos.second > pos.second -> Direction.E
                        else -> Direction.W
                    }
                } else null

                if (_uiState.value.isAudioEnabled) {
                    audio.playLiquidDrip()
                }

                _uiState.update { current ->
                    val newGrid = current.grid.mapIndexed { r, rowList ->
                        rowList.mapIndexed { c, tile ->
                            if (r == pos.first && c == pos.second) {
                                val phase = when (tile.type) {
                                    TileType.TARGET_PRODUCT, TileType.FLASK_RECEIVER -> "organic"
                                    TileType.TARGET_WASTE -> "aqueous"
                                    TileType.FLASK_HEATED, TileType.SOURCE_FLASK, TileType.VIGREUX_COLUMN -> "vapor"
                                    else -> "homogeneous"
                                }
                                val physPhase = when (tile.type) {
                                    TileType.FLASK_HEATED, TileType.SOURCE_FLASK, TileType.VIGREUX_COLUMN -> PhysicalPhase.VAPOR
                                    TileType.TARGET_WASTE -> PhysicalPhase.LIQUID_AQUEOUS
                                    TileType.TARGET_PRODUCT, TileType.FLASK_RECEIVER -> PhysicalPhase.LIQUID_ORGANIC
                                    else -> PhysicalPhase.LIQUID_HOMO
                                }
                                tile.copy(
                                    state = tile.state.copy(
                                        hasFluid = true,
                                        phase = phase,
                                        physicalPhase = physPhase,
                                        entryDirection = entryDir,
                                        exitDirection = exitDir
                                    )
                                )
                            } else {
                                tile
                            }
                        }
                    }
                    current.copy(grid = newGrid)
                }
                delay(300)
            }

            // Outcome
            if (flowResult.isSuccess) {
                timerJob?.cancel()
                if (_uiState.value.isAudioEnabled) {
                    audio.playSuccessChime()
                }

                if (_uiState.value.gameMode == LabGameMode.LAB_RUSH) {
                    // Lab rush mode bonus: +15 seconds, +points, load next puzzle
                    val bonusScore = flowResult.totalScore + 250
                    val newRemaining = (_uiState.value.rushRemainingSeconds + 15).coerceAtMost(90)
                    val newRounds = _uiState.value.rushRoundsCleared + 1
                    _uiState.update {
                        it.copy(
                            gameStatus = GameStatus.SUCCESS,
                            rushRemainingSeconds = newRemaining,
                            rushScore = it.rushScore + bonusScore,
                            rushRoundsCleared = newRounds,
                            totalScore = it.rushScore + bonusScore
                        )
                    }
                    delay(1200)
                    if (_uiState.value.isRushActive && !_uiState.value.rushGameOver) {
                        val nextPuzzle = LabFlowEngine.generateRushPuzzle(newRounds + 1)
                        val grid2D = List(nextPuzzle.rows) { r ->
                            List(nextPuzzle.cols) { c ->
                                nextPuzzle.tiles.find { it.row == r && it.col == c }
                                    ?: GridTile("${r}_$c", r, c, TileType.EMPTY)
                            }
                        }
                        _uiState.update {
                            it.copy(
                                currentLevel = nextPuzzle,
                                currentLevelId = nextPuzzle.id,
                                levelTitle = nextPuzzle.title,
                                rows = nextPuzzle.rows,
                                cols = nextPuzzle.cols,
                                grid = grid2D,
                                gameStatus = GameStatus.IDLE,
                                rotationCount = 0
                            )
                        }
                    }
                } else {
                    recordVictory(flowResult)
                    _uiState.update {
                        it.copy(
                            gameStatus = GameStatus.SUCCESS,
                            failureType = FailureType.NONE,
                            pathType = flowResult.pathType,
                            purityBonus = flowResult.purityBonus,
                            speedBonus = flowResult.speedBonus,
                            totalScore = flowResult.totalScore,
                            yieldPercent = flowResult.yieldPercent,
                            purityPercent = flowResult.purityPercent,
                            starsEarned = flowResult.starsEarned
                        )
                    }
                }
            } else {
                if (_uiState.value.isAudioEnabled) {
                    audio.playLeakWarning()
                }
                _uiState.update {
                    it.copy(
                        gameStatus = GameStatus.LEAK_DETECTED,
                        failureType = flowResult.failureType,
                        leakTilePos = flowResult.leakTilePos,
                        leakReason = flowResult.leakReason.ifEmpty { "Chemical stream disconnected! Check joint fittings." }
                    )
                }
            }
        }
    }

    fun resetApparatus() {
        if (_uiState.value.gameMode == LabGameMode.SANDBOX || _uiState.value.architectGrid.isNotEmpty()) {
            drainArchitectFlow()
            return
        }
        flowJob?.cancel()
        val currentGrid = _uiState.value.grid
        val clearedGrid = currentGrid.map { rowList ->
            rowList.map { tile ->
                tile.copy(state = tile.state.copy(hasFluid = false))
            }
        }
        _uiState.update {
            it.copy(
                grid = clearedGrid,
                gameStatus = GameStatus.IDLE,
                leakTilePos = null,
                leakReason = ""
            )
        }
    }

    fun toggleAudio() {
        _uiState.update { it.copy(isAudioEnabled = !it.isAudioEnabled) }
    }

    private fun recordVictory(flowResult: FlowResult) {
        val levelId = _uiState.value.currentLevelId
        val currentStars = _uiState.value.levelStars[levelId] ?: 0
        val newStars = maxOf(currentStars, flowResult.starsEarned)

        val currentHighScore = _uiState.value.levelHighScores[levelId] ?: 0
        val newHighScore = maxOf(currentHighScore, flowResult.totalScore)

        prefs.edit()
            .putInt("stars_$levelId", newStars)
            .putInt("highscore_$levelId", newHighScore)
            .apply()

        val updatedStars = _uiState.value.levelStars.toMutableMap()
        updatedStars[levelId] = newStars
        val updatedHighScores = _uiState.value.levelHighScores.toMutableMap()
        updatedHighScores[levelId] = newHighScore

        _uiState.update {
            it.copy(
                levelStars = updatedStars,
                levelHighScores = updatedHighScores
            )
        }

        if (_uiState.value.gameMode == LabGameMode.DAILY) {
            val today = getTodayDateString()
            val lastDate = _uiState.value.lastCompletedDate
            val currentStreak = _uiState.value.streakCount

            val newStreak = if (lastDate.isEmpty()) {
                1
            } else {
                try {
                    val lastLocal = LocalDate.parse(lastDate)
                    val todayLocal = LocalDate.parse(today)
                    if (lastLocal.plusDays(1) == todayLocal) {
                        currentStreak + 1
                    } else if (lastLocal == todayLocal) {
                        currentStreak
                    } else {
                        1
                    }
                } catch (_: Exception) {
                    currentStreak + 1
                }
            }

            prefs.edit()
                .putInt("lab_flow_streak", newStreak)
                .putString("lab_flow_last_date", today)
                .apply()

            _uiState.update {
                it.copy(
                    streakCount = newStreak,
                    lastCompletedDate = today,
                    isDailyCompletedToday = true
                )
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    private fun resetApparatusState() {
        flowJob?.cancel()
        timerJob?.cancel()
        rushCountdownJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        flowJob?.cancel()
        rushCountdownJob?.cancel()
    }
}
