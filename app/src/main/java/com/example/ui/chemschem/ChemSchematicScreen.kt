package com.example.ui.chemschem

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.ChemicalTool
import com.example.model.DrawnPath
import com.example.model.Sticker
import com.example.model.ToolCategory
import com.example.ui.calculators.structure.ChemicalEditorScreen
import com.example.util.BitmapUtils
import com.example.util.EraserUtils
import com.example.util.SchematicExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class ArrowType {
    REACTION_STRAIGHT,
    REACTION_EQUILIBRIUM,
    MECHANISM_CURVED
}

data class VectorArrow(
    var start: Offset,
    var end: Offset,
    val type: ArrowType,
    val id: String = UUID.randomUUID().toString()
)

fun ChemicalTool.toVectorArrowType(): ArrowType? = when (this) {
    ChemicalTool.ArrowRight -> ArrowType.REACTION_STRAIGHT
    ChemicalTool.Equilibrium -> ArrowType.REACTION_EQUILIBRIUM
    ChemicalTool.CurvedArrow -> ArrowType.MECHANISM_CURVED
    else -> null
}

private fun distancePointToSegment(pt: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val lenSq = ab.x * ab.x + ab.y * ab.y
    if (lenSq < 1e-4f) return (pt - a).getDistance()
    val t = (((pt.x - a.x) * ab.x + (pt.y - a.y) * ab.y) / lenSq).coerceIn(0f, 1f)
    val proj = Offset(a.x + t * ab.x, a.y + t * ab.y)
    return (pt - proj).getDistance()
}

fun hitTestVectorArrow(touch: Offset, arrow: VectorArrow, threshold: Float = 28f): Boolean {
    return when (arrow.type) {
        ArrowType.REACTION_STRAIGHT, ArrowType.REACTION_EQUILIBRIUM ->
            distancePointToSegment(touch, arrow.start, arrow.end) <= threshold
        ArrowType.MECHANISM_CURVED -> {
            val delta = arrow.end - arrow.start
            val dist = delta.getDistance()
            if (dist < 4f) return (touch - arrow.start).getDistance() <= threshold
            val mid = (arrow.start + arrow.end) * 0.5f
            val normal = Offset(-delta.y / dist, delta.x / dist)
            val control = mid + normal * (dist * 0.35f)
            var prev = arrow.start
            for (i in 1..16) {
                val t = i / 16f
                val oneMinusT = 1f - t
                val cur = Offset(
                    x = oneMinusT * oneMinusT * arrow.start.x + 2f * oneMinusT * t * control.x + t * t * arrow.end.x,
                    y = oneMinusT * oneMinusT * arrow.start.y + 2f * oneMinusT * t * control.y + t * t * arrow.end.y
                )
                if (distancePointToSegment(touch, prev, cur) <= threshold) return true
                prev = cur
            }
            false
        }
    }
}

