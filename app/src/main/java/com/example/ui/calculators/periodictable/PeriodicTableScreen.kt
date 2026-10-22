package com.example.ui.calculators.periodictable

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Zero-size procedural audio synthesizer that maps Periodic Table elements
 * to harmonic musical notes and category-specific overtone timbres.
 */
object ElementSoundSynth {
    private const val SAMPLE_RATE = 44100
    private val synthScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Major pentatonic intervals in semitones: C, D, E, G, A
    private val PENTATONIC_OFFSETS = intArrayOf(0, 2, 4, 7, 9)
    private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    /**
     * Computes a musical MIDI note number (45 = A2 to 88 = E6) for an element
     * so that walking across Groups or down Periods produces harmonic intervals.
     */
    fun getMidiNote(element: Element): Int {
        val effectiveCol = when (element.category) {
            "Lanthanide" -> (element.atomicNumber - 57).coerceIn(0, 14) + 2
            "Actinide" -> (element.atomicNumber - 89).coerceIn(0, 14) + 2
            else -> (element.group - 1).coerceIn(0, 17)
        }
        val scaleIndex = effectiveCol % PENTATONIC_OFFSETS.size
        val colOctaveShift = (effectiveCol / PENTATONIC_OFFSETS.size) * 12

        // Map Period 1..7 so lighter elements are brighter and heavier elements are warmer,
        // while keeping everything in a comfortable musical register (A2..E6).
        val baseMidi = when (element.period.coerceIn(1, 7)) {
            1 -> 60 // C4
            2 -> 60 // C4
            3 -> 55 // G3
            4 -> 52 // E3
            5 -> 50 // D3
            6 -> 48 // C3
            else -> 45 // A2
        }

        return (baseMidi + PENTATONIC_OFFSETS[scaleIndex] + colOctaveShift).coerceIn(45, 88)
    }

    fun getFrequencyHz(element: Element): Double {
        val midi = getMidiNote(element)
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }

    fun getNoteName(element: Element): String {
        val midi = getMidiNote(element)
        val note = NOTE_NAMES[midi % 12]
        val octave = (midi / 12) - 1
        return "$note$octave"
    }

    fun getNoteSummary(element: Element): String {
        val noteName = getNoteName(element)
        val freq = getFrequencyHz(element)
        return "${element.symbol} (${element.name}) • $noteName (${String.format("%.1f", freq)} Hz)"
    }

    fun playElementNote(element: Element) {
        playElement(element)
    }

