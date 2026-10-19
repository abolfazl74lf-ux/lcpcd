package com.example.ui.wellness.ergonomics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StretchExercise(
    val id: String,
    val name: String,
    val targetMuscles: String,
    val defaultSeconds: Int = 30,
    val instructions: List<String>,
    val ergonomicsCues: String
)

data class ErgonomicRoutine(
    val id: String,
    val title: String,
    val subtitle: String,
    val totalEstimatedMin: Int,
    val exercises: List<StretchExercise>
)

val ERGONOMIC_ROUTINES = listOf(
    ErgonomicRoutine(
        id = "pipette_relief",
        title = "Pipetting Thumb & Forearm Relief",
        subtitle = "Combat carpal tunnel, repetitive thumb strain & flexor fatigue",
        totalEstimatedMin = 2,
        exercises = listOf(
            StretchExercise(
                id = "thumb_pull",
                name = "Opposable Thumb Extension & Pull",
                targetMuscles = "Flexor Pollicis Longus, Thenar Eminence",
                defaultSeconds = 30,
                instructions = listOf(
                    "Extend arm forward with palm facing up.",
                    "Gently use opposite hand to pull thumb downward and backward.",
                    "Hold mild tension without forcing the joint; breathe deeply."
                ),
                ergonomicsCues = "Avoid tight multi-channel plunger gripping; relax thumb between liquid dispensing rounds."
            ),
            StretchExercise(
                id = "prayer_stretch",
                name = "Prayer Wrist Flexor Stretch",
                targetMuscles = "Flexor Carpi Radialis & Ulnaris",
                defaultSeconds = 30,
                instructions = listOf(
                    "Place palms together in front of chest in prayer position.",
                    "Slowly lower hands towards waist while keeping palms pressed together.",
                    "Hold at the point of gentle forearm stretch."
                ),
                ergonomicsCues = "Maintain neutral wrist alignment when aspirating; do not flex wrist past 15 degrees."
            ),
            StretchExercise(
                id = "extensor_press",
                name = "Desk Wrist Extensor Push",
                targetMuscles = "Extensor Carpi Radialis, Extensor Digitorum",
                defaultSeconds = 30,
                instructions = listOf(
                    "Extend arm forward, palm facing downward.",
                    "Bend wrist so fingers point towards the lab bench.",
                    "Use opposite hand to press gently on the back of hand."
                ),
                ergonomicsCues = "Keep elbows supported on armrests or lab bench edge during prolonged serial pipetting."
            ),
            StretchExercise(
                id = "nerve_glide",
                name = "Median Nerve Flossing",
                targetMuscles = "Median Nerve Mobility & Carpal Tunnel Decompression",
                defaultSeconds = 30,
                instructions = listOf(
                    "Make a gentle fist with thumb facing you.",
                    "Open fingers straight up, extend wrist back gently.",
                    "Turn palm upward and tilt head slightly to opposite shoulder."
                ),
                ergonomicsCues = "Take a 30-second microbreak for every 20 minutes of continuous 96-well plate loading."
            )
        )
    ),
    ErgonomicRoutine(
        id = "microscope_reset",
        title = "Microscope Neck & Spine Reset",
        subtitle = "Reverse cervical flexion, hunched shoulders & upper back spasm",
        totalEstimatedMin = 2,
        exercises = listOf(
            StretchExercise(
                id = "chin_tuck",
                name = "Cervical Double Chin Retraction",
                targetMuscles = "Deep Cervical Flexors, Suboccipital Relievers",
                defaultSeconds = 30,
                instructions = listOf(
                    "Sit tall with gaze looking straight ahead.",
                    "Draw chin straight back towards neck as if making a double chin.",
                    "Hold for 3-5 seconds, release, and repeat smoothly."
                ),
                ergonomicsCues = "Adjust microscope eyepieces so you do not need to bend your neck forward more than 10 degrees."
            ),
            StretchExercise(
                id = "ear_shoulder",
                name = "Lateral Neck & Trapezius Drop",
                targetMuscles = "Upper Trapezius, Scalenes",
                defaultSeconds = 30,
                instructions = listOf(
                    "Sit upright and gently drop right ear towards right shoulder.",
                    "Keep left shoulder pinned down towards the floor.",
                    "Switch sides after 15 seconds."
                ),
                ergonomicsCues = "Bring the microscope closer to the bench edge so you don't lean your torso forward."
            ),
            StretchExercise(
                id = "scap_squeeze",
                name = "Scapular Pinch & Chest Opening",
                targetMuscles = "Rhomboids, Middle Trapezius, Pectoralis Minor",
                defaultSeconds = 30,
                instructions = listOf(
                    "Bend elbows to 90 degrees at your sides like a goalpost.",
                    "Draw shoulder blades back and down towards your back pockets.",
                    "Open chest wide and hold for deep breaths."
                ),
                ergonomicsCues = "Pull lab stool closer to oculars; maintain lower back lumbar curve."
            ),
            StretchExercise(
                id = "levator_anchor",
                name = "Levator Scapulae Armpit Glance",
                targetMuscles = "Levator Scapulae (Posterior Neck Corner)",
                defaultSeconds = 30,
                instructions = listOf(
                    "Turn head 45 degrees to the right and look down toward your right armpit.",
                    "Place right hand lightly behind head to apply slight gentle downward overpressure.",
                    "Switch to left side after 15 seconds."
                ),
                ergonomicsCues = "Use eyepiece extension tubes if available to raise ocular viewing height."
            )
        )
    ),
    ErgonomicRoutine(
        id = "hood_lumbar",
        title = "Biosafety Hood Lumbar & Shoulder",
        subtitle = "Release lower back strain from glass sash hunching",
        totalEstimatedMin = 2,
        exercises = listOf(
            StretchExercise(
                id = "standing_extension",
                name = "Standing Lumbar Backward Arch",
                targetMuscles = "Erector Spinae, Iliopsoas, Anterior Hip Flexors",
                defaultSeconds = 30,
                instructions = listOf(
                    "Stand up away from the biosafety cabinet.",
                    "Place hands firmly on lower back/hips for support.",
                    "Gently lean torso backward while exhaling, opening hips forward."
                ),
                ergonomicsCues = "Keep sash at proper certified working height; never rest bare forearms on sharp cabinet grilles."
            ),
            StretchExercise(
                id = "doorframe_open",
                name = "Doorframe / Wall Pectoral Opener",
                targetMuscles = "Pectoralis Major & Anterior Deltoids",
                defaultSeconds = 30,
                instructions = listOf(
                    "Place forearm against a lab doorway or vertical pillar at 90 degrees.",
                    "Step forward with the same leg until a stretch is felt across the chest.",
                    "Switch arms after 15 seconds."
                ),
                ergonomicsCues = "Position pipettes, reagent racks, and waste receptacles within 14 inches of primary reach."
            ),
            StretchExercise(
                id = "cross_body",
                name = "Cross-Body Posterior Capsule Stretch",
                targetMuscles = "Posterior Deltoid, Infraspinatus",
                defaultSeconds = 30,
                instructions = listOf(
                    "Bring right arm horizontally across chest.",
                    "Use left forearm to hook and pull right arm closer to chest.",
                    "Switch arms after 15 seconds."
                ),
                ergonomicsCues = "Do not reach across the cabinet workspace; organize sample flow cleanly from clean to dirty."
            ),
            StretchExercise(
                id = "cat_cow_bench",
                name = "Standing Bench Cat-Cow Spine Waves",
                targetMuscles = "Full Thoracolumbar Spine & Core",
                defaultSeconds = 30,
                instructions = listOf(
                    "Place hands flat on lab bench edge with feet hip-width apart.",
                    "Inhale, arch back, and look slightly up (Cow).",
                    "Exhale, round spine upward, and tuck pelvis (Cat)."
                ),
                ergonomicsCues = "Ensure lab chair height allows feet to rest flat on the floor or adjustable foot ring."
            )
        )
    ),
    ErgonomicRoutine(
        id = "fumehood_standing",
        title = "Fume Hood Leg & Foot Fatigue",
        subtitle = "Relieve hard floor fatigue from hours of standing synthesis",
        totalEstimatedMin = 2,
        exercises = listOf(
            StretchExercise(
                id = "calf_stretch",
                name = "Wall / Bench Calf Step Stretch",
                targetMuscles = "Gastrocnemius & Soleus",
                defaultSeconds = 30,
                instructions = listOf(
                    "Step one foot back with heel pressed flat into the floor.",
                    "Bend front knee forward while keeping back leg straight.",
                    "Switch legs after 15 seconds."
                ),
                ergonomicsCues = "Use a certified bevel-edge anti-fatigue mat when standing at fume hoods for >1 hour."
            ),
            StretchExercise(
                id = "quad_pull",
                name = "Standing Quad & Hip Flexor Pull",
                targetMuscles = "Quadriceps Femoris & Psoas",
                defaultSeconds = 30,
                instructions = listOf(
                    "Hold onto sturdy bench with one hand for balance.",
                    "Grasp opposite ankle behind you and pull heel toward glutes.",
                    "Keep knees together and stand upright without arching lower back."
                ),
                ergonomicsCues = "Wear closed-toe, high-support ergonomic lab shoes with cushioned insoles."
            ),
            StretchExercise(
                id = "toe_spreads",
                name = "Plantar Fascia Stretch & Toe Lifts",
                targetMuscles = "Plantar Fascia & Intrinsic Foot Musculature",
                defaultSeconds = 30,
                instructions = listOf(
                    "Lift all toes off the floor while keeping balls of feet planted.",
                    "Spread toes wide, then press big toe down while keeping other toes elevated.",
                    "Repeat rhythmic pulsing."
                ),
                ergonomicsCues = "Shift weight between feet frequently; consider an elevated foot rest rail."
            ),
            StretchExercise(
                id = "ankle_circles",
                name = "Ankle Mobility Circles & Pumps",
                targetMuscles = "Tibialis Anterior & Peroneals",
                defaultSeconds = 30,
                instructions = listOf(
                    "Lift right foot off floor and make wide slow circles clockwise then counter-clockwise.",
                    "Point and flex foot vigorously 5 times to pump venous blood back up to heart.",
                    "Switch to left foot."
                ),
                ergonomicsCues = "Take short 2-minute walking laps around the lab corridor every hour to promote circulation."
            )
        )
    )
)

