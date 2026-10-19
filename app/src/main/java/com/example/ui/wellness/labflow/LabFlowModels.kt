package com.example.ui.wellness.labflow

enum class Direction {
    UP, DOWN, LEFT, RIGHT;

    companion object {
        val N get() = UP
        val S get() = DOWN
        val W get() = LEFT
        val E get() = RIGHT
    }

    fun opposite(): Direction = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }

    fun rotateClockwise(): Direction = when (this) {
        UP -> RIGHT
        RIGHT -> DOWN
        DOWN -> LEFT
        LEFT -> UP
    }

    fun toDegrees(): Float = when (this) {
        UP -> 0f
        RIGHT -> 90f
        DOWN -> 180f
        LEFT -> 270f
    }

    fun delta(): Pair<Int, Int> = when (this) {
        UP -> -1 to 0
        DOWN -> 1 to 0
        RIGHT -> 0 to 1
        LEFT -> 0 to -1
    }

    val deltaR: Int get() = delta().first
    val deltaC: Int get() = delta().second
}

enum class ApparatusType(
    val displayName: String,
    val description: String,
    val ports: Set<Direction>
) {
    Pipe(
        displayName = "Pipe",
        description = "Straight conduit joint (UP/DOWN)",
        ports = setOf(Direction.UP, Direction.DOWN)
    ),
    Corner(
        displayName = "Corner",
        description = "90° bent transfer joint (UP/RIGHT)",
        ports = setOf(Direction.UP, Direction.RIGHT)
    ),
    TSplit(
        displayName = "T-Split",
        description = "T-junction stream splitter (UP/LEFT/RIGHT)",
        ports = setOf(Direction.UP, Direction.LEFT, Direction.RIGHT)
    ),
    HeatFlask(
        displayName = "Heat Flask",
        description = "Round-bottom boiling flask on heating mantle",
        ports = setOf(Direction.UP)
    ),
    Vigreux(
        displayName = "Vigreux",
        description = "Fractional distillation column",
        ports = setOf(Direction.UP, Direction.DOWN)
    ),
    Condenser(
        displayName = "Condenser",
        description = "Vapor-to-liquid condenser",
        ports = setOf(Direction.UP, Direction.DOWN)
    ),
    Receiver(
        displayName = "Receiver",
        description = "Collection Erlenmeyer flask",
        ports = setOf(Direction.UP)
    );

    fun basePorts(): Set<Direction> = ports

    fun toTileType(): TileType = when (this) {
        Pipe -> TileType.STRAIGHT_PIPE
        Corner -> TileType.ELBOW_90
        TSplit -> TileType.T_JUNCTION
        HeatFlask -> TileType.FLASK_HEATED
        Vigreux -> TileType.VIGREUX_COLUMN
        Condenser -> TileType.CONDENSER_LIEBIG
        Receiver -> TileType.FLASK_RECEIVER
    }

    companion object {
        fun fromTileType(tileType: TileType): ApparatusType? = when (tileType) {
            TileType.STRAIGHT_PIPE -> Pipe
            TileType.ELBOW_90 -> Corner
            TileType.T_JUNCTION -> TSplit
            TileType.FLASK_HEATED, TileType.SOURCE_FLASK -> HeatFlask
            TileType.VIGREUX_COLUMN -> Vigreux
            TileType.CONDENSER_LIEBIG -> Condenser
            TileType.FLASK_RECEIVER, TileType.TARGET_PRODUCT, TileType.TARGET_WASTE -> Receiver
            else -> null
        }
    }
}

data class GridCell(
    val x: Int,
    val y: Int,
    var apparatus: ApparatusType? = null,
    var rotationDegrees: Int = 0,
    val isFixed: Boolean = false,
    val hasFluid: Boolean = false,
    val isLeak: Boolean = false
) {
    /**
     * Calculates the active ports based on the current rotationDegrees.
     */
    fun activePorts(): Set<Direction> {
        val base = apparatus?.ports ?: return emptySet()
        val steps = ((rotationDegrees / 90) % 4 + 4) % 4
        return base.map { dir ->
            var rotated = dir
            repeat(steps) { rotated = rotated.rotateClockwise() }
            rotated
        }.toSet()
    }

    fun rotate90(): GridCell {
        return copy(rotationDegrees = (rotationDegrees + 90) % 360)
    }

    fun toGridTile(id: String = "${x}_${y}", locked: Boolean = isFixed, state: TileFluidState = TileFluidState()): GridTile {
        return GridTile(
            id = id,
            row = x,
            col = y,
            type = apparatus?.toTileType() ?: TileType.EMPTY,
            rotation = rotationDegrees,
            locked = locked,
            state = state.copy(hasFluid = hasFluid)
        )
    }
}