    fun playElement(element: Element) {
        synthScope.launch {
            try {
                val fundamentalHz = getFrequencyHz(element)
                val durationMs = 460
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val pcmBuffer = ShortArray(numSamples)

                val attackSamples = (SAMPLE_RATE * 0.012).toInt().coerceAtLeast(1) // 12ms smooth attack
                val releaseStartSample = (numSamples * 0.72).toInt()

                // Category-based harmonic overtone weights
                val (h1, h2, chordRatio, chordWeight, decayRate) = when (element.category) {
                    "Noble Gas" -> HarmonicProfile(0.55, 0.20, 1.4983, 0.25, 3.8) // Shimmering fifth chord
                    "Alkali Metal" -> HarmonicProfile(0.60, 0.25, 1.2599, 0.15, 5.5) // Warm major third pluck
                    "Alkaline Earth Metal" -> HarmonicProfile(0.60, 0.22, 1.4983, 0.18, 5.0)
                    "Transition Metal" -> HarmonicProfile(0.55, 0.28, 2.0, 0.17, 4.5) // Bell-like octave resonance
                    "Lanthanide", "Actinide" -> HarmonicProfile(0.50, 0.25, 1.4983, 0.25, 3.5) // Rich sustained pad chime
                    "Halogen", "Nonmetal" -> HarmonicProfile(0.65, 0.20, 1.2599, 0.15, 5.2) // Crisp crystalline tone
                    else -> HarmonicProfile(0.60, 0.25, 1.4983, 0.15, 4.8)
                }

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE

                    // Smooth ADSR envelope to prevent clicking and create a natural musical pluck/chime
                    val attackEnv = if (i < attackSamples) {
                        0.5 * (1.0 - kotlin.math.cos(PI * i / attackSamples))
                    } else {
                        1.0
                    }
                    val releaseEnv = if (i > releaseStartSample) {
                        val relProgress = (i - releaseStartSample).toDouble() / (numSamples - releaseStartSample)
                        (1.0 - relProgress).coerceIn(0.0, 1.0)
                    } else {
                        1.0
                    }
                    val expDecay = exp(-t * decayRate)
                    val envelope = attackEnv * expDecay * releaseEnv

                    // Subtle vibrato for Noble Gases and f-block elements
                    val vibrato = if (element.category == "Noble Gas" || element.category == "Lanthanide" || element.category == "Actinide") {
                        1.0 + 0.003 * sin(2.0 * PI * 5.5 * t)
                    } else {
                        1.0
                    }

                    val f = fundamentalHz * vibrato
                    val wave = h1 * sin(2.0 * PI * f * t) +
                        h2 * sin(2.0 * PI * (f * 2.0) * t) * exp(-t * 2.0) +
                        chordWeight * sin(2.0 * PI * (f * chordRatio) * t) * exp(-t * 1.5)

                    val sampleValue = (wave * envelope * Short.MAX_VALUE * 0.72)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    pcmBuffer[i] = sampleValue
                }

                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcmBuffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(pcmBuffer, 0, pcmBuffer.size)
                audioTrack.play()
                delay(durationMs.toLong() + 60L)
                runCatching {
                    audioTrack.stop()
                    audioTrack.release()
                }
            } catch (_: Exception) {
                // Ignore audio hardware exceptions on headless/muted environments
            }
        }
    }

    private data class HarmonicProfile(
        val h1: Double,
        val h2: Double,
        val chordRatio: Double,
        val chordWeight: Double,
        val decayRate: Double
    )
}

private val GROUP_IUPAC_LABELS = mapOf(
    1 to "IA",
    2 to "IIA",
    3 to "IIIB",
    4 to "IVB",
    5 to "VB",
    6 to "VIB",
    7 to "VIIB",
    8 to "VIIIB",
    9 to "VIIIB",
    10 to "VIIIB",
    11 to "IB",
    12 to "IIB",
    13 to "IIIA",
    14 to "IVA",
    15 to "VA",
    16 to "VIA",
    17 to "VIIA",
    18 to "VIIIA"
)

private val FAMOUS_MOLECULE_PRESETS = listOf(
    "H2O" to "H2O",
    "NaCl" to "NaCl",
    "C6H12O6" to "C6H12O6",
    "H2SO4" to "H2SO4",
    "CaCO3" to "CaCO3",
    "C8H10N4O2" to "C8H10N4O2 (Caffeine)"
)

/**
 * Appends an element symbol to a chemical formula string, automatically incrementing
 * the trailing stoichiometric subscript if the same element is tapped consecutively
 * (e.g., "H" + "H" -> "H2", "H2" + "H" -> "H3", "H2" + "O" -> "H2O").
 */
fun appendElementToFormula(currentFormula: String, symbol: String): String {
    val trimmed = currentFormula.trim()
    val regex = Regex("^(.*?)(${Regex.escape(symbol)})(\\d*)$")
    val match = regex.matchEntire(trimmed)
    return if (match != null) {
        val prefix = match.groupValues[1]
        val countStr = match.groupValues[3]
        val nextCount = if (countStr.isEmpty()) 2 else (countStr.toIntOrNull() ?: 1) + 1
        "$prefix$symbol$nextCount"
    } else {
        "$trimmed$symbol"
    }
}

/**
 * Parses a chemical formula (e.g. "H2O", "C6H12O6", "C8H10N4O2") into an ordered
 * list of Elements to be played sequentially by the synthesizer.
 */