data class ErgonomicsUiState(
    val currentRoutine: ErgonomicRoutine = ERGONOMIC_ROUTINES[0],
    val currentExerciseIndex: Int = 0,
    val secondsRemaining: Int = 30,
    val isPlaying: Boolean = false,
    val isCompleted: Boolean = false,
    val totalRoutinesCompleted: Int = 0
)

class ErgonomicsCoachViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ErgonomicsUiState())
    val uiState: StateFlow<ErgonomicsUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun selectRoutine(routine: ErgonomicRoutine) {
        pauseCoach()
        _uiState.update {
            it.copy(
                currentRoutine = routine,
                currentExerciseIndex = 0,
                secondsRemaining = routine.exercises.firstOrNull()?.defaultSeconds ?: 30,
                isPlaying = false,
                isCompleted = false
            )
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            pauseCoach()
        } else {
            startCoach()
        }
    }

    fun startCoach() {
        if (_uiState.value.isCompleted) {
            resetRoutine()
        }
        _uiState.update { it.copy(isPlaying = true) }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsRemaining > 0 && _uiState.value.isPlaying) {
                delay(1000L)
                val nextSec = _uiState.value.secondsRemaining - 1
                if (nextSec <= 0) {
                    val currentIdx = _uiState.value.currentExerciseIndex
                    val exercises = _uiState.value.currentRoutine.exercises
                    if (currentIdx + 1 < exercises.size) {
                        // Move to next stretch
                        val nextIdx = currentIdx + 1
                        _uiState.update {
                            it.copy(
                                currentExerciseIndex = nextIdx,
                                secondsRemaining = exercises[nextIdx].defaultSeconds
                            )
                        }
                    } else {
                        // Completed routine
                        _uiState.update {
                            it.copy(
                                isPlaying = false,
                                isCompleted = true,
                                secondsRemaining = 0,
                                totalRoutinesCompleted = it.totalRoutinesCompleted + 1
                            )
                        }
                        break
                    }
                } else {
                    _uiState.update { it.copy(secondsRemaining = nextSec) }
                }
            }
        }
    }

    fun pauseCoach() {
        timerJob?.cancel()
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun nextExercise() {
        val currentIdx = _uiState.value.currentExerciseIndex
        val exercises = _uiState.value.currentRoutine.exercises
        if (currentIdx + 1 < exercises.size) {
            val nextIdx = currentIdx + 1
            _uiState.update {
                it.copy(
                    currentExerciseIndex = nextIdx,
                    secondsRemaining = exercises[nextIdx].defaultSeconds,
                    isCompleted = false
                )
            }
        }
    }

    fun previousExercise() {
        val currentIdx = _uiState.value.currentExerciseIndex
        val exercises = _uiState.value.currentRoutine.exercises
        if (currentIdx > 0) {
            val prevIdx = currentIdx - 1
            _uiState.update {
                it.copy(
                    currentExerciseIndex = prevIdx,
                    secondsRemaining = exercises[prevIdx].defaultSeconds,
                    isCompleted = false
                )
            }
        }
    }

    fun resetRoutine() {
        pauseCoach()
        val routine = _uiState.value.currentRoutine
        _uiState.update {
            it.copy(
                currentExerciseIndex = 0,
                secondsRemaining = routine.exercises.firstOrNull()?.defaultSeconds ?: 30,
                isPlaying = false,
                isCompleted = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
