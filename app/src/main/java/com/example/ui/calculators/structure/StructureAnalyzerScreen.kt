package com.example.ui.calculators.structure

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.*

// ============================================================================
// 1. Core Constants & Strict Chemical Geometry Data Models
// ============================================================================

private const val BOND_LENGTH = 110f
private const val SNAP_RADIUS = 35f
private const val TRIM_RADIUS = 22f

data class Atom(
    val id: Int,
    val element: String = "C",
    val position: Offset,
    val showExplicitCarbon: Boolean = false,
    var charge: Int = 0
) {
    val pos: Offset get() = position
}

enum class BondType {
    SINGLE,
    DOUBLE,
    TRIPLE,
    WEDGE_UP,
    WEDGE_DOWN,
    DELOCALIZED,
    HYDROGEN
}

data class Bond(
    val id: Int,
    val atom1Id: Int,
    val atom2Id: Int,
    val type: BondType = BondType.SINGLE,
    var flipDoubleBond: Boolean = false
)

enum class ArrowType {
    STRAIGHT_REACTION,
    CURVED_MECHANISM,
    SMART_MECHANISM,
    ARROW_MANUAL_4PT
}

data class Arrow(
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val type: ArrowType
) {
    constructor(start: Offset, end: Offset, type: ArrowType) : this(
        p0 = start,
        p1 = start,
        p2 = end,
        p3 = end,
        type = type
    )

    val start: Offset get() = p0
    val end: Offset get() = p3
}

data class ElectronDecoration(
    val atomId: Int,
    val isPair: Boolean,
    var angle: Float
)

data class Bracket(
    val topLeft: Offset,
    val bottomRight: Offset,
    val subscript: String = "n"
)

enum class Tool(val label: String, val badge: String) {
    SELECT_MOVE("Select / Move", "⬚"),
    BOND_SINGLE("Single", "—"),
    BOND_DOUBLE("Double", "="),
    BOND_TRIPLE("Triple", "≡"),
    BOND_WEDGE_UP("Up Wedge", "▲"),
    BOND_WEDGE_DOWN("Down Wedge", "▤"),
    BOND_DELOCALIZED("Delocalized", "⹀"),
    BOND_HYDROGEN("H-Bond", "┄"),
    RING_BENZENE("Benzene", "⌬"),
    RING_6("Cyclohex", "⬡"),
    RING_5("Cyclopent", "⬠"),
    RING_CHAIR("Chair", "⏢"),
    ARROW_STRAIGHT("Rxn Arrow", "→"),
    ARROW_CURVED("Mech Arrow", "↷"),
    ARROW_SMART_MECHANISM("Smart Mech", "⤻"),
    ARROW_MANUAL_4PT("4-Pt Arrow", "⤼"),
    ATOM_C("Carbon", "C"),
    ATOM_N("Nitrogen", "N"),
    ATOM_O("Oxygen", "O"),
    ATOM_CL("Chlorine", "Cl"),
    ATOM_CUSTOM("Aa Custom", "Aa"),
    CHARGE_PLUS("Charge +", "+"),
    CHARGE_MINUS("Charge -", "-"),
    LONE_PAIR("Lone Pair", "••"),
    RADICAL("Radical", "•"),
    POLYMER_BRACKET("Polymer [ ]n", "[ ]ₙ"),
    ERASER("Eraser", "✕")
}

enum class MenuCategory(
    val title: String,
    val defaultBadge: String,
    val tools: List<Tool>
) {
    BONDS(
        title = "Bonds",
        defaultBadge = "—",
        tools = listOf(
            Tool.BOND_SINGLE,
            Tool.BOND_DOUBLE,
            Tool.BOND_TRIPLE,
            Tool.BOND_WEDGE_UP,
            Tool.BOND_WEDGE_DOWN,
            Tool.BOND_DELOCALIZED,
            Tool.BOND_HYDROGEN
        )
    ),
    RINGS(
        title = "Rings",
        defaultBadge = "⌬",
        tools = listOf(
            Tool.RING_BENZENE,
            Tool.RING_6,
            Tool.RING_5,
            Tool.RING_CHAIR
        )
    ),
    ATOMS(
        title = "Atoms",
        defaultBadge = "C",
        tools = listOf(
            Tool.ATOM_C,
            Tool.ATOM_O,
            Tool.ATOM_N,
            Tool.ATOM_CL,
            Tool.ATOM_CUSTOM
        )
    ),
    ARROWS(
        title = "Arrows",
        defaultBadge = "→",
        tools = listOf(
            Tool.ARROW_STRAIGHT,
            Tool.ARROW_CURVED,
            Tool.ARROW_SMART_MECHANISM,
            Tool.ARROW_MANUAL_4PT
        )
    ),
    MODIFIERS(
        title = "Modifiers",
        defaultBadge = "••",
        tools = listOf(
            Tool.CHARGE_PLUS,
            Tool.CHARGE_MINUS,
            Tool.LONE_PAIR,
            Tool.RADICAL,
            Tool.POLYMER_BRACKET
        )
    );

    fun contains(tool: Tool): Boolean = tool in tools
}

data class MoleculeGraphState(
    val atoms: List<Atom> = emptyList(),
    val bonds: List<Bond> = emptyList(),
    val arrows: List<Arrow> = emptyList(),
    val electrons: List<ElectronDecoration> = emptyList(),
    val brackets: List<Bracket> = emptyList(),
    val nextAtomId: Int = 1,
    val nextBondId: Int = 1
)

typealias MolecularGraph = MoleculeGraphState

data class SavedProject(
    val id: String,
    val name: String,
    val jsonGraph: String,
    val timestamp: Long
)

data class NmrPeak(
    val ppm: Float,
    val integral: Int,
    val multiplicity: Int,
    val sourceAtomIds: List<Int>,
    val isBroadExchangeable: Boolean = false
)

data class NmrSpectrum(
    val peaks: List<NmrPeak>
)

// ============================================================================
// 2. Single-File 100% Offline Native 2D Chemical Structure Editor
// ============================================================================