fun parseFormulaToElementSequence(formula: String, elements: List<Element>): List<Element> {
    if (formula.isBlank()) return emptyList()
    val elementBySymbol = elements.associateBy { it.symbol }
    val tokenRegex = Regex("([A-Z][a-z]?)(\\d*)")
    val sequence = mutableListOf<Element>()

    tokenRegex.findAll(formula).forEach { matchResult ->
        val symbol = matchResult.groupValues[1]
        val countStr = matchResult.groupValues[2]
        val count = if (countStr.isEmpty()) 1 else (countStr.toIntOrNull() ?: 1).coerceIn(1, 20)
        val element = elementBySymbol[symbol]
        if (element != null) {
            repeat(count) {
                sequence.add(element)
            }
        }
    }
    return sequence
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodicTableScreen(
    viewModel: PeriodicTableViewModel,
    onBack: () -> Unit
) {
    val elements by viewModel.elements.collectAsStateWithLifecycle()
    val selectedElement by viewModel.selectedElement.collectAsStateWithLifecycle()
    var showBottomSheet by remember { mutableStateOf(false) }

    // 1. Viewport State Variables for Pinch-to-Zoom and Panning
    var tableScale by remember { mutableStateOf(1f) }
    var tablePan by remember { mutableStateOf(Offset.Zero) }

    var isMusicModeActive by remember { mutableStateOf(false) }
    var formulaInput by remember { mutableStateOf("H2O") }
    var isPlayingSequence by remember { mutableStateOf(false) }
    var activePlayingElementAtomicNumber by remember { mutableStateOf<Int?>(null) }
    var lastPlayedNoteInfo by remember { mutableStateOf<String?>(null) }

    // Sequencer coroutine driven by `isPlayingSequence`
    LaunchedEffect(isPlayingSequence, isMusicModeActive) {
        if (isPlayingSequence && isMusicModeActive) {
            val sequence = parseFormulaToElementSequence(formulaInput, elements)
            if (sequence.isEmpty()) {
                lastPlayedNoteInfo = "No valid element symbols found in \"$formulaInput\""
                isPlayingSequence = false
                activePlayingElementAtomicNumber = null
                return@LaunchedEffect
            }

            for ((index, element) in sequence.withIndex()) {
                if (!isPlayingSequence || !isMusicModeActive) break
                activePlayingElementAtomicNumber = element.atomicNumber
                lastPlayedNoteInfo =
                    "Step ${index + 1}/${sequence.size}: ${ElementSoundSynth.getNoteSummary(element)}"
                ElementSoundSynth.playElementNote(element)
                delay(280L)
                // Brief visual gap so consecutive identical atoms (e.g., H2, C6) visibly pulse
                activePlayingElementAtomicNumber = null
                delay(55L)
            }

            isPlayingSequence = false
            activePlayingElementAtomicNumber = null
        } else if (!isPlayingSequence) {
            activePlayingElementAtomicNumber = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Periodic Table of Elements") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("periodic_table_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (tableScale != 1f || tablePan != Offset.Zero) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = "${(tableScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            tableScale = 1f
                            tablePan = Offset.Zero
                        },
                        modifier = Modifier.testTag("periodic_table_reset_zoom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Reset View / Center"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tableScale != 1f || tablePan != Offset.Zero) {
                    SmallFloatingActionButton(
                        onClick = {
                            tableScale = 1f
                            tablePan = Offset.Zero
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("periodic_table_floating_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomOutMap,
                            contentDescription = "Reset Zoom / Fit View"
                        )
                    }
                }

                FloatingActionButton(
                    onClick = {
                        isMusicModeActive = !isMusicModeActive
                        if (!isMusicModeActive) {
                            isPlayingSequence = false
                            activePlayingElementAtomicNumber = null
                            lastPlayedNoteInfo = null
                        }
                    },
                    containerColor = if (isMusicModeActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (isMusicModeActive) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.testTag("musical_synth_fab")
                ) {
                    Icon(
                        imageVector = if (isMusicModeActive) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = if (isMusicModeActive) {
                            "Disable Musical Synth Mode"
                        } else {
                            "Enable Musical Synth Mode"
                        }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. Two-Way Chemical Formula Sequencer & Player Bar
            AnimatedVisibility(
                visible = isMusicModeActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                FormulaSequencerBar(
                    formulaInput = formulaInput,
                    onFormulaChange = { newFormula ->
                        formulaInput = newFormula
                        if (isPlayingSequence) {
                            isPlayingSequence = false
                        }
                    },
                    isPlayingSequence = isPlayingSequence,
                    onTogglePlayStop = {
                        if (isPlayingSequence) {
                            isPlayingSequence = false
                            activePlayingElementAtomicNumber = null
                        } else if (formulaInput.isNotBlank()) {
                            isPlayingSequence = true
                        }
                    },
                    onClearFormula = {
                        isPlayingSequence = false
                        activePlayingElementAtomicNumber = null
                        formulaInput = ""
                        lastPlayedNoteInfo = "Formula cleared — tap elements or type a molecule"
                    },
                    onSelectPreset = { presetFormula ->
                        isPlayingSequence = false
                        formulaInput = presetFormula
                        isPlayingSequence = true
                    },
                    lastPlayedNoteInfo = lastPlayedNoteInfo
                )
            }

            // 2. Interactive Pinch-to-Zoom & Panning Periodic Table Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, panChange, zoom, _ ->
                            val oldScale = tableScale
                            tableScale = (tableScale * zoom).coerceIn(0.5f, 4f)
                            val effectiveZoom = tableScale / oldScale
                            if (effectiveZoom != 1f) {
                                tablePan = (tablePan - centroid) * effectiveZoom + centroid
                            }
                            tablePan += panChange
                        }
                    }
                    .testTag("periodic_table_viewport")
            ) {
                PeriodicTableGrid(
                    elements = elements,
                    tableScale = tableScale,
                    tablePan = tablePan,
                    activePlayingElementAtomicNumber = if (isMusicModeActive) activePlayingElementAtomicNumber else null,
                    onElementClick = { element ->
                        if (isMusicModeActive) {
                            // Direction 1: Tapping elements builds the formula live & plays tone
                            if (isPlayingSequence) {
                                isPlayingSequence = false
                            }
                            formulaInput = appendElementToFormula(formulaInput, element.symbol)
                            activePlayingElementAtomicNumber = element.atomicNumber
                            lastPlayedNoteInfo = ElementSoundSynth.getNoteSummary(element)
                            ElementSoundSynth.playElementNote(element)
                        } else {
                            viewModel.selectElement(element)
                            showBottomSheet = true
                        }
                    }
                )
            }
        }

        if (showBottomSheet && selectedElement != null) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                ElementDetailSheet(element = selectedElement!!)
            }
        }
    }
}

