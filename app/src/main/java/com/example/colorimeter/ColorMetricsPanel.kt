package com.example.colorimeter

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorMetricsPanel(
    result: ColorAnalysisResult?,
    modifier: Modifier = Modifier,
    selectedMode: Int = 0,
    onModeSelected: (Int) -> Unit = {},
    onOpenGallery: () -> Unit = {},
    isImageLoaded: Boolean = false,
    onSaveClick: () -> Unit = {},
    savedCount: Int = 0,
    onHistoryClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val copyToClipboard = { text: String, label: String ->
        clipboardManager.setText(AnnotatedString(text))
        Toast.makeText(context, "Copied $label: $text", Toast.LENGTH_SHORT).show()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("color_metrics_panel"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Persistent Mode Selector Segmented Button Row (Always visible at the top of bottom controls)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_segmented_button_row")
                ) {
                    SegmentedButton(
                        selected = selectedMode == 0,
                        onClick = {
                            if (selectedMode != 0) {
                                onModeSelected(0)
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Live Camera",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedMode == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("tab_live_camera")
                    )
                    SegmentedButton(
                        selected = selectedMode == 1,
                        onClick = {
                            onModeSelected(1)
                            onOpenGallery()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "From Image",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedMode == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("tab_from_image")
                    )
                }

                if (selectedMode == 1) {
                    OutlinedButton(
                        onClick = onOpenGallery,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("bottom_change_image_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Open Gallery",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isImageLoaded) "Change" else "Gallery",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (result == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (selectedMode == 0)
                                "Aim camera at any sample to extract real-time color values"
                            else
                                "Tap 'From Image' or 'Gallery' to import a photo and sample colors",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (savedCount > 0) {
                            OutlinedButton(
                                onClick = onHistoryClick,
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("history_count_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Saved Measurements ($savedCount)", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            } else {
                // Determine high-contrast text color for the dominant swatch
                val textColorOnSwatch = if (result.lab.first > 55.0) Color.Black else Color.White

                // 2. Dominant Preview Strip: slim horizontal color swatch at the top
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { copyToClipboard(result.hex, "HEX") }
                        .testTag("dominant_preview_strip"),
                    color = result.color,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = textColorOnSwatch.copy(alpha = 0.25f),
                                modifier = Modifier.size(16.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sampled Color",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = textColorOnSwatch.copy(alpha = 0.85f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = result.hex,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = textColorOnSwatch
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy HEX",
                                modifier = Modifier.size(14.dp),
                                tint = textColorOnSwatch.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // 3. 2x2 Compact Grid Layout for 4 Color Formats (HEX, RGB, HSV, CMYK)
                // Row 1: HEX Card & RGB Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // HEX Card
                    CompactFormatCard(
                        title = "HEX",
                        formattedValue = result.hex,
                        copyPayload = result.hex,
                        modifier = Modifier.weight(1f),
                        onCopy = { copyToClipboard(result.hex, "HEX") }
                    )

                    // RGB Card: R: 63  G: 83  B: 95
                    val rgbComponents = listOf(
                        "R: ${result.rgb.first}",
                        "G: ${result.rgb.second}",
                        "B: ${result.rgb.third}"
                    )
                    val rgbCopy = "rgb(${result.rgb.first}, ${result.rgb.second}, ${result.rgb.third})"
                    CompactFormatCard(
                        title = "RGB",
                        formattedValue = rgbComponents.joinToString("  "),
                        copyPayload = rgbCopy,
                        components = rgbComponents,
                        modifier = Modifier.weight(1f),
                        onCopy = { copyToClipboard(rgbCopy, "RGB") }
                    )
                }

                // Row 2: HSV Card & CMYK Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // HSV Card: H: 202°  S: 34%  V: 37%
                    val hsvComponents = listOf(
                        "H: ${result.hsv.first.roundToInt()}°",
                        "S: ${result.hsv.second.roundToInt()}%",
                        "V: ${result.hsv.third.roundToInt()}%"
                    )
                    val hsvCopy = "hsv(${result.hsv.first.roundToInt()}, ${result.hsv.second.roundToInt()}%, ${result.hsv.third.roundToInt()}%)"
                    CompactFormatCard(
                        title = "HSV",
                        formattedValue = hsvComponents.joinToString("  "),
                        copyPayload = hsvCopy,
                        components = hsvComponents,
                        modifier = Modifier.weight(1f),
                        onCopy = { copyToClipboard(hsvCopy, "HSV") }
                    )

                    // CMYK Card: C: 34%  M: 13%  Y: 0%  K: 63%
                    val cmykComponents = listOf(
                        "C: ${result.cmyk.first}%",
                        "M: ${result.cmyk.second}%",
                        "Y: ${result.cmyk.third}%",
                        "K: ${result.cmyk.fourth}%"
                    )
                    val cmykCopy = "cmyk(${result.cmyk.first}%, ${result.cmyk.second}%, ${result.cmyk.third}%, ${result.cmyk.fourth}%)"
                    CompactFormatCard(
                        title = "CMYK",
                        formattedValue = cmykComponents.joinToString("  "),
                        copyPayload = cmykCopy,
                        components = cmykComponents,
                        modifier = Modifier.weight(1f),
                        onCopy = { copyToClipboard(cmykCopy, "CMYK") }
                    )
                }

                // 4. Action Buttons: Save Measurement & Saved History (like Lux Meter)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSaveClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("save_color_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Save Measurement", style = MaterialTheme.typography.labelMedium)
                    }

                    if (savedCount > 0) {
                        OutlinedButton(
                            onClick = onHistoryClick,
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("history_count_button"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Saved ($savedCount)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactFormatCard(
    title: String,
    formattedValue: String,
    copyPayload: String,
    modifier: Modifier = Modifier,
    components: List<String>? = null,
    onCopy: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCopy() }
            .testTag("color_card_${title.lowercase()}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            // Header with title and copy action button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $title",
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Value label: flexible FlowRow with space-between arrangement to prevent text clipping
            if (components != null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    components.forEach { comp ->
                        Text(
                            text = comp,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = if (components.size >= 4) 10.sp else 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                Text(
                    text = formattedValue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