@Composable
fun ChemicalEditorScreen(
    onMoleculeExported: (ImageBitmap) -> Unit,
    onBack: () -> Unit = {}
) {
    StructureAnalyzerScreen(
        onBack = onBack,
        onMoleculeExported = onMoleculeExported
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StructureAnalyzerScreen(
    viewModel: StructureAnalyzerViewModel? = null,
    onBack: () -> Unit = {},
    onMoleculeExported: ((ImageBitmap) -> Unit)? = null
) {
    val context = LocalContext.current

    // Initialize with the 3D Chair Chitosan template so the user immediately sees the 3D Chair Conformation
    val initialGraph = remember {
        TemplateFactory.createChitosanMonomer(center = Offset(480f, 430f))
    }

    val undoStack = remember { mutableStateListOf(initialGraph) }
    var historyIndex by remember { mutableIntStateOf(0) }
    val currentGraph = undoStack[historyIndex]

    var selectedTool by remember { mutableStateOf(Tool.BOND_SINGLE) }
    var expandedMenu by remember { mutableStateOf<MenuCategory?>(null) }

    // Drag-to-bond state
    var dragStartAtom by remember { mutableStateOf<Atom?>(null) }
    var dragPreviewEnd by remember { mutableStateOf<Offset?>(null) }
    var dragSnappedTargetAtom by remember { mutableStateOf<Atom?>(null) }

    // Drag-to-arrow state (Reaction & Mechanism arrows)
    var arrowDragStart by remember { mutableStateOf<Offset?>(null) }
    var arrowDragEnd by remember { mutableStateOf<Offset?>(null) }

    // Drag-to-bracket state (Polymer Bracket [ ]n)
    var bracketDragStart by remember { mutableStateOf<Offset?>(null) }
    var bracketDragEnd by remember { mutableStateOf<Offset?>(null) }

    // Manual 4-Point Cubic Bezier Arrow click state (P0 -> P1 -> P2 -> P3)
    val manualCurvePoints = remember { mutableStateListOf<Offset>() }

    // Custom Element / Functional Group Dialog state
    var showCustomAtomDialog by remember { mutableStateOf(false) }
    var customAtomTarget by remember { mutableStateOf<Atom?>(null) }
    var isNewCustomAtom by remember { mutableStateOf(false) }
    var customAtomText by remember { mutableStateOf("") }

    // Viewport Transformation State (Pinch-to-Zoom & Two-Finger Panning)
    var scale by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    // Freehand Lasso Selection & Global Move State
    var selectedAtomIds by remember { mutableStateOf(setOf<Int>()) }
    var selectedBracketIndices by remember { mutableStateOf(setOf<Int>()) }
    var selectedArrowIndices by remember { mutableStateOf(setOf<Int>()) }
    val lassoPoints = remember { mutableStateListOf<Offset>() }
    var isDraggingSelection by remember { mutableStateOf(false) }

    // Two-Screen Flow State: Screen 1 = Saved Structures Archive, Screen 2 = MolSketch Editor
    var isEditingStructure by remember { mutableStateOf(false) }

    // Local Save & Load (Project Library) State
    var showSaveProjectDialog by remember { mutableStateOf(false) }
    var projectNameInput by remember { mutableStateOf("") }
    var savedProjectsList by remember { mutableStateOf(getAllSavedProjects(context)) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showTemplatesMenu by remember { mutableStateOf(false) }
    var showClearCanvasDialog by remember { mutableStateOf(false) }
    var showImportSmilesDialog by remember { mutableStateOf(false) }
    var smilesInputText by remember { mutableStateOf("") }
    var showNmrPredictorSheet by remember { mutableStateOf(false) }
    var canvasViewportSize by remember { mutableStateOf(Size(960f, 860f)) }

    fun mapToCanvas(screenPos: Offset): Offset = (screenPos - pan) / scale

    fun pushState(newState: MoleculeGraphState) {
        while (undoStack.size > historyIndex + 1) {
            undoStack.removeAt(undoStack.lastIndex)
        }
        undoStack.add(newState)
        historyIndex = undoStack.lastIndex
    }

    fun duplicateSelectedSubgraph() {
        val hasSelection = selectedAtomIds.isNotEmpty() ||
            selectedBracketIndices.isNotEmpty() ||
            selectedArrowIndices.isNotEmpty()
        if (!hasSelection) return

        val duplicateOffset = Offset(60f, 60f)
        var nextAtomId = currentGraph.nextAtomId
        var nextBondId = currentGraph.nextBondId
        val oldToNewAtomId = mutableMapOf<Int, Int>()

        val clonedAtoms = currentGraph.atoms
            .filter { it.id in selectedAtomIds }
            .map { atom ->
                val newId = nextAtomId++
                oldToNewAtomId[atom.id] = newId
                atom.copy(
                    id = newId,
                    position = atom.position + duplicateOffset
                )
            }

        val clonedBonds = currentGraph.bonds
            .filter { it.atom1Id in selectedAtomIds && it.atom2Id in selectedAtomIds }
            .mapNotNull { bond ->
                val newAtom1Id = oldToNewAtomId[bond.atom1Id] ?: return@mapNotNull null
                val newAtom2Id = oldToNewAtomId[bond.atom2Id] ?: return@mapNotNull null
                bond.copy(
                    id = nextBondId++,
                    atom1Id = newAtom1Id,
                    atom2Id = newAtom2Id
                )
            }

        val clonedElectrons = currentGraph.electrons.mapNotNull { dec ->
            val newAtomId = oldToNewAtomId[dec.atomId] ?: return@mapNotNull null
            dec.copy(atomId = newAtomId)
        }

        val baseBracketCount = currentGraph.brackets.size
        val clonedBrackets = selectedBracketIndices.sorted().mapNotNull { idx ->
            currentGraph.brackets.getOrNull(idx)?.let { b ->
                b.copy(
                    topLeft = b.topLeft + duplicateOffset,
                    bottomRight = b.bottomRight + duplicateOffset
                )
            }
        }
        val newBracketIndices = (baseBracketCount until (baseBracketCount + clonedBrackets.size)).toSet()

        val baseArrowCount = currentGraph.arrows.size
        val clonedArrows = selectedArrowIndices.sorted().mapNotNull { idx ->
            currentGraph.arrows.getOrNull(idx)?.let { ar ->
                ar.copy(
                    p0 = ar.p0 + duplicateOffset,
                    p1 = ar.p1 + duplicateOffset,
                    p2 = ar.p2 + duplicateOffset,
                    p3 = ar.p3 + duplicateOffset
                )
            }
        }
        val newArrowIndices = (baseArrowCount until (baseArrowCount + clonedArrows.size)).toSet()

        pushState(
            currentGraph.copy(
                atoms = currentGraph.atoms + clonedAtoms,
                bonds = currentGraph.bonds + clonedBonds,
                electrons = currentGraph.electrons + clonedElectrons,
                brackets = currentGraph.brackets + clonedBrackets,
                arrows = currentGraph.arrows + clonedArrows,
                nextAtomId = nextAtomId,
                nextBondId = nextBondId
            )
        )

        selectedAtomIds = clonedAtoms.map { it.id }.toSet()
        selectedBracketIndices = newBracketIndices
        selectedArrowIndices = newArrowIndices
    }

    fun importSmilesToCanvas(rawSmiles: String) {
        val trimmed = rawSmiles.trim()
        if (trimmed.isEmpty()) return

        val viewportCenter = mapToCanvas(
            Offset(
                x = canvasViewportSize.width / 2f,
                y = canvasViewportSize.height / 2f
            )
        )
        val parsedSubgraph = parseSmilesToGraph(
            smiles = trimmed,
            startOffset = viewportCenter
        )
        if (parsedSubgraph.atoms.isEmpty()) {
            Toast.makeText(
                context,
                "Could not parse SMILES string",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Remap atom and bond IDs to append cleanly onto the global MolecularGraph
        var nextAtomId = currentGraph.nextAtomId
        var nextBondId = currentGraph.nextBondId
        val idMap = mutableMapOf<Int, Int>()

        // If existing atoms are near viewportCenter, nudge the imported subgraph slightly if needed
        val overlapOffset = if (currentGraph.atoms.any { existing ->
                parsedSubgraph.atoms.any { imported ->
                    (existing.position - imported.position).getDistance() < 24f
                }
            }
        ) {
            Offset(45f, 45f)
        } else {
            Offset.Zero
        }

        val remappedAtoms = parsedSubgraph.atoms.map { atom ->
            val newId = nextAtomId++
            idMap[atom.id] = newId
            atom.copy(
                id = newId,
                position = atom.position + overlapOffset
            )
        }

        val remappedBonds = parsedSubgraph.bonds.mapNotNull { bond ->
            val a1 = idMap[bond.atom1Id] ?: return@mapNotNull null
            val a2 = idMap[bond.atom2Id] ?: return@mapNotNull null
            bond.copy(
                id = nextBondId++,
                atom1Id = a1,
                atom2Id = a2
            )
        }

        val mergedGraph = applyAutoHypervalenceCharges(
            currentGraph.copy(
                atoms = currentGraph.atoms + remappedAtoms,
                bonds = currentGraph.bonds + remappedBonds,
                nextAtomId = nextAtomId,
                nextBondId = nextBondId
            )
        )

        pushState(mergedGraph)
        manualCurvePoints.clear()
        lassoPoints.clear()
        isDraggingSelection = false
        selectedAtomIds = remappedAtoms.map { it.id }.toSet()
        selectedBracketIndices = emptySet()
        selectedArrowIndices = emptySet()
        selectedTool = Tool.SELECT_MOVE
    }

    fun resetAndOpenEditor(targetGraph: MoleculeGraphState) {
        manualCurvePoints.clear()
        selectedAtomIds = emptySet()
        selectedBracketIndices = emptySet()
        selectedArrowIndices = emptySet()
        lassoPoints.clear()
        isDraggingSelection = false
        scale = 1f
        pan = Offset.Zero
        undoStack.clear()
        undoStack.add(targetGraph)
        historyIndex = 0
        isEditingStructure = true
    }

    // Screen 1: Archive Landing Screen ("Saved Structures" / "MolSketch Structure Archive")
    if (!isEditingStructure) {
        MolSketchArchiveScreen(
            savedProjects = savedProjectsList,
            onBack = onBack,
            onNewStructure = {
                resetAndOpenEditor(MoleculeGraphState())
            },
            onLoadProject = { project ->
                val loadedGraph = deserializeGraph(project.jsonGraph)
                resetAndOpenEditor(loadedGraph)
                Toast.makeText(
                    context,
                    "Loaded '${project.name}'",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDeleteProject = { project ->
                savedProjectsList = deleteProjectFromStorage(context, project.id)
            }
        )
        return
    }

    // System Back gesture in Screen 2 returns to Screen 1 (Archive Landing Screen)
    BackHandler {
        savedProjectsList = getAllSavedProjects(context)
        isEditingStructure = false
    }

    val canUndo = historyIndex > 0
    val canRedo = historyIndex < undoStack.lastIndex
    val hasCanvasContent = currentGraph.atoms.isNotEmpty() ||
        currentGraph.arrows.isNotEmpty() ||
        currentGraph.brackets.isNotEmpty()

    // Live Molecular Formula & Molecular Weight calculation
    val formulaAndWeight = remember(currentGraph) {
        computeFormulaAndWeight(currentGraph.atoms, currentGraph.bonds)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "MolSketch",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "2D Structure Editor",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            savedProjectsList = getAllSavedProjects(context)
                            isEditingStructure = false
                        },
                        modifier = Modifier.testTag("editor_back_to_archive_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Archive")
                    }
                },
                actions = {
                    if (onMoleculeExported != null) {
                        Button(
                            onClick = {
                                if (hasCanvasContent) {
                                    val transparentBitmap = generateMoleculeBitmap(
                                        graph = currentGraph,
                                        transparentBackground = true
                                    ).asImageBitmap()
                                    onMoleculeExported(transparentBitmap)
                                }
                            },
                            enabled = hasCanvasContent,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF059669),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .height(34.dp)
                                .testTag("editor_insert_into_lab_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Insert into Lab",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Insert into Lab",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    TextButton(
                        onClick = { showNmrPredictorSheet = true },
                        enabled = currentGraph.atoms.isNotEmpty(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF4F46E5)
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("editor_predict_nmr_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = "Predict 1H-NMR",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Predict 1H-NMR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(
                        onClick = { if (canUndo) historyIndex-- },
                        enabled = canUndo,
                        modifier = Modifier.testTag("editor_undo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { if (canRedo) historyIndex++ },
                        enabled = canRedo,
                        modifier = Modifier.testTag("editor_redo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = {
                            projectNameInput = if (formulaAndWeight.first.isNotEmpty()) {
                                "Structure (${formulaAndWeight.first})"
                            } else {
                                "My Molecule"
                            }
                            showSaveProjectDialog = true
                        },
                        enabled = hasCanvasContent,
                        modifier = Modifier.testTag("editor_save_project_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save Project")
                    }
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            enabled = hasCanvasContent,
                            modifier = Modifier.testTag("editor_export_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Export / Share"
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Save High-Res PNG Image") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null
                                    )
                                },
                                enabled = hasCanvasContent,
                                onClick = {
                                    showExportMenu = false
                                    if (hasCanvasContent) {
                                        val bitmap = generateMoleculeBitmap(currentGraph)
                                        val saved = saveBitmapToGallery(context, bitmap)
                                        if (saved) {
                                            Toast.makeText(
                                                context,
                                                "Image saved to Gallery successfully!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Failed to save image to Gallery",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("editor_save_png_btn")
                            )
                            DropdownMenuItem(
                                text = { Text("Export / Share .mol File (ChemDraw)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null
                                    )
                                },
                                enabled = currentGraph.atoms.isNotEmpty(),
                                onClick = {
                                    showExportMenu = false
                                    if (currentGraph.atoms.isNotEmpty()) {
                                        exportMolFile(context, currentGraph)
                                    }
                                },
                                modifier = Modifier.testTag("editor_export_mol_btn")
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            showClearCanvasDialog = true
                        },
                        enabled = hasCanvasContent,
                        modifier = Modifier.testTag("editor_clear_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Canvas")
                    }
                }
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ----------------------------------------------------------------
            // Top Molecular Formula & Molecular Weight Bar
            // ----------------------------------------------------------------
            Surface(
                color = Color(0xFF0F172A),
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (formulaAndWeight.first.isEmpty()) "Tap or drag on canvas to draw"
                            else "Formula: ${formatSubscriptFormula(formulaAndWeight.first)}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Atoms: ${currentGraph.atoms.size}  •  Bonds: ${currentGraph.bonds.size}  •  Bond Length: ${BOND_LENGTH.toInt()}px",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2f g/mol", formulaAndWeight.second),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF38BDF8),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (formulaAndWeight.first.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val text = "${formulaAndWeight.first} (${String.format(Locale.US, "%.2f g/mol", formulaAndWeight.second)})"
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Chemical Formula", text))
                                    Toast.makeText(context, "Copied: $text", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy Formula",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ----------------------------------------------------------------
            // Compact Single-Row Toolbar: 1-Click Tools + Categorized Menus + Templates Dropdown
            // ----------------------------------------------------------------
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1-Click Standalone Frequently Used Tools: Select / Move & Eraser
                    StandaloneToolButton(
                        tool = Tool.SELECT_MOVE,
                        isSelected = selectedTool == Tool.SELECT_MOVE,
                        onClick = {
                            if (selectedTool != Tool.SELECT_MOVE) {
                                manualCurvePoints.clear()
                            }
                            selectedTool = Tool.SELECT_MOVE
                            expandedMenu = null
                            showTemplatesMenu = false
                        }
                    )

                    StandaloneToolButton(
                        tool = Tool.ERASER,
                        isSelected = selectedTool == Tool.ERASER,
                        onClick = {
                            if (selectedTool != Tool.ERASER) {
                                manualCurvePoints.clear()
                            }
                            selectedTool = Tool.ERASER
                            expandedMenu = null
                            showTemplatesMenu = false
                        }
                    )

                    // Categorized Dropdown Menus (Bonds, Rings, Atoms, Arrows, Modifiers)
                    MenuCategory.entries.forEach { category ->
                        CategoryDropdownButton(
                            category = category,
                            currentTool = selectedTool,
                            isExpanded = expandedMenu == category,
                            onToggleMenu = {
                                showTemplatesMenu = false
                                expandedMenu = if (expandedMenu == category) null else category
                            },
                            onDismissMenu = {
                                if (expandedMenu == category) {
                                    expandedMenu = null
                                }
                            },
                            onToolSelected = { chosenTool ->
                                if (selectedTool != chosenTool) {
                                    manualCurvePoints.clear()
                                }
                                selectedTool = chosenTool
                                expandedMenu = null
                            }
                        )
                    }

                    // Templates Dropdown Menu
                    TemplatesDropdownButton(
                        isExpanded = showTemplatesMenu,
                        onToggleMenu = {
                            expandedMenu = null
                            showTemplatesMenu = !showTemplatesMenu
                        },
                        onDismissMenu = {
                            showTemplatesMenu = false
                        },
                        onTemplateSelected = { templateName ->
                            manualCurvePoints.clear()
                            selectedAtomIds = emptySet()
                            selectedBracketIndices = emptySet()
                            selectedArrowIndices = emptySet()
                            lassoPoints.clear()
                            isDraggingSelection = false
                            pushState(TemplateFactory.createTemplate(templateName))
                            showTemplatesMenu = false
                        }
                    )

                    // Import SMILES Button (1-Click Dialog Trigger)
                    Surface(
                        onClick = {
                            expandedMenu = null
                            showTemplatesMenu = false
                            smilesInputText = ""
                            showImportSmilesDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, Color(0xFF10B981)),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("import_smiles_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SM",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    color = Color(0xFF047857)
                                )
                            }
                            Column(verticalArrangement = Arrangement.Center) {
                                Text(
                                    text = "SMILES",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    color = Color(0xFF059669)
                                )
                                Text(
                                    text = "Import...",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    lineHeight = 13.sp,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }
                }
            }

            // ----------------------------------------------------------------
            // Center Interactive 2D Chemical Structure Canvas
            // ----------------------------------------------------------------
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
            ) {
                val latestGraph by rememberUpdatedState(currentGraph)
                val latestTool by rememberUpdatedState(selectedTool)

                fun clearSingleFingerDragState() {
                    bracketDragStart = null
                    bracketDragEnd = null
                    arrowDragStart = null
                    arrowDragEnd = null
                    dragStartAtom = null
                    dragPreviewEnd = null
                    dragSnappedTargetAtom = null
                    lassoPoints.clear()
                    isDraggingSelection = false
                }

                fun handleSingleFingerTap(screenTapPos: Offset) {
                    val tapPos = mapToCanvas(screenTapPos)

                    if (latestTool == Tool.SELECT_MOVE) {
                        val hitAtom = findAtomWithinRadius(latestGraph.atoms, tapPos, SNAP_RADIUS)
                        val hitBond = if (hitAtom == null) {
                            findBondNearPoint(latestGraph.atoms, latestGraph.bonds, tapPos, 24f)
                        } else null
                        if (hitAtom != null) {
                            selectedAtomIds = if (hitAtom.id in selectedAtomIds) {
                                selectedAtomIds - hitAtom.id
                            } else {
                                selectedAtomIds + hitAtom.id
                            }
                        } else if (hitBond != null) {
                            selectedAtomIds = selectedAtomIds + hitBond.atom1Id + hitBond.atom2Id
                        } else {
                            selectedAtomIds = emptySet()
                            selectedBracketIndices = emptySet()
                            selectedArrowIndices = emptySet()
                        }
                        lassoPoints.clear()
                        return
                    }

                    if (latestTool == Tool.ARROW_MANUAL_4PT) {
                        manualCurvePoints.add(tapPos)
                        if (manualCurvePoints.size == 4) {
                            val newArrow = Arrow(
                                p0 = manualCurvePoints[0],
                                p1 = manualCurvePoints[1],
                                p2 = manualCurvePoints[2],
                                p3 = manualCurvePoints[3],
                                type = ArrowType.ARROW_MANUAL_4PT
                            )
                            pushState(latestGraph.copy(arrows = latestGraph.arrows + newArrow))
                            manualCurvePoints.clear()
                        }
                        return
                    }

                    if (latestTool == Tool.ATOM_CUSTOM) {
                        val hitAtom = findAtomWithinRadius(latestGraph.atoms, tapPos, SNAP_RADIUS)
                        val hitBond = if (hitAtom == null) {
                            findBondNearPoint(latestGraph.atoms, latestGraph.bonds, tapPos, 24f)
                        } else {
                            null
                        }
                        if (hitAtom != null) {
                            customAtomTarget = hitAtom
                            isNewCustomAtom = false
                            customAtomText = hitAtom.element
                            showCustomAtomDialog = true
                        } else if (hitBond == null) {
                            customAtomTarget = Atom(
                                id = latestGraph.nextAtomId,
                                element = "",
                                position = tapPos
                            )
                            isNewCustomAtom = true
                            customAtomText = ""
                            showCustomAtomDialog = true
                        }
                        return
                    }

                    val newState = handleCanvasTap(
                        state = latestGraph,
                        tool = latestTool,
                        tapPos = tapPos
                    )
                    if (newState != latestGraph) {
                        pushState(newState)
                    }
                }

                fun handleSingleFingerDragStart(screenStartOffset: Offset) {
                    val startOffset = mapToCanvas(screenStartOffset)
                    when (latestTool) {
                        Tool.SELECT_MOVE -> {
                            bracketDragStart = null
                            bracketDragEnd = null
                            arrowDragStart = null
                            arrowDragEnd = null
                            dragStartAtom = null
                            dragPreviewEnd = null
                            dragSnappedTargetAtom = null

                            val isCloseToSelectedAtom = latestGraph.atoms.any { atom ->
                                atom.id in selectedAtomIds && (atom.pos - startOffset).getDistance() < 40f
                            }
                            val isCloseToSelectedBracket = selectedBracketIndices.any { idx ->
                                val b = latestGraph.brackets.getOrNull(idx) ?: return@any false
                                val bounds = Rect(
                                    left = min(b.topLeft.x, b.bottomRight.x) - 35f,
                                    top = min(b.topLeft.y, b.bottomRight.y) - 35f,
                                    right = max(b.topLeft.x, b.bottomRight.x) + 35f,
                                    bottom = max(b.topLeft.y, b.bottomRight.y) + 35f
                                )
                                bounds.contains(startOffset) || isPointNearBracket(startOffset, b, 40f)
                            }
                            val isCloseToSelectedArrow = selectedArrowIndices.any { idx ->
                                val ar = latestGraph.arrows.getOrNull(idx) ?: return@any false
                                val minX = minOf(ar.p0.x, ar.p1.x, ar.p2.x, ar.p3.x) - 35f
                                val minY = minOf(ar.p0.y, ar.p1.y, ar.p2.y, ar.p3.y) - 35f
                                val maxX = maxOf(ar.p0.x, ar.p1.x, ar.p2.x, ar.p3.x) + 35f
                                val maxY = maxOf(ar.p0.y, ar.p1.y, ar.p2.y, ar.p3.y) + 35f
                                val bounds = Rect(minX, minY, maxX, maxY)
                                bounds.contains(startOffset) || isPointNearArrow(
                                    startOffset,
                                    ar,
                                    latestGraph.atoms,
                                    latestGraph.bonds,
                                    40f
                                )
                            }

                            if (isCloseToSelectedAtom || isCloseToSelectedBracket || isCloseToSelectedArrow) {
                                isDraggingSelection = true
                                lassoPoints.clear()
                                // Push a new undo snapshot so dragging updates this single undo step cleanly
                                pushState(latestGraph)
                            } else {
                                selectedAtomIds = emptySet()
                                selectedBracketIndices = emptySet()
                                selectedArrowIndices = emptySet()
                                isDraggingSelection = false
                                lassoPoints.clear()
                                lassoPoints.add(startOffset)
                            }
                        }
                        Tool.POLYMER_BRACKET -> {
                            bracketDragStart = startOffset
                            bracketDragEnd = startOffset
                            arrowDragStart = null
                            arrowDragEnd = null
                            dragStartAtom = null
                            dragPreviewEnd = null
                            dragSnappedTargetAtom = null
                        }
                        Tool.ARROW_STRAIGHT,
                        Tool.ARROW_CURVED,
                        Tool.ARROW_SMART_MECHANISM -> {
                            // Arrow tool selected: do NOT create atoms or bonds
                            bracketDragStart = null
                            bracketDragEnd = null
                            arrowDragStart = startOffset
                            arrowDragEnd = startOffset
                            dragStartAtom = null
                            dragPreviewEnd = null
                            dragSnappedTargetAtom = null
                        }
                        Tool.BOND_SINGLE,
                        Tool.BOND_DOUBLE,
                        Tool.BOND_TRIPLE,
                        Tool.BOND_WEDGE_UP,
                        Tool.BOND_WEDGE_DOWN,
                        Tool.BOND_DELOCALIZED,
                        Tool.BOND_HYDROGEN -> {
                            bracketDragStart = null
                            bracketDragEnd = null
                            arrowDragStart = null
                            arrowDragEnd = null
                            val hitAtom = findAtomWithinRadius(
                                atoms = latestGraph.atoms,
                                pos = startOffset,
                                radius = SNAP_RADIUS * 1.25f
                            )
                            if (hitAtom != null) {
                                dragStartAtom = hitAtom
                                dragPreviewEnd = hitAtom.position
                                dragSnappedTargetAtom = null
                            } else {
                                // Create new starting Carbon atom at drag start if empty space
                                val createdStart = Atom(
                                    id = latestGraph.nextAtomId,
                                    element = "C",
                                    position = startOffset
                                )
                                dragStartAtom = createdStart
                                dragPreviewEnd = startOffset
                                dragSnappedTargetAtom = null
                            }
                        }
                        else -> {
                            clearSingleFingerDragState()
                        }
                    }
                }

                fun handleSingleFingerDragMove(screenPointerPos: Offset, screenPositionChange: Offset) {
                    val pointerPos = mapToCanvas(screenPointerPos)

                    if (latestTool == Tool.SELECT_MOVE) {
                        if (isDraggingSelection) {
                            val delta = screenPositionChange / scale
                            val movedAtoms = latestGraph.atoms.map { atom ->
                                if (atom.id in selectedAtomIds) {
                                    atom.copy(position = atom.pos + delta)
                                } else {
                                    atom
                                }
                            }
                            val movedBrackets = latestGraph.brackets.mapIndexed { index, bracket ->
                                if (index in selectedBracketIndices) {
                                    bracket.copy(
                                        topLeft = bracket.topLeft + delta,
                                        bottomRight = bracket.bottomRight + delta
                                    )
                                } else {
                                    bracket
                                }
                            }
                            val movedArrows = latestGraph.arrows.mapIndexed { index, arrow ->
                                if (index in selectedArrowIndices) {
                                    arrow.copy(
                                        p0 = arrow.p0 + delta,
                                        p1 = arrow.p1 + delta,
                                        p2 = arrow.p2 + delta,
                                        p3 = arrow.p3 + delta
                                    )
                                } else {
                                    arrow
                                }
                            }
                            undoStack[historyIndex] = latestGraph.copy(
                                atoms = movedAtoms,
                                brackets = movedBrackets,
                                arrows = movedArrows
                            )
                        } else {
                            lassoPoints.add(pointerPos)
                        }
                        return
                    }

                    if (bracketDragStart != null) {
                        bracketDragEnd = pointerPos
                        return
                    }

                    if (arrowDragStart != null) {
                        arrowDragEnd = pointerPos
                        return
                    }

                    val startAtom = dragStartAtom ?: return

                    // 1. Check if pointer directly hovers near an existing atom within SNAP_RADIUS
                    val directSnapAtom = latestGraph.atoms
                        .filter { it.id != startAtom.id }
                        .minByOrNull { (it.position - pointerPos).getDistance() }
                        ?.takeIf { (it.position - pointerPos).getDistance() <= SNAP_RADIUS }

                    if (directSnapAtom != null) {
                        dragSnappedTargetAtom = directSnapAtom
                        dragPreviewEnd = directSnapAtom.position
                    } else {
                        // 2. Snap angle to exact 30-degree (PI / 6) increments with fixed BOND_LENGTH = 110f
                        val delta = pointerPos - startAtom.position
                        val rawAngle = atan2(delta.y.toDouble(), delta.x.toDouble())
                        val snappedAngle = round(rawAngle / (PI / 6.0)) * (PI / 6.0)
                        val calculatedPos = startAtom.position + Offset(
                            x = (cos(snappedAngle) * BOND_LENGTH).toFloat(),
                            y = (sin(snappedAngle) * BOND_LENGTH).toFloat()
                        )

                        // 3. Magnetic Atom Snapping at the calculated endpoint (Closing Rings)
                        val magneticAtom = latestGraph.atoms
                            .filter { it.id != startAtom.id }
                            .minByOrNull { (it.position - calculatedPos).getDistance() }
                            ?.takeIf { (it.position - calculatedPos).getDistance() <= SNAP_RADIUS }

                        if (magneticAtom != null) {
                            dragSnappedTargetAtom = magneticAtom
                            dragPreviewEnd = magneticAtom.position
                        } else {
                            dragSnappedTargetAtom = null
                            dragPreviewEnd = calculatedPos
                        }
                    }
                }

                fun handleSingleFingerDragEnd() {
                    if (latestTool == Tool.SELECT_MOVE) {
                        if (!isDraggingSelection && lassoPoints.size > 2) {
                            val polygon = lassoPoints.toList()
                            val newlySelectedAtoms = mutableSetOf<Int>()
                            for (atom in latestGraph.atoms) {
                                if (isPointInPolygon(atom.pos, polygon)) {
                                    newlySelectedAtoms.add(atom.id)
                                }
                            }

                            val newlySelectedBrackets = mutableSetOf<Int>()
                            latestGraph.brackets.forEachIndexed { index, bracket ->
                                if (isPointInPolygon(bracket.topLeft, polygon) ||
                                    isPointInPolygon(bracket.bottomRight, polygon)
                                ) {
                                    newlySelectedBrackets.add(index)
                                }
                            }

                            val newlySelectedArrows = mutableSetOf<Int>()
                            latestGraph.arrows.forEachIndexed { index, arrow ->
                                if (isPointInPolygon(arrow.start, polygon) ||
                                    isPointInPolygon(arrow.end, polygon)
                                ) {
                                    newlySelectedArrows.add(index)
                                }
                            }

                            selectedAtomIds = newlySelectedAtoms
                            selectedBracketIndices = newlySelectedBrackets
                            selectedArrowIndices = newlySelectedArrows
                        }
                        lassoPoints.clear()
                        isDraggingSelection = false
                        return
                    }

                    val bStart = bracketDragStart
                    val bEnd = bracketDragEnd
                    if (bStart != null && bEnd != null &&
                        (bEnd - bStart).getDistance() >= 25f
                    ) {
                        val topLeft = Offset(min(bStart.x, bEnd.x), min(bStart.y, bEnd.y))
                        val bottomRight = Offset(max(bStart.x, bEnd.x), max(bStart.y, bEnd.y))
                        val newBracket = Bracket(
                            topLeft = topLeft,
                            bottomRight = bottomRight,
                            subscript = "n"
                        )
                        pushState(latestGraph.copy(brackets = latestGraph.brackets + newBracket))
                    }
                    bracketDragStart = null
                    bracketDragEnd = null

                    val aStart = arrowDragStart
                    val aEnd = arrowDragEnd
                    if (aStart != null && aEnd != null &&
                        (aEnd - aStart).getDistance() >= 20f
                    ) {
                        val arrowType = when (latestTool) {
                            Tool.ARROW_SMART_MECHANISM -> ArrowType.SMART_MECHANISM
                            Tool.ARROW_CURVED -> ArrowType.CURVED_MECHANISM
                            else -> ArrowType.STRAIGHT_REACTION
                        }
                        val newArrow = Arrow(
                            start = aStart,
                            end = aEnd,
                            type = arrowType
                        )
                        pushState(latestGraph.copy(arrows = latestGraph.arrows + newArrow))
                    }
                    arrowDragStart = null
                    arrowDragEnd = null

                    val startAtom = dragStartAtom
                    val endPos = dragPreviewEnd
                    if (startAtom != null && endPos != null &&
                        (endPos - startAtom.position).getDistance() >= 20f
                    ) {
                        val bondType = toolToBondType(latestTool)
                        val updatedState = commitDragBond(
                            state = latestGraph,
                            startAtom = startAtom,
                            endPos = endPos,
                            snappedTarget = dragSnappedTargetAtom,
                            bondType = bondType
                        )
                        if (updatedState != latestGraph) {
                            pushState(updatedState)
                        }
                    }
                    clearSingleFingerDragState()
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .testTag("chemical_structure_canvas")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val downScreenPos = firstDown.position
                                val touchSlop = viewConfiguration.touchSlop
                                var isSingleFingerDragging = false
                                var wasMultiTouch = false

                                do {
                                    val event = awaitPointerEvent()
                                    val pressedChanges = event.changes.filter { it.pressed }
                                    val pointers = pressedChanges.size

                                    if (pointers == 2 || pointers > 2) {
                                        // 2-Finger Navigation: Pinch-to-Zoom & Two-Finger Panning ONLY
                                        if (!wasMultiTouch) {
                                            wasMultiTouch = true
                                            isSingleFingerDragging = false
                                            clearSingleFingerDragState()
                                        }
                                        val zoom = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        scale = (scale * zoom).coerceIn(0.2f, 5f)
                                        pan += panChange
                                        event.changes.forEach { change ->
                                            if (change.positionChanged()) {
                                                change.consume()
                                            }
                                        }
                                    } else if (pointers == 1 && !wasMultiTouch) {
                                        // 1-Finger Drawing / Tapping ONLY
                                        val activeChange = pressedChanges.first()
                                        val currentScreenPos = activeChange.position
                                        if (!isSingleFingerDragging) {
                                            val movedDist = (currentScreenPos - downScreenPos).getDistance()
                                            if (movedDist > touchSlop && latestTool != Tool.ARROW_MANUAL_4PT) {
                                                isSingleFingerDragging = true
                                                handleSingleFingerDragStart(downScreenPos)
                                                handleSingleFingerDragMove(
                                                    screenPointerPos = currentScreenPos,
                                                    screenPositionChange = currentScreenPos - downScreenPos
                                                )
                                                activeChange.consume()
                                            }
                                        } else {
                                            if (activeChange.positionChanged()) {
                                                handleSingleFingerDragMove(
                                                    screenPointerPos = currentScreenPos,
                                                    screenPositionChange = activeChange.positionChange()
                                                )
                                                activeChange.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (!wasMultiTouch) {
                                    if (isSingleFingerDragging) {
                                        handleSingleFingerDragEnd()
                                    } else {
                                        handleSingleFingerTap(downScreenPos)
                                    }
                                } else {
                                    clearSingleFingerDragState()
                                }
                            }
                        }
                ) {
                    canvasViewportSize = size
                    // 1. Subtle laboratory coordinate grid dots (screen background)
                    val gridSpacing = 55f
                    var gx = gridSpacing
                    while (gx < size.width) {
                        var gy = gridSpacing
                        while (gy < size.height) {
                            drawCircle(
                                color = Color(0xFFE2E8F0),
                                radius = 2f,
                                center = Offset(gx, gy)
                            )
                            gy += gridSpacing
                        }
                        gx += gridSpacing
                    }

                    // 2. Wrap all molecule, atoms, bonds, arrows, and live previews inside withTransform
                    withTransform({
                        translate(pan.x, pan.y)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        // 2A. Render Active Drag Bond Preview + Magnetic Snap Halo
                        val dStart = dragStartAtom
                        val dEnd = dragPreviewEnd
                        if (dStart != null && dEnd != null) {
                            val snapTarget = dragSnappedTargetAtom
                            if (snapTarget != null) {
                                drawCircle(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                                    radius = SNAP_RADIUS,
                                    center = snapTarget.position
                                )
                            }
                            drawLine(
                                color = Color(0xFF6366F1),
                                start = dStart.position,
                                end = dEnd,
                                strokeWidth = 5f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                            drawCircle(
                                color = Color(0xFF6366F1),
                                radius = 6f,
                                center = dEnd
                            )
                        }

                        // 2B. Render Active Reaction / Mechanism Arrow Drag Preview
                        val aStart = arrowDragStart
                        val aEnd = arrowDragEnd
                        if (aStart != null && aEnd != null && (aEnd - aStart).getDistance() >= 8f) {
                            val previewType = when (selectedTool) {
                                Tool.ARROW_SMART_MECHANISM -> ArrowType.SMART_MECHANISM
                                Tool.ARROW_CURVED -> ArrowType.CURVED_MECHANISM
                                else -> ArrowType.STRAIGHT_REACTION
                            }
                            drawReactionOrMechanismArrow(
                                arrow = Arrow(start = aStart, end = aEnd, type = previewType),
                                atoms = currentGraph.atoms,
                                bonds = currentGraph.bonds
                            )
                        }

                        // 2C. Live Spline Guide Preview for Manual 4-Point Arrow (1, 2, or 3 points)
                        if (manualCurvePoints.isNotEmpty()) {
                            val guideColor = Color(0xFF2563EB) // Distinct Blue
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

                            // Draw the live Catmull-Rom interpolating spline through the points collected so far
                            if (manualCurvePoints.size >= 2) {
                                val tension = 0.25f
                                val pts = manualCurvePoints.toList()
                                val n = pts.size
                                val tangents = List(n) { idx ->
                                    when (idx) {
                                        0 -> Offset((pts[1].x - pts[0].x) * tension, (pts[1].y - pts[0].y) * tension)
                                        n - 1 -> Offset((pts[n - 1].x - pts[n - 2].x) * tension, (pts[n - 1].y - pts[n - 2].y) * tension)
                                        else -> Offset((pts[idx + 1].x - pts[idx - 1].x) * tension, (pts[idx + 1].y - pts[idx - 1].y) * tension)
                                    }
                                }
                                val previewSplinePath = Path().apply {
                                    moveTo(pts[0].x, pts[0].y)
                                    for (i in 0 until (n - 1)) {
                                        val pi = pts[i]
                                        val piNext = pts[i + 1]
                                        val ti = tangents[i]
                                        val tiNext = tangents[i + 1]
                                        cubicTo(
                                            pi.x + ti.x,
                                            pi.y + ti.y,
                                            piNext.x - tiNext.x,
                                            piNext.y - tiNext.y,
                                            piNext.x,
                                            piNext.y
                                        )
                                    }
                                }
                                drawPath(
                                    path = previewSplinePath,
                                    color = guideColor,
                                    style = Stroke(
                                        width = 3f,
                                        cap = StrokeCap.Round,
                                        pathEffect = dashEffect
                                    )
                                )
                            }

                            // Draw small distinct Blue circles (radius = 8f) at each tapped point
                            for (pt in manualCurvePoints) {
                                drawCircle(
                                    color = guideColor,
                                    radius = 8f,
                                    center = pt
                                )
                            }
                        }

                        // 2D. Live Preview for Polymer Bracket Drag
                        val bStart = bracketDragStart
                        val bEnd = bracketDragEnd
                        if (bStart != null && bEnd != null && (bEnd - bStart).getDistance() >= 10f) {
                            val previewBracket = Bracket(
                                topLeft = Offset(min(bStart.x, bEnd.x), min(bStart.y, bEnd.y)),
                                bottomRight = Offset(max(bStart.x, bEnd.x), max(bStart.y, bEnd.y)),
                                subscript = "n"
                            )
                            drawPolymerBracket(
                                bracket = previewBracket,
                                bracketColor = Color(0xFF6366F1)
                            )
                        }

                        // 2E. Highlight Selected Atoms, Brackets, and Arrows (behind/around the molecule)
                        if (selectedAtomIds.isNotEmpty()) {
                            for (atom in currentGraph.atoms) {
                                if (atom.id in selectedAtomIds) {
                                    drawCircle(
                                        color = Color.Blue.copy(alpha = 0.3f),
                                        radius = 30f,
                                        center = atom.pos
                                    )
                                }
                            }
                        }

                        if (selectedBracketIndices.isNotEmpty()) {
                            currentGraph.brackets.forEachIndexed { index, bracket ->
                                if (index in selectedBracketIndices) {
                                    val left = min(bracket.topLeft.x, bracket.bottomRight.x) - 10f
                                    val top = min(bracket.topLeft.y, bracket.bottomRight.y) - 10f
                                    val right = max(bracket.topLeft.x, bracket.bottomRight.x) + 18f
                                    val bottom = max(bracket.topLeft.y, bracket.bottomRight.y) + 14f
                                    drawRect(
                                        color = Color(0xFF3B82F6).copy(alpha = 0.16f),
                                        topLeft = Offset(left, top),
                                        size = Size(right - left, bottom - top),
                                        style = Fill
                                    )
                                    drawRect(
                                        color = Color.Blue.copy(alpha = 0.55f),
                                        topLeft = Offset(left, top),
                                        size = Size(right - left, bottom - top),
                                        style = Stroke(
                                            width = 2.5f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                        )
                                    )
                                }
                            }
                        }

                        if (selectedArrowIndices.isNotEmpty()) {
                            currentGraph.arrows.forEachIndexed { index, arrow ->
                                if (index in selectedArrowIndices) {
                                    drawCircle(
                                        color = Color(0xFF3B82F6).copy(alpha = 0.28f),
                                        radius = 22f,
                                        center = arrow.start
                                    )
                                    drawCircle(
                                        color = Color(0xFF3B82F6).copy(alpha = 0.28f),
                                        radius = 22f,
                                        center = arrow.end
                                    )
                                    val minX = minOf(arrow.p0.x, arrow.p1.x, arrow.p2.x, arrow.p3.x) - 12f
                                    val minY = minOf(arrow.p0.y, arrow.p1.y, arrow.p2.y, arrow.p3.y) - 12f
                                    val maxX = maxOf(arrow.p0.x, arrow.p1.x, arrow.p2.x, arrow.p3.x) + 12f
                                    val maxY = maxOf(arrow.p0.y, arrow.p1.y, arrow.p2.y, arrow.p3.y) + 12f
                                    drawRect(
                                        color = Color(0xFF3B82F6).copy(alpha = 0.14f),
                                        topLeft = Offset(minX, minY),
                                        size = Size(maxX - minX, maxY - minY),
                                        style = Fill
                                    )
                                    drawRect(
                                        color = Color.Blue.copy(alpha = 0.5f),
                                        topLeft = Offset(minX, minY),
                                        size = Size(maxX - minX, maxY - minY),
                                        style = Stroke(
                                            width = 2f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                        )
                                    )
                                }
                            }
                        }

                        // 3. Render the Molecular Structure & Arrows via Reusable DrawScope Extension
                        drawMolecule(currentGraph)

                        // 4. Draw Freehand Lasso Selection Path (semi-transparent light blue fill + dashed blue stroke)
                        if (lassoPoints.isNotEmpty()) {
                            val lassoPath = Path().apply {
                                val first = lassoPoints.first()
                                moveTo(first.x, first.y)
                                for (i in 1 until lassoPoints.size) {
                                    val pt = lassoPoints[i]
                                    lineTo(pt.x, pt.y)
                                }
                                close()
                            }
                            drawPath(
                                path = lassoPath,
                                color = Color(0xFF3B82F6).copy(alpha = 0.15f),
                                style = Fill
                            )
                            drawPath(
                                path = lassoPath,
                                color = Color.Blue,
                                style = Stroke(
                                    width = 2.5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                )
                            )
                        }
                    }
                }

                // Top-Right Zoom / Pan Reset Badge (shown when zoomed or panned)
                if (scale != 1f || pan != Offset.Zero) {
                    Surface(
                        onClick = {
                            scale = 1f
                            pan = Offset.Zero
                        },
                        color = Color(0xFF0F172A).copy(alpha = 0.85f),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .testTag("reset_viewport_btn")
                    ) {
                        Text(
                            text = "Zoom: ${(scale * 100).roundToInt()}% • Tap to Reset",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Contextual Selection Action Bar (Duplicate & Copy SMILES)
                val hasActiveSelection = selectedAtomIds.isNotEmpty() ||
                    selectedBracketIndices.isNotEmpty() ||
                    selectedArrowIndices.isNotEmpty()
                if (hasActiveSelection) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedTool == Tool.SELECT_MOVE) {
                            ExtendedFloatingActionButton(
                                onClick = { duplicateSelectedSubgraph() },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Duplicate Selected",
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Duplicate (${selectedAtomIds.size + selectedBracketIndices.size + selectedArrowIndices.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                },
                                containerColor = Color(0xFF4F46E5),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("duplicate_selected_btn")
                            )
                        }

                        if (selectedAtomIds.isNotEmpty()) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    val smiles = generateSmiles(currentGraph, selectedAtomIds)
                                    if (smiles.isNotEmpty()) {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("SMILES", smiles))
                                        Toast.makeText(
                                            context,
                                            "SMILES Copied! ($smiles)",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Science,
                                        contentDescription = "Copy SMILES",
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Copy SMILES",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                },
                                containerColor = Color(0xFF059669),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("copy_smiles_btn")
                            )
                        }
                    }
                }

                // Bottom Instructional Guide Overlay
                Surface(
                    color = Color(0xFFF1F5F9).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "1 Finger: Tap/Drag to draw • 2 Fingers: Pinch to zoom (20%–500%) & Pan",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // --------------------------------------------------------------------
        // Clear Canvas Confirmation Dialog
        // --------------------------------------------------------------------
        if (showClearCanvasDialog) {
            AlertDialog(
                onDismissRequest = { showClearCanvasDialog = false },
                title = {
                    Text(
                        text = "Clear Canvas?",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Clear Canvas? All unsaved changes will be lost.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            manualCurvePoints.clear()
                            selectedAtomIds = emptySet()
                            selectedBracketIndices = emptySet()
                            selectedArrowIndices = emptySet()
                            lassoPoints.clear()
                            isDraggingSelection = false
                            pushState(MoleculeGraphState())
                            showClearCanvasDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("clear_canvas_confirm_btn")
                    ) {
                        Text("Clear All")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showClearCanvasDialog = false },
                        modifier = Modifier.testTag("clear_canvas_cancel_btn")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --------------------------------------------------------------------
        // Import SMILES Dialog (String to 2D Molecular Graph)
        // --------------------------------------------------------------------
        if (showImportSmilesDialog) {
            AlertDialog(
                onDismissRequest = { showImportSmilesDialog = false },
                title = {
                    Text(
                        text = "Import SMILES String",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Paste or type a SMILES string below to generate its 2D molecular structure on the canvas using the Zig-Zag Turtle Layout engine:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = smilesInputText,
                            onValueChange = { smilesInputText = it },
                            label = { Text("SMILES String") },
                            placeholder = { Text("e.g., CC(=O)OC1=CC=CC=C1C(=O)O") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_smiles_text_field")
                        )

                        // Quick SMILES Presets for 1-Tap Testing
                        val smilesPresets = listOf(
                            "Ethanol" to "CCO",
                            "Acetic Acid" to "CC(=O)O",
                            "Benzene" to "C1=CC=CC=C1",
                            "Aspirin" to "CC(=O)OC1=CC=CC=C1C(=O)O",
                            "Ibuprofen" to "CC(C)CC1=CC=C(C=C1)C(C)C(=O)O",
                            "Caffeine" to "CN1C=NC2=C1C(=O)N(C(=O)N2C)C"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            smilesPresets.forEach { (label, smilesStr) ->
                                SuggestionChip(
                                    onClick = { smilesInputText = smilesStr },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val input = smilesInputText.trim()
                            if (input.isNotEmpty()) {
                                importSmilesToCanvas(input)
                                showImportSmilesDialog = false
                            }
                        },
                        enabled = smilesInputText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("import_smiles_confirm_btn")
                    ) {
                        Text("Import to Canvas")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showImportSmilesDialog = false },
                        modifier = Modifier.testTag("import_smiles_cancel_btn")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --------------------------------------------------------------------
        // Custom Element / Functional Group Dialog
        // --------------------------------------------------------------------
        if (showCustomAtomDialog) {
            AlertDialog(
                onDismissRequest = {
                    showCustomAtomDialog = false
                    customAtomTarget = null
                },
                title = {
                    Text(
                        text = if (isNewCustomAtom) "Add Custom Element / Group"
                        else "Edit Element / Functional Group",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Enter any chemical element symbol (e.g., Fe, Na, P, Br, S, I) or functional group abbreviation (e.g., COOH, SO3H, NO2, CN, CF3, Ph):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = customAtomText,
                            onValueChange = { customAtomText = it },
                            label = { Text("Symbol or Group") },
                            placeholder = { Text("e.g., Fe, Na, P, Br, COOH, SO3H") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_atom_text_field")
                        )

                        // Quick preset chips for common custom elements & functional groups
                        val presets = listOf(
                            "Br", "F", "I", "S", "P", "Fe", "Na", "K", "Mg",
                            "COOH", "SO3H", "NO2", "CN", "CF3", "OCH3", "Ph"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { preset ->
                                SuggestionChip(
                                    onClick = { customAtomText = preset },
                                    label = {
                                        Text(
                                            text = formatSubscriptFormula(preset),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmed = customAtomText.trim()
                            val target = customAtomTarget
                            if (trimmed.isNotEmpty() && target != null) {
                                if (isNewCustomAtom) {
                                    val createdAtom = target.copy(
                                        element = trimmed,
                                        showExplicitCarbon = (trimmed == "C"),
                                        charge = 0
                                    )
                                    pushState(
                                        currentGraph.copy(
                                            atoms = currentGraph.atoms + createdAtom,
                                            nextAtomId = max(currentGraph.nextAtomId, createdAtom.id + 1)
                                        )
                                    )
                                } else {
                                    val updatedAtoms = currentGraph.atoms.map { atom ->
                                        if (atom.id == target.id) {
                                            atom.copy(
                                                element = trimmed,
                                                showExplicitCarbon = (trimmed == "C"),
                                                charge = 0
                                            )
                                        } else {
                                            atom
                                        }
                                    }
                                    val nextState = currentGraph.copy(atoms = updatedAtoms)
                                    val valenceChecked = if (trimmed == "C") {
                                        enforceCarbonValence(nextState, priorityBondId = -1)
                                    } else {
                                        nextState
                                    }
                                    pushState(applyAutoHypervalenceCharges(valenceChecked))
                                }
                            }
                            showCustomAtomDialog = false
                            customAtomTarget = null
                        },
                        enabled = customAtomText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("custom_atom_confirm_btn")
                    ) {
                        Text("Apply")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showCustomAtomDialog = false
                            customAtomTarget = null
                        },
                        modifier = Modifier.testTag("custom_atom_cancel_btn")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --------------------------------------------------------------------
        // Save Project Dialog (Local Storage Library)
        // --------------------------------------------------------------------
        if (showSaveProjectDialog) {
            AlertDialog(
                onDismissRequest = { showSaveProjectDialog = false },
                title = {
                    Text(
                        text = "Save Project to Library",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Save this molecular structure (including custom groups, stereochemistry, mechanism arrows, lone pairs, and brackets) to your local library:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = projectNameInput,
                            onValueChange = { projectNameInput = it },
                            label = { Text("Project Name") },
                            placeholder = { Text("e.g., Chitosan Monomer, Aspirin Synthesis") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_project_name_field")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmedName = projectNameInput.trim().ifEmpty { "Untitled Structure" }
                            val serialized = serializeGraph(currentGraph)
                            val newProject = SavedProject(
                                id = UUID.randomUUID().toString(),
                                name = trimmedName,
                                jsonGraph = serialized,
                                timestamp = System.currentTimeMillis()
                            )
                            saveProjectToStorage(context, newProject)
                            savedProjectsList = getAllSavedProjects(context)
                            showSaveProjectDialog = false
                            Toast.makeText(
                                context,
                                "Project '$trimmedName' saved to Library!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        enabled = projectNameInput.trim().isNotEmpty(),
                        modifier = Modifier.testTag("save_project_confirm_btn")
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showSaveProjectDialog = false },
                        modifier = Modifier.testTag("save_project_cancel_btn")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // --------------------------------------------------------------------
        // Interactive 1H-NMR Spectrum Predictor & Viewer ModalBottomSheet
        // --------------------------------------------------------------------
        if (showNmrPredictorSheet) {
            NmrSpectrumBottomSheet(
                graph = currentGraph,
                formula = formulaAndWeight.first,
                onDismiss = { showNmrPredictorSheet = false }
            )
        }
    }
}

// ============================================================================
// 2A. Screen 1: MolSketch Saved Structures Archive Screen
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MolSketchArchiveScreen(
    savedProjects: List<SavedProject>,
    onBack: () -> Unit,
    onNewStructure: () -> Unit,
    onLoadProject: (SavedProject) -> Unit,
    onDeleteProject: (SavedProject) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val dateFormat = remember {
        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
    }

    val filteredProjects = remember(savedProjects, searchQuery) {
        if (searchQuery.isBlank()) {
            savedProjects
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            savedProjects.filter { it.name.lowercase(Locale.getDefault()).contains(q) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Saved Structures",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "MolSketch Structure Archive",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryPurple
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("molsketch_archive_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewStructure,
                containerColor = PrimaryPurple,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("molsketch_archive_fab_new")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Structure",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // 1. Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("molsketch_archive_search_bar"),
                placeholder = {
                    Text("Search saved structures by title...")
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            // 2. Counter Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(16.dp)
                )
                val countText = if (searchQuery.isBlank()) {
                    "${savedProjects.size} archived structures"
                } else {
                    "${filteredProjects.size} of ${savedProjects.size} matching structures"
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Empty State or List of Saved Structures
            if (filteredProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PrimaryPurple.copy(alpha = 0.08f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "No saved chemical structures"
                            } else {
                                "No matching structures found"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Draw a 2D chemical structure on the canvas and tap Save to archive it here."
                            } else {
                                "Try searching for a different keyword or structure title."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (searchQuery.isBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FilledTonalButton(
                                onClick = onNewStructure,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("molsketch_new_structure_btn")
                            ) {
                                Text(
                                    text = "+ New Structure",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("library_projects_list"),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredProjects, key = { it.id }) { project ->
                        val formattedDate = remember(project.timestamp) {
                            dateFormat.format(Date(project.timestamp))
                        }
                        val badgeSummary = remember(project.jsonGraph) {
                            val parsed = deserializeGraph(project.jsonGraph)
                            val (rawFormula, _) = computeFormulaAndWeight(parsed.atoms, parsed.bonds)
                            val formulaPart = if (rawFormula.isNotEmpty()) {
                                "${formatSubscriptFormula(rawFormula)} | "
                            } else {
                                ""
                            }
                            "$formulaPart${parsed.atoms.size} atoms, ${parsed.bonds.size} bonds"
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLoadProject(project) }
                                .testTag("saved_project_item_${project.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PrimaryPurple.copy(alpha = 0.12f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Science,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = PrimaryPurple.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = badgeSummary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { onDeleteProject(project) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("delete_project_btn_${project.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete structure",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2B. Reusable DrawScope Molecular Renderer & High-Resolution PNG Export
// ============================================================================

/**
 * Reusable molecular graph drawing extension on [DrawScope].
 * Renders all chemical bonds (with label trimming and symmetric/asymmetric double bond geometry),
 * skeletal carbons, heteroatom labels, element-anchored implicit hydrogens, and superscript formal charges.
 */
fun DrawScope.drawMolecule(
    graph: MolecularGraph,
    transparentBackground: Boolean = false
) {
    val atomsMap = graph.atoms.associateBy { it.id }
    val bondCountByAtomId = mutableMapOf<Int, Int>().apply {
        for (b in graph.bonds) {
            this[b.atom1Id] = (this[b.atom1Id] ?: 0) + 1
            this[b.atom2Id] = (this[b.atom2Id] ?: 0) + 1
        }
    }

    // 1. Render All Chemical Bonds Using Strict Vector Math & Label Trimming
    for (bond in graph.bonds) {
        val a1 = atomsMap[bond.atom1Id] ?: continue
        val a2 = atomsMap[bond.atom2Id] ?: continue
        val p1 = a1.position
        val p2 = a2.position
        val delta = p2 - p1
        val distance = delta.getDistance()
        if (distance < 1f) continue

        val u = delta / distance
        var n = Offset(-u.y, u.x)

        // Bond Line Trimming / Clipping at Labeled Atoms (TRIM_RADIUS = 22f, expanded if charged)
        val a1HasLabel = hasVisibleLabel(a1, bondCountByAtomId[a1.id] ?: 0)
        val a2HasLabel = hasVisibleLabel(a2, bondCountByAtomId[a2.id] ?: 0)
        val startTrim = if (a1.charge != 0) TRIM_RADIUS + 4f else TRIM_RADIUS
        val endTrim = if (a2.charge != 0) TRIM_RADIUS + 4f else TRIM_RADIUS
        val start = if (a1HasLabel) p1 + u * startTrim else p1
        val end = if (a2HasLabel) p2 - u * endTrim else p2
        val trimmedDelta = end - start
        val trimmedLength = trimmedDelta.getDistance()
        if (trimmedDelta.x * u.x + trimmedDelta.y * u.y <= 4f) continue

        // Check if bond belongs to a ring/cycle
        val ringCycleAtomIds = findShortestCycleForBond(bond, graph.bonds)
        val isRingBond = ringCycleAtomIds != null

        // Orient normal vector `n` toward interior of the ring (if ring bond) or neighbors
        val referencePositions = if (ringCycleAtomIds != null) {
            ringCycleAtomIds
                .filter { it != a1.id && it != a2.id }
                .mapNotNull { atomsMap[it]?.position }
        } else {
            graph.bonds.mapNotNull { other ->
                when {
                    other.id == bond.id -> null
                    other.atom1Id == a1.id || other.atom1Id == a2.id -> atomsMap[other.atom2Id]?.position
                    other.atom2Id == a1.id || other.atom2Id == a2.id -> atomsMap[other.atom1Id]?.position
                    else -> null
                }
            }
        }
        if (referencePositions.isNotEmpty()) {
            val avgRef = Offset(
                x = referencePositions.map { it.x }.average().toFloat(),
                y = referencePositions.map { it.y }.average().toFloat()
            )
            val mid = (p1 + p2) * 0.5f
            val toInside = avgRef - mid
            if (toInside.x * n.x + toInside.y * n.y < 0f) {
                n = Offset(-n.x, -n.y)
            }
        }

        val bondColor = Color(0xFF0F172A)

        when (bond.type) {
            BondType.SINGLE -> {
                drawLine(
                    color = bondColor,
                    start = start,
                    end = end,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
            BondType.DOUBLE -> {
                // Asymmetric Drawing for ALL Double Bonds (both in rings and aliphatic chains):
                // 1. Primary line directly from p1 to p2 (respecting label text trimming: start -> end)
                // This ensures adjacent single bonds connect seamlessly to the exact same vertices.
                drawLine(
                    color = bondColor,
                    start = start,
                    end = end,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                // 2. Second (pi) line offset by normal vector (+n * 14f, or -n * 14f if flipDoubleBond is true)
                // and shortened by 16f at both ends
                val doubleBondOffset = 14f
                val normalOffset = if (bond.flipDoubleBond) -n * doubleBondOffset else n * doubleBondOffset
                val shorten1 = if (a1HasLabel) 0f else min(16f, trimmedLength * 0.25f)
                val shorten2 = if (a2HasLabel) 0f else min(16f, trimmedLength * 0.25f)
                val s1 = start + u * shorten1 + normalOffset
                val s2 = end - u * shorten2 + normalOffset
                drawLine(
                    color = bondColor,
                    start = s1,
                    end = s2,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
            BondType.TRIPLE -> {
                val tripleBondOffset = 13f
                // 1. Center (sigma) line remains full length from p1 to p2 (respecting text trimming: start -> end)
                drawLine(
                    color = bondColor,
                    start = start,
                    end = end,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                // 2. Two outer parallel (pi) lines at +n * 13f and -n * 13f shortened inward along u by 16f
                val shorten1 = if (a1HasLabel) 0f else min(16f, trimmedLength * 0.25f)
                val shorten2 = if (a2HasLabel) 0f else min(16f, trimmedLength * 0.25f)
                val outer1Start = start + (n * tripleBondOffset) + (u * shorten1)
                val outer1End = end + (n * tripleBondOffset) - (u * shorten2)
                val outer2Start = start - (n * tripleBondOffset) + (u * shorten1)
                val outer2End = end - (n * tripleBondOffset) - (u * shorten2)

                drawLine(
                    color = bondColor,
                    start = outer1Start,
                    end = outer1End,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = bondColor,
                    start = outer2Start,
                    end = outer2End,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
            BondType.WEDGE_UP -> {
                // Solid filled triangle starting at `start` (p1) and expanding to `end ± n * 8f` (p2 ± n * 8f)
                val wedgePath = Path().apply {
                    moveTo(start.x, start.y)
                    lineTo(end.x + n.x * 8f, end.y + n.y * 8f)
                    lineTo(end.x - n.x * 8f, end.y - n.y * 8f)
                    close()
                }
                drawPath(
                    path = wedgePath,
                    color = bondColor,
                    style = Fill
                )
            }
            BondType.WEDGE_DOWN -> {
                // Hashed wedge: loop t from 0.1 to 1.0 in increments of 0.12
                var t = 0.1f
                while (t <= 1.001f) {
                    val pc = start + u * (trimmedLength * t)
                    val w = 8f * t
                    drawLine(
                        color = bondColor,
                        start = pc + n * w,
                        end = pc - n * w,
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    t += 0.12f
                }
            }
            BondType.DELOCALIZED -> {
                val delocalizedBondOffset = 13f
                // 1. Standard solid line from p1 (start) to p2 (end)
                drawLine(
                    color = bondColor,
                    start = start,
                    end = end,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                // 2. Parallel dashed line offset by n * 13f
                val shorten1 = if (isRingBond && !a1HasLabel) min(14f, trimmedLength * 0.22f) else 0f
                val shorten2 = if (isRingBond && !a2HasLabel) min(14f, trimmedLength * 0.22f) else 0f
                drawLine(
                    color = bondColor,
                    start = start + u * shorten1 + n * delocalizedBondOffset,
                    end = end - u * shorten2 + n * delocalizedBondOffset,
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            }
            BondType.HYDROGEN -> {
                // Single straight dashed line with slightly thinner strokeWidth
                drawLine(
                    color = bondColor,
                    start = start,
                    end = end,
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            }
        }
    }

    // 2. Render Skeletal Formula, Element-Anchored Implicit Hydrogens & Superscript Formal Charges
    val labelPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        textSize = 34f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val chargePaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.LEFT
        textSize = 34f * 0.70f // 70% of main text size for superscript charge
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    for (atom in graph.atoms) {
        val connectedBonds = graph.bonds.filter {
            it.atom1Id == atom.id || it.atom2Id == atom.id
        }
        val bondCount = connectedBonds.size
        val shouldDrawLabel = hasVisibleLabel(atom, bondCount)

        if (shouldDrawLabel) {
            val bondOrderSum = connectedBonds.sumOf { b ->
                when (b.type) {
                    BondType.SINGLE, BondType.WEDGE_UP, BondType.WEDGE_DOWN, BondType.DELOCALIZED -> 1
                    BondType.DOUBLE -> 2
                    BondType.TRIPLE -> 3
                    BondType.HYDROGEN -> 0
                }
            }
            val targetValence = if (atom.element == "O" && atom.showExplicitCarbon) {
                0
            } else {
                getTargetValence(atom.element, atom.charge)
            }
            val implicitH = max(0, targetValence - bondOrderSum)
            val hText = formatHydrogenCount(implicitH)
            val chargeText = formatChargeSuperscript(atom.charge)

            // Determine incoming bond unit vector `u` (from neighbor(s) toward `atom.position`)
            val neighborPositions = connectedBonds.mapNotNull { b ->
                val nbrId = if (b.atom1Id == atom.id) b.atom2Id else b.atom1Id
                atomsMap[nbrId]?.position
            }
            val incomingU = if (neighborPositions.isNotEmpty()) {
                val avgNbr = Offset(
                    x = neighborPositions.map { it.x }.average().toFloat(),
                    y = neighborPositions.map { it.y }.average().toFloat()
                )
                val vec = atom.position - avgNbr
                if (vec.getDistance() > 1e-3f) vec / vec.getDistance() else Offset(1f, 0f)
            } else {
                Offset(1f, 0f)
            }

            // Format digits in multi-atom functional groups as subscripts (e.g., "SO3H" -> "SO₃H")
            val displayElement = formatSubscriptFormula(atom.element)

            // Measure main element symbol width vs hydrogen suffix/prefix width
            val elWidth = labelPaint.measureText(displayElement)
            val elHalfWidth = elWidth / 2f
            val hWidth = if (hText.isNotEmpty()) labelPaint.measureText(hText) else 0f
            val chargeWidth = if (chargeText.isNotEmpty()) chargePaint.measureText(chargeText) else 0f

            // Right edge of the rendered main label (used to anchor Top-Right superscript charge)
            val labelRightEdge = if (hText.isNotEmpty() && incomingU.x >= 0f) {
                atom.position.x + elHalfWidth + 1f + hWidth
            } else {
                atom.position.x + elHalfWidth
            }

            // Expand white background masking behind atom when rendering on an opaque canvas
            if (!transparentBackground) {
                val baseMaskRadius = if (atom.charge != 0) 24f else 19f
                if (elHalfWidth + 6f > baseMaskRadius) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(atom.position.x - elHalfWidth - 6f, atom.position.y - baseMaskRadius),
                        size = Size((elHalfWidth + 6f) * 2f, baseMaskRadius * 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(baseMaskRadius, baseMaskRadius)
                    )
                } else {
                    drawCircle(
                        color = Color.White,
                        radius = baseMaskRadius,
                        center = atom.position
                    )
                }
                if (hText.isNotEmpty()) {
                    val hCenterOffset = if (incomingU.x >= 0f) {
                        elHalfWidth + hWidth / 2f
                    } else {
                        -(elHalfWidth + hWidth / 2f)
                    }
                    drawCircle(
                        color = Color.White,
                        radius = if (atom.charge != 0) 20f else 17f,
                        center = Offset(atom.position.x + hCenterOffset, atom.position.y)
                    )
                }
                if (chargeText.isNotEmpty()) {
                    drawCircle(
                        color = Color.White,
                        radius = 14f,
                        center = Offset(
                            x = labelRightEdge + 2f + chargeWidth / 2f,
                            y = atom.position.y - labelPaint.textSize * 0.35f
                        )
                    )
                }
            }

            val atomColorInt = getElementColorInt(atom.element)
            labelPaint.color = atomColorInt
            chargePaint.color = atomColorInt

            val fontMetrics = labelPaint.fontMetrics
            val baselineY = atom.position.y - (fontMetrics.descent + fontMetrics.ascent) / 2f

            // Center ONLY the main element/functional-group symbol at (x, y)
            labelPaint.textAlign = Paint.Align.CENTER
            drawContext.canvas.nativeCanvas.drawText(
                displayElement,
                atom.position.x,
                baselineY,
                labelPaint
            )

            // Draw H and subscript count to the RIGHT (if u.x >= 0) or LEFT (if u.x < 0)
            if (hText.isNotEmpty()) {
                if (incomingU.x >= 0f) {
                    labelPaint.textAlign = Paint.Align.LEFT
                    drawContext.canvas.nativeCanvas.drawText(
                        hText,
                        atom.position.x + elHalfWidth + 1f,
                        baselineY,
                        labelPaint
                    )
                } else {
                    labelPaint.textAlign = Paint.Align.RIGHT
                    drawContext.canvas.nativeCanvas.drawText(
                        hText,
                        atom.position.x - elHalfWidth - 1f,
                        baselineY,
                        labelPaint
                    )
                }
            }

            // Draw superscript formal charge offset to Top-Right of main text label
            if (chargeText.isNotEmpty()) {
                val chargeX = labelRightEdge + 2f
                val chargeY = baselineY - labelPaint.textSize * 0.38f
                drawContext.canvas.nativeCanvas.drawText(
                    chargeText,
                    chargeX,
                    chargeY,
                    chargePaint
                )
            }
        }
    }

    // 3. Render Electron Decorations (Lone Pairs & Radicals / Single Electrons)
    val electronColor = Color(0xFF0F172A)
    for (electron in graph.electrons) {
        val atom = atomsMap[electron.atomId] ?: continue
        val angle = electron.angle
        val center = atom.pos + Offset(cos(angle) * 22f, sin(angle) * 22f)
        if (!electron.isPair) {
            // Radical: single filled circle at `center` with `radius = 3.5f`
            drawCircle(
                color = electronColor,
                radius = 3.5f,
                center = center
            )
        } else {
            // Lone Pair: perpendicular vector `perp = Offset(-sin(angle), cos(angle)) * 5f`
            val perp = Offset(-sin(angle), cos(angle)) * 5f
            drawCircle(
                color = electronColor,
                radius = 3.5f,
                center = center + perp
            )
            drawCircle(
                color = electronColor,
                radius = 3.5f,
                center = center - perp
            )
        }
    }

    // 4. Render Polymer Brackets with Subscripts (`[ ... ]n`)
    for (bracket in graph.brackets) {
        drawPolymerBracket(bracket = bracket)
    }

    // 5. Render Reaction & Mechanism (Electron-Pushing) Arrows
    for (arrow in graph.arrows) {
        drawReactionOrMechanismArrow(
            arrow = arrow,
            atoms = graph.atoms,
            bonds = graph.bonds
        )
    }
}

/**
 * Renders a Polymer Square Bracket pair (`[ ... ]`) from [Bracket.topLeft] to [Bracket.bottomRight]
 * with its subscript label (default `"n"`) positioned at the bottom-right corner.
 */
fun DrawScope.drawPolymerBracket(
    bracket: Bracket,
    bracketColor: Color = Color(0xFF0F172A)
) {
    val left = min(bracket.topLeft.x, bracket.bottomRight.x)
    val right = max(bracket.topLeft.x, bracket.bottomRight.x)
    val top = min(bracket.topLeft.y, bracket.bottomRight.y)
    val bottom = max(bracket.topLeft.y, bracket.bottomRight.y)
    val width = right - left
    val height = bottom - top
    if (width < 4f && height < 4f) return

    val lip = min(18f, max(10f, width * 0.15f))
    val strokeStyle = Stroke(width = 4f, cap = StrokeCap.Square)

    // Left Square Bracket `[`
    val leftBracketPath = Path().apply {
        moveTo(left + lip, top)
        lineTo(left, top)
        lineTo(left, bottom)
        lineTo(left + lip, bottom)
    }
    drawPath(
        path = leftBracketPath,
        color = bracketColor,
        style = strokeStyle
    )

    // Right Square Bracket `]`
    val rightBracketPath = Path().apply {
        moveTo(right - lip, top)
        lineTo(right, top)
        lineTo(right, bottom)
        lineTo(right - lip, bottom)
    }
    drawPath(
        path = rightBracketPath,
        color = bracketColor,
        style = strokeStyle
    )

    // Subscript label (e.g. "n") at bottom-right outside corner
    if (bracket.subscript.isNotEmpty()) {
        val subPaint = Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.LEFT
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            color = android.graphics.Color.argb(
                (bracketColor.alpha * 255).roundToInt(),
                (bracketColor.red * 255).roundToInt(),
                (bracketColor.green * 255).roundToInt(),
                (bracketColor.blue * 255).roundToInt()
            )
        }
        drawContext.canvas.nativeCanvas.drawText(
            bracket.subscript,
            right + 7f,
            bottom + 10f,
            subPaint
        )
    }
}

/**
 * Intelligent Cubic Bezier Smart Routing (2 Control Points + C-Curve & S-Curve Obstacle Avoidance):
 * - Returns a `Pair<Offset, Offset>` representing `(c1, c2)`.
 * - Pushes `c1` outward from `start` and `c2` outward from `end` along the perpendicular `normal` vector.
 * - Loops through offset magnitudes from `40f` to `400f` in steps of `40f`:
 *   1. Symmetric positive push (`c1` positive, `c2` positive)
 *   2. Symmetric negative push (`c1` negative, `c2` negative)
 *   3. Asymmetric S-curve pushes (`c1` positive & `c2` negative, then `c1` negative & `c2` positive)
 * - Samples 20 points along the Cubic Bezier curve:
 *   `P(t) = (1-t)^3 * start + 3(1-t)^2 * t * c1 + 3(1-t) * t^2 * c2 + t^3 * end`
 * - Checks every sampled point against all `Atom` positions (`distance < 60f`) and `Bond` segments (`distance < 35f`).
 * - Returns the first collision-free `(c1, c2)` pair, or falls back to a wide default `(c1, c2)`.
 */
fun findSmartControlPoints(
    start: Offset,
    end: Offset,
    atoms: List<Atom>,
    bonds: List<Bond>
): Pair<Offset, Offset> {
    val delta = end - start
    val distance = delta.getDistance()
    if (distance < 1e-3f) {
        return (start + Offset(-120f, -200f)) to (end + Offset(120f, -200f))
    }

    val u = delta / distance
    val normal = Offset(u.y, -u.x)
    val atomMap = atoms.associateBy { it.id }

    // Anchor bases near start and end so c1 pushes out from start and c2 pushes out from end
    val base1 = start + u * (distance * 0.2f)
    val base2 = end - u * (distance * 0.2f)

    fun sampleCubicBezier(c1: Offset, c2: Offset, t: Float): Offset {
        val oneMinusT = 1f - t
        val oneMinusT2 = oneMinusT * oneMinusT
        val oneMinusT3 = oneMinusT2 * oneMinusT
        val t2 = t * t
        val t3 = t2 * t

        val w0 = oneMinusT3
        val w1 = 3f * oneMinusT2 * t
        val w2 = 3f * oneMinusT * t2
        val w3 = t3

        return Offset(
            x = w0 * start.x + w1 * c1.x + w2 * c2.x + w3 * end.x,
            y = w0 * start.y + w1 * c1.y + w2 * c2.y + w3 * end.y
        )
    }

    fun hasCubicCollision(c1: Offset, c2: Offset, ignoreEndpointAnchors: Boolean): Boolean {
        val numSamples = 20
        for (i in 0 until numSamples) {
            val t = i.toFloat() / (numSamples - 1).toFloat()
            val pt = sampleCubicBezier(c1, c2, t)
            val isNearCurveEnd = ignoreEndpointAnchors && (t <= 0.12f || t >= 0.88f)

            // 1. Check distance to every Atom position (< 60f)
            for (atom in atoms) {
                if (isNearCurveEnd &&
                    ((atom.position - start).getDistance() < 60f || (atom.position - end).getDistance() < 60f)
                ) {
                    continue
                }
                if ((pt - atom.position).getDistance() < 60f) {
                    return true
                }
            }

            // 2. Check distance to every Bond line segment (< 35f)
            for (bond in bonds) {
                val p1 = atomMap[bond.atom1Id]?.position ?: continue
                val p2 = atomMap[bond.atom2Id]?.position ?: continue
                if (isNearCurveEnd &&
                    (distancePointToSegment(start, p1, p2) < 35f || distancePointToSegment(end, p1, p2) < 35f)
                ) {
                    continue
                }
                if (distancePointToSegment(pt, p1, p2) < 35f) {
                    return true
                }
            }
        }
        return false
    }

    fun candidatePairsForOffset(offset: Float): List<Pair<Offset, Offset>> = listOf(
        // 1. Both c1 and c2 pushed in positive normal direction (C-curve arch)
        (base1 + normal * offset) to (base2 + normal * offset),
        (start + normal * offset) to (end + normal * offset),
        // 2. Both c1 and c2 pushed in negative normal direction (opposite C-curve arch)
        (base1 - normal * offset) to (base2 - normal * offset),
        (start - normal * offset) to (end - normal * offset),
        // 3. Asymmetric pushes for S-curves (c1 positive, c2 negative & vice-versa)
        (base1 + normal * offset) to (base2 - normal * offset),
        (base1 - normal * offset) to (base2 + normal * offset),
        (start + normal * offset) to (end - normal * offset),
        (start - normal * offset) to (end + normal * offset)
    )

    // Pass 1: Strict collision check across all 20 sampled Cubic Bezier points (t in 0.0..1.0)
    var offset = 40f
    while (offset <= 400f) {
        for (pair in candidatePairsForOffset(offset)) {
            if (!hasCubicCollision(pair.first, pair.second, ignoreEndpointAnchors = false)) {
                return pair
            }
        }
        offset += 40f
    }

    // Pass 2: If the user anchored the start/end directly on an atom or bond, ignore only that endpoint anchor
    offset = 40f
    while (offset <= 400f) {
        for (pair in candidatePairsForOffset(offset)) {
            if (!hasCubicCollision(pair.first, pair.second, ignoreEndpointAnchors = true)) {
                return pair
            }
        }
        offset += 40f
    }

    // Fallback wide default (c1, c2)
    val defaultOffset = 240f
    return (base1 + normal * defaultOffset) to (base2 + normal * defaultOffset)
}

/**
 * Renders a [ArrowType.STRAIGHT_REACTION], [ArrowType.CURVED_MECHANISM], [ArrowType.SMART_MECHANISM],
 * or [ArrowType.ARROW_MANUAL_4PT] arrow on [DrawScope]:
 * - Arrowhead length is `25f` and uses an open V-shape (chevron) `Path` from `leftCorner` -> `tip` -> `rightCorner`
 *   drawn with `style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)`.
 * - All mechanism arrows ([ArrowType.CURVED_MECHANISM], [ArrowType.SMART_MECHANISM], [ArrowType.ARROW_MANUAL_4PT])
 *   are rendered in [Color.Red] (both shaft curve and chevron arrowhead).
 * - [ArrowType.STRAIGHT_REACTION] remains in the default black/foreground color ([arrowColor]).
 */
fun DrawScope.drawReactionOrMechanismArrow(
    arrow: Arrow,
    atoms: List<Atom> = emptyList(),
    bonds: List<Bond> = emptyList(),
    arrowColor: Color = Color(0xFF0F172A)
) {
    val start = arrow.start
    val end = arrow.end
    val delta = end - start
    val distance = delta.getDistance()
    if (distance < 6f) return

    val headSize = 25f
    val headAngleOffsetRad = Math.toRadians(30.0) // +/- 30 degrees offset for left & right corners
    val chevronStroke = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (arrow.type) {
        ArrowType.STRAIGHT_REACTION -> {
            val reactionColor = arrowColor
            val angle = atan2(delta.y.toDouble(), delta.x.toDouble())
            drawLine(
                color = reactionColor,
                start = start,
                end = end,
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )

            val leftCornerAngle = angle + PI - headAngleOffsetRad
            val rightCornerAngle = angle + PI + headAngleOffsetRad
            val leftCorner = Offset(
                x = end.x + (cos(leftCornerAngle) * headSize).toFloat(),
                y = end.y + (sin(leftCornerAngle) * headSize).toFloat()
            )
            val rightCorner = Offset(
                x = end.x + (cos(rightCornerAngle) * headSize).toFloat(),
                y = end.y + (sin(rightCornerAngle) * headSize).toFloat()
            )
            val headPath = Path().apply {
                moveTo(leftCorner.x, leftCorner.y)
                lineTo(end.x, end.y)
                lineTo(rightCorner.x, rightCorner.y)
            }
            drawPath(
                path = headPath,
                color = reactionColor,
                style = chevronStroke
            )
        }

        ArrowType.CURVED_MECHANISM -> {
            val mechanismColor = Color.Red
            val mid = (start + end) * 0.5f
            val u = delta / distance
            val normal = Offset(u.y, -u.x)
            val c = mid + normal * (distance * 0.35f)

            val curvePath = Path().apply {
                moveTo(start.x, start.y)
                quadraticBezierTo(c.x, c.y, end.x, end.y)
            }
            drawPath(
                path = curvePath,
                color = mechanismColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // Tangent vector at t = 1 is proportional to (end - C)
            val tangent = end - c
            val tangentAngle = atan2(tangent.y.toDouble(), tangent.x.toDouble())
            val leftCornerAngle = tangentAngle + PI - headAngleOffsetRad
            val rightCornerAngle = tangentAngle + PI + headAngleOffsetRad
            val leftCorner = Offset(
                x = end.x + (cos(leftCornerAngle) * headSize).toFloat(),
                y = end.y + (sin(leftCornerAngle) * headSize).toFloat()
            )
            val rightCorner = Offset(
                x = end.x + (cos(rightCornerAngle) * headSize).toFloat(),
                y = end.y + (sin(rightCornerAngle) * headSize).toFloat()
            )

            val headPath = Path().apply {
                moveTo(leftCorner.x, leftCorner.y)
                lineTo(end.x, end.y)
                lineTo(rightCorner.x, rightCorner.y)
            }
            drawPath(
                path = headPath,
                color = mechanismColor,
                style = chevronStroke
            )
        }

        ArrowType.SMART_MECHANISM -> {
            val mechanismColor = Color.Red
            val (c1, c2) = findSmartControlPoints(start, end, atoms, bonds)

            val curvePath = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
            }
            drawPath(
                path = curvePath,
                color = mechanismColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // Derivative (tangent) of the Cubic Bezier at t = 1.0 is 3 * (end - c2)
            val tangent = (end - c2) * 3f
            val tangentAngle = atan2(tangent.y.toDouble(), tangent.x.toDouble())
            val leftCornerAngle = tangentAngle + PI - headAngleOffsetRad
            val rightCornerAngle = tangentAngle + PI + headAngleOffsetRad
            val leftCorner = Offset(
                x = end.x + (cos(leftCornerAngle) * headSize).toFloat(),
                y = end.y + (sin(leftCornerAngle) * headSize).toFloat()
            )
            val rightCorner = Offset(
                x = end.x + (cos(rightCornerAngle) * headSize).toFloat(),
                y = end.y + (sin(rightCornerAngle) * headSize).toFloat()
            )

            val headPath = Path().apply {
                moveTo(leftCorner.x, leftCorner.y)
                lineTo(end.x, end.y)
                lineTo(rightCorner.x, rightCorner.y)
            }
            drawPath(
                path = headPath,
                color = mechanismColor,
                style = chevronStroke
            )
        }

        ArrowType.ARROW_MANUAL_4PT -> {
            val mechanismColor = Color.Red
            val p0 = arrow.p0
            val p1 = arrow.p1
            val p2 = arrow.p2
            val p3 = arrow.p3

            // 1. Tangent Calculation (Catmull-Rom with tension = 0.25f)
            val tension = 0.25f
            val t0 = Offset((p1.x - p0.x) * tension, (p1.y - p0.y) * tension)
            val t1 = Offset((p2.x - p0.x) * tension, (p2.y - p0.y) * tension)
            val t2 = Offset((p3.x - p1.x) * tension, (p3.y - p1.y) * tension)
            val t3 = Offset((p3.x - p2.x) * tension, (p3.y - p2.y) * tension)

            // 2. Smooth Interpolating Path passing EXACTLY through P0 -> P1 -> P2 -> P3
            val curvePath = Path().apply {
                moveTo(p0.x, p0.y)
                // Segment 1 (P0 to P1)
                cubicTo(p0.x + t0.x, p0.y + t0.y, p1.x - t1.x, p1.y - t1.y, p1.x, p1.y)
                // Segment 2 (P1 to P2)
                cubicTo(p1.x + t1.x, p1.y + t1.y, p2.x - t2.x, p2.y - t2.y, p2.x, p2.y)
                // Segment 3 (P2 to P3)
                cubicTo(p2.x + t2.x, p2.y + t2.y, p3.x - t3.x, p3.y - t3.y, p3.x, p3.y)
            }
            drawPath(
                path = curvePath,
                color = mechanismColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // 3. Open V-Shape Chevron Arrowhead Alignment at p3 along tangent t3
            val angle = atan2(t3.y, t3.x).toDouble()
            val manualBaseAngleRad = Math.toRadians(35.0)
            val leftCornerAngle = angle + PI - manualBaseAngleRad
            val rightCornerAngle = angle + PI + manualBaseAngleRad
            val leftCorner = Offset(
                x = p3.x + (cos(leftCornerAngle) * headSize).toFloat(),
                y = p3.y + (sin(leftCornerAngle) * headSize).toFloat()
            )
            val rightCorner = Offset(
                x = p3.x + (cos(rightCornerAngle) * headSize).toFloat(),
                y = p3.y + (sin(rightCornerAngle) * headSize).toFloat()
            )

            val headPath = Path().apply {
                moveTo(leftCorner.x, leftCorner.y)
                lineTo(p3.x, p3.y)
                lineTo(rightCorner.x, rightCorner.y)
            }
            drawPath(
                path = headPath,
                color = mechanismColor,
                style = chevronStroke
            )
        }
    }
}

/**
 * Off-screen High-Resolution Bitmap Generator:
 * - Calculates the bounding box (min/max X and Y) of all atoms and arrows in [graph].
 * - Supports [transparentBackground] for exporting transparent PNG stickers into the Lab Setup canvas.
 * - When [transparentBackground] is false, fills the background with solid White for gallery export.
 */
fun generateMoleculeBitmap(
    graph: MolecularGraph,
    transparentBackground: Boolean = false
): Bitmap {
    val padding = if (transparentBackground) 36f else 100f
    val scaleFactor = if (transparentBackground) 0.65f else 2.5f

    val allPoints = buildList {
        graph.atoms.forEach { add(it.position) }
        graph.arrows.forEach { arrow ->
            add(arrow.p0)
            add(arrow.p3)
            when (arrow.type) {
                ArrowType.CURVED_MECHANISM -> {
                    val delta = arrow.end - arrow.start
                    val dist = delta.getDistance()
                    if (dist > 1f) {
                        val u = delta / dist
                        val normal = Offset(u.y, -u.x)
                        val cp = (arrow.start + arrow.end) * 0.5f + normal * (dist * 0.35f)
                        add(cp)
                    }
                }
                ArrowType.SMART_MECHANISM -> {
                    val (c1, c2) = findSmartControlPoints(arrow.start, arrow.end, graph.atoms, graph.bonds)
                    add(c1)
                    add(c2)
                }
                ArrowType.ARROW_MANUAL_4PT -> {
                    add(arrow.p1)
                    add(arrow.p2)
                }
                ArrowType.STRAIGHT_REACTION -> Unit
            }
        }
        graph.brackets.forEach { bracket ->
            add(bracket.topLeft)
            add(bracket.bottomRight + Offset(28f, 20f))
        }
    }

    val minX = allPoints.minOfOrNull { it.x } ?: 0f
    val maxX = allPoints.maxOfOrNull { it.x } ?: 200f
    val minY = allPoints.minOfOrNull { it.y } ?: 0f
    val maxY = allPoints.maxOfOrNull { it.y } ?: 200f

    val contentWidth = max(120f, maxX - minX)
    val contentHeight = max(120f, maxY - minY)

    val unscaledWidth = contentWidth + padding * 2f
    val unscaledHeight = contentHeight + padding * 2f

    val minDim = if (transparentBackground) 140 else 400
    val bitmapWidth = (unscaledWidth * scaleFactor).roundToInt().coerceIn(minDim, 4096)
    val bitmapHeight = (unscaledHeight * scaleFactor).roundToInt().coerceIn(minDim, 4096)

    val effScaleX = bitmapWidth.toFloat() / unscaledWidth
    val effScaleY = bitmapHeight.toFloat() / unscaledHeight
    val effScale = min(effScaleX, effScaleY)

    val centeredOffsetX = (bitmapWidth / effScale - contentWidth) / 2f - minX
    val centeredOffsetY = (bitmapHeight / effScale - contentHeight) / 2f - minY

    val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
    val composeCanvas = androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap())
    val drawScope = CanvasDrawScope()

    drawScope.draw(
        density = Density(effScale),
        layoutDirection = LayoutDirection.Ltr,
        canvas = composeCanvas,
        size = Size(bitmapWidth.toFloat(), bitmapHeight.toFloat())
    ) {
        if (!transparentBackground) {
            // Solid White background to avoid dark-mode transparency issues
            drawRect(
                color = Color.White,
                size = Size(bitmapWidth.toFloat(), bitmapHeight.toFloat())
            )
        }

        drawContext.transform.scale(effScale, effScale, Offset.Zero)
        drawContext.transform.translate(left = centeredOffsetX, top = centeredOffsetY)

        drawMolecule(graph, transparentBackground = transparentBackground)
    }

    return bitmap
}

/**
 * Saves [bitmap] as a PNG image to the device's Pictures directory using Android's [MediaStore] API.
 * Works on Android 10+ (API 29+) without requiring legacy WRITE_EXTERNAL_STORAGE permissions.
 */
fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Boolean {
    return try {
        val filename = "ChemStructure_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return false

        val compressedOk = resolver.openOutputStream(imageUri)?.use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } ?: false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(imageUri, contentValues, null, null)
        }

        compressedOk
    } catch (e: Exception) {
        false
    }
}

/**
 * MDL Molfile (V2000) Generator (`generateMolFile`):
 * Exports the drawn [MolecularGraph] to standard MDL V2000 `.mol` format compatible with desktop
 * chemical editors such as ChemDraw, MarvinSketch, and KingDraw.
 *
 * - **Header Block**: 3 lines (`"NativeAndroidEditor"`, `"  2D"`, and a blank comment line).
 * - **Counts Line**: `%3d%3d  0  0  0  0  0  0  0  0999 V2000`
 * - **Atom Block**:
 *   - Converts canvas pixels to Angstroms using `scale = 1.54f / BOND_LENGTH` (standard 1.54 Å bond length).
 *   - Inverts the Y-axis (`-y * scale`) because Android Canvas Y increases downward while chemical Y increases upward.
 *   - Maps formal charges to V2000 charge codes: `0 -> 0`, `+1 -> 3`, `+2 -> 2`, `+3 -> 1`, `-1 -> 5`, `-2 -> 6`, `-3 -> 7`.
 * - **Bond Block**:
 *   - Uses 1-based atom indices (`%3d%3d`).
 *   - Maps bond types: `SINGLE = 1`, `DOUBLE = 2`, `TRIPLE = 3`, `DELOCALIZED = 4`, `HYDROGEN = 8`, `WEDGE_UP / WEDGE_DOWN = 1`.
 *   - Maps bond stereo: `None = 0`, `WEDGE_UP = 1`, `WEDGE_DOWN = 6`.
 * - Terminates with `M  END`.
 */
fun generateMolFile(graph: MolecularGraph): String {
    val sb = StringBuilder()

    // 1. Header Block (3 lines)
    sb.append("NativeAndroidEditor\n")
    sb.append("  2D\n")
    sb.append("\n")

    val atoms = graph.atoms
    // Map atom IDs to 1-based Molfile indices
    val atomIndexMap = atoms.mapIndexed { index, atom -> atom.id to (index + 1) }.toMap()
    val bonds = graph.bonds.filter { bond ->
        atomIndexMap.containsKey(bond.atom1Id) && atomIndexMap.containsKey(bond.atom2Id)
    }

    // 2. Counts Line Formatting
    sb.append(
        String.format(
            Locale.US,
            "%3d%3d  0  0  0  0  0  0  0  0999 V2000\n",
            atoms.size,
            bonds.size
        )
    )

    // 3. Atom Block (Pixels -> Angstroms, Y-axis inverted)
    val scale = 1.54f / BOND_LENGTH
    for (atom in atoms) {
        val x = atom.position.x * scale
        val y = -atom.position.y * scale
        val z = 0.0f

        // Element Symbol Sanitization: extract standard base chemical element (e.g., "NH2" -> "N", "OH" -> "O", "CH3" -> "C", "Cl" -> "Cl")
        val alphaOnly = atom.element.replace(Regex("[^a-zA-Z]"), "").take(3)
        val baseElement = when (alphaOnly) {
            "HO" -> "O"
            "HS" -> "S"
            "HN" -> "N"
            else -> Regex("^[A-Z][a-z]?").find(alphaOnly)?.value
                ?: alphaOnly.replaceFirstChar { it.uppercase() }.take(3).ifEmpty { "C" }
        }

        // V2000 Charge Mapping: 0=0, +1=3, +2=2, +3=1, -1=5, -2=6, -3=7
        val chargeMap = when (atom.charge) {
            0 -> 0
            1 -> 3
            2 -> 2
            3 -> 1
            -1 -> 5
            -2 -> 6
            -3 -> 7
            else -> 0
        }

        sb.append(
            String.format(
                Locale.US,
                "%10.4f%10.4f%10.4f %-3s 0%3d  0  0  0  0  0  0  0  0  0  0\n",
                x,
                y,
                z,
                baseElement,
                chargeMap
            )
        )
    }

    // 4. Bond Block (1-based atom indices, bond type, and bond stereo)
    for (bond in bonds) {
        val a1 = atomIndexMap[bond.atom1Id] ?: continue
        val a2 = atomIndexMap[bond.atom2Id] ?: continue

        val bondType = when (bond.type) {
            BondType.SINGLE -> 1
            BondType.DOUBLE -> 2
            BondType.TRIPLE -> 3
            BondType.DELOCALIZED -> 4
            BondType.HYDROGEN -> 8
            BondType.WEDGE_UP -> 1
            BondType.WEDGE_DOWN -> 1
        }

        val stereo = when (bond.type) {
            BondType.WEDGE_UP -> 1
            BondType.WEDGE_DOWN -> 6
            else -> 0
        }

        sb.append(
            String.format(
                Locale.US,
                "%3d%3d%3d%3d  0  0  0\n",
                a1,
                a2,
                bondType,
                stereo
            )
        )
    }

    // 5. Terminate with M  END
    sb.append("M  END\n")
    return sb.toString()
}

/**
 * Copies the generated `.mol` V2000 string to the Android Clipboard (with a confirmation Toast)
 * and opens the standard Android Share sheet (`Intent.ACTION_SEND`, `text/plain`) so the user can
 * either paste or share the `.mol` file directly to desktop software like ChemDraw.
 */
fun exportMolFile(context: Context, graph: MolecularGraph) {
    val molContent = generateMolFile(graph)

    // 1. Copy directly to the Android Clipboard & show Toast
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("MDL Molfile (.mol)", molContent))
    Toast.makeText(
        context,
        "Molfile copied! You can paste this as a .mol file",
        Toast.LENGTH_SHORT
    ).show()

    // 2. Launch standard Android Share Intent (Intent.ACTION_SEND, text/plain)
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "chemical_structure.mol")
            putExtra(Intent.EXTRA_TITLE, "Export MDL Molfile (.mol)")
            putExtra(Intent.EXTRA_TEXT, molContent)
        }
        val chooser = Intent.createChooser(shareIntent, "Export .mol File").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: Exception) {
        // Clipboard copy and Toast already succeeded if no share target is available
    }
}

// ============================================================================
// 2C. Local Save & Load (Project Library) JSON Serialization & Storage
// ============================================================================

private const val PREFS_NAME = "chemical_structure_projects_prefs"
private const val KEY_SAVED_PROJECTS = "saved_molecular_projects_json"

private data class SerializedAtomDto(
    val id: Int = 1,
    val element: String = "C",
    val x: Float = 0f,
    val y: Float = 0f,
    val showExplicitCarbon: Boolean = false,
    val charge: Int = 0
)

private data class SerializedBondDto(
    val id: Int = 1,
    val atom1Id: Int = 1,
    val atom2Id: Int = 2,
    val type: String = BondType.SINGLE.name,
    val flipDoubleBond: Boolean = false
)

private data class SerializedArrowDto(
    val p0x: Float = 0f,
    val p0y: Float = 0f,
    val p1x: Float = 0f,
    val p1y: Float = 0f,
    val p2x: Float = 0f,
    val p2y: Float = 0f,
    val p3x: Float = 0f,
    val p3y: Float = 0f,
    val type: String = ArrowType.STRAIGHT_REACTION.name
)

private data class SerializedElectronDto(
    val atomId: Int = 1,
    val isPair: Boolean = true,
    val angle: Float = 0f
)

private data class SerializedBracketDto(
    val topLeftX: Float = 0f,
    val topLeftY: Float = 0f,
    val bottomRightX: Float = 0f,
    val bottomRightY: Float = 0f,
    val subscript: String = "n"
)

private data class SerializedMolecularGraphDto(
    val atoms: List<SerializedAtomDto> = emptyList(),
    val bonds: List<SerializedBondDto> = emptyList(),
    val arrows: List<SerializedArrowDto> = emptyList(),
    val electrons: List<SerializedElectronDto> = emptyList(),
    val brackets: List<SerializedBracketDto> = emptyList(),
    val nextAtomId: Int = 1,
    val nextBondId: Int = 1
)

private val projectGson = Gson()

/**
 * Serializes the complete [MolecularGraph] (including custom elements, wedges, smart/manual 4-point
 * mechanism arrows, lone pairs, radicals, and polymer brackets) into a JSON string using [Gson].
 */
fun serializeGraph(graph: MolecularGraph): String {
    val dto = SerializedMolecularGraphDto(
        atoms = graph.atoms.map { atom ->
            SerializedAtomDto(
                id = atom.id,
                element = atom.element,
                x = atom.position.x,
                y = atom.position.y,
                showExplicitCarbon = atom.showExplicitCarbon,
                charge = atom.charge
            )
        },
        bonds = graph.bonds.map { bond ->
            SerializedBondDto(
                id = bond.id,
                atom1Id = bond.atom1Id,
                atom2Id = bond.atom2Id,
                type = bond.type.name,
                flipDoubleBond = bond.flipDoubleBond
            )
        },
        arrows = graph.arrows.map { arrow ->
            SerializedArrowDto(
                p0x = arrow.p0.x,
                p0y = arrow.p0.y,
                p1x = arrow.p1.x,
                p1y = arrow.p1.y,
                p2x = arrow.p2.x,
                p2y = arrow.p2.y,
                p3x = arrow.p3.x,
                p3y = arrow.p3.y,
                type = arrow.type.name
            )
        },
        electrons = graph.electrons.map { el ->
            SerializedElectronDto(
                atomId = el.atomId,
                isPair = el.isPair,
                angle = el.angle
            )
        },
        brackets = graph.brackets.map { br ->
            SerializedBracketDto(
                topLeftX = br.topLeft.x,
                topLeftY = br.topLeft.y,
                bottomRightX = br.bottomRight.x,
                bottomRightY = br.bottomRight.y,
                subscript = br.subscript
            )
        },
        nextAtomId = graph.nextAtomId,
        nextBondId = graph.nextBondId
    )
    return projectGson.toJson(dto)
}

/**
 * Deserializes a JSON string back into a [MolecularGraph] instance.
 */
fun deserializeGraph(json: String): MolecularGraph {
    return try {
        val dto = projectGson.fromJson(json, SerializedMolecularGraphDto::class.java)
            ?: return MoleculeGraphState()

        val atoms = (dto.atoms ?: emptyList()).map { a ->
            Atom(
                id = a.id,
                element = a.element,
                position = Offset(a.x, a.y),
                showExplicitCarbon = a.showExplicitCarbon,
                charge = a.charge
            )
        }
        val bonds = (dto.bonds ?: emptyList()).map { b ->
            val parsedType = runCatching { BondType.valueOf(b.type) }.getOrDefault(BondType.SINGLE)
            Bond(
                id = b.id,
                atom1Id = b.atom1Id,
                atom2Id = b.atom2Id,
                type = parsedType,
                flipDoubleBond = b.flipDoubleBond
            )
        }
        val arrows = (dto.arrows ?: emptyList()).map { ar ->
            val parsedType = runCatching { ArrowType.valueOf(ar.type) }.getOrDefault(ArrowType.STRAIGHT_REACTION)
            Arrow(
                p0 = Offset(ar.p0x, ar.p0y),
                p1 = Offset(ar.p1x, ar.p1y),
                p2 = Offset(ar.p2x, ar.p2y),
                p3 = Offset(ar.p3x, ar.p3y),
                type = parsedType
            )
        }
        val electrons = (dto.electrons ?: emptyList()).map { e ->
            ElectronDecoration(
                atomId = e.atomId,
                isPair = e.isPair,
                angle = e.angle
            )
        }
        val brackets = (dto.brackets ?: emptyList()).map { br ->
            Bracket(
                topLeft = Offset(br.topLeftX, br.topLeftY),
                bottomRight = Offset(br.bottomRightX, br.bottomRightY),
                subscript = br.subscript.ifEmpty { "n" }
            )
        }

        val computedNextAtomId = max(dto.nextAtomId, (atoms.maxOfOrNull { it.id } ?: 0) + 1)
        val computedNextBondId = max(dto.nextBondId, (bonds.maxOfOrNull { it.id } ?: 0) + 1)

        MoleculeGraphState(
            atoms = atoms,
            bonds = bonds,
            arrows = arrows,
            electrons = electrons,
            brackets = brackets,
            nextAtomId = computedNextAtomId,
            nextBondId = computedNextBondId
        )
    } catch (_: Exception) {
        MoleculeGraphState()
    }
}

/**
 * Saves a [SavedProject] into local [ android.content.SharedPreferences ] (prepending newest first).
 */
fun saveProjectToStorage(context: Context, project: SavedProject) {
    val existing = getAllSavedProjects(context).filterNot { it.id == project.id }
    val updated = listOf(project) + existing
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_SAVED_PROJECTS, projectGson.toJson(updated)).apply()
}

/**
 * Retrieves all [SavedProject] items from local [ android.content.SharedPreferences ], sorted newest first.
 */
fun getAllSavedProjects(context: Context): List<SavedProject> {
    return try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_SAVED_PROJECTS, null) ?: return emptyList()
        val listType = object : TypeToken<List<SavedProject>>() {}.type
        val parsed: List<SavedProject>? = projectGson.fromJson(rawJson, listType)
        parsed?.sortedByDescending { it.timestamp } ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}

/**
 * Deletes a [SavedProject] by [projectId] from [ android.content.SharedPreferences ] and returns the updated list.
 */
fun deleteProjectFromStorage(context: Context, projectId: String): List<SavedProject> {
    val updated = getAllSavedProjects(context).filterNot { it.id == projectId }
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_SAVED_PROJECTS, projectGson.toJson(updated)).apply()
    return updated
}

// ============================================================================
// 3. Categorized Dropdown Toolbar Helper Composables
// ============================================================================

@Composable
private fun StandaloneToolButton(
    tool: Tool,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isEraser = tool == Tool.ERASER
    val bgColor = when {
        isSelected && isEraser -> Color(0xFFDC2626)
        isSelected -> Color(0xFF4F46E5)
        else -> Color(0xFFF1F5F9)
    }
    val contentColor = if (isSelected) Color.White else Color(0xFF1E293B)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) bgColor else Color(0xFFCBD5E1)
        ),
        modifier = Modifier
            .height(42.dp)
            .testTag("tool_${tool.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) Color.White.copy(alpha = 0.22f)
                        else Color.White
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tool.badge,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = contentColor
                )
            }

            Text(
                text = tool.label,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 12.sp,
                color = contentColor
            )
        }
    }
}

@Composable
private fun TemplatesDropdownButton(
    isExpanded: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onTemplateSelected: (String) -> Unit
) {
    val bgColor = if (isExpanded) Color(0xFFE0E7FF) else Color(0xFFF1F5F9)
    val contentColor = if (isExpanded) Color(0xFF3730A3) else Color(0xFF1E293B)

    Box {
        Surface(
            onClick = onToggleMenu,
            shape = RoundedCornerShape(10.dp),
            color = bgColor,
            border = BorderStroke(
                width = 1.dp,
                color = if (isExpanded) Color(0xFF6366F1) else Color(0xFFCBD5E1)
            ),
            modifier = Modifier
                .height(42.dp)
                .testTag("category_templates")
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = "Templates",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = "3D Chairs...",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        lineHeight = 13.sp,
                        color = contentColor
                    )
                }

                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Templates menu",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = onDismissMenu,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .widthIn(min = 210.dp)
        ) {
            TemplateFactory.availableTemplates.forEach { templateName ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF1F5F9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = Color(0xFF4F46E5),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = templateName,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = Color(0xFF1E293B)
                            )
                        }
                    },
                    onClick = { onTemplateSelected(templateName) },
                    modifier = Modifier.testTag("template_${templateName.lowercase().replace(" ", "_")}")
                )
            }
        }
    }
}

@Composable
private fun CategoryDropdownButton(
    category: MenuCategory,
    currentTool: Tool,
    isExpanded: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onToolSelected: (Tool) -> Unit
) {
    val isActiveCategory = category.contains(currentTool)
    val bgColor = when {
        isActiveCategory && currentTool == Tool.ERASER -> Color(0xFFDC2626)
        isActiveCategory -> Color(0xFF4F46E5)
        isExpanded -> Color(0xFFE0E7FF)
        else -> Color(0xFFF1F5F9)
    }
    val contentColor = when {
        isActiveCategory -> Color.White
        isExpanded -> Color(0xFF3730A3)
        else -> Color(0xFF1E293B)
    }
    val displayBadge = if (isActiveCategory) currentTool.badge else category.defaultBadge
    val displaySubtitle = if (isActiveCategory) currentTool.label else category.title

    Box {
        Surface(
            onClick = onToggleMenu,
            shape = RoundedCornerShape(10.dp),
            color = bgColor,
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isActiveCategory -> bgColor
                    isExpanded -> Color(0xFF6366F1)
                    else -> Color(0xFFCBD5E1)
                }
            ),
            modifier = Modifier
                .height(42.dp)
                .testTag("category_${category.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActiveCategory) Color.White.copy(alpha = 0.22f)
                            else Color.White
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayBadge,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = contentColor
                    )
                }

                Column(
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = category.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = if (isActiveCategory) Color.White.copy(alpha = 0.85f)
                        else Color(0xFF64748B)
                    )
                    Text(
                        text = if (isActiveCategory) displaySubtitle else "Select...",
                        fontWeight = if (isActiveCategory) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 12.sp,
                        lineHeight = 13.sp,
                        color = contentColor
                    )
                }

                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "${category.title} menu",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = onDismissMenu,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .widthIn(min = 185.dp)
        ) {
            category.tools.forEach { tool ->
                val isSelected = currentTool == tool
                val itemTint = when {
                    isSelected && tool == Tool.ERASER -> Color(0xFFDC2626)
                    isSelected -> Color(0xFF4F46E5)
                    else -> Color(0xFF1E293B)
                }
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) itemTint.copy(alpha = 0.14f)
                                        else Color(0xFFF1F5F9)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tool.badge,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = itemTint
                                )
                            }
                            Text(
                                text = tool.label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = itemTint
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active tool",
                                tint = itemTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = { onToolSelected(tool) },
                    modifier = Modifier
                        .background(
                            if (isSelected) itemTint.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .testTag("tool_${tool.name.lowercase()}")
                )
            }
        }
    }
}

// ============================================================================
// 4. Chemical Geometry, Sprouting, Ring Fusion & Magnetic Snapping Engine
// ============================================================================

private fun handleCanvasTap(
    state: MoleculeGraphState,
    tool: Tool,
    tapPos: Offset
): MoleculeGraphState {
    val hitAtom = findAtomWithinRadius(state.atoms, tapPos, SNAP_RADIUS)
    val hitBond = if (hitAtom == null) findBondNearPoint(state.atoms, state.bonds, tapPos, 24f) else null

    return when (tool) {
        Tool.ERASER -> {
            if (hitAtom != null) {
                // If atom has an electron decoration, erase the decoration first; otherwise erase the atom
                val hasElectronOnAtom = state.electrons.any { it.atomId == hitAtom.id }
                if (hasElectronOnAtom) {
                    state.copy(electrons = state.electrons.filterNot { it.atomId == hitAtom.id })
                } else {
                    val remainingAtoms = state.atoms.filterNot { it.id == hitAtom.id }
                    val remainingBonds = state.bonds.filterNot {
                        it.atom1Id == hitAtom.id || it.atom2Id == hitAtom.id
                    }
                    val remainingElectrons = state.electrons.filterNot { it.atomId == hitAtom.id }
                    state.copy(
                        atoms = remainingAtoms,
                        bonds = remainingBonds,
                        electrons = remainingElectrons
                    )
                }
            } else if (hitBond != null) {
                val remainingBonds = state.bonds.filterNot { it.id == hitBond.id }
                state.copy(bonds = remainingBonds)
            } else {
                val hitArrow = state.arrows.firstOrNull { arrow ->
                    isPointNearArrow(tapPos, arrow, state.atoms, state.bonds, threshold = 28f)
                }
                if (hitArrow != null) {
                    state.copy(arrows = state.arrows - hitArrow)
                } else {
                    val hitBracket = state.brackets.firstOrNull { bracket ->
                        isPointNearBracket(tapPos, bracket, threshold = 26f)
                    }
                    if (hitBracket != null) {
                        state.copy(brackets = state.brackets - hitBracket)
                    } else {
                        state
                    }
                }
            }
        }

        Tool.SELECT_MOVE,
        Tool.ARROW_STRAIGHT,
        Tool.ARROW_CURVED,
        Tool.ARROW_SMART_MECHANISM,
        Tool.ARROW_MANUAL_4PT,
        Tool.POLYMER_BRACKET,
        Tool.ATOM_CUSTOM -> {
            // Select/Move, Arrow, Polymer Bracket & Custom Atom tools are handled before handleCanvasTap
            state
        }

        Tool.LONE_PAIR, Tool.RADICAL -> {
            if (hitAtom != null) {
                val isPairTool = (tool == Tool.LONE_PAIR)
                val existingDecoration = state.electrons.firstOrNull { it.atomId == hitAtom.id }
                val updatedElectrons = if (existingDecoration == null) {
                    // Default angle to -PI / 2 (top)
                    state.electrons + ElectronDecoration(
                        atomId = hitAtom.id,
                        isPair = isPairTool,
                        angle = (-PI / 2.0).toFloat()
                    )
                } else {
                    // Tapping again rotates existing decoration's angle by PI / 4 (45 degrees)
                    state.electrons.map { dec ->
                        if (dec.atomId == hitAtom.id) {
                            dec.copy(
                                isPair = isPairTool,
                                angle = dec.angle + (PI / 4.0).toFloat()
                            )
                        } else {
                            dec
                        }
                    }
                }
                state.copy(electrons = updatedElectrons)
            } else {
                state
            }
        }

        Tool.CHARGE_PLUS -> {
            if (hitAtom != null) {
                val updatedAtoms = state.atoms.map {
                    if (it.id == hitAtom.id) {
                        it.copy(charge = (it.charge + 1).coerceAtMost(3))
                    } else {
                        it
                    }
                }
                state.copy(atoms = updatedAtoms)
            } else {
                state
            }
        }

        Tool.CHARGE_MINUS -> {
            if (hitAtom != null) {
                val updatedAtoms = state.atoms.map {
                    if (it.id == hitAtom.id) {
                        it.copy(charge = (it.charge - 1).coerceAtLeast(-3))
                    } else {
                        it
                    }
                }
                state.copy(atoms = updatedAtoms)
            } else {
                state
            }
        }

        Tool.ATOM_C, Tool.ATOM_N, Tool.ATOM_O, Tool.ATOM_CL -> {
            val targetElement = when (tool) {
                Tool.ATOM_C -> "C"
                Tool.ATOM_N -> "N"
                Tool.ATOM_O -> "O"
                Tool.ATOM_CL -> "Cl"
                else -> "C"
            }
            if (hitAtom != null) {
                val updatedAtoms = state.atoms.map {
                    if (it.id == hitAtom.id) {
                        if (targetElement == "C") {
                            val nextExplicit = if (it.element == "C") !it.showExplicitCarbon else true
                            it.copy(element = "C", showExplicitCarbon = nextExplicit, charge = 0)
                        } else {
                            it.copy(element = targetElement, showExplicitCarbon = false, charge = 0)
                        }
                    } else {
                        it
                    }
                }
                val nextState = state.copy(atoms = updatedAtoms)
                val valenceChecked = if (targetElement == "C") {
                    enforceCarbonValence(nextState, priorityBondId = -1)
                } else {
                    nextState
                }
                applyAutoHypervalenceCharges(valenceChecked)
            } else if (hitBond == null) {
                val newAtom = Atom(
                    id = state.nextAtomId,
                    element = targetElement,
                    position = tapPos,
                    showExplicitCarbon = (targetElement == "C"),
                    charge = 0
                )
                state.copy(
                    atoms = state.atoms + newAtom,
                    nextAtomId = state.nextAtomId + 1
                )
            } else {
                state
            }
        }

        Tool.BOND_SINGLE,
        Tool.BOND_DOUBLE,
        Tool.BOND_TRIPLE,
        Tool.BOND_WEDGE_UP,
        Tool.BOND_WEDGE_DOWN,
        Tool.BOND_DELOCALIZED,
        Tool.BOND_HYDROGEN -> {
            val desiredBondType = toolToBondType(tool)
            when {
                hitAtom != null -> {
                    // Rule 2: Sprouting (Tap on Atom)
                    sproutBondFromAtom(state, hitAtom, desiredBondType)
                }
                hitBond != null -> {
                    // Update existing bond type, or reverse Wedge direction if tapped with the SAME wedge tool
                    val updatedBonds = state.bonds.map { b ->
                        if (b.id != hitBond.id) {
                            b
                        } else {
                            when (tool) {
                                Tool.BOND_WEDGE_UP, Tool.BOND_WEDGE_DOWN -> {
                                    if (b.type == desiredBondType) {
                                        // Same wedge tool: swap atom1Id and atom2Id to flip narrow/wide ends
                                        b.copy(atom1Id = b.atom2Id, atom2Id = b.atom1Id)
                                    } else {
                                        b.copy(type = desiredBondType)
                                    }
                                }
                                Tool.BOND_DELOCALIZED, Tool.BOND_HYDROGEN -> {
                                    if (b.type == desiredBondType) {
                                        b.copy(type = BondType.SINGLE)
                                    } else {
                                        b.copy(type = desiredBondType)
                                    }
                                }
                                Tool.BOND_DOUBLE -> {
                                    if (b.type == BondType.DOUBLE) {
                                        // Tap existing DOUBLE bond with BOND_DOUBLE tool: toggle flipDoubleBond
                                        b.copy(flipDoubleBond = !b.flipDoubleBond)
                                    } else {
                                        b.copy(type = BondType.DOUBLE, flipDoubleBond = false)
                                    }
                                }
                                Tool.BOND_SINGLE -> {
                                    val nextType = if (b.type == BondType.SINGLE) BondType.DOUBLE else BondType.SINGLE
                                    b.copy(type = nextType)
                                }
                                Tool.BOND_TRIPLE -> {
                                    val nextType = if (b.type == BondType.TRIPLE) BondType.SINGLE else BondType.TRIPLE
                                    b.copy(type = nextType)
                                }
                                else -> b.copy(type = desiredBondType)
                            }
                        }
                    }
                    enforceCarbonValence(state.copy(bonds = updatedBonds), priorityBondId = hitBond.id)
                }
                else -> {
                    // Tap on empty space with bond tool: place a new bond of length BOND_LENGTH at -30 degrees
                    val angle = -PI / 6.0
                    val p1 = tapPos
                    val p2 = tapPos + Offset(
                        x = (cos(angle) * BOND_LENGTH).toFloat(),
                        y = (sin(angle) * BOND_LENGTH).toFloat()
                    )
                    var workingState = state
                    val (stateAfterA1, atom1) = getOrCreateSnappedAtom(workingState, p1, "C")
                    workingState = stateAfterA1
                    val (stateAfterA2, atom2) = getOrCreateSnappedAtom(workingState, p2, "C")
                    workingState = stateAfterA2
                    addOrUpdateBond(workingState, atom1.id, atom2.id, desiredBondType)
                }
            }
        }

        Tool.RING_BENZENE, Tool.RING_6, Tool.RING_5 -> {
            val sides = if (tool == Tool.RING_5) 5 else 6
            val isBenzene = (tool == Tool.RING_BENZENE)
            when {
                hitBond != null -> {
                    // Rule 5: Tap on an existing Bond -> Ring Fusion!
                    fuseRingOntoBond(
                        state = state,
                        sharedBond = hitBond,
                        sides = sides,
                        isBenzene = isBenzene
                    )
                }
                hitAtom != null -> {
                    // Sprout a ring attached to the tapped atom
                    val existingNeighbors = getNeighborAtoms(state, hitAtom.id)
                    val outAngle = if (existingNeighbors.isEmpty()) {
                        -PI / 6.0
                    } else {
                        val avgNbr = Offset(
                            x = existingNeighbors.map { it.position.x }.average().toFloat(),
                            y = existingNeighbors.map { it.position.y }.average().toFloat()
                        )
                        val away = hitAtom.position - avgNbr
                        if (away.getDistance() > 1f) atan2(away.y.toDouble(), away.x.toDouble()) else -PI / 6.0
                    }
                    val radius = BOND_LENGTH / (2f * sin(PI.toFloat() / sides))
                    val ringCenter = hitAtom.position + Offset(
                        x = (cos(outAngle) * radius).toFloat(),
                        y = (sin(outAngle) * radius).toFloat()
                    )
                    createRegularRingGraph(
                        baseState = state,
                        center = ringCenter,
                        sides = sides,
                        isBenzene = isBenzene,
                        anchorAtom = hitAtom,
                        anchorOutAngle = outAngle
                    )
                }
                else -> {
                    // Rule 5: Tap on empty space -> Regular Polygon with side length BOND_LENGTH centered at tap point
                    createRegularRingGraph(
                        baseState = state,
                        center = tapPos,
                        sides = sides,
                        isBenzene = isBenzene
                    )
                }
            }
        }

        Tool.RING_CHAIR -> {
            createChairRingGraph(
                baseState = state,
                center = tapPos
            )
        }
    }
}

/**
 * Rule 2: Sprouting (Tap on Atom)
 * - 0 bonds: sprout a new bond at -30 degrees.
 * - 1 bond: sprout a new bond at exactly +120 or -120 degrees relative to the existing bond
 *   (to form a standard zig-zag alkane chain).
 * - 2 bonds: sprout along the angle bisector pointing away from the existing bonds.
 * - 3+ bonds: sprout into the largest angular gap.
 */
private fun sproutBondFromAtom(
    state: MoleculeGraphState,
    atom: Atom,
    bondType: BondType
): MoleculeGraphState {
    val neighbors = getNeighborAtoms(state, atom.id)

    val sproutAngle: Double = when (neighbors.size) {
        0 -> {
            // -30 degrees
            -PI / 6.0
        }
        1 -> {
            val nbr = neighbors[0]
            val backVec = nbr.position - atom.position
            val backAngle = atan2(backVec.y.toDouble(), backVec.x.toDouble())
            val cand1 = backAngle + (2.0 * PI / 3.0) // +120 degrees relative to existing bond
            val cand2 = backAngle - (2.0 * PI / 3.0) // -120 degrees relative to existing bond

            // Check if `nbr` has a previous neighbor so we alternate cleanly in a trans zig-zag chain
            val prevNeighbors = getNeighborAtoms(state, nbr.id).filter { it.id != atom.id }
            if (prevNeighbors.isNotEmpty()) {
                val prevPos = prevNeighbors[0].position
                val pos1 = atom.position + Offset(
                    (cos(cand1) * BOND_LENGTH).toFloat(),
                    (sin(cand1) * BOND_LENGTH).toFloat()
                )
                val pos2 = atom.position + Offset(
                    (cos(cand2) * BOND_LENGTH).toFloat(),
                    (sin(cand2) * BOND_LENGTH).toFloat()
                )
                if ((pos1 - prevPos).getDistance() >= (pos2 - prevPos).getDistance()) cand1 else cand2
            } else {
                // Default to whichever is closer to -30° / +30° horizontal progression
                if (cos(cand1) >= cos(cand2)) cand1 else cand2
            }
        }
        2 -> {
            val u1 = normalizeOffset(neighbors[0].position - atom.position)
            val u2 = normalizeOffset(neighbors[1].position - atom.position)
            val bisectorInward = u1 + u2
            if (bisectorInward.getDistance() > 0.01f) {
                val outward = Offset(-bisectorInward.x, -bisectorInward.y)
                val rawBisector = atan2(outward.y.toDouble(), outward.x.toDouble())
                round(rawBisector / (PI / 6.0)) * (PI / 6.0)
            } else {
                // Collinear bonds: sprout perpendicular
                atan2(-u1.x.toDouble(), u1.y.toDouble())
            }
        }
        else -> {
            val angles = neighbors.map {
                atan2((it.position.y - atom.position.y).toDouble(), (it.position.x - atom.position.x).toDouble())
            }.sorted()
            var maxGap = -1.0
            var bestAngle = -PI / 6.0
            for (i in angles.indices) {
                val a1 = angles[i]
                val a2 = if (i + 1 < angles.size) angles[i + 1] else angles[0] + 2.0 * PI
                val gap = a2 - a1
                if (gap > maxGap) {
                    maxGap = gap
                    bestAngle = a1 + gap / 2.0
                }
            }
            bestAngle
        }
    }

    val newPos = atom.position + Offset(
        x = (cos(sproutAngle) * BOND_LENGTH).toFloat(),
        y = (sin(sproutAngle) * BOND_LENGTH).toFloat()
    )

    val (stateWithNewAtom, targetAtom) = getOrCreateSnappedAtom(state, newPos, "C", excludeAtomId = atom.id)
    return addOrUpdateBond(stateWithNewAtom, atom.id, targetAtom.id, bondType)
}

/**
 * Commits a bond created by dragging from [startAtom] to [endPos].
 */
private fun commitDragBond(
    state: MoleculeGraphState,
    startAtom: Atom,
    endPos: Offset,
    snappedTarget: Atom?,
    bondType: BondType
): MoleculeGraphState {
    var workingState = state
    val actualStartAtom = workingState.atoms.firstOrNull { it.id == startAtom.id } ?: run {
        val created = startAtom.copy(id = workingState.nextAtomId)
        workingState = workingState.copy(
            atoms = workingState.atoms + created,
            nextAtomId = workingState.nextAtomId + 1
        )
        created
    }

    val targetAtom = if (snappedTarget != null && snappedTarget.id != actualStartAtom.id) {
        snappedTarget
    } else {
        val (s, a) = getOrCreateSnappedAtom(workingState, endPos, "C", excludeAtomId = actualStartAtom.id)
        workingState = s
        a
    }

    return addOrUpdateBond(workingState, actualStartAtom.id, targetAtom.id, bondType)
}

/**
 * Rule 5: Regular Polygon Ring Placement on Empty Space (or Sprouted from an Atom)
 * Side length is strictly BOND_LENGTH = 110f, with SNAP_RADIUS checks for all vertices.
 */
private fun createRegularRingGraph(
    baseState: MoleculeGraphState,
    center: Offset,
    sides: Int,
    isBenzene: Boolean,
    anchorAtom: Atom? = null,
    anchorOutAngle: Double = 0.0
): MoleculeGraphState {
    val radius = BOND_LENGTH / (2f * sin(PI.toFloat() / sides))
    var workingState = baseState
    val ringAtoms = mutableListOf<Atom>()

    val startAngle = if (anchorAtom != null) {
        anchorOutAngle + PI
    } else {
        -PI / 2.0
    }

    for (i in 0 until sides) {
        if (i == 0 && anchorAtom != null) {
            ringAtoms.add(anchorAtom)
            continue
        }
        val angle = startAngle + i * (2.0 * PI / sides)
        val vertexPos = center + Offset(
            x = (cos(angle) * radius).toFloat(),
            y = (sin(angle) * radius).toFloat()
        )
        val (nextState, snappedOrCreated) = getOrCreateSnappedAtom(workingState, vertexPos, "C")
        workingState = nextState
        ringAtoms.add(snappedOrCreated)
    }

    for (i in 0 until sides) {
        val a1 = ringAtoms[i]
        val a2 = ringAtoms[(i + 1) % sides]
        val bType = if (isBenzene && i % 2 == 0) BondType.DOUBLE else BondType.SINGLE
        workingState = addOrUpdateBond(workingState, a1.id, a2.id, bType, preserveExisting = true)
    }

    return workingState
}

/**
 * 3D Chair Conformation (`^4C_1`) Ring Generator (`Tool.RING_CHAIR`):
 * Generates 6 non-crossing, parallel-opposite-edge 3D chair vertices relative to [center] using `L = BOND_LENGTH`:
 * - p0 (top-right / Ring Oxygen position): Offset(L * 0.55f, -L * 0.22f)
 * - p1 (bottom-right flap tip / C1): Offset(L * 0.95f, L * 0.35f)
 * - p2 (bottom-middle recessed / C2): Offset(L * 0.18f, L * 0.12f)
 * - p3 (bottom-left / C3): Offset(-L * 0.55f, L * 0.35f)
 * - p4 (top-left flap tip / C4): Offset(-L * 0.95f, -L * 0.22f)
 * - p5 (top-middle recessed / C5): Offset(-L * 0.18f, 0.0f)
 * Connects them in perimeter order (p0 -> p1 -> p2 -> p3 -> p4 -> p5 -> p0) with a 3D perspective
 * solid wedge (`BondType.WEDGE_UP`) on the front-left flank (p4 -> p3).
 */
fun createChairRingGraph(
    baseState: MoleculeGraphState,
    center: Offset,
    topRightElement: String = "C"
): MoleculeGraphState {
    val L = BOND_LENGTH
    val chairOffsets = listOf(
        Offset(L * 0.55f, -L * 0.22f), // p0: top-right (Oxygen position in pyranose)
        Offset(L * 0.95f, L * 0.35f),  // p1: bottom-right flap tip (C1)
        Offset(L * 0.18f, L * 0.12f),  // p2: bottom-middle recessed (C2)
        Offset(-L * 0.55f, L * 0.35f), // p3: bottom-left (C3)
        Offset(-L * 0.95f, -L * 0.22f),// p4: top-left flap tip (C4)
        Offset(-L * 0.18f, 0.0f)       // p5: top-middle recessed (C5)
    )

    var workingState = baseState
    val chairAtoms = mutableListOf<Atom>()

    for ((index, relOffset) in chairOffsets.withIndex()) {
        val vertexPos = center + relOffset
        val el = if (index == 0) topRightElement else "C"
        val (nextState, atom) = getOrCreateSnappedAtom(workingState, vertexPos, el)
        workingState = if (atom.element != el && index == 0) {
            nextState.copy(
                atoms = nextState.atoms.map { if (it.id == atom.id) it.copy(element = el) else it }
            )
        } else {
            nextState
        }
        chairAtoms.add(atom)
    }

    // Close the 6-membered chair ring with 3D perspective wedge on C4 -> C3
    for (i in 0 until 6) {
        val a1 = chairAtoms[i]
        val a2 = chairAtoms[(i + 1) % 6]
        if (i == 3) {
            // p3 -> p4: orient WEDGE_UP from p4 (narrow) to p3 (wide front corner)
            workingState = addOrUpdateBond(workingState, a2.id, a1.id, BondType.WEDGE_UP, preserveExisting = true)
        } else {
            workingState = addOrUpdateBond(workingState, a1.id, a2.id, BondType.SINGLE, preserveExisting = true)
        }
    }

    return workingState
}

/**
 * 3D Carbohydrate Polymer Template Factory:
 * Builds chemically accurate 3D Chair Conformation (`^4C_1` and alternating inverted chair) pyranose structures:
 * - "Chitosan Monomer" (3D Chair monomer with C2 equatorial NH2, bent C5-C6-OH arm, glycosidic linkages & [ ]n bracket)
 * - "Cellulose Backbone" (3D Chair monomer with C2/C3 equatorial OH, bent C5-C6-OH arm, glycosidic linkages & [ ]n bracket)
 * - "CMC" (Carboxymethyl Cellulose 3D Chair monomer with -OCH2COONa & [ ]n bracket)
 * - "Chitosan (3-Ring)" (Alternating 3-ring chair chain from reference textbook figure)
 * - "Chitin (3-Ring)" (Alternating 3-ring N-acetylated chair chain from reference textbook figure)
 * - "Deacetylation Scheme" (Complete Chitin -> Chitosan reaction scheme from reference textbook figure)
 */
object TemplateFactory {
    val availableTemplates = listOf(
        "Chitosan Monomer",
        "Cellulose Backbone",
        "CMC",
        "Chitosan (3-Ring)",
        "Chitin (3-Ring)",
        "Deacetylation Scheme"
    )

    fun createTemplate(
        name: String,
        center: Offset = Offset(480f, 430f)
    ): MoleculeGraphState = when (name) {
        "Cellulose Backbone" -> createCelluloseBackbone(center)
        "Chitosan Monomer" -> createChitosanMonomer(center)
        "CMC" -> createCMC(center)
        "Chitosan (3-Ring)" -> createChitosanChain(center)
        "Chitin (3-Ring)" -> createChitinChain(center)
        "Deacetylation Scheme" -> createDeacetylationScheme(center)
        else -> createChitosanMonomer(center)
    }

    fun createCelluloseBackbone(center: Offset = Offset(480f, 430f)): MoleculeGraphState =
        build3DCarbohydrateChairMonomer(
            center = center,
            c2EquatorialGroup = "OH",
            c3EquatorialGroup = "HO",
            c6Group = "OH"
        )

    fun createChitosanMonomer(center: Offset = Offset(480f, 430f)): MoleculeGraphState =
        build3DCarbohydrateChairMonomer(
            center = center,
            c2EquatorialGroup = "NH2",
            c3EquatorialGroup = "HO",
            c6Group = "OH"
        )

    fun createCMC(center: Offset = Offset(480f, 430f)): MoleculeGraphState =
        build3DCarbohydrateChairMonomer(
            center = center,
            c2EquatorialGroup = "OH",
            c3EquatorialGroup = "HO",
            c6Group = "OCH2COONa"
        )

    /**
     * Single 3D `^4C_1` Chair Pyranose Repeating Unit wrapped in a `[ ... ]n` Polymer Bracket,
     * matching the middle chair ring of the textbook reference figure:
     * - Ring Oxygen ("O") at top-right (`p0`)
     * - Solid `WEDGE_UP` perspective bond on front-left flank (`C4 -> C3`)
     * - Bent exocyclic hydroxymethyl arm at `C5` (`C5 -> C6 -> OH` / `OCH2COONa`)
     * - Equatorial `"HO"` at `C3` pointing left
     * - Equatorial `"NH2"` (Chitosan) or `"OH"` (Cellulose/CMC) at `C2` pointing down-right
     * - Outward Beta-1,4-glycosidic `-O-` bonds at `C4` (left) and `C1` (right) crossing the `[ ... ]n` bracket
     */
    private fun build3DCarbohydrateChairMonomer(
        center: Offset,
        c2EquatorialGroup: String,
        c3EquatorialGroup: String,
        c6Group: String
    ): MoleculeGraphState {
        val L = BOND_LENGTH * 1.15f

        val p0 = center + Offset(L * 0.55f, -L * 0.22f) // p0: Top-right Ring Oxygen ("O")
        val p1 = center + Offset(L * 0.95f, L * 0.35f)  // p1: Bottom-right flap tip (C1)
        val p2 = center + Offset(L * 0.18f, L * 0.12f)  // p2: Bottom-middle recessed (C2)
        val p3 = center + Offset(-L * 0.55f, L * 0.35f) // p3: Bottom-left (C3)
        val p4 = center + Offset(-L * 0.95f, -L * 0.22f)// p4: Top-left flap tip (C4)
        val p5 = center + Offset(-L * 0.18f, 0.0f)      // p5: Top-middle recessed (C5)

        val atoms = mutableListOf<Atom>()
        val bonds = mutableListOf<Bond>()
        var nextAtomId = 1
        var nextBondId = 1

        fun addAtom(element: String, pos: Offset): Atom {
            val atom = Atom(
                id = nextAtomId++,
                element = element,
                position = pos,
                showExplicitCarbon = false,
                charge = 0
            )
            atoms.add(atom)
            return atom
        }

        fun addBond(a1: Atom, a2: Atom, type: BondType = BondType.SINGLE) {
            bonds.add(
                Bond(
                    id = nextBondId++,
                    atom1Id = a1.id,
                    atom2Id = a2.id,
                    type = type
                )
            )
        }

        // 1. 6 Pyranose Chair Ring Atoms
        val ringO = addAtom("O", p0)
        val c1 = addAtom("C", p1)
        val c2 = addAtom("C", p2)
        val c3 = addAtom("C", p3)
        val c4 = addAtom("C", p4)
        val c5 = addAtom("C", p5)

        // Close chair ring with WEDGE_UP on front-left flank (c4 -> c3) and front-right (c1 -> c2)
        addBond(ringO, c1, BondType.SINGLE)
        addBond(c1, c2, BondType.WEDGE_UP)
        addBond(c3, c2, BondType.SINGLE)
        addBond(c4, c3, BondType.WEDGE_UP)
        addBond(c4, c5, BondType.SINGLE)
        addBond(c5, ringO, BondType.SINGLE)

        // 2. C5 bent exocyclic C6 arm (C5 -> CH2 -> OH / OCH2COONa)
        val c6 = addAtom("C", p5 + Offset(-L * 0.25f, -L * 0.52f))
        val c6Substituent = addAtom(c6Group, c6.position + Offset(L * 0.30f, -L * 0.46f))
        addBond(c5, c6, BondType.SINGLE)
        addBond(c6, c6Substituent, BondType.SINGLE)

        // 3. C3 equatorial group pointing straight left ("HO")
        val c3Eq = addAtom(c3EquatorialGroup, p3 + Offset(-L * 0.65f, 0f))
        addBond(c3, c3Eq, BondType.SINGLE)

        // 4. C2 equatorial group pointing down-right ("NH2" or "OH")
        val c2Eq = addAtom(c2EquatorialGroup, p2 + Offset(L * 0.28f, L * 0.56f))
        addBond(c2, c2Eq, BondType.SINGLE)

        // 5. Beta-1,4-Glycosidic linkages at C4 (left) and C1 (right) extending outward through [ ... ]n
        val c4GlycO = addAtom("O", p4 + Offset(-L * 0.58f, L * 0.16f))
        val c4OutwardEnd = addAtom("C", c4GlycO.position + Offset(-L * 0.55f, -L * 0.16f))
        addBond(c4, c4GlycO, BondType.SINGLE)
        addBond(c4GlycO, c4OutwardEnd, BondType.SINGLE)

        val c1GlycO = addAtom("O", p1 + Offset(L * 0.58f, -L * 0.16f))
        val c1OutwardEnd = addAtom("C", c1GlycO.position + Offset(L * 0.55f, -L * 0.16f))
        addBond(c1, c1GlycO, BondType.SINGLE)
        addBond(c1GlycO, c1OutwardEnd, BondType.SINGLE)

        // 6. Polymer Bracket [ ... ]n enclosing the repeating chair monomer
        val bracket = Bracket(
            topLeft = Offset(c4GlycO.position.x - L * 0.22f, center.y - L * 1.18f),
            bottomRight = Offset(c1GlycO.position.x + L * 0.22f, center.y + L * 0.92f),
            subscript = "n"
        )

        return MoleculeGraphState(
            atoms = atoms,
            bonds = bonds,
            brackets = listOf(bracket),
            nextAtomId = nextAtomId,
            nextBondId = nextBondId
        )
    }

    /**
     * Builds the 3-ring alternating chair chain for **Chitosan** (matching the bottom half of the
     * uploaded textbook image: two deacetylated `NH2` glucosamine chair units + one N-acetylated unit).
     */
    fun createChitosanChain(center: Offset = Offset(490f, 430f)): MoleculeGraphState {
        return buildThreeRingPolysaccharideChain(
            center = center,
            ring1Acetylated = false,
            ring2Acetylated = false,
            ring3Acetylated = true
        )
    }

    /**
     * Builds the 3-ring alternating chair chain for **Chitin** (matching the top half of the
     * uploaded textbook image: all three chair units carry `NH-C(=O)-CH3` N-acetyl groups).
     */
    fun createChitinChain(center: Offset = Offset(490f, 430f)): MoleculeGraphState {
        return buildThreeRingPolysaccharideChain(
            center = center,
            ring1Acetylated = true,
            ring2Acetylated = true,
            ring3Acetylated = true
        )
    }

    /**
     * Builds the complete **Chitin -> Deacetylation -> Chitosan** reaction scheme from the
     * uploaded textbook figure (top 3-ring Chitin chain, vertical reaction arrow, bottom 3-ring Chitosan chain).
     */
    fun createDeacetylationScheme(center: Offset = Offset(490f, 430f)): MoleculeGraphState {
        val topChitin = buildThreeRingPolysaccharideChain(
            center = Offset(center.x, center.y - 210f),
            ring1Acetylated = true,
            ring2Acetylated = true,
            ring3Acetylated = true,
            scale = 0.62f
        )
        val bottomChitosan = buildThreeRingPolysaccharideChain(
            center = Offset(center.x, center.y + 220f),
            ring1Acetylated = false,
            ring2Acetylated = false,
            ring3Acetylated = true,
            scale = 0.62f,
            startAtomId = topChitin.nextAtomId,
            startBondId = topChitin.nextBondId
        )
        val reactionArrow = Arrow(
            start = Offset(center.x + 25f, center.y - 45f),
            end = Offset(center.x + 25f, center.y + 55f),
            type = ArrowType.STRAIGHT_REACTION
        )
        return MoleculeGraphState(
            atoms = topChitin.atoms + bottomChitosan.atoms,
            bonds = topChitin.bonds + bottomChitosan.bonds,
            arrows = listOf(reactionArrow),
            nextAtomId = bottomChitosan.nextAtomId,
            nextBondId = bottomChitosan.nextBondId
        )
    }

    private fun buildThreeRingPolysaccharideChain(
        center: Offset,
        ring1Acetylated: Boolean,
        ring2Acetylated: Boolean,
        ring3Acetylated: Boolean,
        scale: Float = 0.72f,
        startAtomId: Int = 1,
        startBondId: Int = 1
    ): MoleculeGraphState {
        val s = BOND_LENGTH * scale
        val atoms = mutableListOf<Atom>()
        val bonds = mutableListOf<Bond>()
        var nextAtomId = startAtomId
        var nextBondId = startBondId

        fun addAtom(element: String, pos: Offset): Atom {
            val atom = Atom(
                id = nextAtomId++,
                element = element,
                position = pos,
                showExplicitCarbon = false,
                charge = 0
            )
            atoms.add(atom)
            return atom
        }

        fun addBond(a1: Atom, a2: Atom, type: BondType = BondType.SINGLE) {
            bonds.add(
                Bond(
                    id = nextBondId++,
                    atom1Id = a1.id,
                    atom2Id = a2.id,
                    type = type
                )
            )
        }

        // Helper to add a chair ring centered at `rc`:
        // - If `inverted == true` (Rings 1 & 3 in the textbook image):
        //   Ring O is at bottom-right, C5-C6-OH points down, C2 substituent points up-right
        // - If `inverted == false` (Ring 2 middle ring in the textbook image):
        //   Ring O is at top-right, C5-C6-OH points up, C2 substituent points down-right
        fun addChairUnit(rc: Offset, inverted: Boolean, acetylated: Boolean): Pair<Atom, Atom> {
            val signY = if (inverted) -1f else 1f

            val pO = rc + Offset(s * 0.52f, -s * 0.22f * signY)
            val pC1 = rc + Offset(s * 0.92f, s * 0.32f * signY)
            val pC2 = rc + Offset(s * 0.18f, s * 0.10f * signY)
            val pC3 = rc + Offset(-s * 0.52f, s * 0.32f * signY)
            val pC4 = rc + Offset(-s * 0.92f, -s * 0.22f * signY)
            val pC5 = rc + Offset(-s * 0.18f, 0.0f)

            val ringO = addAtom("O", pO)
            val c1 = addAtom("C", pC1)
            val c2 = addAtom("C", pC2)
            val c3 = addAtom("C", pC3)
            val c4 = addAtom("C", pC4)
            val c5 = addAtom("C", pC5)

            if (inverted) {
                addBond(c1, ringO, BondType.WEDGE_UP)
                addBond(ringO, c5, BondType.SINGLE)
                addBond(c5, c4, BondType.SINGLE)
                addBond(c4, c3, BondType.SINGLE)
                addBond(c3, c2, BondType.SINGLE)
                addBond(c2, c1, BondType.SINGLE)
            } else {
                addBond(ringO, c1, BondType.SINGLE)
                addBond(c1, c2, BondType.WEDGE_UP)
                addBond(c3, c2, BondType.SINGLE)
                addBond(c4, c3, BondType.WEDGE_UP)
                addBond(c4, c5, BondType.SINGLE)
                addBond(c5, ringO, BondType.SINGLE)
            }

            // Bent C5 -> C6 -> OH hydroxymethyl arm
            val c6 = addAtom("C", pC5 + Offset(-s * 0.24f, -s * 0.52f * signY))
            val c6OH = addAtom("OH", c6.position + Offset(s * 0.28f, -s * 0.46f * signY))
            addBond(c5, c6, BondType.SINGLE)
            addBond(c6, c6OH, BondType.SINGLE)

            // Equatorial HO on C3
            val c3HO = addAtom("HO", pC3 + Offset(-s * 0.62f, 0f))
            addBond(c3, c3HO, BondType.SINGLE)

            // C2 substituent (NH2 vs NH-C(=O)-CH3)
            if (!acetylated) {
                val nh2 = addAtom("NH2", pC2 + Offset(s * 0.28f, s * 0.56f * signY))
                addBond(c2, nh2, BondType.SINGLE)
            } else {
                val nh = addAtom("NH", pC2 + Offset(s * 0.26f, s * 0.52f * signY))
                val cAcyl = addAtom("C", nh.position + Offset(-s * 0.22f, s * 0.48f * signY))
                val oCarbonyl = addAtom("O", cAcyl.position + Offset(-s * 0.56f, 0f))
                val ch3 = addAtom("CH3", cAcyl.position + Offset(s * 0.28f, s * 0.48f * signY))
                addBond(c2, nh, BondType.SINGLE)
                addBond(nh, cAcyl, BondType.SINGLE)
                addBond(cAcyl, oCarbonyl, BondType.DOUBLE)
                addBond(cAcyl, ch3, BondType.SINGLE)
            }

            return c4 to c1
        }

        val spacingX = s * 2.85f
        val (r1C4, r1C1) = addChairUnit(center + Offset(-spacingX, 0f), inverted = true, acetylated = ring1Acetylated)
        val (r2C4, r2C1) = addChairUnit(center, inverted = false, acetylated = ring2Acetylated)
        val (r3C4, r3C1) = addChairUnit(center + Offset(spacingX, 0f), inverted = true, acetylated = ring3Acetylated)

        // Left terminal glycosidic O + dashed polymer continuation (---O-)
        val leftO = addAtom("O", r1C4.position + Offset(-s * 0.52f, -s * 0.14f)).copy(showExplicitCarbon = true).also {
            atoms[atoms.lastIndex] = it
        }
        val leftDashEnd = addAtom("C", leftO.position + Offset(-s * 0.52f, s * 0.16f))
        addBond(r1C4, leftO, BondType.SINGLE)
        addBond(leftO, leftDashEnd, BondType.HYDROGEN)

        // Glycosidic oxygen between Ring 1 (C1) and Ring 2 (C4)
        val bridgeO12 = addAtom("O", (r1C1.position + r2C4.position) * 0.5f + Offset(0f, s * 0.16f))
        addBond(r1C1, bridgeO12, BondType.SINGLE)
        addBond(bridgeO12, r2C4, BondType.SINGLE)

        // Glycosidic oxygen between Ring 2 (C1) and Ring 3 (C4)
        val bridgeO23 = addAtom("O", (r2C1.position + r3C4.position) * 0.5f + Offset(0f, -s * 0.16f))
        addBond(r2C1, bridgeO23, BondType.SINGLE)
        addBond(bridgeO23, r3C4, BondType.SINGLE)

        // Right terminal glycosidic O + dashed polymer continuation (-O---)
        val rightO = addAtom("O", r3C1.position + Offset(s * 0.52f, s * 0.14f)).copy(showExplicitCarbon = true).also {
            atoms[atoms.lastIndex] = it
        }
        val rightDashEnd = addAtom("C", rightO.position + Offset(s * 0.52f, -s * 0.16f))
        addBond(r3C1, rightO, BondType.SINGLE)
        addBond(rightO, rightDashEnd, BondType.HYDROGEN)

        return MoleculeGraphState(
            atoms = atoms,
            bonds = bonds,
            nextAtomId = nextAtomId,
            nextBondId = nextBondId
        )
    }
}

/**
 * Rule 5: Intelligent Ring Fusion on an Existing Bond (e.g., Benzene -> Naphthalene)
 * - Uses the tapped bond's two atoms (A and B) as a shared edge.
 * - Calculates the perpendicular direction pointing away from the center of existing neighbor atoms.
 * - Generates the remaining N - 2 vertices of the regular N-gon with side length matching the shared edge
 *   (BOND_LENGTH) and performs SNAP_RADIUS checks for all new vertices.
 */
private fun fuseRingOntoBond(
    state: MoleculeGraphState,
    sharedBond: Bond,
    sides: Int,
    isBenzene: Boolean
): MoleculeGraphState {
    val atomMap = state.atoms.associateBy { it.id }
    val atomA = atomMap[sharedBond.atom1Id] ?: return state
    val atomB = atomMap[sharedBond.atom2Id] ?: return state

    val edgeVec = atomB.position - atomA.position
    val edgeLength = edgeVec.getDistance().takeIf { it >= 20f } ?: BOND_LENGTH
    val u = edgeVec / edgeLength
    val n1 = Offset(-u.y, u.x)
    val n2 = Offset(u.y, -u.x)
    val mid = (atomA.position + atomB.position) * 0.5f

    // Find neighbor atoms connected to A or B (excluding A and B themselves)
    val neighborAtoms = (getNeighborAtoms(state, atomA.id) + getNeighborAtoms(state, atomB.id))
        .filter { it.id != atomA.id && it.id != atomB.id }
        .distinctBy { it.id }

    val referenceAtoms = neighborAtoms.ifEmpty {
        state.atoms.filter { it.id != atomA.id && it.id != atomB.id }
    }

    // Choose normal pointing AWAY from existing neighbor atoms
    val outwardNormal = if (referenceAtoms.isNotEmpty()) {
        val refCenter = Offset(
            x = referenceAtoms.map { it.position.x }.average().toFloat(),
            y = referenceAtoms.map { it.position.y }.average().toFloat()
        )
        val candidate1 = mid + n1 * BOND_LENGTH
        val candidate2 = mid + n2 * BOND_LENGTH
        if ((candidate1 - refCenter).getDistance() >= (candidate2 - refCenter).getDistance()) n1 else n2
    } else {
        n1
    }

    val radius = edgeLength / (2f * sin(PI.toFloat() / sides))
    val apothem = radius * cos(PI.toFloat() / sides)
    val ringCenter = mid + outwardNormal * apothem

    val angleA = atan2((atomA.position.y - ringCenter.y).toDouble(), (atomA.position.x - ringCenter.x).toDouble())
    val angleB = atan2((atomB.position.y - ringCenter.y).toDouble(), (atomB.position.x - ringCenter.x).toDouble())

    // Shortest angular difference from A to B
    val shortDelta = atan2(sin(angleB - angleA), cos(angleB - angleA))
    // Step the OTHER way around the circle so we traverse the N - 2 new vertices from A to B
    val stepSign = if (shortDelta >= 0.0) -1.0 else 1.0
    val stepAngle = stepSign * (2.0 * PI / sides)

    var workingState = state
    val ringVertices = mutableListOf<Atom>()
    ringVertices.add(atomA)

    for (k in 1 until (sides - 1)) {
        val theta = angleA + k * stepAngle
        val vertexPos = ringCenter + Offset(
            x = (cos(theta) * radius).toFloat(),
            y = (sin(theta) * radius).toFloat()
        )
        val (nextState, vertexAtom) = getOrCreateSnappedAtom(workingState, vertexPos, "C")
        workingState = nextState
        ringVertices.add(vertexAtom)
    }
    ringVertices.add(atomB)

    // Connect consecutive vertices along the new path A -> v1 -> ... -> v_{N-2} -> B
    for (k in 0 until (ringVertices.size - 1)) {
        val v1 = ringVertices[k]
        val v2 = ringVertices[k + 1]
        // For Benzene ring fusion (e.g. Naphthalene), alternate double bonds cleanly
        val bondType = if (isBenzene) {
            if (sharedBond.type == BondType.DOUBLE) {
                if (k % 2 == 1) BondType.DOUBLE else BondType.SINGLE
            } else {
                if (k % 2 == 0) BondType.DOUBLE else BondType.SINGLE
            }
        } else {
            BondType.SINGLE
        }
        workingState = addOrUpdateBond(workingState, v1.id, v2.id, bondType, preserveExisting = true)
    }

    return workingState
}

/**
 * Rule 3: Magnetic Atom Snapping (SNAP_RADIUS = 35f)
 */
private fun getOrCreateSnappedAtom(
    state: MoleculeGraphState,
    position: Offset,
    element: String,
    excludeAtomId: Int? = null
): Pair<MoleculeGraphState, Atom> {
    val existing = state.atoms
        .filter { it.id != excludeAtomId }
        .minByOrNull { (it.position - position).getDistance() }
        ?.takeIf { (it.position - position).getDistance() <= SNAP_RADIUS }

    if (existing != null) {
        return state to existing
    }

    val created = Atom(
        id = state.nextAtomId,
        element = element,
        position = position
    )
    return state.copy(
        atoms = state.atoms + created,
        nextAtomId = state.nextAtomId + 1
    ) to created
}

private fun addOrUpdateBond(
    state: MoleculeGraphState,
    atom1Id: Int,
    atom2Id: Int,
    type: BondType,
    preserveExisting: Boolean = false
): MoleculeGraphState {
    if (atom1Id == atom2Id) return state
    val existing = state.bonds.firstOrNull {
        (it.atom1Id == atom1Id && it.atom2Id == atom2Id) ||
            (it.atom1Id == atom2Id && it.atom2Id == atom1Id)
    }
    if (existing != null) {
        if (preserveExisting) return state
        val updatedBonds = state.bonds.map {
            if (it.id == existing.id) it.copy(type = type) else it
        }
        return enforceCarbonValence(state.copy(bonds = updatedBonds), priorityBondId = existing.id)
    }

    val newBond = Bond(
        id = state.nextBondId,
        atom1Id = atom1Id,
        atom2Id = atom2Id,
        type = type
    )
    val stateWithBond = state.copy(
        bonds = state.bonds + newBond,
        nextBondId = state.nextBondId + 1
    )
    return enforceCarbonValence(stateWithBond, priorityBondId = newBond.id)
}

/**
 * Rule 4 (Skeletal Carbon Label Rule):
 * - Carbon ("C") is unlabeled by default (even terminal -CH3, =CH2, ≡CH),
 *   UNLESS it is completely isolated (0 bonds -> CH4), explicitly toggled with the C tool (showExplicitCarbon = true),
 *   or carries a non-zero formal charge (charge != 0).
 * - Heteroatoms ("O", "N", "Cl") always show their label + implicit H.
 */
private fun hasVisibleLabel(atom: Atom, connectedBondCount: Int): Boolean {
    return if (atom.element == "C") {
        connectedBondCount == 0 || atom.showExplicitCarbon || atom.charge != 0
    } else {
        true
    }
}

/**
 * Rule 3 (Cycle / Ring Detection):
 * Finds the shortest cycle of atom IDs containing [bond] (if any) via BFS excluding [bond] itself.
 * Returns null if [bond] is acyclic or exocyclic (e.g. =CH2 or C=O sticking out of a ring).
 */
private fun findShortestCycleForBond(bond: Bond, bonds: List<Bond>): List<Int>? {
    val startId = bond.atom1Id
    val targetId = bond.atom2Id
    val adj = mutableMapOf<Int, MutableList<Int>>()
    for (b in bonds) {
        if (b.id == bond.id) continue
        adj.getOrPut(b.atom1Id) { mutableListOf() }.add(b.atom2Id)
        adj.getOrPut(b.atom2Id) { mutableListOf() }.add(b.atom1Id)
    }

    val queue = ArrayDeque<Int>()
    val parent = mutableMapOf<Int, Int>()
    val visited = mutableSetOf<Int>()

    queue.add(startId)
    visited.add(startId)

    while (queue.isNotEmpty()) {
        val curr = queue.removeFirst()
        if (curr == targetId) {
            val cycle = mutableListOf<Int>()
            var trace: Int? = targetId
            while (trace != null) {
                cycle.add(trace)
                trace = parent[trace]
            }
            return cycle
        }
        for (nbr in adj[curr].orEmpty()) {
            if (visited.add(nbr)) {
                parent[nbr] = curr
                queue.add(nbr)
            }
        }
    }
    return null
}

/**
 * Rule 4 (Valence Protection):
 * Ensures no Carbon atom ("C") ever exceeds a total bond order of 4.
 * When adding or toggling a double/triple bond (e.g. attaching =CH2 to a Benzene vertex),
 * automatically downgrades an adjacent multiple bond (preferring ring DOUBLE bonds) to SINGLE.
 */
private fun enforceCarbonValence(
    state: MoleculeGraphState,
    priorityBondId: Int
): MoleculeGraphState {
    var currentBonds = state.bonds

    fun bondOrder(type: BondType): Int = when (type) {
        BondType.SINGLE, BondType.WEDGE_UP, BondType.WEDGE_DOWN, BondType.DELOCALIZED -> 1
        BondType.DOUBLE -> 2
        BondType.TRIPLE -> 3
        BondType.HYDROGEN -> 0
    }

    fun downgradeType(type: BondType): BondType = when (type) {
        BondType.TRIPLE -> BondType.DOUBLE
        BondType.DOUBLE -> BondType.SINGLE
        else -> BondType.SINGLE
    }

    for (atom in state.atoms) {
        if (atom.element != "C") continue

        var safetyCounter = 0
        while (safetyCounter++ < 12) {
            val incident = currentBonds.filter { it.atom1Id == atom.id || it.atom2Id == atom.id }
            val totalOrder = incident.sumOf { bondOrder(it.type) }
            if (totalOrder <= 4) break

            // Prefer downgrading an adjacent multiple bond other than priorityBondId (ring DOUBLE bonds first)
            val candidateToDowngrade = incident
                .filter { it.id != priorityBondId && bondOrder(it.type) > 1 }
                .sortedByDescending { b ->
                    val inRingScore = if (findShortestCycleForBond(b, currentBonds) != null) 10 else 0
                    inRingScore + bondOrder(b.type)
                }
                .firstOrNull()
                ?: incident.firstOrNull { it.id == priorityBondId && bondOrder(it.type) > 1 }
                ?: break

            currentBonds = currentBonds.map { b ->
                if (b.id == candidateToDowngrade.id) b.copy(type = downgradeType(b.type)) else b
            }
        }
    }

    val valenceAdjustedState = if (currentBonds == state.bonds) state else state.copy(bonds = currentBonds)
    return applyAutoHypervalenceCharges(valenceAdjustedState)
}

/**
 * Automatic Charge Assignment (Hypervalence Handling):
 * - If element == "N" and bondOrderSum == 4 -> automatically set charge = 1.
 * - If element == "O" and bondOrderSum == 3 -> automatically set charge = 1.
 */
private fun applyAutoHypervalenceCharges(state: MoleculeGraphState): MoleculeGraphState {
    val updatedAtoms = state.atoms.map { atom ->
        val bondOrderSum = state.bonds
            .filter { it.atom1Id == atom.id || it.atom2Id == atom.id }
            .sumOf { b ->
                when (b.type) {
                    BondType.SINGLE, BondType.WEDGE_UP, BondType.WEDGE_DOWN, BondType.DELOCALIZED -> 1
                    BondType.DOUBLE -> 2
                    BondType.TRIPLE -> 3
                    BondType.HYDROGEN -> 0
                }
            }
        when {
            atom.element == "N" && bondOrderSum == 4 -> atom.copy(charge = 1)
            atom.element == "O" && bondOrderSum == 3 -> atom.copy(charge = 1)
            else -> atom
        }
    }
    return if (updatedAtoms == state.atoms) state else state.copy(atoms = updatedAtoms)
}

private fun getNeighborAtoms(state: MoleculeGraphState, atomId: Int): List<Atom> {
    val atomMap = state.atoms.associateBy { it.id }
    return state.bonds.mapNotNull { bond ->
        when {
            bond.atom1Id == atomId -> atomMap[bond.atom2Id]
            bond.atom2Id == atomId -> atomMap[bond.atom1Id]
            else -> null
        }
    }
}

private fun findAtomWithinRadius(atoms: List<Atom>, pos: Offset, radius: Float): Atom? {
    return atoms
        .minByOrNull { (it.position - pos).getDistance() }
        ?.takeIf { (it.position - pos).getDistance() <= radius }
}

private fun findBondNearPoint(
    atoms: List<Atom>,
    bonds: List<Bond>,
    pos: Offset,
    threshold: Float
): Bond? {
    val atomMap = atoms.associateBy { it.id }
    return bonds
        .mapNotNull { bond ->
            val a1 = atomMap[bond.atom1Id]?.position ?: return@mapNotNull null
            val a2 = atomMap[bond.atom2Id]?.position ?: return@mapNotNull null
            val dist = distancePointToSegment(pos, a1, a2)
            if (dist <= threshold) bond to dist else null
        }
        .minByOrNull { it.second }
        ?.first
}

private fun distancePointToSegment(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val lenSq = ab.x * ab.x + ab.y * ab.y
    if (lenSq == 0f) return (p - a).getDistance()
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / lenSq).coerceIn(0f, 1f)
    val projection = Offset(a.x + t * ab.x, a.y + t * ab.y)
    return (p - projection).getDistance()
}

/**
 * Standard Ray-Casting Point-in-Polygon algorithm to determine if [point] lies inside
 * the closed freehand lasso [polygon].
 */
fun isPointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val pi = polygon[i]
        val pj = polygon[j]
        val intersects = ((pi.y > point.y) != (pj.y > point.y)) &&
            (point.x < (pj.x - pi.x) * (point.y - pi.y) / (pj.y - pi.y) + pi.x)
        if (intersects) {
            inside = !inside
        }
        j = i
    }
    return inside
}

private fun isPointNearBracket(p: Offset, bracket: Bracket, threshold: Float): Boolean {
    val left = min(bracket.topLeft.x, bracket.bottomRight.x)
    val right = max(bracket.topLeft.x, bracket.bottomRight.x)
    val top = min(bracket.topLeft.y, bracket.bottomRight.y)
    val bottom = max(bracket.topLeft.y, bracket.bottomRight.y)
    val lip = min(18f, max(10f, (right - left) * 0.15f))

    val segments = listOf(
        // Left bracket [
        Offset(left + lip, top) to Offset(left, top),
        Offset(left, top) to Offset(left, bottom),
        Offset(left, bottom) to Offset(left + lip, bottom),
        // Right bracket ]
        Offset(right - lip, top) to Offset(right, top),
        Offset(right, top) to Offset(right, bottom),
        Offset(right, bottom) to Offset(right - lip, bottom)
    )
    return segments.any { (a, b) -> distancePointToSegment(p, a, b) <= threshold }
}

private fun isPointNearArrow(
    p: Offset,
    arrow: Arrow,
    atoms: List<Atom>,
    bonds: List<Bond>,
    threshold: Float
): Boolean {
    if (arrow.type == ArrowType.STRAIGHT_REACTION) {
        return distancePointToSegment(p, arrow.start, arrow.end) <= threshold
    }
    val delta = arrow.end - arrow.start
    val dist = delta.getDistance()
    if (dist < 1e-3f) return (p - arrow.start).getDistance() <= threshold

    val samples = 20
    var prev = arrow.start

    if (arrow.type == ArrowType.ARROW_MANUAL_4PT) {
        val p0 = arrow.p0
        val p1 = arrow.p1
        val p2 = arrow.p2
        val p3 = arrow.p3
        val tension = 0.25f
        val t0 = Offset((p1.x - p0.x) * tension, (p1.y - p0.y) * tension)
        val t1 = Offset((p2.x - p0.x) * tension, (p2.y - p0.y) * tension)
        val t2 = Offset((p3.x - p1.x) * tension, (p3.y - p1.y) * tension)
        val t3 = Offset((p3.x - p2.x) * tension, (p3.y - p2.y) * tension)

        val segments = listOf(
            arrayOf(p0, p0 + t0, p1 - t1, p1),
            arrayOf(p1, p1 + t1, p2 - t2, p2),
            arrayOf(p2, p2 + t2, p3 - t3, p3)
        )
        for (seg in segments) {
            var segPrev = seg[0]
            for (i in 1..8) {
                val t = i.toFloat() / 8f
                val omt = 1f - t
                val omt2 = omt * omt
                val omt3 = omt2 * omt
                val t2w = t * t
                val t3w = t2w * t
                val curr = Offset(
                    x = omt3 * seg[0].x + 3f * omt2 * t * seg[1].x + 3f * omt * t2w * seg[2].x + t3w * seg[3].x,
                    y = omt3 * seg[0].y + 3f * omt2 * t * seg[1].y + 3f * omt * t2w * seg[2].y + t3w * seg[3].y
                )
                if (distancePointToSegment(p, segPrev, curr) <= threshold) return true
                segPrev = curr
            }
        }
        return false
    } else if (arrow.type == ArrowType.SMART_MECHANISM) {
        val (c1, c2) = findSmartControlPoints(arrow.start, arrow.end, atoms, bonds)
        for (i in 1..samples) {
            val t = i.toFloat() / samples.toFloat()
            val omt = 1f - t
            val omt2 = omt * omt
            val omt3 = omt2 * omt
            val t2 = t * t
            val t3 = t2 * t
            val curr = Offset(
                x = omt3 * arrow.p0.x + 3f * omt2 * t * c1.x + 3f * omt * t2 * c2.x + t3 * arrow.p3.x,
                y = omt3 * arrow.p0.y + 3f * omt2 * t * c1.y + 3f * omt * t2 * c2.y + t3 * arrow.p3.y
            )
            if (distancePointToSegment(p, prev, curr) <= threshold) return true
            prev = curr
        }
        return false
    } else {
        val mid = (arrow.start + arrow.end) * 0.5f
        val u = delta / dist
        val normal = Offset(u.y, -u.x)
        val c = mid + normal * (dist * 0.35f)
        for (i in 1..samples) {
            val t = i.toFloat() / samples.toFloat()
            val omt = 1f - t
            val curr = Offset(
                x = omt * omt * arrow.start.x + 2f * omt * t * c.x + t * t * arrow.end.x,
                y = omt * omt * arrow.start.y + 2f * omt * t * c.y + t * t * arrow.end.y
            )
            if (distancePointToSegment(p, prev, curr) <= threshold) return true
            prev = curr
        }
        return false
    }
}

private fun normalizeOffset(v: Offset): Offset {
    val d = v.getDistance()
    return if (d > 1e-4f) v / d else Offset.Zero
}

private fun toolToBondType(tool: Tool): BondType = when (tool) {
    Tool.BOND_DOUBLE -> BondType.DOUBLE
    Tool.BOND_TRIPLE -> BondType.TRIPLE
    Tool.BOND_WEDGE_UP -> BondType.WEDGE_UP
    Tool.BOND_WEDGE_DOWN -> BondType.WEDGE_DOWN
    Tool.BOND_DELOCALIZED -> BondType.DELOCALIZED
    Tool.BOND_HYDROGEN -> BondType.HYDROGEN
    else -> BondType.SINGLE
}

// ============================================================================
// 5. Charge-Aware Valence, Implicit Hydrogens & Molecular Formula Calculation
// ============================================================================

/**
 * Charge-Aware Target Valence Calculation:
 * - Carbon (C): charge == 0 -> 4; charge == 1 or -1 -> 3
 * - Nitrogen (N) / Phosphorus (P): charge == 0 -> 3; charge == 1 -> 4; charge == -1 -> 2
 * - Oxygen (O) / Sulfur (S): charge == 0 -> 2; charge == 1 -> 3; charge == -1 -> 1
 * - Halogens (F, Cl, Br, I): charge == 0 -> 1; else -> 0
 * - Custom Metals & Functional Groups (e.g. Fe, Na, COOH, SO3H, NO2): 0 (no automatic implicit hydrogens)
 */
private fun getTargetValence(element: String, charge: Int): Int = when (element) {
    "C", "Si" -> when (charge) {
        0 -> 4
        1, -1 -> 3
        else -> max(0, 4 - abs(charge))
    }
    "N", "P" -> when (charge) {
        0 -> 3
        1 -> 4
        -1 -> 2
        else -> max(0, 3 + charge)
    }
    "O", "S" -> when (charge) {
        0 -> 2
        1 -> 3
        -1 -> 1
        else -> max(0, 2 + charge)
    }
    "F", "Cl", "Br", "I" -> when (charge) {
        0 -> 1
        else -> 0
    }
    "B" -> when (charge) {
        0 -> 3
        -1 -> 4
        else -> 0
    }
    else -> 0
}

/**
 * Formats non-zero formal charge for superscript rendering:
 * +1 -> "+", -1 -> "-", +2 -> "2+", -2 -> "2-", +3 -> "3+", -3 -> "3-"
 */
private fun formatChargeSuperscript(charge: Int): String = when {
    charge == 0 -> ""
    charge == 1 -> "+"
    charge == -1 -> "-"
    charge > 1 -> "${charge}+"
    else -> "${-charge}-"
}

private fun getAtomicWeight(element: String): Double = when (element) {
    "H" -> 1.008
    "Li" -> 6.94
    "B" -> 10.81
    "C" -> 12.011
    "N" -> 14.007
    "O" -> 15.999
    "F" -> 18.998
    "Na" -> 22.990
    "Mg" -> 24.305
    "Al" -> 26.982
    "Si" -> 28.085
    "P" -> 30.974
    "S" -> 32.06
    "Cl" -> 35.45
    "K" -> 39.098
    "Ca" -> 40.078
    "Fe" -> 55.845
    "Cu" -> 63.546
    "Zn" -> 65.38
    "Br" -> 79.904
    "Ag" -> 107.868
    "I" -> 126.904
    "Au" -> 196.967
    else -> 0.0
}

private fun getElementColorInt(element: String): Int = when (element) {
    "O", "COOH", "OH", "HO", "OCH2COONa" -> android.graphics.Color.rgb(220, 38, 38) // CPK Red
    "N", "NO2", "NH2", "NH", "CN" -> android.graphics.Color.rgb(37, 99, 235)        // CPK Blue
    "Cl", "F" -> android.graphics.Color.rgb(5, 150, 105)           // CPK Green
    "Br" -> android.graphics.Color.rgb(153, 27, 27)                // CPK Dark Red-Brown
    "I" -> android.graphics.Color.rgb(126, 34, 206)                // CPK Purple
    "S", "SO3H" -> android.graphics.Color.rgb(180, 83, 9)          // CPK Sulfur Amber
    "P" -> android.graphics.Color.rgb(234, 88, 12)                 // CPK Phosphorus Orange
    "Fe" -> android.graphics.Color.rgb(194, 65, 12)                // CPK Iron Rust
    "Na", "K", "Li" -> android.graphics.Color.rgb(109, 40, 217)    // CPK Alkali Violet
    else -> android.graphics.Color.rgb(15, 23, 42)                 // Carbon / Custom Dark Slate
}

private fun formatHydrogenCount(implicitH: Int): String {
    if (implicitH <= 0) return ""
    return if (implicitH == 1) "H" else "H${toSubscriptDigits(implicitH)}"
}

/**
 * Parses an element symbol or functional group string (e.g., "Fe", "Na", "Br", "COOH", "SO3H")
 * into constituent element counts.
 */
private fun parseCustomGroupElements(symbolOrGroup: String): Map<String, Int> {
    val trimmed = symbolOrGroup.trim()
    if (trimmed.isEmpty()) return emptyMap()
    if (trimmed == "Ph") return mapOf("C" to 6, "H" to 5)
    if (trimmed == "Me") return mapOf("C" to 1, "H" to 3)
    if (trimmed == "Et") return mapOf("C" to 2, "H" to 5)

    val result = mutableMapOf<String, Int>()
    val regex = Regex("([A-Z][a-z]?)(\\d*)")
    var matchedLength = 0
    for (match in regex.findAll(trimmed)) {
        val el = match.groupValues[1]
        val countStr = match.groupValues[2]
        val count = if (countStr.isEmpty()) 1 else (countStr.toIntOrNull() ?: 1)
        result[el] = (result[el] ?: 0) + count
        matchedLength += match.value.length
    }
    if (result.isEmpty() || matchedLength == 0) {
        result[trimmed] = 1
    }
    return result
}

private fun computeFormulaAndWeight(atoms: List<Atom>, bonds: List<Bond>): Pair<String, Double> {
    if (atoms.isEmpty()) return "" to 0.0

    val counts = mutableMapOf<String, Int>()
    for (atom in atoms) {
        val parsedElements = parseCustomGroupElements(atom.element)
        for ((el, cnt) in parsedElements) {
            counts[el] = (counts[el] ?: 0) + cnt
        }
        val bondOrderSum = bonds
            .filter { it.atom1Id == atom.id || it.atom2Id == atom.id }
            .sumOf { b ->
                when (b.type) {
                    BondType.SINGLE, BondType.WEDGE_UP, BondType.WEDGE_DOWN, BondType.DELOCALIZED -> 1
                    BondType.DOUBLE -> 2
                    BondType.TRIPLE -> 3
                    BondType.HYDROGEN -> 0
                }
            }
        val targetValence = getTargetValence(atom.element, atom.charge)
        val implicitH = max(0, targetValence - bondOrderSum)
        if (implicitH > 0) {
            counts["H"] = (counts["H"] ?: 0) + implicitH
        }
    }

    // Hill System Order: C first, H second, then remaining elements alphabetically
    val sb = StringBuilder()
    val cCount = counts.remove("C") ?: 0
    if (cCount > 0) {
        sb.append("C")
        if (cCount > 1) sb.append(cCount)
    }
    val hCount = counts.remove("H") ?: 0
    if (hCount > 0) {
        sb.append("H")
        if (hCount > 1) sb.append(hCount)
    }
    for (el in counts.keys.sorted()) {
        val count = counts[el] ?: 0
        if (count > 0) {
            sb.append(el)
            if (count > 1) sb.append(count)
        }
    }

    val totalCounts = mutableMapOf<String, Int>()
    if (cCount > 0) totalCounts["C"] = cCount
    if (hCount > 0) totalCounts["H"] = hCount
    totalCounts.putAll(counts)

    val mw = totalCounts.entries.sumOf { (el, cnt) -> getAtomicWeight(el) * cnt }
    return sb.toString() to mw
}

private fun formatSubscriptFormula(rawFormula: String): String {
    return rawFormula.map { ch ->
        if (ch.isDigit()) toSubscriptDigits(ch.digitToInt())[0] else ch
    }.joinToString("")
}

private fun toSubscriptDigits(number: Int): String {
    val map = charArrayOf('₀', '₁', '₂', '₃', '₄', '₅', '₆', '₇', '₈', '₉')
    return number.toString().map { map[it.digitToInt()] }.joinToString("")
}

// ============================================================================
// 6. Lightweight Two-Way Offline SMILES Engine (DFS Exporter & Zig-Zag Parser)
// ============================================================================

/**
 * Exports the selected subgraph ([selectedIds]) of [graph] into a canonical-like SMILES string
 * using a two-pass Depth-First Search (DFS) algorithm:
 * 1. Pass 1 builds the DFS spanning tree starting from a terminal (degree 1) atom and identifies
 *    ring-closing back-edges, assigning sequential ring numbers (1, 2, ...).
 * 2. Pass 2 traverses the DFS spanning tree, emitting bond symbols (`=`, `#`, `/`, `\`),
 *    atom symbols (with bracketed charges when applicable), ring closure digits, and `(...)`
 *    parentheses for branches.
 */
fun generateSmiles(graph: MolecularGraph, selectedIds: Set<Int>): String {
    if (selectedIds.isEmpty()) return ""

    val selectedAtoms = graph.atoms.filter { it.id in selectedIds }
    if (selectedAtoms.isEmpty()) return ""

    val atomMap = selectedAtoms.associateBy { it.id }
    val selectedBonds = graph.bonds.filter {
        it.atom1Id in selectedIds && it.atom2Id in selectedIds && it.type != BondType.HYDROGEN
    }

    // Build adjacency list: atomId -> list of (neighborAtomId, bond)
    val adjacency = mutableMapOf<Int, MutableList<Pair<Int, Bond>>>()
    for (atom in selectedAtoms) {
        adjacency[atom.id] = mutableListOf()
    }
    for (bond in selectedBonds) {
        adjacency[bond.atom1Id]?.add(bond.atom2Id to bond)
        adjacency[bond.atom2Id]?.add(bond.atom1Id to bond)
    }

    val visited = mutableSetOf<Int>()
    val parent = mutableMapOf<Int, Int?>()
    val discoveryTime = mutableMapOf<Int, Int>()
    val treeChildren = mutableMapOf<Int, MutableList<Pair<Int, Bond>>>()
    // Maps atomId -> list of (ringNumber, optionalBondSymbolForClosure)
    val ringClosures = mutableMapOf<Int, MutableList<Pair<Int, Bond?>>>()

    var timer = 0
    var nextRingNumber = 1

    fun dfsBuildTree(u: Int) {
        visited.add(u)
        discoveryTime[u] = ++timer
        treeChildren[u] = mutableListOf()

        val neighbors = adjacency[u].orEmpty()
        for ((v, bond) in neighbors) {
            if (v !in visited) {
                parent[v] = u
                treeChildren[u]!!.add(v to bond)
                dfsBuildTree(v)
            } else if (v != parent[u] && (discoveryTime[v] ?: Int.MAX_VALUE) < (discoveryTime[u] ?: 0)) {
                // Back-edge to ancestor v detected -> Ring closure!
                val rNum = nextRingNumber++
                ringClosures.getOrPut(v) { mutableListOf() }.add(rNum to null)
                ringClosures.getOrPut(u) { mutableListOf() }.add(rNum to bond)
            }
        }
    }

    fun formatBondSymbol(bond: Bond?): String = when (bond?.type) {
        BondType.DOUBLE -> "="
        BondType.TRIPLE -> "#"
        BondType.WEDGE_UP -> "/"
        BondType.WEDGE_DOWN -> "\\"
        else -> ""
    }

    fun formatAtomSmilesToken(atom: Atom): String {
        val el = atom.element.trim()
        // Expand common shorthand functional groups if present as single node
        if (atom.charge == 0) {
            when (el) {
                "COOH" -> return "C(=O)O"
                "NO2" -> return "[N+](=O)[O-]"
                "SO3H" -> return "S(=O)(=O)O"
                "CN" -> return "C#N"
                "CF3" -> return "C(F)(F)F"
                "OCH3", "OMe" -> return "OC"
                "OH", "HO" -> return "O"
                "NH2" -> return "N"
                "Ph" -> return "C1=CC=CC=C1"
                "Me" -> return "C"
                "Et" -> return "CC"
            }
        }
        val organicSubset = setOf("B", "C", "N", "O", "P", "S", "F", "Cl", "Br", "I")
        return if (el in organicSubset && atom.charge == 0) {
            el
        } else {
            val chargeStr = when {
                atom.charge == 0 -> ""
                atom.charge == 1 -> "+"
                atom.charge == -1 -> "-"
                atom.charge > 1 -> "+${atom.charge}"
                else -> "${atom.charge}"
            }
            "[$el$chargeStr]"
        }
    }

    fun emitComponentSmiles(u: Int, incomingBond: Bond?, out: StringBuilder) {
        out.append(formatBondSymbol(incomingBond))
        val atom = atomMap[u] ?: return
        out.append(formatAtomSmilesToken(atom))

        // Append any ring closure digits attached to this atom
        val closures = ringClosures[u].orEmpty()
        for ((rNum, rBond) in closures) {
            out.append(formatBondSymbol(rBond))
            if (rNum < 10) {
                out.append(rNum)
            } else {
                out.append('%').append(rNum)
            }
        }

        val children = treeChildren[u].orEmpty()
        if (children.isNotEmpty()) {
            // All children except the last one are emitted as parenthesized branches (...)
            for (i in 0 until children.lastIndex) {
                val (childId, childBond) = children[i]
                out.append('(')
                emitComponentSmiles(childId, childBond, out)
                out.append(')')
            }
            // The last child continues the main chain directly
            val (lastChildId, lastBond) = children.last()
            emitComponentSmiles(lastChildId, lastBond, out)
        }
    }

    val componentSmilesList = mutableListOf<String>()

    // Process all connected components in the selection
    while (visited.size < selectedAtoms.size) {
        val unvisitedAtoms = selectedAtoms.filter { it.id !in visited }
        // Prefer starting from a terminal atom (degree 1 in the selected subgraph), leftmost first
        val startAtom = unvisitedAtoms
            .filter { (adjacency[it.id]?.size ?: 0) == 1 }
            .minByOrNull { it.position.x }
            ?: unvisitedAtoms.minByOrNull { it.position.x }
            ?: unvisitedAtoms.first()

        parent[startAtom.id] = null
        dfsBuildTree(startAtom.id)

        val sb = StringBuilder()
        emitComponentSmiles(startAtom.id, null, sb)
        if (sb.isNotEmpty()) {
            componentSmilesList.add(sb.toString())
        }
    }

    return componentSmilesList.joinToString(".")
}

/**
 * Parses a [smiles] string character by character and generates a 2D [MolecularGraph]
 * centered at [startOffset] using a Zig-Zag Turtle Layout algorithm:
 * - Main chain atoms step forward at alternating +/- 30 degree angles (`BOND_LENGTH`).
 * - Branch openings `(` push the current turtle state onto a stack and place branch atoms
 *   vertically (up/down) to avoid colliding with the main chain; `)` pops the state.
 * - Ring closure digits (`1`..`9` or `%NN`) connect back-edges between matching ring atoms.
 * - Ensures no two atoms perfectly overlap and recenters the final graph around [startOffset].
 */
fun parseSmilesToGraph(smiles: String, startOffset: Offset): MolecularGraph {
    val cleaned = smiles.trim()
    if (cleaned.isEmpty()) return MoleculeGraphState()

    val atoms = mutableListOf<Atom>()
    val bonds = mutableListOf<Bond>()
    val aromaticAtomIds = mutableSetOf<Int>()

    var nextAtomId = 1
    var nextBondId = 1

    data class TurtleState(
        val atomId: Int,
        val position: Offset,
        val zigZagStep: Int,
        val branchCountFromHere: Int
    )

    var currentAtomId: Int? = null
    var currentPos = startOffset
    var zigZagStep = 0
    var justEnteredBranch = false
    val branchCountByAtomId = mutableMapOf<Int, Int>()
    val branchStack = ArrayDeque<TurtleState>()

    var pendingBondType: BondType? = null
    val ringOpenings = mutableMapOf<Int, Pair<Int, BondType?>>()

    fun findNonOverlappingPosition(
        origin: Offset,
        preferredAngleRad: Double,
        existingAtoms: List<Atom>
    ): Offset {
        val candidateAngles = doubleArrayOf(
            preferredAngleRad,
            preferredAngleRad + Math.toRadians(60.0),
            preferredAngleRad - Math.toRadians(60.0),
            preferredAngleRad + Math.toRadians(90.0),
            preferredAngleRad - Math.toRadians(90.0),
            preferredAngleRad + Math.toRadians(120.0),
            preferredAngleRad - Math.toRadians(120.0),
            preferredAngleRad + Math.toRadians(30.0),
            preferredAngleRad - Math.toRadians(30.0)
        )
        for (angle in candidateAngles) {
            val candidate = origin + Offset(
                x = (BOND_LENGTH * cos(angle)).toFloat(),
                y = (BOND_LENGTH * sin(angle)).toFloat()
            )
            val overlaps = existingAtoms.any { (it.position - candidate).getDistance() < 26f }
            if (!overlaps) return candidate
        }
        // Fallback: spiral outward slightly so no two atoms ever share identical coordinates
        var nudge = 1
        while (true) {
            val angle = preferredAngleRad + Math.toRadians((nudge * 25).toDouble())
            val dist = BOND_LENGTH + (nudge / 6) * 28f
            val candidate = origin + Offset(
                x = (dist * cos(angle)).toFloat(),
                y = (dist * sin(angle)).toFloat()
            )
            if (existingAtoms.none { (it.position - candidate).getDistance() < 22f }) {
                return candidate
            }
            nudge++
        }
    }

    fun appendAtom(element: String, charge: Int = 0, isAromatic: Boolean = false) {
        val newId = nextAtomId++
        val newPos = if (currentAtomId == null) {
            if (atoms.none { (it.position - currentPos).getDistance() < 26f }) {
                currentPos
            } else {
                findNonOverlappingPosition(currentPos, 0.0, atoms)
            }
        } else {
            val parentId = currentAtomId!!
            val preferredAngleDeg = if (justEnteredBranch) {
                val bIdx = branchCountByAtomId.getOrDefault(parentId, 0)
                branchCountByAtomId[parentId] = bIdx + 1
                // Place branches straight up (-90°) or straight down (+90°) based on parent's zig-zag peak/valley
                when {
                    bIdx == 0 && zigZagStep % 2 == 1 -> -90.0
                    bIdx == 0 -> 90.0
                    bIdx % 2 == 1 -> if (zigZagStep % 2 == 1) 90.0 else -90.0
                    else -> if (bIdx % 4 == 2) -60.0 else 60.0
                }
            } else {
                // Main chain zig-zag: alternate -30 degrees (up-right) and +30 degrees (down-right)
                if (zigZagStep % 2 == 0) -30.0 else 30.0
            }
            findNonOverlappingPosition(
                origin = currentPos,
                preferredAngleRad = Math.toRadians(preferredAngleDeg),
                existingAtoms = atoms
            )
        }

        val newAtom = Atom(
            id = newId,
            element = element,
            position = newPos,
            charge = charge,
            showExplicitCarbon = false
        )
        atoms.add(newAtom)
        if (isAromatic) {
            aromaticAtomIds.add(newId)
        }

        if (currentAtomId != null) {
            val bType = pendingBondType ?: BondType.SINGLE
            bonds.add(
                Bond(
                    id = nextBondId++,
                    atom1Id = currentAtomId!!,
                    atom2Id = newId,
                    type = bType
                )
            )
            if (!justEnteredBranch) {
                zigZagStep++
            }
        }

        currentAtomId = newId
        currentPos = newPos
        justEnteredBranch = false
        pendingBondType = null
    }

    var i = 0
    val len = cleaned.length
    while (i < len) {
        val ch = cleaned[i]
        when {
            ch.isWhitespace() -> {
                i++
            }
            ch == '(' -> {
                val curId = currentAtomId
                if (curId != null) {
                    branchStack.addLast(
                        TurtleState(
                            atomId = curId,
                            position = currentPos,
                            zigZagStep = zigZagStep,
                            branchCountFromHere = branchCountByAtomId.getOrDefault(curId, 0)
                        )
                    )
                    justEnteredBranch = true
                }
                i++
            }
            ch == ')' -> {
                if (branchStack.isNotEmpty()) {
                    val restored = branchStack.removeLast()
                    currentAtomId = restored.atomId
                    currentPos = restored.position
                    zigZagStep = restored.zigZagStep
                    justEnteredBranch = false
                    pendingBondType = null
                }
                i++
            }
            ch == '.' -> {
                // Disconnected fragment separator
                currentAtomId = null
                currentPos = Offset(currentPos.x + BOND_LENGTH * 1.4f, startOffset.y)
                zigZagStep = 0
                justEnteredBranch = false
                pendingBondType = null
                i++
            }
            ch == '=' -> {
                pendingBondType = BondType.DOUBLE
                i++
            }
            ch == '#' -> {
                pendingBondType = BondType.TRIPLE
                i++
            }
            ch == '/' -> {
                pendingBondType = BondType.WEDGE_UP
                i++
            }
            ch == '\\' -> {
                pendingBondType = BondType.WEDGE_DOWN
                i++
            }
            ch == '-' -> {
                pendingBondType = BondType.SINGLE
                i++
            }
            ch == ':' -> {
                pendingBondType = BondType.DELOCALIZED
                i++
            }
            ch.isDigit() || ch == '%' -> {
                val rNum: Int
                if (ch == '%' && i + 2 < len && cleaned[i + 1].isDigit() && cleaned[i + 2].isDigit()) {
                    rNum = cleaned.substring(i + 1, i + 3).toInt()
                    i += 3
                } else if (ch.isDigit()) {
                    rNum = ch.digitToInt()
                    i++
                } else {
                    i++
                    continue
                }

                val curId = currentAtomId
                if (curId != null) {
                    val existingOpening = ringOpenings.remove(rNum)
                    if (existingOpening == null) {
                        ringOpenings[rNum] = curId to pendingBondType
                    } else {
                        val (openAtomId, openBondType) = existingOpening
                        if (openAtomId != curId && bonds.none {
                                (it.atom1Id == openAtomId && it.atom2Id == curId) ||
                                    (it.atom1Id == curId && it.atom2Id == openAtomId)
                            }
                        ) {
                            val resolvedType = pendingBondType ?: openBondType ?: BondType.SINGLE
                            bonds.add(
                                Bond(
                                    id = nextBondId++,
                                    atom1Id = openAtomId,
                                    atom2Id = curId,
                                    type = resolvedType
                                )
                            )
                        }
                    }
                }
                pendingBondType = null
            }
            ch == '[' -> {
                val closeIdx = cleaned.indexOf(']', startIndex = i + 1)
                if (closeIdx > i) {
                    val content = cleaned.substring(i + 1, closeIdx)
                    // Parse element symbol & formal charge inside brackets, e.g. [Na+], [O-], [NH4+], [Fe+2], [C@@H]
                    var idx = 0
                    // Skip optional isotope digits
                    while (idx < content.length && content[idx].isDigit()) idx++
                    var parsedElement = "C"
                    var isArom = false
                    if (idx < content.length) {
                        val c0 = content[idx]
                        if (c0.isUpperCase()) {
                            if (idx + 1 < content.length && content[idx + 1].isLowerCase() && content[idx + 1] != 'h') {
                                parsedElement = "${c0}${content[idx + 1]}"
                                idx += 2
                            } else {
                                parsedElement = "$c0"
                                idx += 1
                            }
                        } else if (c0.isLowerCase()) {
                            parsedElement = c0.uppercaseChar().toString()
                            isArom = true
                            idx += 1
                        }
                    }
                    // Parse formal charge (+, ++, +2, -, --, -2)
                    var parsedCharge = 0
                    val plusIdx = content.indexOf('+', startIndex = idx)
                    val minusIdx = content.indexOf('-', startIndex = idx)
                    if (plusIdx >= 0) {
                        val after = content.substring(plusIdx + 1)
                        parsedCharge = when {
                            after.startsWith("+") -> after.count { it == '+' } + 1
                            after.firstOrNull()?.isDigit() == true -> after.takeWhile { it.isDigit() }.toIntOrNull() ?: 1
                            else -> 1
                        }
                    } else if (minusIdx >= 0) {
                        val after = content.substring(minusIdx + 1)
                        parsedCharge = -when {
                            after.startsWith("-") -> after.count { it == '-' } + 1
                            after.firstOrNull()?.isDigit() == true -> after.takeWhile { it.isDigit() }.toIntOrNull() ?: 1
                            else -> 1
                        }
                    }
                    appendAtom(element = parsedElement, charge = parsedCharge, isAromatic = isArom)
                    i = closeIdx + 1
                } else {
                    i++
                }
            }
            ch.isUpperCase() -> {
                val twoChar = if (i + 1 < len) cleaned.substring(i, i + 2) else ""
                val twoLetterElements = setOf(
                    "Cl", "Br", "Na", "Fe", "Mg", "Ca", "Zn", "Cu", "Si", "Al", "Ag", "Au", "Li"
                )
                if (twoChar in twoLetterElements) {
                    appendAtom(element = twoChar, charge = 0, isAromatic = false)
                    i += 2
                } else {
                    appendAtom(element = ch.toString(), charge = 0, isAromatic = false)
                    i += 1
                }
            }
            ch.isLowerCase() -> {
                // Lowercase aromatic SMILES notation (c, n, o, s, p, b)
                if (ch in charArrayOf('c', 'n', 'o', 's', 'p', 'b')) {
                    appendAtom(
                        element = ch.uppercaseChar().toString(),
                        charge = 0,
                        isAromatic = true
                    )
                }
                i++
            }
            else -> {
                i++
            }
        }
    }

    // Simple Kekulization pass for aromatic lowercase SMILES (e.g. c1ccccc1 -> alternating single/double bonds)
    if (aromaticAtomIds.isNotEmpty()) {
        val atomWithDoubleBond = mutableSetOf<Int>()
        for (b in bonds) {
            if (b.type == BondType.DOUBLE || b.type == BondType.TRIPLE) {
                atomWithDoubleBond.add(b.atom1Id)
                atomWithDoubleBond.add(b.atom2Id)
            }
        }
        val atomById = atoms.associateBy { it.id }
        for (idx in bonds.indices) {
            val b = bonds[idx]
            if (b.type == BondType.SINGLE &&
                b.atom1Id in aromaticAtomIds &&
                b.atom2Id in aromaticAtomIds &&
                b.atom1Id !in atomWithDoubleBond &&
                b.atom2Id !in atomWithDoubleBond
            ) {
                val e1 = atomById[b.atom1Id]?.element
                val e2 = atomById[b.atom2Id]?.element
                if ((e1 == "C" || e1 == "N") && (e2 == "C" || e2 == "N")) {
                    bonds[idx] = b.copy(type = BondType.DOUBLE)
                    atomWithDoubleBond.add(b.atom1Id)
                    atomWithDoubleBond.add(b.atom2Id)
                }
            }
        }
    }

    // Center the generated 2D structure on startOffset
    if (atoms.isNotEmpty()) {
        val minX = atoms.minOf { it.position.x }
        val maxX = atoms.maxOf { it.position.x }
        val minY = atoms.minOf { it.position.y }
        val maxY = atoms.maxOf { it.position.y }
        val currentCenter = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)
        val shift = startOffset - currentCenter
        for (idx in atoms.indices) {
            atoms[idx] = atoms[idx].copy(position = atoms[idx].position + shift)
        }
    }

    return MoleculeGraphState(
        atoms = atoms,
        bonds = bonds,
        nextAtomId = nextAtomId,
        nextBondId = nextBondId
    )
}

// ============================================================================
// 7. Heuristic 1H-NMR Spectrum Predictor Engine & Interactive Spectrum Viewer
// ============================================================================

/**
 * Heuristic Additivity Rule Estimator for 1H-NMR:
 * - Scans all atoms (`C`, `O`, `N`, plus shorthand groups) in [graph] and calculates attached implicit Hydrogens.
 * - Estimates chemical shift (ppm) from base hybridization/environment:
 *     - Exchangeable Protons:
 *         - Carboxylic Acid OH (O bonded to C=O): 11.5 ppm (broad singlet, multiplicity = 1)
 *         - Alcohol / Phenol OH: 3.5 ppm (broad singlet, multiplicity = 1)
 *         - Amine / Amide NH / NH2: 4.0 ppm (broad singlet, multiplicity = 1)
 *     - Carbon-Bound Protons:
 *         - Alkane CH3 (~0.9 ppm), CH2 (~1.3 ppm), CH (~1.5 ppm)
 *         - Vinylic C=C (~5.3 ppm base), Aromatic ring (~7.2 ppm base), Aldehyde CH=O (~9.7 ppm)
 *         - Summed Alpha Substituent Shifts (1-bond neighbors):
 *             * Oxygen (+2.5), Nitrogen (+1.5), Carbonyl C=O (+1.0),
 *             * Allylic Alkene C=C (+0.8), Benzylic Aromatic (+1.2),
 *             * Alkyne C#C (+1.0), Halogens (+2.0), Sulfur (+1.2)
 *         - Beta Substituent Shifts (2-bond neighbors) & Aliphatic Ring Deshielding
 *         - Deterministic micro-shift (`+ (atom.id % 5) * 0.03f`) for non-equivalent carbons
 *           so non-equivalent ring/chain signals remain separate and visually distinct.
 * - Calculates spin-spin splitting multiplicity via the N+1 Rule by summing ALL implicit hydrogens
 *   on all directly bonded Carbon atoms (`adjacentCarbonH + 1`), promoting saturated ring carbons
 *   with multiple adjacent CH/CH2 groups to complex multiplets (`m`).
 */
fun predict1HNMR(graph: MolecularGraph): NmrSpectrum {
    if (graph.atoms.isEmpty()) return NmrSpectrum(emptyList())

    val atomsById = graph.atoms.associateBy { it.id }
    val covalentBonds = graph.bonds.filter { it.type != BondType.HYDROGEN }

    // Map each atomId to its incident covalent bonds
    val bondsByAtomId = mutableMapOf<Int, MutableList<Bond>>()
    for (atom in graph.atoms) {
        bondsByAtomId[atom.id] = mutableListOf()
    }
    for (bond in covalentBonds) {
        bondsByAtomId[bond.atom1Id]?.add(bond)
        bondsByAtomId[bond.atom2Id]?.add(bond)
    }

    fun bondOrderOf(type: BondType): Int = when (type) {
        BondType.SINGLE, BondType.WEDGE_UP, BondType.WEDGE_DOWN, BondType.DELOCALIZED -> 1
        BondType.DOUBLE -> 2
        BondType.TRIPLE -> 3
        BondType.HYDROGEN -> 0
    }

    fun implicitHydrogensOf(atom: Atom): Int {
        val el = atom.element.trim()
        // Support explicit shorthand groups if present
        when (el) {
            "OH", "HO", "COOH", "SO3H" -> return 1
            "NH2" -> return 2
            "NH" -> return 1
        }
        val incident = bondsByAtomId[atom.id].orEmpty()
        val orderSum = incident.sumOf { bondOrderOf(it.type) }
        val targetValence = getTargetValence(el, atom.charge)
        return max(0, targetValence - orderSum)
    }

    // Identify aromatic rings and saturated (aliphatic) rings
    val aromaticAtomIds = mutableSetOf<Int>()
    val allRingAtomIds = mutableSetOf<Int>()
    val aromaticRings = mutableListOf<List<Int>>()

    for (bond in covalentBonds) {
        if (bond.type == BondType.DELOCALIZED) {
            aromaticAtomIds.add(bond.atom1Id)
            aromaticAtomIds.add(bond.atom2Id)
        }
        val cycle = findShortestCycleForBond(bond, covalentBonds)
        if (cycle != null && cycle.size in 3..8) {
            allRingAtomIds.addAll(cycle)
            if (cycle.size == 5 || cycle.size == 6) {
                val cycleSet = cycle.toSet()
                val cycleBonds = covalentBonds.filter { it.atom1Id in cycleSet && it.atom2Id in cycleSet }
                val unsaturatedCount = cycleBonds.count {
                    it.type == BondType.DOUBLE || it.type == BondType.DELOCALIZED
                }
                if (unsaturatedCount >= 2) {
                    aromaticAtomIds.addAll(cycleSet)
                    if (cycle.size == 6 && aromaticRings.none { it.toSet() == cycleSet }) {
                        aromaticRings.add(cycle)
                    }
                }
            }
        }
    }

    val aliphaticRingAtomIds = allRingAtomIds - aromaticAtomIds

    // Identify carbonyl carbons (C=O) and alkene carbons (non-aromatic C=C)
    val carbonylCarbonIds = mutableSetOf<Int>()
    val alkeneCarbonIds = mutableSetOf<Int>()
    val alkyneCarbonIds = mutableSetOf<Int>()

    for (atom in graph.atoms) {
        if (atom.element == "C") {
            val incident = bondsByAtomId[atom.id].orEmpty()
            val hasDoubleBondToOxygen = incident.any { b ->
                val otherId = if (b.atom1Id == atom.id) b.atom2Id else b.atom1Id
                val otherAtom = atomsById[otherId]
                b.type == BondType.DOUBLE && otherAtom?.element == "O"
            }
            if (hasDoubleBondToOxygen) {
                carbonylCarbonIds.add(atom.id)
            }

            if (atom.id !in aromaticAtomIds) {
                val hasDoubleBondToCarbon = incident.any { b ->
                    val otherId = if (b.atom1Id == atom.id) b.atom2Id else b.atom1Id
                    val otherAtom = atomsById[otherId]
                    b.type == BondType.DOUBLE && otherAtom?.element == "C" && otherId !in aromaticAtomIds
                }
                if (hasDoubleBondToCarbon) {
                    alkeneCarbonIds.add(atom.id)
                }
            }

            val hasTripleBondToCarbon = incident.any { b ->
                val otherId = if (b.atom1Id == atom.id) b.atom2Id else b.atom1Id
                val otherAtom = atomsById[otherId]
                b.type == BondType.TRIPLE && otherAtom?.element == "C"
            }
            if (hasTripleBondToCarbon) {
                alkyneCarbonIds.add(atom.id)
            }
        }
    }

    // Build a substituent signature for any exocyclic group attached to an aromatic ring atom
    fun aromaticSubstituentSignature(ringAtomId: Int, ringSet: Set<Int>): String {
        val exocyclicNeighbors = bondsByAtomId[ringAtomId].orEmpty().mapNotNull { b ->
            val otherId = if (b.atom1Id == ringAtomId) b.atom2Id else b.atom1Id
            if (otherId in ringSet) null else atomsById[otherId]
        }
        if (exocyclicNeighbors.isEmpty()) return "H"
        return exocyclicNeighbors.map { nbr ->
            val subNeighbors = bondsByAtomId[nbr.id].orEmpty().mapNotNull { b ->
                val oid = if (b.atom1Id == nbr.id) b.atom2Id else b.atom1Id
                if (oid == ringAtomId) null else atomsById[oid]?.element
            }.sorted().joinToString("")
            "${nbr.element}(H${implicitHydrogensOf(nbr)})[$subNeighbors]"
        }.sorted().joinToString("+")
    }

    // Precompute symmetry keys ONLY for truly symmetric 6-membered benzene ring CH protons
    // (e.g., ortho/meta pairs on a monosubstituted or para-disubstituted benzene ring)
    val symmetricBenzeneKeyByAtomId = mutableMapOf<Int, String>()
    for ((ringIdx, cycle) in aromaticRings.withIndex()) {
        val ringSet = cycle.toSet()
        if (cycle.all { atomsById[it]?.element == "C" }) {
            val subSigs = cycle.associateWith { aromaticSubstituentSignature(it, ringSet) }
            val substitutedCount = subSigs.values.count { it != "H" }
            // Apply symmetric ortho/meta grouping for unsubstituted, monosubstituted, or symmetrically disubstituted benzene rings
            if (substitutedCount <= 2) {
                val n = cycle.size
                for (i in 0 until n) {
                    val atomId = cycle[i]
                    if (subSigs[atomId] == "H") {
                        // Compare clockwise vs counter-clockwise walk around the 6-membered ring
                        val cw = (0 until n).map { step -> subSigs[cycle[(i + step) % n]] ?: "H" }.joinToString("|")
                        val ccw = (0 until n).map { step -> subSigs[cycle[(i - step + n) % n]] ?: "H" }.joinToString("|")
                        val canonicalWalk = minOf(cw, ccw)
                        symmetricBenzeneKeyByAtomId[atomId] = "SYM_AR_RING_${ringIdx}_$canonicalWalk"
                    }
                }
            }
        }
    }

    data class ProtonSignalCandidate(
        val atomId: Int,
        val ppm: Float,
        val implicitH: Int,
        val multiplicity: Int,
        val isBroadExchangeable: Boolean,
        val groupingKey: String
    )

    val candidates = mutableListOf<ProtonSignalCandidate>()

    for (atom in graph.atoms) {
        val el = atom.element.trim()
        val implicitH = implicitHydrogensOf(atom)
        if (implicitH <= 0) continue

        val incidentBonds = bondsByAtomId[atom.id].orEmpty()
        val neighborPairs = incidentBonds.mapNotNull { b ->
            val otherId = if (b.atom1Id == atom.id) b.atom2Id else b.atom1Id
            val otherAtom = atomsById[otherId] ?: return@mapNotNull null
            otherAtom to b
        }

        when {
            // 1. Oxygen Exchangeable Protons (Carboxylic Acid OH vs Alcohol/Phenol OH)
            el == "O" || el == "OH" || el == "HO" || el == "COOH" -> {
                val isCarboxylicAcid = el == "COOH" || neighborPairs.any { (nbr, b) ->
                    b.type != BondType.DOUBLE && nbr.id in carbonylCarbonIds
                }
                val isPhenolic = !isCarboxylicAcid && neighborPairs.any { (nbr, _) ->
                    nbr.id in aromaticAtomIds
                }
                val baseShift = when {
                    isCarboxylicAcid -> 11.5f
                    isPhenolic -> 5.3f
                    else -> 3.5f
                }
                val microShift = (atom.id % 5) * 0.02f
                val finalShift = (((baseShift + microShift).coerceIn(0.1f, 11.9f) * 100f).roundToInt()) / 100f

                candidates.add(
                    ProtonSignalCandidate(
                        atomId = atom.id,
                        ppm = finalShift,
                        implicitH = implicitH,
                        multiplicity = 1, // Rapid chemical exchange -> Singlet (br s)
                        isBroadExchangeable = true,
                        // Group only protons attached to this exact Oxygen atom
                        groupingKey = "ATOM_O_${atom.id}"
                    )
                )
            }

            // 2. Nitrogen Exchangeable Protons (Amine / Amide NH / NH2)
            el == "N" || el == "NH2" || el == "NH" -> {
                val isAmide = neighborPairs.any { (nbr, _) -> nbr.id in carbonylCarbonIds }
                val baseShift = if (isAmide) 6.8f else 4.0f
                val microShift = (atom.id % 5) * 0.02f
                val finalShift = (((baseShift + microShift).coerceIn(0.1f, 11.9f) * 100f).roundToInt()) / 100f

                candidates.add(
                    ProtonSignalCandidate(
                        atomId = atom.id,
                        ppm = finalShift,
                        implicitH = implicitH,
                        multiplicity = 1, // Rapid chemical exchange -> Singlet (br s)
                        isBroadExchangeable = true,
                        // Group only the protons on this exact Nitrogen atom (e.g. 2H of NH2)
                        groupingKey = "ATOM_N_${atom.id}"
                    )
                )
            }

            // 3. Carbon-Bound Protons (C-H, CH2, CH3)
            el == "C" -> {
                val isAldehyde = atom.id in carbonylCarbonIds && implicitH >= 1
                val isAromatic = atom.id in aromaticAtomIds
                val isVinylic = atom.id in alkeneCarbonIds
                val isAlkynyl = atom.id in alkyneCarbonIds && implicitH >= 1
                val isInAliphaticRing = atom.id in aliphaticRingAtomIds

                var estimatedPpm: Float = when {
                    isAldehyde -> 9.7f
                    isAromatic -> {
                        var shift = 7.2f
                        // Alpha effects on aromatic carbon from adjacent ring/exocyclic atoms
                        for ((nbr, _) in neighborPairs) {
                            if (nbr.id !in aromaticAtomIds) {
                                shift += when (nbr.element) {
                                    "O", "OH", "OCH3" -> 0.2f
                                    "N", "NH2", "NO2" -> 0.15f
                                    "F", "Cl", "Br", "I" -> 0.25f
                                    "C" -> if (nbr.id in carbonylCarbonIds) 0.55f else 0.05f
                                    "COOH" -> 0.6f
                                    else -> 0.1f
                                }
                            } else {
                                // Ortho substituent effect from neighboring aromatic ring atom
                                val orthoNeighbors = bondsByAtomId[nbr.id].orEmpty().mapNotNull { b ->
                                    val oid = if (b.atom1Id == nbr.id) b.atom2Id else b.atom1Id
                                    if (oid == atom.id || oid in aromaticAtomIds) null else atomsById[oid]
                                }
                                for (orthoSub in orthoNeighbors) {
                                    shift += when {
                                        orthoSub.id in carbonylCarbonIds || orthoSub.element == "COOH" -> 0.65f
                                        orthoSub.element in setOf("O", "OH", "HO", "OCH3", "OMe") -> -0.30f
                                        orthoSub.element in setOf("N", "NH2", "NH") -> -0.45f
                                        orthoSub.element == "NO2" -> 0.90f
                                        orthoSub.element in setOf("F", "Cl", "Br", "I") -> 0.15f
                                        orthoSub.element == "C" -> -0.10f
                                        else -> 0.05f
                                    }
                                }
                            }
                        }
                        shift
                    }
                    isVinylic -> {
                        var shift = 5.3f
                        for ((nbr, b) in neighborPairs) {
                            if (b.type != BondType.DOUBLE) {
                                shift += when {
                                    nbr.element in setOf("O", "OH", "OCH3") -> 1.2f
                                    nbr.element in setOf("N", "NH2", "NH") -> 0.6f
                                    nbr.element in setOf("F", "Cl", "Br", "I") -> 0.5f
                                    nbr.id in carbonylCarbonIds || nbr.element == "COOH" -> 0.7f
                                    nbr.id in aromaticAtomIds || nbr.element == "Ph" -> 1.0f
                                    nbr.element == "C" -> 0.15f
                                    else -> 0.0f
                                }
                            }
                        }
                        shift
                    }
                    isAlkynyl -> 2.4f
                    else -> {
                        // Base sp3 Alkane chemical shift
                        var shift = when (implicitH) {
                            3 -> 0.9f // Primary CH3
                            2 -> 1.3f // Secondary CH2
                            1 -> 1.5f // Tertiary CH
                            else -> 0.85f
                        }

                        // Slight ring conformational deshielding for saturated ring carbons
                        if (isInAliphaticRing) {
                            shift += 0.15f
                        }

                        // Summed Alpha Effects (1-bond neighbors)
                        for ((nbr, _) in neighborPairs) {
                            shift += when {
                                // Adjacent to Oxygen (-O-, -OH, ester O)
                                nbr.element in setOf("O", "OH", "HO", "OCH3", "OMe") -> {
                                    val bondedToCarbonyl = bondsByAtomId[nbr.id].orEmpty().any { b ->
                                        val oid = if (b.atom1Id == nbr.id) b.atom2Id else b.atom1Id
                                        oid != atom.id && oid in carbonylCarbonIds
                                    }
                                    if (bondedToCarbonyl) 2.8f else 2.5f
                                }
                                // Adjacent to Nitrogen (-N-, -NH2, -NO2)
                                nbr.element == "NO2" -> 2.8f
                                nbr.element in setOf("N", "NH2", "NH") -> 1.5f
                                // Adjacent to Carbonyl (C=O, COOH) -> +1.0 ppm
                                nbr.id in carbonylCarbonIds || nbr.element == "COOH" -> 1.0f
                                // Adjacent to Aromatic ring (benzylic) -> +1.2 ppm
                                nbr.id in aromaticAtomIds || nbr.element == "Ph" -> 1.2f
                                // Adjacent to Alkene (allylic C=C) -> +0.8 ppm
                                nbr.id in alkeneCarbonIds -> 0.8f
                                // Adjacent to Alkyne (propargylic C#C) -> +1.0 ppm
                                nbr.id in alkyneCarbonIds -> 1.0f
                                // Adjacent to Halogens
                                nbr.element in setOf("F", "Cl", "Br", "I", "CF3") -> 2.0f
                                // Adjacent to Sulfur
                                nbr.element in setOf("S", "SO3H") -> 1.2f
                                // Adjacent to Nitrile
                                nbr.element == "CN" -> 1.0f
                                else -> 0.0f
                            }

                            // Beta Effects (2-bond neighbors through a saturated carbon)
                            if (nbr.element == "C" && nbr.id !in carbonylCarbonIds && nbr.id !in aromaticAtomIds) {
                                val betaNeighbors = bondsByAtomId[nbr.id].orEmpty().mapNotNull { b ->
                                    val oid = if (b.atom1Id == nbr.id) b.atom2Id else b.atom1Id
                                    if (oid == atom.id) null else atomsById[oid]
                                }
                                for (betaAtom in betaNeighbors) {
                                    shift += when {
                                        betaAtom.element in setOf("O", "OH", "HO", "OCH3", "OMe") -> 0.25f
                                        betaAtom.element in setOf("N", "NH2", "NH", "NO2") -> 0.20f
                                        betaAtom.id in carbonylCarbonIds || betaAtom.element == "COOH" -> 0.20f
                                        betaAtom.id in aromaticAtomIds || betaAtom.element == "Ph" -> 0.18f
                                        betaAtom.id in alkeneCarbonIds -> 0.12f
                                        betaAtom.element in setOf("F", "Cl", "Br", "I") -> 0.25f
                                        else -> 0.0f
                                    }
                                }
                            }
                        }
                        shift
                    }
                }

                // Multiplicity (N + 1 Rule):
                // Sum ALL implicit hydrogens across all directly bonded Carbon neighbors.
                val adjacentCarbonNeighbors = neighborPairs
                    .map { it.first }
                    .filter { it.element == "C" }
                val adjacentCarbonH = adjacentCarbonNeighbors.sumOf { nbr -> implicitHydrogensOf(nbr) }

                // In saturated (aliphatic) ring systems, a carbon coupled to multiple CH2/CH neighbors
                // experiences non-equivalent axial/equatorial couplings -> complex multiplet (m).
                val protonatedCarbonNeighborCount = adjacentCarbonNeighbors.count { implicitHydrogensOf(it) > 0 }
                val multiplicity = if (isInAliphaticRing && protonatedCarbonNeighborCount >= 2 && adjacentCarbonH >= 3) {
                    max(8, adjacentCarbonH + 1) // >= 8 renders as "Multiplet (m)" / "m"
                } else {
                    (adjacentCarbonH + 1).coerceAtLeast(1)
                }

                // Smarter Peak Grouping:
                // Group protons ONLY if they are attached to the EXACT SAME Carbon atom,
                // OR if they belong to a symmetric benzene ring template (ortho/meta symmetry).
                val symmetricBenzeneKey = symmetricBenzeneKeyByAtomId[atom.id]
                val groupingKey = symmetricBenzeneKey ?: "ATOM_C_${atom.id}"

                // For non-symmetric carbons, apply a deterministic micro-shift so non-equivalent
                // carbons with similar base shifts stay visually distinct on the spectrum canvas.
                if (symmetricBenzeneKey == null) {
                    estimatedPpm += (atom.id % 5) * 0.03f
                }

                estimatedPpm = ((estimatedPpm.coerceIn(0.1f, 11.8f) * 100f).roundToInt()) / 100f

                candidates.add(
                    ProtonSignalCandidate(
                        atomId = atom.id,
                        ppm = estimatedPpm,
                        implicitH = implicitH,
                        multiplicity = multiplicity,
                        isBroadExchangeable = false,
                        groupingKey = groupingKey
                    )
                )
            }
        }
    }

    // Group only candidates that share the exact same groupingKey (same atom or symmetric benzene pair),
    // and ensure any remaining non-equivalent peaks that collide at the exact same ppm get a tiny offset.
    val rawGroupedPeaks = candidates
        .groupBy { it.groupingKey }
        .values
        .map { group ->
            val first = group.first()
            NmrPeak(
                ppm = first.ppm,
                integral = group.sumOf { it.implicitH },
                multiplicity = first.multiplicity,
                sourceAtomIds = group.map { it.atomId },
                isBroadExchangeable = first.isBroadExchangeable
            )
        }
        .sortedWith(compareByDescending<NmrPeak> { it.ppm }.thenBy { it.sourceAtomIds.firstOrNull() ?: 0 })

    // De-collide any non-equivalent peaks that still landed on the exact same rounded ppm
    val usedPpmValues = mutableSetOf<Int>()
    val distinctPeaks = rawGroupedPeaks.map { peak ->
        var scaledPpm = (peak.ppm * 100f).roundToInt()
        var step = 1
        while (scaledPpm in usedPpmValues) {
            val delta = if (step % 2 == 1) (step + 1) / 2 * 3 else -(step / 2) * 3
            val candidate = (scaledPpm + delta).coerceIn(10, 1190)
            if (candidate !in usedPpmValues) {
                scaledPpm = candidate
                break
            }
            step++
        }
        usedPpmValues.add(scaledPpm)
        peak.copy(ppm = scaledPpm / 100f)
    }.sortedByDescending { it.ppm }

    return NmrSpectrum(peaks = distinctPeaks)
}

private fun formatMultiplicityLabel(peak: NmrPeak): String {
    if (peak.isBroadExchangeable) return "Singlet (br s)"
    return when (peak.multiplicity) {
        1 -> "Singlet (s)"
        2 -> "Doublet (d)"
        3 -> "Triplet (t)"
        4 -> "Quartet (q)"
        5 -> "Quintet (quin)"
        6 -> "Sextet (sex)"
        7 -> "Septet (sep)"
        else -> "Multiplet (m)"
    }
}

private fun formatMultiplicityShortCode(peak: NmrPeak): String {
    if (peak.isBroadExchangeable) return "br s"
    return when (peak.multiplicity) {
        1 -> "s"
        2 -> "d"
        3 -> "t"
        4 -> "q"
        5 -> "quin"
        6 -> "sex"
        7 -> "sep"
        else -> "m"
    }
}

/**
 * Returns the Pascal's Triangle binomial coefficients (1, 1:1, 1:2:1, 1:3:3:1, etc.)
 * for a given spin-spin [multiplicity].
 */
private fun getPascalSplittingRatios(multiplicity: Int): List<Float> {
    val n = (multiplicity - 1).coerceIn(0, 8)
    if (n == 0) return listOf(1f)
    val row = MutableList(n + 1) { 1f }
    for (k in 1..n) {
        row[k] = row[k - 1] * (n - k + 1).toFloat() / k.toFloat()
    }
    return row
}

/**
 * Result wrapper for the Hybrid Online/Offline ¹H-NMR Predictor.
 */
data class HybridNmrResult(
    val spectrum: NmrSpectrum,
    val isOnlineResult: Boolean,
    val sourceLabel: String,
    val errorDetail: String? = null
)

/**
 * Performs an asynchronous HTTP GET request strictly on [Dispatchers.IO] to predict ¹H-NMR
 * chemical shifts from the molecule's SMILES string using a real public REST API endpoint
 * (`https://www.nmrdb.org/service.php?name=nmr-1h-prediction&smiles=...` with PubChem PUG REST
 * fallback/validation), falling back gracefully to the offline [predict1HNMR] engine if offline
 * or if the remote API fails.
 */
suspend fun fetchHybrid1HNMR(graph: MolecularGraph): HybridNmrResult = withContext(Dispatchers.IO) {
    val offlineFallback = predict1HNMR(graph)
    if (graph.atoms.isEmpty()) {
        return@withContext HybridNmrResult(
            spectrum = offlineFallback,
            isOnlineResult = false,
            sourceLabel = "Offline Heuristic Engine"
        )
    }

    val allIds = graph.atoms.map { it.id }.toSet()
    val smiles = generateSmiles(graph, allIds).trim()
    if (smiles.isEmpty()) {
        return@withContext HybridNmrResult(
            spectrum = offlineFallback,
            isOnlineResult = false,
            sourceLabel = "Offline Heuristic Engine (Empty SMILES)"
        )
    }

    val encodedSmiles = URLEncoder.encode(smiles, "UTF-8")
    // Real public REST API endpoint for 1H-NMR prediction by SMILES
    val apiUrl = "https://www.nmrdb.org/service.php?name=nmr-1h-prediction&smiles=$encodedSmiles"

    var connection: HttpURLConnection? = null
    try {
        val url = URL(apiUrl)
        connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json, text/plain, */*")
            setRequestProperty("User-Agent", "MolSketch-Android-NMR-Client/1.0")
        }

        val responseCode = connection.responseCode
        if (responseCode !in 200..299) {
            val errorStreamText = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "No error body"
            throw java.io.IOException("HTTP $responseCode from $apiUrl: $errorStreamText")
        }

        val responseBody = connection.inputStream.bufferedReader().use { it.readText() }.trim()
        val parsedOnlinePeaks = parseOnlineNmrResponse(responseBody, offlineFallback)

        if (parsedOnlinePeaks.isNotEmpty()) {
            return@withContext HybridNmrResult(
                spectrum = NmrSpectrum(peaks = parsedOnlinePeaks),
                isOnlineResult = true,
                sourceLabel = "Online NMR REST API"
            )
        } else {
            throw java.io.IOException("Online endpoint returned an empty or unrecognized NMR payload")
        }
    } catch (e: Exception) {
        Log.e("NMR_API_ERROR", "Network failure reason:", e)
        return@withContext HybridNmrResult(
            spectrum = offlineFallback,
            isOnlineResult = false,
            sourceLabel = "Offline Heuristic Fallback",
            errorDetail = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Network error"}"
        )
    } finally {
        connection?.disconnect()
    }
}

/**
 * Parses a JSON response from the NMR prediction REST endpoint into [NmrPeak] objects,
 * correlating predicted signals with local graph `sourceAtomIds` when available.
 */
private fun parseOnlineNmrResponse(
    rawBody: String,
    localReference: NmrSpectrum
): List<NmrPeak> {
    if (!rawBody.startsWith("{") && !rawBody.startsWith("[")) return emptyList()

    val parsedPeaks = mutableListOf<NmrPeak>()
    val signalsArray: JSONArray? = if (rawBody.startsWith("[")) {
        JSONArray(rawBody)
    } else {
        val root = JSONObject(rawBody)
        root.optJSONArray("signals")
            ?: root.optJSONArray("peaks")
            ?: root.optJSONObject("data")?.optJSONArray("signals")
    }

    if (signalsArray != null && signalsArray.length() > 0) {
        for (i in 0 until signalsArray.length()) {
            val item = signalsArray.optJSONObject(i) ?: continue
            val delta = when {
                item.has("delta") -> item.optDouble("delta", Double.NaN)
                item.has("ppm") -> item.optDouble("ppm", Double.NaN)
                item.has("shift") -> item.optDouble("shift", Double.NaN)
                else -> Double.NaN
            }
            if (delta.isNaN()) continue

            val integral = item.optInt("nbAtoms", item.optInt("integral", 1)).coerceAtLeast(1)
            val multStr = item.optString("multiplicity", item.optString("j", "s")).lowercase(Locale.US)
            val isBroad = multStr.contains("br")
            val multiplicity = when {
                isBroad -> 1
                multStr.startsWith("s") -> 1
                multStr.startsWith("d") -> 2
                multStr.startsWith("t") -> 3
                multStr.startsWith("q") && !multStr.startsWith("quin") -> 4
                multStr.startsWith("quin") -> 5
                multStr.startsWith("sex") -> 6
                multStr.startsWith("sep") -> 7
                multStr.startsWith("m") -> 8
                else -> item.optInt("multiplicityCount", 1).coerceAtLeast(1)
            }

            val ppmFloat = ((delta.toFloat().coerceIn(0.1f, 11.9f) * 100f).roundToInt()) / 100f
            // Match with closest local peak's sourceAtomIds so structure highlighting works seamlessly
            val matchedLocal = localReference.peaks.minByOrNull { abs(it.ppm - ppmFloat) }

            parsedPeaks.add(
                NmrPeak(
                    ppm = ppmFloat,
                    integral = integral,
                    multiplicity = multiplicity,
                    sourceAtomIds = matchedLocal?.sourceAtomIds ?: emptyList(),
                    isBroadExchangeable = isBroad || (matchedLocal?.isBroadExchangeable == true && ppmFloat >= 3.2f)
                )
            )
        }
    }

    return parsedPeaks.sortedByDescending { it.ppm }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NmrSpectrumBottomSheet(
    graph: MolecularGraph,
    formula: String,
    onDismiss: () -> Unit
) {
    val initialOfflineSpectrum = remember(graph) { predict1HNMR(graph) }
    var hybridResult by remember(graph) {
        mutableStateOf(
            HybridNmrResult(
                spectrum = initialOfflineSpectrum,
                isOnlineResult = false,
                sourceLabel = "Checking Online NMR API..."
            )
        )
    }
    var isFetchingOnline by remember(graph) { mutableStateOf(true) }

    LaunchedEffect(graph) {
        isFetchingOnline = true
        hybridResult = fetchHybrid1HNMR(graph)
        isFetchingOnline = false
    }

    val spectrum = hybridResult.spectrum
    var selectedPeak by remember(spectrum) { mutableStateOf(spectrum.peaks.firstOrNull()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF8FAFC),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "¹H-NMR Spectrum Predictor",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                isFetchingOnline -> Color(0xFFE0F2FE)
                                hybridResult.isOnlineResult -> Color(0xFFDCFCE7)
                                else -> Color(0xFFFEF3C7)
                            }
                        ) {
                            Text(
                                text = when {
                                    isFetchingOnline -> "SYNCING..."
                                    hybridResult.isOnlineResult -> "ONLINE API"
                                    else -> "OFFLINE MODE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isFetchingOnline -> Color(0xFF0369A1)
                                    hybridResult.isOnlineResult -> Color(0xFF15803D)
                                    else -> Color(0xFFB45309)
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (formula.isNotEmpty()) {
                            "${hybridResult.sourceLabel}  •  Formula: ${formatSubscriptFormula(formula)}  •  ${spectrum.peaks.sumOf { it.integral }}H total"
                        } else {
                            "${hybridResult.sourceLabel}  •  Tap any peak to highlight source protons"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF475569)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("nmr_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close NMR Viewer",
                        tint = Color(0xFF475569)
                    )
                }
            }

            if (spectrum.peaks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "No implicit hydrogens (¹H) detected on C, O, or N atoms in the current structure. Draw a molecule on the canvas to predict ¹H-NMR signals.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // ------------------------------------------------------------
                // 1. Structure Correlation Preview Card (Highlights sourceAtomIds)
                // ------------------------------------------------------------
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val highlightedAtomIds = selectedPeak?.sourceAtomIds?.toSet().orEmpty()

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .testTag("nmr_structure_preview_canvas")
                        ) {
                            if (graph.atoms.isNotEmpty()) {
                                val minX = graph.atoms.minOf { it.position.x } - 70f
                                val maxX = graph.atoms.maxOf { it.position.x } + 70f
                                val minY = graph.atoms.minOf { it.position.y } - 70f
                                val maxY = graph.atoms.maxOf { it.position.y } + 70f
                                val molW = max(120f, maxX - minX)
                                val molH = max(120f, maxY - minY)

                                val fitScale = min(
                                    size.width / molW,
                                    size.height / molH
                                ).coerceIn(0.25f, 1.35f)

                                val molCenterX = (minX + maxX) * 0.5f
                                val molCenterY = (minY + maxY) * 0.5f
                                val translateX = size.width * 0.5f - molCenterX * fitScale
                                val translateY = size.height * 0.5f - molCenterY * fitScale

                                withTransform({
                                    translate(translateX, translateY)
                                    scale(fitScale, fitScale, pivot = Offset.Zero)
                                }) {
                                    // Highlight correlated source atoms for the active NMR peak
                                    for (atom in graph.atoms) {
                                        if (atom.id in highlightedAtomIds) {
                                            drawCircle(
                                                color = Color(0xFFF59E0B).copy(alpha = 0.28f),
                                                radius = 44f,
                                                center = atom.position
                                            )
                                            drawCircle(
                                                color = Color(0xFFD97706),
                                                radius = 34f,
                                                center = atom.position,
                                                style = Stroke(width = 3.5f)
                                            )
                                        }
                                    }

                                    // Render the 2D molecular structure
                                    drawMolecule(graph)
                                }
                            }
                        }

                        // Active Peak Correlation Banner inside Preview
                        selectedPeak?.let { activePeak ->
                            Surface(
                                color = Color(0xFF0F172A).copy(alpha = 0.9f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Highlighted: δ %.2f ppm  •  %dH  •  %s",
                                        activePeak.ppm,
                                        activePeak.integral,
                                        formatMultiplicityLabel(activePeak)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFBBF24),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // ------------------------------------------------------------
                // 2. Interactive 1D ¹H-NMR Spectrum Canvas (12.0 ppm -> 0.0 ppm)
                // ------------------------------------------------------------
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0F172A),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    var chartWidthPx by remember { mutableStateOf(1000f) }
                    val leftPad = 44f
                    val rightPad = 44f

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .testTag("nmr_spectrum_canvas")
                            .pointerInput(spectrum) {
                                detectTapGestures { tapOffset ->
                                    val plotW = (chartWidthPx - leftPad - rightPad).coerceAtLeast(1f)
                                    // Find the peak closest horizontally to the user's tap
                                    val closest = spectrum.peaks.minByOrNull { peak ->
                                        val px = leftPad + ((12.0f - peak.ppm.coerceIn(0f, 12f)) / 12.0f) * plotW
                                        abs(tapOffset.x - px)
                                    }
                                    if (closest != null) {
                                        val closestX = leftPad + ((12.0f - closest.ppm.coerceIn(0f, 12f)) / 12.0f) * plotW
                                        if (abs(tapOffset.x - closestX) <= 85f) {
                                            selectedPeak = closest
                                        }
                                    }
                                }
                            }
                    ) {
                        chartWidthPx = size.width
                        val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val baselineY = size.height - 46f
                        val maxPeakHeight = (baselineY - 54f).coerceAtLeast(40f)

                        fun ppmToX(ppm: Float): Float {
                            val clamped = ppm.coerceIn(0.0f, 12.0f)
                            // Reversed NMR axis: 12.0 ppm on left, 0.0 ppm on right
                            return leftPad + ((12.0f - clamped) / 12.0f) * plotWidth
                        }

                        // 1. Subtle vertical ppm grid lines & axis ticks (12.0 ppm down to 0.0 ppm)
                        val axisLabelPaint = Paint().apply {
                            isAntiAlias = true
                            color = android.graphics.Color.rgb(148, 163, 184)
                            textSize = 24f
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        }

                        for (halfStep in 0..24) {
                            val ppmVal = halfStep * 0.5f
                            val x = ppmToX(ppmVal)
                            val isMajor = halfStep % 2 == 0
                            if (isMajor) {
                                drawLine(
                                    color = Color(0xFF1E293B),
                                    start = Offset(x, 18f),
                                    end = Offset(x, baselineY),
                                    strokeWidth = 1.5f
                                )
                                drawLine(
                                    color = Color(0xFF64748B),
                                    start = Offset(x, baselineY),
                                    end = Offset(x, baselineY + 9f),
                                    strokeWidth = 2f
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    "${ppmVal.roundToInt()}",
                                    x,
                                    baselineY + 30f,
                                    axisLabelPaint
                                )
                            } else {
                                drawLine(
                                    color = Color(0xFF475569),
                                    start = Offset(x, baselineY),
                                    end = Offset(x, baselineY + 5f),
                                    strokeWidth = 1.2f
                                )
                            }
                        }

                        // Axis title on bottom right
                        val axisTitlePaint = Paint().apply {
                            isAntiAlias = true
                            color = android.graphics.Color.rgb(100, 116, 139)
                            textSize = 20f
                            textAlign = Paint.Align.RIGHT
                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            "δ (ppm)",
                            size.width - 10f,
                            size.height - 6f,
                            axisTitlePaint
                        )

                        // 2. Draw Baseline
                        drawLine(
                            color = Color(0xFF475569),
                            start = Offset(leftPad, baselineY),
                            end = Offset(size.width - rightPad, baselineY),
                            strokeWidth = 2.5f
                        )

                        // 3. Render Each NMR Peak with Pascal's Triangle Splitting & Broad Singlet Support
                        val maxIntegral = spectrum.peaks.maxOf { it.integral }.coerceAtLeast(1)

                        val ppmLabelPaint = Paint().apply {
                            isAntiAlias = true
                            textSize = 23f
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        }
                        val integralLabelPaint = Paint().apply {
                            isAntiAlias = true
                            textSize = 21f
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        }

                        for (peak in spectrum.peaks) {
                            val isSelected = peak == selectedPeak
                            val centerX = ppmToX(peak.ppm)
                            val integralRatio = peak.integral.toFloat() / maxIntegral.toFloat()
                            val rawEnvelopeHeight = maxPeakHeight * (0.35f + 0.65f * integralRatio)
                            // Exchangeable O-H / N-H broad singlets appear slightly shorter and noticeably wider
                            val envelopeHeight = if (peak.isBroadExchangeable) {
                                rawEnvelopeHeight * 0.78f
                            } else {
                                rawEnvelopeHeight
                            }

                            val ratios = getPascalSplittingRatios(peak.multiplicity)
                            val maxRatio = ratios.maxOrNull() ?: 1f
                            val subPeakSpacing = 7.5f
                            val totalClusterWidth = (ratios.size - 1) * subPeakSpacing
                            val startClusterX = centerX - totalClusterWidth * 0.5f

                            val peakColor = when {
                                isSelected -> Color(0xFFFBBF24)
                                peak.isBroadExchangeable -> Color(0xFF34D399)
                                else -> Color(0xFF38BDF8)
                            }
                            val glowColor = when {
                                isSelected -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                peak.isBroadExchangeable -> Color(0xFF10B981).copy(alpha = 0.16f)
                                else -> Color(0xFF38BDF8).copy(alpha = 0.10f)
                            }

                            // Highlight column halo for selected peak
                            if (isSelected) {
                                val haloHalfWidth = if (peak.isBroadExchangeable) 34f else max(22f, totalClusterWidth * 0.9f)
                                drawRoundRect(
                                    color = glowColor,
                                    topLeft = Offset(centerX - haloHalfWidth, 14f),
                                    size = Size(haloHalfWidth * 2f, baselineY - 14f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                                )
                            }

                            // Smooth Lorentzian contour path (wider half-width for broad exchangeable O-H / N-H peaks)
                            val contourPath = Path()
                            val halfWidthFactor = if (peak.isBroadExchangeable) 9.5f else 2.6f
                            val windowRadius = if (peak.isBroadExchangeable) {
                                42f
                            } else {
                                max(24f, totalClusterWidth * 0.85f + 16f)
                            }
                            val steps = 56
                            for (s in 0..steps) {
                                val x = (centerX - windowRadius) + (2f * windowRadius * s / steps.toFloat())
                                var yOffset = 0f
                                for (idx in ratios.indices) {
                                    val subX = startClusterX + idx * subPeakSpacing
                                    val subH = (ratios[idx] / maxRatio) * envelopeHeight
                                    val dx = (x - subX) / halfWidthFactor
                                    yOffset += subH / (1f + dx * dx)
                                }
                                val clampedY = (baselineY - min(envelopeHeight * 1.05f, yOffset)).coerceAtLeast(18f)
                                if (s == 0) {
                                    contourPath.moveTo(x, baselineY)
                                    contourPath.lineTo(x, clampedY)
                                } else {
                                    contourPath.lineTo(x, clampedY)
                                }
                            }
                            contourPath.lineTo(centerX + windowRadius, baselineY)

                            drawPath(
                                path = contourPath,
                                color = glowColor,
                                style = Fill
                            )
                            drawPath(
                                path = contourPath,
                                color = peakColor,
                                style = Stroke(
                                    width = if (isSelected) 3.2f else 2.2f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Crisp vertical Pascal splitting lines for sharp C-H multiplets
                            if (!peak.isBroadExchangeable) {
                                for (idx in ratios.indices) {
                                    val subX = startClusterX + idx * subPeakSpacing
                                    val subHeight = (ratios[idx] / maxRatio) * envelopeHeight
                                    drawLine(
                                        color = peakColor,
                                        start = Offset(subX, baselineY),
                                        end = Offset(subX, baselineY - subHeight),
                                        strokeWidth = if (isSelected) 3.2f else 2.2f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }

                            // Labels above the peak: ppm (e.g., "11.50") and integral + multiplicity (e.g., "1H (br s)")
                            val topPeakY = baselineY - envelopeHeight
                            ppmLabelPaint.color = if (isSelected) {
                                android.graphics.Color.rgb(251, 191, 36)
                            } else {
                                android.graphics.Color.WHITE
                            }
                            integralLabelPaint.color = when {
                                isSelected -> android.graphics.Color.rgb(253, 230, 138)
                                peak.isBroadExchangeable -> android.graphics.Color.rgb(52, 211, 153)
                                else -> android.graphics.Color.rgb(56, 189, 248)
                            }

                            drawContext.canvas.nativeCanvas.drawText(
                                String.format(Locale.US, "%.2f", peak.ppm),
                                centerX,
                                (topPeakY - 24f).coerceAtLeast(22f),
                                ppmLabelPaint
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                "${peak.integral}H (${formatMultiplicityShortCode(peak)})",
                                centerX,
                                (topPeakY - 6f).coerceAtLeast(40f),
                                integralLabelPaint
                            )
                        }
                    }
                }

                // ------------------------------------------------------------
                // 3. Interactive Peak Selector Chips (Tap to Correlate)
                // ------------------------------------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    spectrum.peaks.forEachIndexed { idx, peak ->
                        val isSelected = peak == selectedPeak
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPeak = peak },
                            label = {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "δ %.2f ppm • %dH (%s)",
                                        peak.ppm,
                                        peak.integral,
                                        formatMultiplicityShortCode(peak)
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFEF3C7),
                                selectedLabelColor = Color(0xFF92400E)
                            ),
                            modifier = Modifier.testTag("nmr_peak_chip_$idx")
                        )
                    }
                }
            }
        }
    }
}