@Composable
fun FormulaSequencerBar(
    formulaInput: String,
    onFormulaChange: (String) -> Unit,
    isPlayingSequence: Boolean,
    onTogglePlayStop: () -> Unit,
    onClearFormula: () -> Unit,
    onSelectPreset: (String) -> Unit,
    lastPlayedNoteInfo: String?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("formula_sequencer_bar"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Status Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = lastPlayedNoteInfo
                            ?: "Chemical Formula Sequencer — Tap elements or press Play",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Formula Input + Play/Stop + Clear Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = formulaInput,
                    onValueChange = onFormulaChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("formula_sequencer_input"),
                    placeholder = {
                        Text(
                            text = "Type formula (e.g. H2O, C6H12O6) or tap elements...",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        if (formulaInput.isNotEmpty()) {
                            IconButton(
                                onClick = onClearFormula,
                                modifier = Modifier.testTag("formula_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear Formula"
                                )
                            }
                        }
                    }
                )

                // Play / Stop Button
                FilledIconButton(
                    onClick = onTogglePlayStop,
                    enabled = formulaInput.isNotBlank() || isPlayingSequence,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPlayingSequence) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isPlayingSequence) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("formula_play_stop_button")
                ) {
                    Icon(
                        imageVector = if (isPlayingSequence) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isPlayingSequence) "Stop Sequence" else "Play Formula Sequence"
                    )
                }

                // Backspace / Reset Button
                FilledTonalIconButton(
                    onClick = onClearFormula,
                    enabled = formulaInput.isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("formula_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Reset Formula"
                    )
                }
            }

            // Quick-Preset Chips for Famous Molecules
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FAMOUS_MOLECULE_PRESETS.forEach { (formula, label) ->
                    val isSelected = formulaInput.trim() == formula
                    AssistChip(
                        onClick = { onSelectPreset(formula) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            labelColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        ),
                        modifier = Modifier.testTag("preset_chip_$formula")
                    )
                }
            }
        }
    }
}

