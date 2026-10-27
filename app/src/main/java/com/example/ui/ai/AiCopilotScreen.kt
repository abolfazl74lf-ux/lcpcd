package com.example.ui.ai

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.AiCopilotMessage
import com.example.data.ai.AiProvidersRegistry
import com.example.data.ai.MessageSender

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCopilotScreen(
    onBack: () -> Unit,
    onNavigateToCalculator: (String) -> Unit = {},
    onNavigateToDualLogger: () -> Unit = {},
    viewModel: AiCopilotViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showEndpointDialog by remember { mutableStateOf(false) }

    // Runtime Audio Recording Permission Launcher
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startVoiceAssistantRecording()
        } else {
            Toast.makeText(context, "Microphone permission is required for the voice assistant", Toast.LENGTH_SHORT).show()
        }
    }

    val triggerVoiceRecording: () -> Unit = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.startVoiceAssistantRecording()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Smooth Compose infinite animations for voice state visuals
    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val waveRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveRotation"
    )

    // Dynamic color transition for the central microphone button based on exact state
    val micButtonColor by animateColorAsState(
        targetValue = when (state.voiceAssistantState) {
            VoiceAssistantState.IDLE -> MaterialTheme.colorScheme.primaryContainer
            VoiceAssistantState.RECORDING -> Color(0xFFEF4444) // Red for Recording Audio...
            VoiceAssistantState.TRANSCRIBING -> Color(0xFFF59E0B) // Amber for Transcribing (STT)...
            VoiceAssistantState.THINKING -> Color(0xFF8B5CF6) // Purple for Thinking (LLM)...
            VoiceAssistantState.SPEAKING -> Color(0xFF06B6D4) // Cyan for Speaking (TTS)...
        },
        animationSpec = tween(400),
        label = "micButtonColor"
    )

    val micIconColor by animateColorAsState(
        targetValue = when (state.voiceAssistantState) {
            VoiceAssistantState.IDLE -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> Color.White
        },
        animationSpec = tween(400),
        label = "micIconColor"
    )

    // Auto-scroll to bottom on new messages
    LaunchedEffect(state.messages.size, state.isGenerating, state.voiceAssistantState) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    // Show toast alerts
    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    val currentProvider = AiProvidersRegistry.get(state.activeProvider)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        modifier = Modifier.clickable { viewModel.setVaultModalOpen(true) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("AI Voice Copilot", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "STT+LLM+TTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            "${currentProvider.name} • ${state.activeModel.ifBlank { currentProvider.defaultModel }} ⚙️",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Endpoint Settings (STT / TTS URLs)
                    IconButton(onClick = { showEndpointDialog = true }) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Voice Endpoints",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Key Vault button
                    IconButton(onClick = { viewModel.setVaultModalOpen(true) }) {
                        Icon(
                            Icons.Default.Key,
                            contentDescription = "API Keys",
                            tint = if (state.hasApiKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Persistent / Dynamic Voice Assistant State Bar (Exact visual state)
            VoiceAssistantStateHeader(
                state = state.voiceAssistantState,
                transcription = state.activeVoiceTranscription,
                recordingDurationSec = state.recordingDurationSec,
                amplitude = state.voiceAmplitude,
                onCancel = { viewModel.cancelVoiceAssistant() },
                onStopRecording = { viewModel.stopVoiceAssistantRecordingAndProcess() },
                onStopSpeaking = { viewModel.stopTts() }
            )

            // BYOK Personal API Key Setup Banner when no user key is configured yet
            AnimatedVisibility(visible = !state.hasApiKey) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("byok_setup_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Use Your Own Personal ${currentProvider.name} Key",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "Every user uses their own personal API key stored privately on their device (no shared developer key is used). Enter your key to start using AI Voice Copilot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.setVaultModalOpen(true) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("open_key_vault_banner_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Enter My API Key",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentProvider.docsUrl))
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Get Free Key ↗",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Conversation Chat Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    AiMessageBubble(
                        message = msg,
                        onNavigateToCalculator = onNavigateToCalculator,
                        onSaveToNotebook = { viewModel.saveMessageToNotebook(msg) }
                    )
                }

                if (state.isGenerating || state.voiceAssistantState == VoiceAssistantState.THINKING) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Thinking (LLM)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Input Controls: Microphone Button & Text Bar
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Central Hands-Free Voice Assistant Controller Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Animated Cloud Voice Assistant Button (Hold to talk or tap to toggle)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("voice_assistant_mic_fab")
                        ) {
                            // Pulsing radar ripple ring when recording or speaking
                            if (state.voiceAssistantState == VoiceAssistantState.RECORDING ||
                                state.voiceAssistantState == VoiceAssistantState.SPEAKING
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(micButtonColor.copy(alpha = 0.28f))
                                )
                            }

                            // Spinning aura ring during transcribing or thinking
                            if (state.voiceAssistantState == VoiceAssistantState.TRANSCRIBING ||
                                state.voiceAssistantState == VoiceAssistantState.THINKING
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(54.dp),
                                    strokeWidth = 2.5.dp,
                                    color = micButtonColor
                                )
                            }

                            // Physical Touchable Mic Button
                            Surface(
                                shape = CircleShape,
                                color = micButtonColor,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .pointerInput(state.voiceAssistantState) {
                                        detectTapGestures(
                                            onPress = {
                                                if (state.voiceAssistantState == VoiceAssistantState.IDLE) {
                                                    triggerVoiceRecording()
                                                    val released = tryAwaitRelease()
                                                    if (released && state.voiceAssistantState == VoiceAssistantState.RECORDING) {
                                                        viewModel.stopVoiceAssistantRecordingAndProcess()
                                                    }
                                                }
                                            },
                                            onTap = {
                                                when (state.voiceAssistantState) {
                                                    VoiceAssistantState.IDLE -> triggerVoiceRecording()
                                                    VoiceAssistantState.RECORDING -> viewModel.stopVoiceAssistantRecordingAndProcess()
                                                    VoiceAssistantState.SPEAKING -> viewModel.stopTts()
                                                    VoiceAssistantState.TRANSCRIBING,
                                                    VoiceAssistantState.THINKING -> viewModel.cancelVoiceAssistant()
                                                }
                                            }
                                        )
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = when (state.voiceAssistantState) {
                                            VoiceAssistantState.IDLE -> Icons.Default.Mic
                                            VoiceAssistantState.RECORDING -> Icons.Default.Stop
                                            VoiceAssistantState.TRANSCRIBING -> Icons.Default.CloudUpload
                                            VoiceAssistantState.THINKING -> Icons.Default.AutoAwesome
                                            VoiceAssistantState.SPEAKING -> Icons.Default.VolumeUp
                                        },
                                        contentDescription = state.voiceAssistantState.displayTitle,
                                        tint = micIconColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        // Text Field for manual typing or prompt editing
                        OutlinedTextField(
                            value = state.currentInput,
                            onValueChange = { viewModel.onInputChanged(it) },
                            placeholder = {
                                Text(
                                    text = when (state.voiceAssistantState) {
                                        VoiceAssistantState.IDLE -> "Press mic or type in Persian/English..."
                                        VoiceAssistantState.RECORDING -> "Listening to Persian speech..."
                                        VoiceAssistantState.TRANSCRIBING -> "Transcribing audio (STT)..."
                                        VoiceAssistantState.THINKING -> "Thinking (LLM)..."
                                        VoiceAssistantState.SPEAKING -> "Speaking answer (TTS)..."
                                    },
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp, max = 110.dp)
                                .testTag("ai_copilot_input_field"),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = micButtonColor,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )

                        // Send Text Prompt Button
                        IconButton(
                            onClick = { viewModel.sendPrompt() },
                            enabled = state.currentInput.isNotBlank() && !state.isGenerating,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.currentInput.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .testTag("ai_copilot_send_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = if (state.currentInput.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
    }

    // AI Providers & Key Vault Dialog Modal
    AiKeyVaultDialog(
        isOpen = state.showVaultModal,
        onDismiss = { viewModel.setVaultModalOpen(false) }
    )

    // Voice Endpoints Configuration Modal
    if (showEndpointDialog) {
        VoiceEndpointsDialog(
            sttUrl = state.sttEndpointUrl,
            ttsUrl = state.ttsEndpointUrl,
            onSave = { stt, tts ->
                viewModel.setSttEndpoint(stt)
                viewModel.setTtsEndpoint(tts)
                showEndpointDialog = false
            },
            onDismiss = { showEndpointDialog = false }
        )
    }
}

/**
 * Top visual feedback banner showing the exact 5 current states:
 * 'Idle', 'Recording Audio...', 'Transcribing (STT)...', 'Thinking (LLM)...', and 'Speaking (TTS)...'
 */
@Composable
private fun VoiceAssistantStateHeader(
    state: VoiceAssistantState,
    transcription: String,
    recordingDurationSec: Int,
    amplitude: Float,
    onCancel: () -> Unit,
    onStopRecording: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    AnimatedVisibility(
        visible = state != VoiceAssistantState.IDLE,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            tonalElevation = 4.dp,
            color = when (state) {
                VoiceAssistantState.IDLE -> MaterialTheme.colorScheme.surface
                VoiceAssistantState.RECORDING -> Color(0xFF450A0A) // Red glow
                VoiceAssistantState.TRANSCRIBING -> Color(0xFF451A03) // Amber glow
                VoiceAssistantState.THINKING -> Color(0xFF2E1065) // Purple glow
                VoiceAssistantState.SPEAKING -> Color(0xFF042F2E) // Cyan glow
            },
            shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Exact state label and indicator badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when (state) {
                                        VoiceAssistantState.IDLE -> Color.Gray
                                        VoiceAssistantState.RECORDING -> Color(0xFFEF4444)
                                        VoiceAssistantState.TRANSCRIBING -> Color(0xFFF59E0B)
                                        VoiceAssistantState.THINKING -> Color(0xFFA855F7)
                                        VoiceAssistantState.SPEAKING -> Color(0xFF10B981)
                                    }
                                )
                        )
                        Text(
                            text = state.displayTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        if (state == VoiceAssistantState.RECORDING) {
                            Text(
                                text = String.format("%02d:%02d", recordingDurationSec / 60, recordingDurationSec % 60),
                                fontSize = 12.sp,
                                color = Color(0xFFFCA5A5),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Action buttons per state
                    when (state) {
                        VoiceAssistantState.RECORDING -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = onCancel) {
                                    Text("Cancel", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                                }
                                Button(
                                    onClick = onStopRecording,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Send Audio", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        VoiceAssistantState.SPEAKING -> {
                            Button(
                                onClick = onStopSpeaking,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop Speaking", color = Color.White, fontSize = 11.sp)
                            }
                        }
                        else -> {
                            TextButton(onClick = onCancel) {
                                Text("Cancel", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Live dynamic waveform animation for Recording Audio...
                if (state == VoiceAssistantState.RECORDING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val barCount = 18
                        for (i in 0 until barCount) {
                            val factor = kotlin.math.sin((i.toFloat() / barCount) * Math.PI).toFloat()
                            val barHeight = (4.dp + (14f * amplitude * factor).dp).coerceAtLeast(3.dp)
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 1.5.dp)
                                    .width(3.dp)
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFF87171))
                            )
                        }
                    }
                }

                // Transcription preview during Thinking / Speaking
                if (transcription.isNotBlank() && (state == VoiceAssistantState.THINKING || state == VoiceAssistantState.SPEAKING)) {
                    Text(
                        text = "«$transcription»",
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Message Card with Persian/English rendering, copy and notebook save actions.
 */
@Composable
fun AiMessageBubble(
    message: AiCopilotMessage,
    onNavigateToCalculator: (String) -> Unit,
    onSaveToNotebook: () -> Unit
) {
    val isUser = message.sender == MessageSender.USER
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    isUser -> MaterialTheme.colorScheme.primary
                    message.isError -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                }
            ),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Voice Lab Copilot",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("AI Lab Voice Note", message.text)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(14.dp))
                            }

                            IconButton(
                                onClick = onSaveToNotebook,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to Notebook", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                if (message.isError) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                } else {
                    CopilotMarkdownContent(
                        content = message.text,
                        isUser = isUser
                    )
                }

                message.suggestedToolRoute?.let { route ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToCalculator(route) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    Icons.Default.Calculate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    message.toolTitle ?: "Open Calculator",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Endpoint Settings Dialog for customizing the online AI Speech-to-Text and Text-to-Speech REST APIs.
 */
@Composable
private fun VoiceEndpointsDialog(
    sttUrl: String,
    ttsUrl: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var sttInput by remember { mutableStateOf(sttUrl) }
    var ttsInput by remember { mutableStateOf(ttsUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Cloud Voice Endpoints", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Configure online REST APIs for Persian Speech-to-Text (STT) and Text-to-Speech (TTS).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = sttInput,
                    onValueChange = { sttInput = it },
                    label = { Text("Speech-to-Text (STT) REST URL") },
                    placeholder = { Text("https://api.openai.com/v1/audio/transcriptions") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = ttsInput,
                    onValueChange = { ttsInput = it },
                    label = { Text("Text-to-Speech (TTS) REST URL") },
                    placeholder = { Text("https://api.example.com/tts?voice=shahrzad&text=") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(sttInput.trim(), ttsInput.trim()) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