fun DrawScope.drawVectorArrow(
    arrow: VectorArrow,
    isSelected: Boolean = false,
    isPreview: Boolean = false
) {
    val start = arrow.start
    val end = arrow.end
    val delta = end - start
    val distance = sqrt(delta.x * delta.x + delta.y * delta.y)
    if (distance < 6f) return

    val strokeColor = when {
        isSelected -> Color(0xFF2563EB)
        arrow.type == ArrowType.MECHANISM_CURVED -> Color(0xFF0F172A)
        else -> Color(0xFF0F172A)
    }
    val strokeWidthPx = 4f
    val headLength = 24f
    val headAngle = Math.toRadians(28.0).toFloat()

    when (arrow.type) {
        ArrowType.REACTION_STRAIGHT -> {
            val angle = atan2(delta.y, delta.x)
            val shaftEnd = Offset(
                x = end.x - cos(angle) * (headLength * 0.45f),
                y = end.y - sin(angle) * (headLength * 0.45f)
            )
            drawLine(
                color = strokeColor,
                start = start,
                end = shaftEnd,
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round
            )

            val wing1 = Offset(
                x = end.x - headLength * cos(angle - headAngle),
                y = end.y - headLength * sin(angle - headAngle)
            )
            val wing2 = Offset(
                x = end.x - headLength * cos(angle + headAngle),
                y = end.y - headLength * sin(angle + headAngle)
            )
            val headPath = Path().apply {
                moveTo(end.x, end.y)
                lineTo(wing1.x, wing1.y)
                lineTo(wing2.x, wing2.y)
                close()
            }
            drawPath(path = headPath, color = strokeColor, style = Fill)
            drawPath(
                path = headPath,
                color = strokeColor,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        ArrowType.REACTION_EQUILIBRIUM -> {
            val angle = atan2(delta.y, delta.x)
            val normal = Offset(-sin(angle), cos(angle))
            val gap = 6f
            val harpoonLen = 20f
            val harpoonAngle = Math.toRadians(30.0).toFloat()

            // Top harpoon (start -> end, barb on outer/top side)
            val topStart = start + normal * gap
            val topEnd = end + normal * gap
            drawLine(
                color = strokeColor,
                start = topStart,
                end = topEnd,
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            val topBarb = Offset(
                x = topEnd.x - harpoonLen * cos(angle - harpoonAngle),
                y = topEnd.y - harpoonLen * sin(angle - harpoonAngle)
            )
            val topHeadPath = Path().apply {
                moveTo(topEnd.x, topEnd.y)
                lineTo(topBarb.x, topBarb.y)
            }
            drawPath(
                path = topHeadPath,
                color = strokeColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Bottom harpoon (end -> start, barb on outer/bottom side)
            val bottomStart = start - normal * gap
            val bottomEnd = end - normal * gap
            drawLine(
                color = strokeColor,
                start = bottomEnd,
                end = bottomStart,
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            val reverseAngle = angle + PI.toFloat()
            val bottomBarb = Offset(
                x = bottomStart.x - harpoonLen * cos(reverseAngle - harpoonAngle),
                y = bottomStart.y - harpoonLen * sin(reverseAngle - harpoonAngle)
            )
            val bottomHeadPath = Path().apply {
                moveTo(bottomStart.x, bottomStart.y)
                lineTo(bottomBarb.x, bottomBarb.y)
            }
            drawPath(
                path = bottomHeadPath,
                color = strokeColor,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        ArrowType.MECHANISM_CURVED -> {
            val mid = (start + end) * 0.5f
            val normal = Offset(-delta.y / distance, delta.x / distance)
            val control = mid + normal * (distance * 0.35f)

            val curvePath = Path().apply {
                moveTo(start.x, start.y)
                quadraticBezierTo(control.x, control.y, end.x, end.y)
            }
            drawPath(
                path = curvePath,
                color = strokeColor,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // Tangent at t = 1 for quadratic Bezier is (end - control)
            val tangentAngle = atan2(end.y - control.y, end.x - control.x)
            val wing1 = Offset(
                x = end.x - headLength * cos(tangentAngle - headAngle),
                y = end.y - headLength * sin(tangentAngle - headAngle)
            )
            val wing2 = Offset(
                x = end.x - headLength * cos(tangentAngle + headAngle),
                y = end.y - headLength * sin(tangentAngle + headAngle)
            )
            val headPath = Path().apply {
                moveTo(end.x, end.y)
                lineTo(wing1.x, wing1.y)
                lineTo(wing2.x, wing2.y)
                close()
            }
            drawPath(path = headPath, color = strokeColor, style = Fill)
            drawPath(
                path = headPath,
                color = strokeColor,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    if (isSelected || isPreview) {
        val handleColor = Color(0xFF2563EB)
        drawCircle(color = Color.White, radius = 9f, center = start)
        drawCircle(color = handleColor, radius = 9f, center = start, style = Stroke(width = 2.5f))
        drawCircle(color = Color.White, radius = 9f, center = end)
        drawCircle(color = handleColor, radius = 9f, center = end, style = Stroke(width = 2.5f))
    }
}

data class ImportedMolecule(
    val bitmap: ImageBitmap,
    var offset: Offset,
    var scale: Float = 1f,
    var rotation: Float = 0f,
    val id: String = UUID.randomUUID().toString()
)

fun hitTestMolecule(touch: Offset, mol: ImportedMolecule): Boolean {
    val boundingBox = Rect(
        mol.offset,
        Size(mol.bitmap.width * mol.scale, mol.bitmap.height * mol.scale)
    )
    return boundingBox.contains(touch)
}

@Composable
fun LabSetupScreen(
    onBack: (() -> Unit)? = null
) {
    ChemSchematicScreen(onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChemSchematicScreen(
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    val canvasDimensionDp: Dp = 2000.dp
    val canvasDimensionPx: Float = with(density) { canvasDimensionDp.toPx() }

    var canvasScale by remember { mutableFloatStateOf(1f) }
    var canvasOffsetX by remember { mutableFloatStateOf(0f) }
    var canvasOffsetY by remember { mutableFloatStateOf(0f) }

    var viewportWidth by remember { mutableFloatStateOf(0f) }
    var viewportHeight by remember { mutableFloatStateOf(0f) }

    var hasCenteredInitialCanvas by remember { mutableStateOf(false) }
    LaunchedEffect(viewportWidth, viewportHeight) {
        if (!hasCenteredInitialCanvas && viewportWidth > 0f && viewportHeight > 0f) {
            canvasOffsetX = (viewportWidth - canvasDimensionPx) / 2f
            canvasOffsetY = (viewportHeight - canvasDimensionPx) / 2f
            hasCenteredInitialCanvas = true
        }
    }

    val stickers = remember { mutableStateListOf<Sticker>() }
    val importedMolecules = remember { mutableStateListOf<ImportedMolecule>() }
    var selectedMolecule by remember { mutableStateOf<ImportedMolecule?>(null) }
    val vectorArrows = remember { mutableStateListOf<VectorArrow>() }
    var activeArrowTool by remember { mutableStateOf<ArrowType?>(null) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var selectedVectorArrowId by remember { mutableStateOf<String?>(null) }
    var showChemicalEditor by remember { mutableStateOf(false) }

    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var showGrid by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf(ToolCategory.FLASKS) }
    var searchQuery by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    var isDrawingMode by remember { mutableStateOf(false) }
    var drawingColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    var drawingStrokeWidth by remember { mutableFloatStateOf(6f) }
    val drawnPaths = remember { mutableStateListOf<DrawnPath>() }
    var activeDrawingStroke by remember { mutableStateOf<DrawnPath?>(null) }

    var isEraserMode by remember { mutableStateOf(false) }
    var eraserTouchPosition by remember { mutableStateOf<Offset?>(null) }

    data class SchematicSnapshot(
        val stickers: List<Sticker>,
        val drawnPaths: List<DrawnPath>,
        val molecules: List<ImportedMolecule> = emptyList(),
        val arrows: List<VectorArrow> = emptyList()
    )

    val history = remember {
        mutableStateListOf(SchematicSnapshot(emptyList(), emptyList(), emptyList(), emptyList()))
    }
    var historyIndex by remember { mutableIntStateOf(0) }
    val canUndo = historyIndex > 0
    val canRedo = historyIndex < history.lastIndex

    fun deepCopyStickers(list: List<Sticker>): List<Sticker> = list.map { it.copy() }
    fun deepCopyPaths(list: List<DrawnPath>): List<DrawnPath> = list.map { it.copy(points = it.points.toList()) }
    fun deepCopyMolecules(list: List<ImportedMolecule>): List<ImportedMolecule> = list.map { it.copy() }
    fun deepCopyArrows(list: List<VectorArrow>): List<VectorArrow> = list.map { it.copy() }

    val saveState: () -> Unit = {
        while (history.size > historyIndex + 1) {
            history.removeAt(history.lastIndex)
        }
        history.add(
            SchematicSnapshot(
                stickers = deepCopyStickers(stickers),
                drawnPaths = deepCopyPaths(drawnPaths),
                molecules = deepCopyMolecules(importedMolecules),
                arrows = deepCopyArrows(vectorArrows)
            )
        )
        historyIndex = history.lastIndex
    }

    val undo: () -> Unit = {
        if (historyIndex > 0) {
            historyIndex--
            val pastState = history[historyIndex]
            stickers.clear()
            stickers.addAll(deepCopyStickers(pastState.stickers))
            drawnPaths.clear()
            drawnPaths.addAll(deepCopyPaths(pastState.drawnPaths))
            importedMolecules.clear()
            importedMolecules.addAll(deepCopyMolecules(pastState.molecules))
            vectorArrows.clear()
            vectorArrows.addAll(deepCopyArrows(pastState.arrows))
            if (selectedStickerId != null && stickers.none { it.id == selectedStickerId }) {
                selectedStickerId = null
            }
            if (selectedVectorArrowId != null && vectorArrows.none { it.id == selectedVectorArrowId }) {
                selectedVectorArrowId = null
            }
            selectedMolecule = selectedMolecule?.let { sel ->
                importedMolecules.find { it.id == sel.id }
            }
        }
    }

    val redo: () -> Unit = {
        if (historyIndex < history.lastIndex) {
            historyIndex++
            val futureState = history[historyIndex]
            stickers.clear()
            stickers.addAll(deepCopyStickers(futureState.stickers))
            drawnPaths.clear()
            drawnPaths.addAll(deepCopyPaths(futureState.drawnPaths))
            importedMolecules.clear()
            importedMolecules.addAll(deepCopyMolecules(futureState.molecules))
            vectorArrows.clear()
            vectorArrows.addAll(deepCopyArrows(futureState.arrows))
            if (selectedStickerId != null && stickers.none { it.id == selectedStickerId }) {
                selectedStickerId = null
            }
            if (selectedVectorArrowId != null && vectorArrows.none { it.id == selectedVectorArrowId }) {
                selectedVectorArrowId = null
            }
            selectedMolecule = selectedMolecule?.let { sel ->
                importedMolecules.find { it.id == sel.id }
            }
        }
    }

    var editingTextSticker by remember { mutableStateOf<Sticker?>(null) }
    var isAddingNewFormula by remember { mutableStateOf(false) }

    val sendStickerBackward: (String) -> Unit = { id ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index > 0) {
            val item = stickers.removeAt(index)
            stickers.add(index - 1, item)
            saveState()
        }
    }

    val bringStickerForward: (String) -> Unit = { id ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index in 0 until stickers.lastIndex) {
            val item = stickers.removeAt(index)
            stickers.add(index + 1, item)
            saveState()
        }
    }

    val sendStickerToBack: (String) -> Unit = { id ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index > 0) {
            val item = stickers.removeAt(index)
            stickers.add(0, item)
            saveState()
        }
    }

    val bringStickerToFront: (String) -> Unit = { id ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index in 0 until stickers.lastIndex) {
            val item = stickers.removeAt(index)
            stickers.add(item)
            saveState()
        }
    }

    val duplicateSticker: (Sticker) -> Unit = { sticker ->
        val clone = sticker.copy(
            id = UUID.randomUUID().toString(),
            x = sticker.x + 40f,
            y = sticker.y + 40f
        )
        stickers.add(clone)
        selectedStickerId = clone.id
        saveState()
    }

    val deleteSticker: (String) -> Unit = { id ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index >= 0) {
            stickers.removeAt(index)
            if (selectedStickerId == id) {
                selectedStickerId = null
            }
            saveState()
        }
    }

    val updateStickerAlpha: (String, Float) -> Unit = { id, newAlpha ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index >= 0) {
            stickers[index] = stickers[index].copy(alpha = newAlpha.coerceIn(0.05f, 1f))
        }
    }

    val flipStickerHorizontal: (String) -> Unit = { id ->
        val index = stickers.indexOfFirst { it.id == id }
        if (index >= 0) {
            stickers[index] = stickers[index].copy(isFlippedHorizontally = !stickers[index].isFlippedHorizontally)
            saveState()
        }
    }

    val performSaveToGallery: () -> Unit = {
        selectedStickerId = null
        selectedMolecule = null
        selectedVectorArrowId = null
        if (stickers.isEmpty() && drawnPaths.isEmpty() && importedMolecules.isEmpty() && vectorArrows.isEmpty()) {
            Toast.makeText(context, "Canvas is empty. Add some tools or drawings first!", Toast.LENGTH_SHORT).show()
        } else {
            scope.launch {
                val currentStickers = stickers.toList()
                val currentDrawnPaths = drawnPaths.toList()
                val currentMolecules = importedMolecules.toList()
                val currentVectorArrows = vectorArrows.toList()
                val result = withContext(Dispatchers.IO) {
                    val bitmap = SchematicExporter.exportHighResSchematic(
                        stickers = currentStickers,
                        context = context,
                        drawnPaths = currentDrawnPaths,
                        importedMolecules = currentMolecules,
                        vectorArrows = currentVectorArrows
                    ) ?: return@withContext Result.failure(IllegalStateException("No items to export"))
                    SchematicExporter.saveBitmapToGallery(context, bitmap)
                }
                result.onSuccess { uri ->
                    val snackbarResult = snackbarHostState.showSnackbar(
                        message = "High-resolution schematic saved to Gallery (Pictures/ChemSchem)!",
                        actionLabel = "View",
                        duration = SnackbarDuration.Long
                    )
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                        SchematicExporter.openSavedImage(context, uri)
                    }
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        message = "Failed to save: ${err.localizedMessage ?: "Unknown error"}",
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            performSaveToGallery()
        } else {
            Toast.makeText(context, "Storage permission is required to save images", Toast.LENGTH_SHORT).show()
        }
    }

    val triggerSave = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            performSaveToGallery()
        } else {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                performSaveToGallery()
            } else {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    val addStickerAtCenter: (ChemicalTool, String) -> Unit = { tool, customText ->
        val screenCenterX = if (viewportWidth > 0f) viewportWidth / 2f else canvasDimensionPx / 2f
        val screenCenterY = if (viewportHeight > 0f) viewportHeight / 2f else canvasDimensionPx / 2f

        val spawnCanvasCenterX = (screenCenterX - canvasOffsetX) / canvasScale
        val spawnCanvasCenterY = (screenCenterY - canvasOffsetY) / canvasScale

        val baseSizeDp = 120.dp
        val (toolWidthDpFloat, toolHeightDpFloat) = BitmapUtils.getToolDimensionsDp(context, tool, baseSizeDp.value, customText)
        val initialWidthPx = with(density) { toolWidthDpFloat.dp.toPx() }
        val initialHeightPx = with(density) { toolHeightDpFloat.dp.toPx() }

        val spawnX = spawnCanvasCenterX - (initialWidthPx / 2f)
        val spawnY = spawnCanvasCenterY - (initialHeightPx / 2f)

        val newSticker = Sticker(
            id = UUID.randomUUID().toString(),
            tool = tool,
            x = spawnX,
            y = spawnY,
            customText = customText
        )
        isDrawingMode = false
        isEraserMode = false
        activeArrowTool = null
        selectedVectorArrowId = null
        stickers.add(newSticker)
        selectedStickerId = newSticker.id
        saveState()
    }

    // Bridge to 2D Chemical Structure Editor
    if (showChemicalEditor) {
        BackHandler {
            showChemicalEditor = false
        }
        ChemicalEditorScreen(
            onMoleculeExported = { exportedBitmap ->
                val screenCenterX = if (viewportWidth > 0f) viewportWidth / 2f else canvasDimensionPx / 2f
                val screenCenterY = if (viewportHeight > 0f) viewportHeight / 2f else canvasDimensionPx / 2f
                val spawnCanvasCenterX = (screenCenterX - canvasOffsetX) / canvasScale
                val spawnCanvasCenterY = (screenCenterY - canvasOffsetY) / canvasScale

                val centeredOffset = Offset(
                    x = spawnCanvasCenterX - exportedBitmap.width / 2f,
                    y = spawnCanvasCenterY - exportedBitmap.height / 2f
                )
                val newMol = ImportedMolecule(
                    bitmap = exportedBitmap,
                    offset = centeredOffset
                )
                importedMolecules.add(newMol)
                selectedMolecule = newMol
                selectedStickerId = null
                saveState()
                showChemicalEditor = false
            },
            onBack = {
                showChemicalEditor = false
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("chemschem_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // 1. [Grid] Toggle
                        IconButton(
                            onClick = { showGrid = !showGrid },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("toggle_grid_button")
                        ) {
                            Icon(
                                imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                                contentDescription = "Toggle Grid",
                                tint = if (showGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }

                        // 2. [Text Tool] Button
                        IconButton(
                            onClick = {
                                isDrawingMode = false
                                isEraserMode = false
                                activeArrowTool = null
                                isAddingNewFormula = true
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("text_tool_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = "Text Tool",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // 3. [Pencil Tool] Freehand Draw Toggle
                        Surface(
                            shape = CircleShape,
                            color = if (isDrawingMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    isDrawingMode = !isDrawingMode
                                    if (isDrawingMode) {
                                        isEraserMode = false
                                        activeArrowTool = null
                                        selectedStickerId = null
                                        selectedVectorArrowId = null
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pencil_tool_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Pencil / Draw Tool",
                                    tint = if (isDrawingMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 4. [Eraser Tool] Freehand Eraser Toggle
                        Surface(
                            shape = CircleShape,
                            color = if (isEraserMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    isEraserMode = !isEraserMode
                                    if (isEraserMode) {
                                        isDrawingMode = false
                                        activeArrowTool = null
                                        selectedStickerId = null
                                        selectedVectorArrowId = null
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("eraser_tool_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = "Eraser Tool",
                                    tint = if (isEraserMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 5. [Undo] Button
                        IconButton(
                            onClick = undo,
                            enabled = canUndo,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                            )
                        }

                        // 6. [Redo] Button
                        IconButton(
                            onClick = redo,
                            enabled = canRedo,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("redo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                            )
                        }

                        // 7. [Delete All] Clear Canvas Button
                        val hasContentToClear = stickers.isNotEmpty() || drawnPaths.isNotEmpty() || importedMolecules.isNotEmpty() || vectorArrows.isNotEmpty()
                        IconButton(
                            onClick = {
                                if (hasContentToClear) showClearDialog = true
                            },
                            enabled = hasContentToClear,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("clear_canvas_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear Canvas",
                                tint = if (hasContentToClear) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // 8. [Save Icon Button]
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = triggerSave,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("save_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = "Save schematic",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .onSizeChanged { size ->
                        viewportWidth = size.width.toFloat()
                        viewportHeight = size.height.toFloat()
                    }
                    .drawBehind {
                        drawRect(Color.White)
                        if (showGrid) {
                            val step = 40.dp.toPx() * canvasScale
                            val startX = (canvasOffsetX % step + step) % step
                            val startY = (canvasOffsetY % step + step) % step
                            val strokeWidth = 1.5.dp.toPx()
                            val gridColor = Color.Black.copy(alpha = 0.2f)

                            var x = startX
                            while (x <= size.width) {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = strokeWidth
                                )
                                x += step
                            }
                            var y = startY
                            while (y <= size.height) {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokeWidth
                                )
                                y += step
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            var wasMultiTouch = false
                            var transformedMolecule = false
                            do {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val pointerCount = event.changes.count { it.pressed }
                                if (pointerCount >= 2) {
                                    wasMultiTouch = true
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val rotationChange = event.calculateRotation()
                                    val centroid = event.calculateCentroid(useCurrent = true)

                                    val activeMol = selectedMolecule
                                    if (activeMol != null && !isDrawingMode && !isEraserMode) {
                                        val idx = importedMolecules.indexOfFirst { it.id == activeMol.id }
                                        if (idx >= 0 && (zoom != 1f || pan != Offset.Zero || rotationChange != 0f)) {
                                            val current = importedMolecules[idx]
                                            val updated = current.copy(
                                                scale = (current.scale * zoom).coerceIn(0.2f, 5f),
                                                offset = current.offset + (pan / canvasScale),
                                                rotation = (current.rotation + rotationChange) % 360f
                                            )
                                            importedMolecules[idx] = updated
                                            selectedMolecule = updated
                                            transformedMolecule = true
                                        }
                                    } else if (zoom != 1f || pan != Offset.Zero) {
                                        val oldScale = canvasScale
                                        val newScale = (oldScale * zoom).coerceIn(0.15f, 6.0f)
                                        val scaleRatio = newScale / oldScale
                                        canvasOffsetX = centroid.x + (canvasOffsetX - centroid.x) * scaleRatio + pan.x
                                        canvasOffsetY = centroid.y + (canvasOffsetY - centroid.y) * scaleRatio + pan.y
                                        canvasScale = newScale
                                    }
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            change.consume()
                                        }
                                    }
                                } else if (wasMultiTouch && pointerCount > 0) {
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            if (transformedMolecule) {
                                saveState()
                            }
                        }
                    }
                    .pointerInput(isDrawingMode, isEraserMode, activeArrowTool, importedMolecules.size, vectorArrows.size) {
                        if (!isDrawingMode && !isEraserMode && activeArrowTool == null) {
                            detectTapGestures(
                                onTap = { screenTap ->
                                    val canvasTap = Offset(
                                        x = (screenTap.x - canvasOffsetX) / canvasScale,
                                        y = (screenTap.y - canvasOffsetY) / canvasScale
                                    )
                                    val hitArrow = vectorArrows.asReversed().firstOrNull { arrow ->
                                        hitTestVectorArrow(canvasTap, arrow)
                                    }
                                    val hitMol = importedMolecules.asReversed().firstOrNull { mol ->
                                        hitTestMolecule(canvasTap, mol)
                                    }
                                    when {
                                        hitArrow != null -> {
                                            selectedVectorArrowId = hitArrow.id
                                            selectedMolecule = null
                                            selectedStickerId = null
                                        }
                                        hitMol != null -> {
                                            selectedMolecule = hitMol
                                            selectedVectorArrowId = null
                                            selectedStickerId = null
                                        }
                                        else -> {
                                            selectedMolecule = null
                                            selectedVectorArrowId = null
                                            selectedStickerId = null
                                        }
                                    }
                                }
                            )
                        }
                    }
                    .testTag("scrollable_canvas_viewport")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = canvasScale
                            scaleY = canvasScale
                            translationX = canvasOffsetX
                            translationY = canvasOffsetY
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .testTag("canvas_area")
                ) {
                    if (stickers.isEmpty() && drawnPaths.isEmpty() && importedMolecules.isEmpty() && vectorArrows.isEmpty() && activeDrawingStroke == null && dragStart == null) {
                        CenterCanvasWatermark(canvasDimensionPx)
                    }

                    stickers.forEach { sticker ->
                        key(sticker.id) {
                            SmoothDraggableSticker(
                                sticker = sticker,
                                onSelect = {
                                    if (!isDrawingMode && !isEraserMode && activeArrowTool == null) {
                                        selectedStickerId = sticker.id
                                        selectedMolecule = null
                                        selectedVectorArrowId = null
                                    }
                                },
                                onDragMove = { panX, panY ->
                                    if (!isDrawingMode && !isEraserMode && activeArrowTool == null) {
                                        val index = stickers.indexOfFirst { it.id == sticker.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(
                                                x = stickers[index].x + panX,
                                                y = stickers[index].y + panY
                                            )
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (!isDrawingMode && !isEraserMode && activeArrowTool == null) saveState()
                                }
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isDrawingMode, isEraserMode, activeArrowTool, importedMolecules.size, vectorArrows.size) {
                                if (!isDrawingMode && !isEraserMode) {
                                    var draggingArrowEndpoint: Pair<String, Boolean>? = null // (arrowId, isStart)
                                    var draggingWholeArrowId: String? = null
                                    detectDragGestures(
                                        onDragStart = { startOffset ->
                                            draggingArrowEndpoint = null
                                            draggingWholeArrowId = null
                                            if (activeArrowTool != null) {
                                                // Interactive Drag-to-Draw for VectorArrow
                                                dragStart = startOffset
                                                dragCurrent = startOffset
                                                selectedStickerId = null
                                                selectedMolecule = null
                                                selectedVectorArrowId = null
                                            } else {
                                                // 1. Check if grabbing an endpoint of an existing VectorArrow
                                                val endpointHit = vectorArrows.asReversed().firstNotNullOfOrNull { arrow ->
                                                    when {
                                                        (startOffset - arrow.start).getDistance() <= 34f -> arrow.id to true
                                                        (startOffset - arrow.end).getDistance() <= 34f -> arrow.id to false
                                                        else -> null
                                                    }
                                                }
                                                if (endpointHit != null) {
                                                    draggingArrowEndpoint = endpointHit
                                                    selectedVectorArrowId = endpointHit.first
                                                    selectedMolecule = null
                                                    selectedStickerId = null
                                                    return@detectDragGestures
                                                }

                                                // 2. Check if grabbing the shaft/body of an existing VectorArrow
                                                val shaftHit = vectorArrows.asReversed().firstOrNull { arrow ->
                                                    hitTestVectorArrow(startOffset, arrow)
                                                }
                                                if (shaftHit != null) {
                                                    draggingWholeArrowId = shaftHit.id
                                                    selectedVectorArrowId = shaftHit.id
                                                    selectedMolecule = null
                                                    selectedStickerId = null
                                                    return@detectDragGestures
                                                }

                                                // 3. Otherwise hit-test imported molecules
                                                val hitMolecule = importedMolecules.asReversed().firstOrNull { mol ->
                                                    hitTestMolecule(startOffset, mol)
                                                }
                                                selectedMolecule = hitMolecule
                                                if (hitMolecule != null) {
                                                    selectedStickerId = null
                                                    selectedVectorArrowId = null
                                                }
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (activeArrowTool != null && dragStart != null) {
                                                change.consume()
                                                dragCurrent = change.position
                                            } else if (draggingArrowEndpoint != null) {
                                                val (arrowId, isStart) = draggingArrowEndpoint!!
                                                val idx = vectorArrows.indexOfFirst { it.id == arrowId }
                                                if (idx >= 0) {
                                                    change.consume()
                                                    val cur = vectorArrows[idx]
                                                    vectorArrows[idx] = if (isStart) {
                                                        cur.copy(start = cur.start + dragAmount)
                                                    } else {
                                                        cur.copy(end = cur.end + dragAmount)
                                                    }
                                                }
                                            } else if (draggingWholeArrowId != null) {
                                                val idx = vectorArrows.indexOfFirst { it.id == draggingWholeArrowId }
                                                if (idx >= 0) {
                                                    change.consume()
                                                    val cur = vectorArrows[idx]
                                                    vectorArrows[idx] = cur.copy(
                                                        start = cur.start + dragAmount,
                                                        end = cur.end + dragAmount
                                                    )
                                                }
                                            } else {
                                                val activeMol = selectedMolecule
                                                if (activeMol != null) {
                                                    val idx = importedMolecules.indexOfFirst { it.id == activeMol.id }
                                                    if (idx >= 0) {
                                                        change.consume()
                                                        val current = importedMolecules[idx]
                                                        val updated = current.copy(
                                                            offset = current.offset + dragAmount
                                                        )
                                                        importedMolecules[idx] = updated
                                                        selectedMolecule = updated
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (activeArrowTool != null && dragStart != null && dragCurrent != null) {
                                                val startPt = dragStart!!
                                                val endPt = dragCurrent!!
                                                if ((endPt - startPt).getDistance() >= 12f) {
                                                    val created = VectorArrow(
                                                        start = startPt,
                                                        end = endPt,
                                                        type = activeArrowTool!!
                                                    )
                                                    vectorArrows.add(created)
                                                    selectedVectorArrowId = created.id
                                                    saveState()
                                                }
                                                dragStart = null
                                                dragCurrent = null
                                            } else if (draggingArrowEndpoint != null || draggingWholeArrowId != null || selectedMolecule != null) {
                                                saveState()
                                            }
                                            draggingArrowEndpoint = null
                                            draggingWholeArrowId = null
                                        },
                                        onDragCancel = {
                                            dragStart = null
                                            dragCurrent = null
                                            draggingArrowEndpoint = null
                                            draggingWholeArrowId = null
                                        }
                                    )
                                }
                            }
                            .pointerInput(isDrawingMode, isEraserMode, activeArrowTool, selectedMolecule?.id) {
                                if (!isDrawingMode && !isEraserMode && activeArrowTool == null && selectedMolecule != null) {
                                    detectTransformGestures { _, pan, zoom, rotation ->
                                        val activeMol = selectedMolecule ?: return@detectTransformGestures
                                        val idx = importedMolecules.indexOfFirst { it.id == activeMol.id }
                                        if (idx >= 0) {
                                            val current = importedMolecules[idx]
                                            val updated = current.copy(
                                                offset = current.offset + pan,
                                                scale = (current.scale * zoom).coerceIn(0.2f, 5f),
                                                rotation = (current.rotation + rotation) % 360f
                                            )
                                            importedMolecules[idx] = updated
                                            selectedMolecule = updated
                                        }
                                    }
                                }
                            }
                            .testTag("drawn_paths_canvas")
                    ) {
                        for (stroke in drawnPaths) {
                            drawSmoothPathOnScope(stroke)
                        }
                        activeDrawingStroke?.let { stroke ->
                            drawSmoothPathOnScope(stroke)
                        }

                        // Draw all imported 2D molecules with scale, rotation, and selection dashed bounding box
                        importedMolecules.forEach { mol ->
                            val isSelected = selectedMolecule?.id == mol.id
                            withTransform({
                                translate(mol.offset.x, mol.offset.y)
                                scale(mol.scale, mol.scale, pivot = Offset.Zero)
                                rotate(mol.rotation, pivot = Offset(mol.bitmap.width / 2f, mol.bitmap.height / 2f))
                            }) {
                                drawImage(
                                    image = mol.bitmap,
                                    topLeft = Offset.Zero
                                )
                                if (isSelected) {
                                    drawRect(
                                        color = Color(0xFF3B82F6),
                                        topLeft = Offset.Zero,
                                        size = Size(
                                            mol.bitmap.width.toFloat(),
                                            mol.bitmap.height.toFloat()
                                        ),
                                        style = Stroke(
                                            width = 2.dp.toPx() / mol.scale.coerceAtLeast(0.2f),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                        )
                                    )
                                }
                            }
                        }

                        // Draw all committed dynamic vector arrows
                        vectorArrows.forEach { arrow ->
                            drawVectorArrow(
                                arrow = arrow,
                                isSelected = selectedVectorArrowId == arrow.id,
                                isPreview = false
                            )
                        }

                        // Draw live vector arrow preview while user is dragging
                        if (activeArrowTool != null && dragStart != null && dragCurrent != null) {
                            drawVectorArrow(
                                arrow = VectorArrow(
                                    start = dragStart!!,
                                    end = dragCurrent!!,
                                    type = activeArrowTool!!
                                ),
                                isSelected = true,
                                isPreview = true
                            )
                        }
                    }

                    if (!isDrawingMode && !isEraserMode && activeArrowTool == null) {
                        val selectedStickerForOverlay = stickers.find { it.id == selectedStickerId }
                        if (selectedStickerForOverlay != null) {
                            key("overlay_${selectedStickerForOverlay.id}") {
                                StickerTransformOverlay(
                                    sticker = selectedStickerForOverlay,
                                    onDragMove = { panX, panY ->
                                        val index = stickers.indexOfFirst { it.id == selectedStickerForOverlay.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(
                                                x = stickers[index].x + panX,
                                                y = stickers[index].y + panY
                                            )
                                        }
                                    },
                                    onDragEnd = { saveState() },
                                    onRotateDelta = { delta ->
                                        val index = stickers.indexOfFirst { it.id == selectedStickerForOverlay.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(rotation = stickers[index].rotation + delta)
                                        }
                                    },
                                    onRotateEnd = { saveState() },
                                    onScaleFactor = { factor ->
                                        val index = stickers.indexOfFirst { it.id == selectedStickerForOverlay.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(scale = (stickers[index].scale * factor).coerceIn(0.4f, 4.0f))
                                        }
                                    },
                                    onSetScale = { newScale ->
                                        val index = stickers.indexOfFirst { it.id == selectedStickerForOverlay.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(scale = newScale.coerceIn(0.4f, 4.0f))
                                        }
                                    },
                                    onScaleEnd = { saveState() },
                                    onSetArrowLength = { newLength ->
                                        val index = stickers.indexOfFirst { it.id == selectedStickerForOverlay.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(arrowLength = newLength.coerceIn(50f, 800f))
                                        }
                                    },
                                    onArrowLengthEnd = { saveState() },
                                    onSetCurvature = { newCurvature ->
                                        val index = stickers.indexOfFirst { it.id == selectedStickerForOverlay.id }
                                        if (index >= 0) {
                                            stickers[index] = stickers[index].copy(curvature = newCurvature.coerceIn(-120f, 120f))
                                        }
                                    },
                                    onCurvatureEnd = { saveState() },
                                    onDelete = { deleteSticker(selectedStickerForOverlay.id) },
                                    onDuplicate = { duplicateSticker(selectedStickerForOverlay) },
                                    canvasScale = canvasScale
                                )
                            }
                        }
                    }
                }

                // Freehand Drawing Touch Layer
                if (isDrawingMode) {
                    val currentCanvasScale by rememberUpdatedState(canvasScale)
                    val currentCanvasOffsetX by rememberUpdatedState(canvasOffsetX)
                    val currentCanvasOffsetY by rememberUpdatedState(canvasOffsetY)
                    val currentDrawingColor by rememberUpdatedState(drawingColor)
                    val currentStrokeWidth by rememberUpdatedState(drawingStrokeWidth)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()

                                    val startX = (down.position.x - currentCanvasOffsetX) / currentCanvasScale
                                    val startY = (down.position.y - currentCanvasOffsetY) / currentCanvasScale
                                    val currentStrokePoints = mutableListOf(Offset(startX, startY))

                                    activeDrawingStroke = DrawnPath(
                                        id = UUID.randomUUID().toString(),
                                        points = currentStrokePoints.toList(),
                                        color = currentDrawingColor,
                                        strokeWidth = currentStrokeWidth
                                    )

                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            currentStrokePoints.clear()
                                            activeDrawingStroke = null
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change != null && change.pressed && !change.isConsumed) {
                                            val curX = (change.position.x - currentCanvasOffsetX) / currentCanvasScale
                                            val curY = (change.position.y - currentCanvasOffsetY) / currentCanvasScale
                                            val last = currentStrokePoints.last()
                                            val dx = curX - last.x
                                            val dy = curY - last.y
                                            if (dx * dx + dy * dy >= 4f) {
                                                currentStrokePoints.add(Offset(curX, curY))
                                                activeDrawingStroke = DrawnPath(
                                                    id = activeDrawingStroke?.id ?: UUID.randomUUID().toString(),
                                                    points = currentStrokePoints.toList(),
                                                    color = currentDrawingColor,
                                                    strokeWidth = currentStrokeWidth
                                                )
                                            }
                                            change.consume()
                                        }
                                    } while (change?.pressed == true)

                                    if (currentStrokePoints.isNotEmpty()) {
                                        drawnPaths.add(
                                            DrawnPath(
                                                id = UUID.randomUUID().toString(),
                                                points = currentStrokePoints.toList(),
                                                color = currentDrawingColor,
                                                strokeWidth = currentStrokeWidth
                                            )
                                        )
                                        saveState()
                                    }
                                    activeDrawingStroke = null
                                }
                            }
                            .testTag("drawing_touch_layer")
                    )
                }

                // Eraser Touch Layer
                if (isEraserMode) {
                    val currentCanvasScale by rememberUpdatedState(canvasScale)
                    val currentCanvasOffsetX by rememberUpdatedState(canvasOffsetX)
                    val currentCanvasOffsetY by rememberUpdatedState(canvasOffsetY)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()

                                    val eraserScreenRadius = 30.dp.toPx()
                                    val eraserRadius = (eraserScreenRadius / currentCanvasScale).coerceAtLeast(24f)

                                    fun eraseAt(screenPos: Offset): Boolean {
                                        val canvasX = (screenPos.x - currentCanvasOffsetX) / currentCanvasScale
                                        val canvasY = (screenPos.y - currentCanvasOffsetY) / currentCanvasScale
                                        val touchCanvasPos = Offset(canvasX, canvasY)
                                        val erasedPath = EraserUtils.eraseIntersectedFromList(
                                            drawnPaths,
                                            touchCanvasPos,
                                            eraserRadius
                                        )
                                        val erasedArrow = vectorArrows.removeAll { arrow ->
                                            hitTestVectorArrow(touchCanvasPos, arrow, eraserRadius)
                                        }
                                        return erasedPath || erasedArrow
                                    }

                                    eraserTouchPosition = down.position
                                    var erasedInGesture = eraseAt(down.position)

                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            eraserTouchPosition = null
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change != null && change.pressed && !change.isConsumed) {
                                            eraserTouchPosition = change.position
                                            if (eraseAt(change.position)) {
                                                erasedInGesture = true
                                            }
                                            change.consume()
                                        }
                                    } while (change?.pressed == true)

                                    eraserTouchPosition = null
                                    if (erasedInGesture) {
                                        saveState()
                                    }
                                }
                            }
                            .testTag("eraser_touch_layer")
                    )
                }

                if (isEraserMode && eraserTouchPosition != null) {
                    val cursorCenter = eraserTouchPosition!!
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("eraser_cursor_indicator")
                    ) {
                        val radiusPx = 30.dp.toPx()
                        drawCircle(
                            color = Color(0x33EF4444),
                            radius = radiusPx,
                            center = cursorCenter
                        )
                        drawCircle(
                            color = Color(0xFFEF4444),
                            radius = radiusPx,
                            center = cursorCenter,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                if (isDrawingMode) {
                    DrawingOptionsToolbar(
                        selectedColor = drawingColor,
                        onColorSelected = { drawingColor = it },
                        selectedStrokeWidth = drawingStrokeWidth,
                        onStrokeWidthSelected = { drawingStrokeWidth = it },
                        onClearDrawings = {
                            if (drawnPaths.isNotEmpty()) {
                                drawnPaths.clear()
                                saveState()
                            }
                        },
                        onCloseDrawingMode = {
                            isDrawingMode = false
                        },
                        canClear = drawnPaths.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                }

                if (isEraserMode) {
                    EraserOptionsToolbar(
                        onClearDrawings = {
                            if (drawnPaths.isNotEmpty() || vectorArrows.isNotEmpty()) {
                                drawnPaths.clear()
                                vectorArrows.clear()
                                saveState()
                            }
                        },
                        onCloseEraserMode = {
                            isEraserMode = false
                        },
                        canClear = drawnPaths.isNotEmpty() || vectorArrows.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                }

                if (activeArrowTool != null) {
                    val arrowLabel = when (activeArrowTool!!) {
                        ArrowType.REACTION_STRAIGHT -> "Reaction Arrow (→)"
                        ArrowType.REACTION_EQUILIBRIUM -> "Equilibrium Arrow (⇌)"
                        ArrowType.MECHANISM_CURVED -> "Curved Arrow (↷)"
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .testTag("active_arrow_tool_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$arrowLabel: Drag on canvas to draw",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            IconButton(
                                onClick = {
                                    activeArrowTool = null
                                    dragStart = null
                                    dragCurrent = null
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Exit arrow drawing mode",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            val selectedSticker = if (!isDrawingMode && !isEraserMode && activeArrowTool == null) stickers.find { it.id == selectedStickerId } else null
            if (selectedSticker != null) {
                val selectedIndex = stickers.indexOfFirst { it.id == selectedSticker.id }
                StickerSettingsPanel(
                    sticker = selectedSticker,
                    currentIndex = selectedIndex,
                    totalCount = stickers.size,
                    onAlphaChange = { newAlpha ->
                        updateStickerAlpha(selectedSticker.id, newAlpha)
                    },
                    onAlphaChangeFinished = { saveState() },
                    onCurvatureChange = { newCurvature ->
                        val index = stickers.indexOfFirst { it.id == selectedSticker.id }
                        if (index >= 0) {
                            stickers[index] = stickers[index].copy(curvature = newCurvature.coerceIn(-120f, 120f))
                        }
                    },
                    onCurvatureChangeFinished = { saveState() },
                    onFlipHorizontal = { flipStickerHorizontal(selectedSticker.id) },
                    onBringForward = { bringStickerForward(selectedSticker.id) },
                    onSendBackward = { sendStickerBackward(selectedSticker.id) },
                    onBringToFront = { bringStickerToFront(selectedSticker.id) },
                    onSendToBack = { sendStickerToBack(selectedSticker.id) },
                    onClose = { selectedStickerId = null }
                )
            }

            // Bottom Tools Shelf
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search 92+ lab tools, glassware, equipment...",
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search tools",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .height(48.dp)
                            .testTag("tool_search_bar")
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "draw_molecule_chip") {
                            Button(
                                onClick = {
                                    isDrawingMode = false
                                    isEraserMode = false
                                    showChemicalEditor = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4F46E5),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("draw_molecule_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = "Draw Molecule",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Draw Molecule",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        items(ToolCategory.entries) { category ->
                            val isSelected = selectedCategory == category && searchQuery.isBlank()
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategory = category
                                    searchQuery = ""
                                },
                                label = {
                                    Text(
                                        text = category.title,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("category_chip_${category.name.lowercase()}")
                            )
                        }
                    }

                    val filteredTools = remember(selectedCategory, searchQuery) {
                        if (searchQuery.isBlank()) {
                            ChemicalTool.ALL_TOOLS.filter { it.category == selectedCategory }
                        } else {
                            val q = searchQuery.trim().lowercase()
                            ChemicalTool.ALL_TOOLS.filter { tool ->
                                tool.name.lowercase().contains(q) ||
                                    tool.id.lowercase().contains(q) ||
                                    tool.category.title.lowercase().contains(q)
                            }
                        }
                    }

                    if (filteredTools.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No lab tools found matching \"$searchQuery\"",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tool_shelf_row")
                        ) {
                            item(key = "draw_molecule_card") {
                                Card(
                                    onClick = {
                                        isDrawingMode = false
                                        isEraserMode = false
                                        showChemicalEditor = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0xFF4F46E5).copy(alpha = 0.14f)
                                    ),
                                    border = BorderStroke(1.5.dp, Color(0xFF4F46E5)),
                                    modifier = Modifier
                                        .width(92.dp)
                                        .height(96.dp)
                                        .testTag("tool_card_draw_molecule")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Draw Molecule",
                                                tint = Color(0xFF4F46E5),
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                        Text(
                                            text = "Draw Molecule",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = Color(0xFF4F46E5)
                                        )
                                    }
                                }
                            }
                            items(filteredTools, key = { it.id }) { tool ->
                                val vectorArrowType = tool.toVectorArrowType()
                                ChemicalToolCard(
                                    tool = tool,
                                    isSelected = vectorArrowType != null && activeArrowTool == vectorArrowType,
                                    onClick = {
                                        when {
                                            vectorArrowType != null -> {
                                                isDrawingMode = false
                                                isEraserMode = false
                                                selectedStickerId = null
                                                selectedMolecule = null
                                                activeArrowTool = if (activeArrowTool == vectorArrowType) null else vectorArrowType
                                            }
                                            tool is ChemicalTool.TextFormula -> {
                                                activeArrowTool = null
                                                isAddingNewFormula = true
                                            }
                                            else -> {
                                                activeArrowTool = null
                                                addStickerAtCenter(tool, "")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Entire Canvas?") },
            text = { Text("This will delete all stickers, vector arrows, formulas, and freehand drawings from the canvas.") },
            confirmButton = {
                Button(
                    onClick = {
                        stickers.clear()
                        drawnPaths.clear()
                        importedMolecules.clear()
                        vectorArrows.clear()
                        selectedStickerId = null
                        selectedMolecule = null
                        selectedVectorArrowId = null
                        showClearDialog = false
                        saveState()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (isAddingNewFormula || editingTextSticker != null) {
        val initialText = editingTextSticker?.customText ?: "H₂O"
        FormulaInputDialog(
            initialText = initialText,
            isEditing = editingTextSticker != null,
            onDismiss = {
                isAddingNewFormula = false
                editingTextSticker = null
            },
            onConfirm = { text ->
                if (editingTextSticker != null) {
                    val updated = editingTextSticker!!.copy(customText = text)
                    val index = stickers.indexOfFirst { it.id == updated.id }
                    if (index >= 0) {
                        stickers[index] = updated
                        saveState()
                    }
                    editingTextSticker = null
                } else {
                    addStickerAtCenter(ChemicalTool.TextFormula, text)
                    isAddingNewFormula = false
                }
            }
        )
    }
}