@Composable
fun PeriodicTableGrid(
    elements: List<Element>,
    onElementClick: (Element) -> Unit,
    tableScale: Float = 1f,
    tablePan: Offset = Offset.Zero,
    activePlayingElementAtomicNumber: Int? = null
) {
    val cellSize = 64.dp
    val groupHeaderHeight = 40.dp
    val periodHeaderWidth = 48.dp
    val spacing = 4.dp

    val totalColumns = 18
    val totalRows = 10 // Rows 0..6 = Periods 1..7, Row 7 = spacer, Row 8 = La-Lu, Row 9 = Ac-Lr

    val gridWidth = periodHeaderWidth + spacing + (cellSize * totalColumns) + (spacing * (totalColumns - 1))
    val gridHeight = groupHeaderHeight + spacing + (cellSize * totalRows) + (spacing * (totalRows - 1))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize(align = Alignment.TopStart, unbounded = true)
            .graphicsLayer(
                scaleX = tableScale,
                scaleY = tableScale,
                translationX = tablePan.x,
                translationY = tablePan.y,
                transformOrigin = TransformOrigin(0f, 0f)
            )
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .width(gridWidth)
                .height(gridHeight)
        ) {
            // Top-Left Corner Legend Cell (Period \ Group)
            Box(
                modifier = Modifier
                    .size(width = periodHeaderWidth, height = groupHeaderHeight)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        RoundedCornerShape(6.dp)
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "P \\ G",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Top Header Row: Groups 1 through 18 with IUPAC names
            for (group in 1..18) {
                val colIndex = group - 1
                val xOffset = periodHeaderWidth + spacing + ((cellSize + spacing) * colIndex)
                val iupac = GROUP_IUPAC_LABELS[group].orEmpty()

                Box(
                    modifier = Modifier
                        .offset(x = xOffset, y = 0.dp)
                        .size(width = cellSize, height = groupHeaderHeight)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .testTag("group_header_$group"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = group.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 13.sp
                        )
                        if (iupac.isNotEmpty()) {
                            Text(
                                text = iupac,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }

            // Left Header Column: Periods 1 through 7
            for (period in 1..7) {
                val rowIndex = period - 1
                val yOffset = groupHeaderHeight + spacing + ((cellSize + spacing) * rowIndex)

                Box(
                    modifier = Modifier
                        .offset(x = 0.dp, y = yOffset)
                        .size(width = periodHeaderWidth, height = cellSize)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .testTag("period_header_$period"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = period.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Left Header Labels for Lanthanides (Row 8: La-Lu) and Actinides (Row 9: Ac-Lr)
            val fBlockHeaders = listOf(
                8 to "La-Lu",
                9 to "Ac-Lr"
            )
            fBlockHeaders.forEach { (rowIndex, label) ->
                val yOffset = groupHeaderHeight + spacing + ((cellSize + spacing) * rowIndex)
                Box(
                    modifier = Modifier
                        .offset(x = 0.dp, y = yOffset)
                        .size(width = periodHeaderWidth, height = cellSize)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .testTag("period_header_$label"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Element Cells
            elements.forEach { element ->
                val col = element.group - 1
                val row = when (element.category) {
                    "Lanthanide" -> 8
                    "Actinide" -> 9
                    else -> element.period - 1
                }

                val actualCol = if (element.category == "Lanthanide" || element.category == "Actinide") {
                    when (element.atomicNumber) {
                        in 57..71 -> element.atomicNumber - 57 + 2
                        in 89..103 -> element.atomicNumber - 89 + 2
                        else -> col
                    }
                } else {
                    col
                }

                if (actualCol >= 0) {
                    val xOffset = periodHeaderWidth + spacing + ((cellSize + spacing) * actualCol)
                    val yOffset = groupHeaderHeight + spacing + ((cellSize + spacing) * row)

                    Box(
                        modifier = Modifier.offset(x = xOffset, y = yOffset)
                    ) {
                        ElementCell(
                            element = element,
                            size = cellSize,
                            isHighlighted = activePlayingElementAtomicNumber == element.atomicNumber,
                            onClick = { onElementClick(element) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ElementCell(
    element: Element,
    size: Dp,
    isHighlighted: Boolean = false,
    onClick: () -> Unit
) {
    val baseColor = getCategoryColor(element.category)
    val animatedBgColor by animateColorAsState(
        targetValue = if (isHighlighted) MaterialTheme.colorScheme.primary else baseColor,
        animationSpec = tween(durationMillis = 120),
        label = "element_bg_color"
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.12f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "element_scale"
    )
    val contentColor = if (isHighlighted) MaterialTheme.colorScheme.onPrimary else Color.Black
    val secondaryContentColor = if (isHighlighted) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        Color.Black.copy(alpha = 0.7f)
    }
    val borderColor = if (isHighlighted) {
        MaterialTheme.colorScheme.tertiary
    } else {
        Color.Black.copy(alpha = 0.1f)
    }
    val borderWidth = if (isHighlighted) 3.dp else 1.dp

    Box(
        modifier = Modifier
            .size(size)
            .scale(animatedScale)
            .shadow(if (isHighlighted) 8.dp else 0.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(animatedBgColor, RoundedCornerShape(6.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("element_cell_${element.symbol}"),
    ) {
        Text(
            text = element.atomicNumber.toString(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopStart),
            color = secondaryContentColor
        )

        Text(
            text = element.symbol,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center),
            color = contentColor
        )

        Text(
            text = element.atomicMass.toString(),
            fontSize = 9.sp,
            modifier = Modifier.align(Alignment.BottomCenter),
            color = secondaryContentColor
        )
    }
}

fun getCategoryColor(category: String): Color {
    return when (category) {
        "Nonmetal" -> Color(0xFFA0E6FF)
        "Alkali Metal" -> Color(0xFFFF9999)
        "Alkaline Earth Metal" -> Color(0xFFFFDAB9)
        "Transition Metal" -> Color(0xFFFFC0C0)
        "Post-Transition Metal" -> Color(0xFFCCCCCC)
        "Metalloid" -> Color(0xFFCCCC99)
        "Halogen" -> Color(0xFFFFFF99)
        "Noble Gas" -> Color(0xFFE6E6FA)
        "Lanthanide" -> Color(0xFFFFB3E6)
        "Actinide" -> Color(0xFFFF99CC)
        else -> Color(0xFFE0E0E0)
    }
}

@Composable
fun ElementDetailSheet(element: Element) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(getCategoryColor(element.category), RoundedCornerShape(12.dp))
                    .border(1.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = element.symbol,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = element.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = element.category,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Harmonic Note: ${ElementSoundSynth.getNoteName(element)} (${String.format("%.1f", ElementSoundSynth.getFrequencyHz(element))} Hz)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            FilledTonalIconButton(
                onClick = { ElementSoundSynth.playElement(element) },
                modifier = Modifier.testTag("play_element_sound_button")
            ) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = "Play Element Harmonic Tone"
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DetailItem("Atomic Number", element.atomicNumber.toString(), Modifier.weight(1f))
            DetailItem("Atomic Mass", "${element.atomicMass} u", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DetailItem("Group / Period", "${element.group} / ${element.period}", Modifier.weight(1f))
            DetailItem("Electron Config", element.electronConfiguration, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Applications",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = element.applications,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DetailItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
