package com.example.ui.calculators.ir.digitizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ir.IrMarker
import kotlin.math.roundToInt

/**
 * Fine-Tuning Nudge Controller (Micro-Adjuster Bar).
 *
 * Placed directly below the spectrum canvas (above the "Analyze Spectrum" button).
 * Solves the high-density coordinate dragging issue where 400 - 4000 cm⁻¹ over screen
 * width makes touch dragging too coarse.
 *
 * Features:
 * - Shows active pin's current wavenumber (e.g. 3180 cm⁻¹).
 * - Micro-step adjustment buttons: [-10], [-1], [+1], [+10] cm⁻¹.
 * - Quick delete button for the selected pin.
 * - Value strictly clamped within [400, 4000] cm⁻¹.
 */
@Composable
fun IrPeakMicroAdjusterBar(
    selectedMarker: IrMarker?,
    onNudgeWavenumber: (markerId: String, deltaCm: Float) -> Unit,
    onDeleteMarker: (markerId: String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {}
) {
    PeakFineTuningBar(
        selectedMarker = selectedMarker,
        onNudge = { delta ->
            selectedMarker?.let { onNudgeWavenumber(it.id, delta.toFloat()) }
        },
        onDelete = {
            selectedMarker?.let { onDeleteMarker(it.id) }
        },
        onClose = onClose,
        modifier = modifier
    )
}

@Composable
private fun NudgeButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .size(width = 38.dp, height = 34.dp)
            .testTag("nudge_button_$label")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
