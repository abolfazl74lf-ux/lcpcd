package com.example.ui.project

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.WorkflowStage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectWorkflowScreen(
    onBack: () -> Unit,
    viewModel: ProjectWorkflowViewModel = viewModel()
) {
    val stages by viewModel.stages.collectAsState()
    var selectedStage by remember { mutableStateOf<WorkflowStage?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Project Workflow Mind Map") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (stages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 24.dp),
            ) {
                itemsIndexed(stages) { index, stage ->
                    val isLast = index == stages.size - 1
                    WorkflowNodeItem(
                        stage = stage,
                        isLast = isLast,
                        onClick = { selectedStage = stage }
                    )
                }
            }
        }
    }

    selectedStage?.let { stage ->
        StageEditDialog(
            stage = stage,
            onDismiss = { selectedStage = null },
            onSave = { status, notes ->
                viewModel.updateStage(stage.id, status, notes)
                selectedStage = null
            }
        )
    }
}

@Composable
fun WorkflowNodeItem(stage: WorkflowStage, isLast: Boolean, onClick: () -> Unit) {
    val nodeColor = when (stage.status) {
        "DONE" -> Color(0xFF4CAF50)
        "IN_PROGRESS" -> Color(0xFF2196F3)
        else -> Color.LightGray
    }

    val icon = when (stage.status) {
        "DONE" -> Icons.Default.Check
        "IN_PROGRESS" -> Icons.Default.PlayArrow
        else -> Icons.Default.HourglassEmpty
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Timeline Indicator
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(nodeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (!isLast) {
                Canvas(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .weight(1f)
                ) {
                    drawLine(
                        color = Color.LightGray,
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height),
                        strokeWidth = size.width
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Card Content
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isLast) 0.dp else 24.dp)
                .clickable { onClick() },
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                val statusText = stage.status.replace("_", " ")
                Text(
                    text = "Status: $statusText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = nodeColor,
                    fontWeight = FontWeight.SemiBold
                )
                
                if (stage.notes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stage.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun StageEditDialog(
    stage: WorkflowStage,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var status by remember { mutableStateOf(stage.status) }
    var notes by remember { mutableStateOf(stage.notes) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("Status", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val statuses = listOf("PENDING", "IN_PROGRESS", "DONE")
                    statuses.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt.replace("_", " ")) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onSave(status, notes) }) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