data class FlowValidationResult(
    val isSuccess: Boolean,
    val isLeak: Boolean,
    val leakTilePos: Pair<Int, Int>? = null,
    val leakReason: String = "",
    val connectedPath: List<Pair<Int, Int>> = emptyList(),
    val visitedCells: Set<Pair<Int, Int>> = emptySet(),
    val totalScore: Int = 1000,
    val yieldPercent: Double = 98.5,
    val starsEarned: Int = 3
)

enum class PhysicalPhase {
    VAPOR,          // Rising gas from heated flask or vigreux column (dy <= 0)
    LIQUID_HOMO,    // Homogeneous liquid (gravity dy >= 0 or pump)
    LIQUID_ORGANIC, // Light organic phase
    LIQUID_AQUEOUS  // Heavy aqueous phase
}

enum class FailureType {
    NONE,
    LEAK_DISCONNECTED,
    LEAK_MISMATCHED_JOINT,
    LIQUID_STAGNATION_FLOODING, // Liquid trying to flow upwards without peristaltic pump
    VAPOR_BUOYANCY_VIOLATION,   // Vapor trying to flow downwards without vacuum pump
    OVERPRESSURE_BURST,         // Heated closed-loop system without exhaust or open target
    CONDENSER_INLET_INVALID     // Condenser inlet orientation invalid
}

enum class PathType(val label: String, val bonusDescription: String, val badgeColor: Long) {
    STANDARD("Standard Path", "Base synthesis score", 0xFF10B981),
    HIGH_PURITY("High Purity Path", "Vigreux Column: +Purity & Yield Bonus (+250 pts)", 0xFF8B5CF6),
    ENERGY_SAVER_VACUUM("Energy-Saver Vacuum Path", "Vacuum Adapter: +Low-Temp Speed Bonus (+300 pts)", 0xFF06B6D4)
}

enum class TileType(val displayName: String, val description: String) {
    EMPTY("Empty Grid Slot", "No glassware installed"),
    STRAIGHT_PIPE("Conduit Adapter", "Bi-directional standard ground-glass conduit"),
    ELBOW_90("90° Bent Joint", "Corner transfer joint for stream redirection"),
    T_JUNCTION("T-Bore Distillation Adapter", "Distributes stream into two branches"),
    FOUR_WAY("4-Way Vacuum Manifold", "Quad-port stream distribution manifold"),
    THREE_WAY_STOPCOCK("3-Way PTFE Stopcock", "Diverts flow between straight and bypass branches"),
    CONDENSER_LIEBIG("Liebig Condenser", "Water-jacketed vapor-to-liquid condenser (outputs liquid downwards)"),
    SEP_FUNNEL("Separatory Funnel", "Separates organic light phase (side) from aqueous heavy phase (bottom)"),
    DRYING_TUBE_TRAP("Desiccant Drying Tube", "Anhydrous calcium chloride moisture trap"),
    SOURCE_FLASK("Boiling Flask (Source)", "Round bottom boiling flask with heating mantle (generates rising vapor)"),
    TARGET_PRODUCT("Organic Product Flask", "Receiving Erlenmeyer collection flask"),
    TARGET_WASTE("Aqueous Waste Flask", "Heavy phase waste collection receptacle"),
    // NEW EXPANDED GLASSWARE TILES
    FLASK_HEATED("Heated Flask", "Generates rising vapor upwards (-Y direction)"),
    PUMP_PERISTALTIC("Peristaltic Pump", "Forces liquid upward against gravity (+Y to -Y)"),
    VIGREUX_COLUMN("Vigreux Column", "Vertical fractional distillation column with glass indentations (+Purity)"),
    ADAPTER_CLAISEN("Claisen Adapter", "Dual-top branching splitter for multi-neck distillation"),
    VACUUM_ADAPTER("Vacuum Adapter", "Take-off tube with vacuum port allowing low-temp vapor flow (+Speed)"),
    FLASK_RECEIVER("Receiver Flask", "Precision collection flask with volume meniscus tracking");

