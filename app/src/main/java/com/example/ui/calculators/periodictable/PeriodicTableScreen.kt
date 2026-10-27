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

    fun getFrequencyHz(element: Element, octaveShift: Int = 0): Double {
        val midi = (getMidiNote(element) + (octaveShift * 5)).coerceIn(36, 96)
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }

    fun getNoteName(element: Element, octaveShift: Int = 0): String {
        val midi = (getMidiNote(element) + (octaveShift * 5)).coerceIn(36, 96)
        val note = NOTE_NAMES[midi % 12]
        val octave = (midi / 12) - 1
        return "$note$octave"
    }

    fun getNoteSummary(element: Element, octaveShift: Int = 0): String {
        val noteName = getNoteName(element, octaveShift)
        val freq = getFrequencyHz(element, octaveShift)
        val shiftLabel = when {
            octaveShift > 0 -> " [Branch +$octaveShift]"
            octaveShift < 0 -> " [Branch $octaveShift]"
            else -> ""
        }
        return "${element.symbol} (${element.name}) • $noteName (${String.format("%.1f", freq)} Hz)$shiftLabel"
    }

    fun playElementNote(element: Element, octaveShift: Int = 0) {
        playElement(element, octaveShift)
    }

    fun playElement(element: Element, octaveShift: Int = 0) {
        synthScope.launch {
            try {
                val fundamentalHz = getFrequencyHz(element, octaveShift)
                val durationMs = 320
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val pcmBuffer = ShortArray(numSamples)

                val attackSamples = (SAMPLE_RATE * 0.010).toInt().coerceAtLeast(1)
                val releaseStartSample = (numSamples * 0.70).toInt()

                // Category-based harmonic overtone weights
                val (h1, h2, chordRatio, chordWeight, decayRate) = when (element.category) {
                    "Noble Gas" -> HarmonicProfile(0.55, 0.20, 1.4983, 0.25, 3.8)
                    "Alkali Metal" -> HarmonicProfile(0.60, 0.25, 1.2599, 0.15, 5.5)
                    "Alkaline Earth Metal" -> HarmonicProfile(0.60, 0.22, 1.4983, 0.18, 5.0)
                    "Transition Metal" -> HarmonicProfile(0.55, 0.28, 2.0, 0.17, 4.5)
                    "Lanthanide", "Actinide" -> HarmonicProfile(0.50, 0.25, 1.4983, 0.25, 3.5)
                    "Halogen", "Nonmetal" -> HarmonicProfile(0.65, 0.20, 1.2599, 0.15, 5.2)
                    else -> HarmonicProfile(0.60, 0.25, 1.4983, 0.15, 4.8)
                }

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE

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

                playPcmBuffer(pcmBuffer, durationMs)
            } catch (_: Exception) {
                // Ignore audio hardware exceptions on headless/muted environments
            }
        }
    }

    /**
     * Plays a percussive harmonic chord for double ('=') or triple ('#') covalent bonds.
     */
    fun playBondSound(bondToken: String, octaveShift: Int = 0) {
        synthScope.launch {
            try {
                val durationMs = 190
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val pcmBuffer = ShortArray(numSamples)
                val baseHz = 330.0 * 2.0.pow((octaveShift.coerceIn(-2, 4) * 3) / 12.0)
                val isTriple = bondToken == "#"

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 14.0)
                    // Percussive transient + harmonic dyad (double bond) or triad (triple bond)
                    val punch = sin(2.0 * PI * (baseHz * 0.5) * t) * exp(-t * 35.0) * 0.35
                    val root = sin(2.0 * PI * baseHz * t) * 0.40
                    val fifth = sin(2.0 * PI * (baseHz * 1.4983) * t) * 0.30
                    val octaveOrThird = if (isTriple) {
                        sin(2.0 * PI * (baseHz * 1.2599) * t) * 0.25 +
                            sin(2.0 * PI * (baseHz * 2.0) * t) * 0.20
                    } else {
                        0.0
                    }
                    val wave = (punch + root + fifth + octaveOrThird) * env
                    pcmBuffer[i] = (wave * Short.MAX_VALUE * 0.70)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playPcmBuffer(pcmBuffer, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Plays a deep, resonant bass note / kick drum effect for SMILES ring closures (1-9).
     */
    fun playRingClosureSound(ringNumber: Int = 1) {
        synthScope.launch {
            try {
                val durationMs = 220
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val pcmBuffer = ShortArray(numSamples)
                val targetBassHz = 55.0 + (ringNumber.coerceIn(1, 9) - 1) * 5.0

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    // Pitch-drop kick envelope from 160Hz down to targetBassHz
                    val instFreq = targetBassHz + 105.0 * exp(-t * 28.0)
                    val subEnv = exp(-t * 9.5)
                    val fundamental = sin(2.0 * PI * instFreq * t) * 0.75
                    val warmSecondHarmonic = sin(2.0 * PI * (targetBassHz * 2.0) * t) * exp(-t * 14.0) * 0.25
                    val wave = (fundamental + warmSecondHarmonic) * subEnv
                    pcmBuffer[i] = (wave * Short.MAX_VALUE * 0.80)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playPcmBuffer(pcmBuffer, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Plays a short, sparkly high-pitch chime for ions and charge brackets ('+', '-', '[', ']').
     */
    fun playIonChime(token: String) {
        synthScope.launch {
            try {
                val durationMs = 170
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val pcmBuffer = ShortArray(numSamples)
                val baseChimeHz = when (token) {
                    "+" -> 2093.0 // C7 sparkly positive chime
                    "-" -> 1760.0 // A6 crystalline negative chime
                    "[" -> 1567.98 // G6 bracket open chime
                    else -> 2349.32 // D7 bracket close chime
                }

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 18.0)
                    val shimmer = 0.50 * sin(2.0 * PI * baseChimeHz * t) +
                        0.30 * sin(2.0 * PI * (baseChimeHz * 1.5) * t) +
                        0.20 * sin(2.0 * PI * (baseChimeHz * 2.0) * t)
                    pcmBuffer[i] = (shimmer * env * Short.MAX_VALUE * 0.60)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playPcmBuffer(pcmBuffer, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Plays a subtle pitch-shift transition cue when entering '(' or exiting ')' a branch.
     */
    fun playBranchShiftSound(isOpening: Boolean, octaveShift: Int) {
        synthScope.launch {
            try {
                val durationMs = 140
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val pcmBuffer = ShortArray(numSamples)
                val startHz = (440.0 * 2.0.pow((octaveShift.coerceIn(-2, 4) * 3) / 12.0)).coerceIn(220.0, 1760.0)
                val endHz = if (isOpening) startHz * 1.25 else startHz * 0.8

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = i.toDouble() / numSamples
                    val freq = startHz + (endHz - startHz) * progress
                    val env = exp(-t * 20.0)
                    val wave = sin(2.0 * PI * freq * t) * env
                    pcmBuffer[i] = (wave * Short.MAX_VALUE * 0.45)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playPcmBuffer(pcmBuffer, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun playPcmBuffer(pcmBuffer: ShortArray, durationMs: Int) {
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
        delay(durationMs.toLong() + 40L)
        runCatching {
            audioTrack.stop()
            audioTrack.release()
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
    "O" to "Water",
    "[Na+][Cl-]" to "Salt",
    "C(C1C(C(C(O1)O)O)O)O" to "Glucose",
    "CN1C=NC2=C1C(=O)N(C(=O)N2C)C" to "Caffeine",
    "CC(=O)OC1=CC=CC=C1C(=O)O" to "Aspirin"
)

private val TWO_LETTER_ELEMENTS = setOf(
    "He", "Li", "Be", "Ne", "Na", "Mg", "Al", "Si", "Cl", "Ar",
    "Ca", "Sc", "Ti", "Cr", "Mn", "Fe", "Co", "Ni", "Cu", "Zn",
    "Ga", "Ge", "As", "Se", "Br", "Kr", "Rb", "Sr", "Zr", "Nb",
    "Mo", "Tc", "Ru", "Rh", "Pd", "Ag", "Cd", "In", "Sn", "Sb",
    "Te", "Xe", "Cs", "Ba", "La", "Ce", "Pr", "Nd", "Pm", "Sm",
    "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu", "Hf",
    "Ta", "Re", "Os", "Ir", "Pt", "Au", "Hg", "Tl", "Pb", "Bi",
    "Po", "At", "Rn", "Fr", "Ra", "Ac", "Th", "Pa", "Np", "Pu",
    "Am", "Cm", "Bk", "Cf", "Es", "Fm", "Md", "No", "Lr", "Rf",
    "Db", "Sg", "Bh", "Hs", "Mt", "Ds", "Rg", "Cn", "Nh", "Fl",
    "Mc", "Lv", "Ts", "Og"
)

/**
 * Appends an element symbol to the active SMILES sequence string.
 */
fun appendElementToFormula(currentFormula: String, symbol: String): String {
    return "${currentFormula.trim()}$symbol"
}

/**
 * Parses a SMILES string character-by-character into an ordered list of structural
 * and atomic tokens (handling 2-letter elements like Na, Cl, branches '(' and ')',
 * double/triple bonds '=' and '#', ring closures '1'-'9', and ionic tokens '+', '-', '[', ']').
 */
fun parseFormulaToSequence(smiles: String): List<String> {
    if (smiles.isBlank()) return emptyList()
    val tokens = mutableListOf<String>()
    var i = 0
    val input = smiles.trim()

    while (i < input.length) {
        val ch = input[i]
        when {
            ch.isUpperCase() -> {
                if (i + 1 < input.length && input[i + 1].isLowerCase()) {
                    val candidate = "${ch}${input[i + 1]}"
                    if (candidate in TWO_LETTER_ELEMENTS) {
                        tokens.add(candidate)
                        i += 2
                        continue
                    }
                }
                tokens.add(ch.toString())
                i++
            }
            ch.isLowerCase() -> {
                // Support lowercase aromatic SMILES atoms (e.g. c, n, o, s, p, b)
                tokens.add(ch.uppercaseChar().toString())
                i++
            }
            ch == '(' || ch == ')' || ch == '=' || ch == '#' ||
                ch == '+' || ch == '-' || ch == '[' || ch == ']' -> {
                tokens.add(ch.toString())
                i++
            }
            ch in '1'..'9' -> {
                tokens.add(ch.toString())
                i++
            }
            else -> {
                i++
            }
        }
    }
    return tokens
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
    var formulaInput by remember { mutableStateOf("O") }
    var isPlayingSequence by remember { mutableStateOf(false) }
    var activePlayingElementAtomicNumber by remember { mutableStateOf<Int?>(null) }
    var lastPlayedNoteInfo by remember { mutableStateOf<String?>(null) }

    // SMILES Sequencer coroutine driven by `isPlayingSequence`
    LaunchedEffect(isPlayingSequence, isMusicModeActive) {
        if (isPlayingSequence && isMusicModeActive) {
            val sequence = parseFormulaToSequence(formulaInput)
            val elementBySymbol = elements.associateBy { it.symbol }

            if (sequence.isEmpty()) {
                lastPlayedNoteInfo = "No valid SMILES tokens found in \"$formulaInput\""
                isPlayingSequence = false
                activePlayingElementAtomicNumber = null
                return@LaunchedEffect
            }

            var octaveShift = 0

            for ((index, token) in sequence.withIndex()) {
                if (!isPlayingSequence || !isMusicModeActive) break

                val stepPrefix = "Step ${index + 1}/${sequence.size}: "
                when (token) {
                    "(" -> {
                        octaveShift++
                        activePlayingElementAtomicNumber = null
                        lastPlayedNoteInfo = "${stepPrefix}Branch Open '(' → Pitch Shift +$octaveShift"
                        ElementSoundSynth.playBranchShiftSound(isOpening = true, octaveShift = octaveShift)
                    }
                    ")" -> {
                        octaveShift--
                        activePlayingElementAtomicNumber = null
                        lastPlayedNoteInfo = "${stepPrefix}Branch Close ')' → Pitch Shift $octaveShift"
                        ElementSoundSynth.playBranchShiftSound(isOpening = false, octaveShift = octaveShift)
                    }
                    "=", "#" -> {
                        activePlayingElementAtomicNumber = null
                        val bondLabel = if (token == "=") "Double Bond '='" else "Triple Bond '#'"
                        lastPlayedNoteInfo = "$stepPrefix$bondLabel (Harmonic Chord)"
                        ElementSoundSynth.playBondSound(token, octaveShift)
                    }
                    in "1".."9" -> {
                        activePlayingElementAtomicNumber = null
                        val ringNum = token.toIntOrNull() ?: 1
                        lastPlayedNoteInfo = "${stepPrefix}Ring Closure '$token' (Resonant Bass Kick)"
                        ElementSoundSynth.playRingClosureSound(ringNum)
                    }
                    "+", "-", "[", "]" -> {
                        activePlayingElementAtomicNumber = null
                        lastPlayedNoteInfo = "${stepPrefix}Ion / Charge '$token' (Sparkly High Chime)"
                        ElementSoundSynth.playIonChime(token)
                    }
                    else -> {
                        val element = elementBySymbol[token]
                        if (element != null) {
                            activePlayingElementAtomicNumber = element.atomicNumber
                            lastPlayedNoteInfo =
                                "$stepPrefix${ElementSoundSynth.getNoteSummary(element, octaveShift)}"
                            ElementSoundSynth.playElementNote(element, octaveShift)
                        } else {
                            activePlayingElementAtomicNumber = null
                        }
                    }
                }

                // Steady rhythmic delay (200ms per token) for a structural music sequencer feel
                delay(200L)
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
            // 1. Two-Way SMILES Chemical Structure Sequencer & Player Bar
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
                        lastPlayedNoteInfo = "SMILES cleared — type SMILES, paste from MolSketch, or tap elements"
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
                            // Direction 1: Tapping elements appends to SMILES live & plays tone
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
                            ?: "SMILES Structural Sequencer — Type SMILES, select a preset, or press Play",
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
                            text = "Type SMILES (e.g. C=CC, O) or paste from MolSketch...",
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
                                    contentDescription = "Clear SMILES"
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
                        contentDescription = if (isPlayingSequence) "Stop Sequence" else "Play SMILES Sequence"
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
                        contentDescription = "Reset SMILES"
                    )
                }
            }

            // Quick-Preset Chips for Famous SMILES Molecules
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FAMOUS_MOLECULE_PRESETS.forEach { (smiles, label) ->
                    val isSelected = formulaInput.trim() == smiles
                    AssistChip(
                        onClick = { onSelectPreset(smiles) },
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
                        modifier = Modifier.testTag("preset_chip_$label")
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