    fun basePorts(): Set<Direction> = when (this) {
        EMPTY -> emptySet()
        STRAIGHT_PIPE -> setOf(Direction.N, Direction.S)
        ELBOW_90 -> setOf(Direction.N, Direction.E)
        T_JUNCTION -> setOf(Direction.N, Direction.E, Direction.W)
        FOUR_WAY -> setOf(Direction.N, Direction.E, Direction.S, Direction.W)
        THREE_WAY_STOPCOCK -> setOf(Direction.N, Direction.S, Direction.E)
        CONDENSER_LIEBIG -> setOf(Direction.N, Direction.S)
        SEP_FUNNEL -> setOf(Direction.N, Direction.S, Direction.E)
        DRYING_TUBE_TRAP -> setOf(Direction.N, Direction.S)
        SOURCE_FLASK -> setOf(Direction.S)
        TARGET_PRODUCT -> setOf(Direction.N)
        TARGET_WASTE -> setOf(Direction.N)
        FLASK_HEATED -> setOf(Direction.N)
        PUMP_PERISTALTIC -> setOf(Direction.S, Direction.N) // In from S (bottom), pumps out to N (top)
        VIGREUX_COLUMN -> setOf(Direction.S, Direction.N)
        ADAPTER_CLAISEN -> setOf(Direction.S, Direction.N, Direction.E) // Bottom inlet, dual outlets
        VACUUM_ADAPTER -> setOf(Direction.N, Direction.S, Direction.E) // Top in, Bottom out, Side vacuum port
        FLASK_RECEIVER -> setOf(Direction.N)
    }
}

data class TileFluidState(
    val hasFluid: Boolean = false,
    val phase: String = "homogeneous", // "homogeneous", "organic", "aqueous", "vapor"
    val physicalPhase: PhysicalPhase = PhysicalPhase.LIQUID_HOMO,
    val colorHex: Long = 0xFF10B981,
    val flowProgress: Float = 0f,
    val activeOutput: Direction? = null,
    val entryDirection: Direction? = null,
    val exitDirection: Direction? = null,
    val isStopcockOpen: Boolean = true
)

data class GridTile(
    val id: String,
    val row: Int,
    val col: Int,
    val type: TileType,
    val rotation: Int = 0, // 0, 90, 180, 270
    val locked: Boolean = false,
    val state: TileFluidState = TileFluidState()
) {
    fun activePorts(): Set<Direction> {
        val base = type.basePorts()
        val steps = (rotation / 90) % 4
        return base.map { dir ->
            var rotated = dir
            repeat(steps) { rotated = rotated.rotateClockwise() }
            rotated
        }.toSet()
    }

    fun rotatedClockwise(): GridTile {
        if (locked) return this
        val newRot = (rotation + 90) % 360
        return copy(rotation = newRot)
    }
}

enum class GameStatus {
    IDLE,
    FLOWING,
    LEAK_DETECTED,
    SUCCESS
}

enum class LabGameMode(val title: String, val icon: String, val description: String) {
    CAMPAIGN("Campaign", "🧪", "Standard organic synthesis laboratory stages"),
    DAILY("Daily Challenge", "🔥", "Deterministic daily synthesis puzzle & streak"),
    LAB_RUSH("Lab Rush (60s)", "⚡", "Rapid-fire 60s synthesis circuit blitz"),
    SANDBOX("Free Sandbox", "🔬", "Design & test custom reaction apparatus")
}

data class GlasswareSpec(
    val type: TileType,
    val name: String,
    val jointSize: String,
    val maxTemp: String,
    val chemistryRole: String,
    val laboratoryUsage: String
)

data class FlowResult(
    val isSuccess: Boolean,
    val isLeak: Boolean,
    val failureType: FailureType = FailureType.NONE,
    val leakTilePos: Pair<Int, Int>? = null,
    val leakReason: String = "",
    val connectedPath: List<Pair<Int, Int>> = emptyList(),
    val productReached: Boolean = false,
    val wasteReached: Boolean = false,
    val pathType: PathType = PathType.STANDARD,
    val purityBonus: Int = 0,
    val speedBonus: Int = 0,
    val totalScore: Int = 1000,
    val yieldPercent: Double = 95.0,
    val purityPercent: Double = 98.0,
    val starsEarned: Int = 3
)

data class MoleculeTrivia(
    val name: String,
    val formula: String,
    val molarMass: String,
    val category: String,
    val trivia: String,
    val practicalUse: String
)

data class PuzzleLevel(
    val id: String,
    val title: String,
    val subtitle: String,
    val rows: Int,
    val cols: Int,
    val tiles: List<GridTile>,
    val targetExplanation: String,
    val hasSepFunnel: Boolean = false,
    val parRotations: Int = 8,
    val chemicalTarget: String = "Purified Distillate",
    val targetFormula: String = "C₂H₅OH",
    val solutionRotations: Map<String, Int> = emptyMap()
)
