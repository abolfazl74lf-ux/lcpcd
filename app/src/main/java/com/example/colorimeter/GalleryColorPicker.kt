package com.example.colorimeter

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun GalleryColorPicker(
    onColorExtracted: (ColorAnalysisResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var touchOffset by remember { mutableStateOf<Offset?>(null) }
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
        uri?.let {
            val loadedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, it)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }
            // Ensure ARGB_8888 for safe pixel reading
            bitmap = loadedBitmap.copy(Bitmap.Config.ARGB_8888, true)
            touchOffset = null
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (bitmap == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ImageSearch,
                        contentDescription = "Pick Image",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { launcher.launch("image/*") }) {
                        Text("Select from Gallery")
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(bitmap) {
                            detectTapGestures { offset ->
                                bitmap?.let { bmp ->
                                    val canvasWidth = size.width.toFloat()
                                    val canvasHeight = size.height.toFloat()
                                    val bmpWidth = bmp.width.toFloat()
                                    val bmpHeight = bmp.height.toFloat()

                                    val scale = minOf(canvasWidth / bmpWidth, canvasHeight / bmpHeight)
                                    val scaledWidth = bmpWidth * scale
                                    val scaledHeight = bmpHeight * scale

                                    val left = (canvasWidth - scaledWidth) / 2f
                                    val top = (canvasHeight - scaledHeight) / 2f

                                    if (offset.x >= left && offset.x <= left + scaledWidth &&
                                        offset.y >= top && offset.y <= top + scaledHeight
                                    ) {
                                        val bmpX = ((offset.x - left) / scale)
                                            .toInt()
                                            .coerceIn(0, bmp.width - 1)
                                        val bmpY = ((offset.y - top) / scale)
                                            .toInt()
                                            .coerceIn(0, bmp.height - 1)

                                        val pixel = bmp.getPixel(bmpX, bmpY)
                                        val r = android.graphics.Color.red(pixel)
                                        val g = android.graphics.Color.green(pixel)
                                        val b = android.graphics.Color.blue(pixel)

                                        onColorExtracted(ColorSpaceConverter.fromRgb(r, g, b))
                                        touchOffset = offset
                                    }
                                }
                            }
                        }
                ) {
                    bitmap?.let { bmp ->
                        val canvasWidth = size.width
                        val canvasHeight = size.height
                        val bmpWidth = bmp.width.toFloat()
                        val bmpHeight = bmp.height.toFloat()

                        val scale = minOf(canvasWidth / bmpWidth, canvasHeight / bmpHeight)
                        val scaledWidth = bmpWidth * scale
                        val scaledHeight = bmpHeight * scale

                        val left = (canvasWidth - scaledWidth) / 2f
                        val top = (canvasHeight - scaledHeight) / 2f

                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstSize = IntSize(scaledWidth.toInt(), scaledHeight.toInt()),
                            dstOffset = IntOffset(left.toInt(), top.toInt())
                        )

                        touchOffset?.let { offset ->
                            drawCircle(
                                color = Color.White,
                                radius = 16.dp.toPx(),
                                center = offset,
                                style = Stroke(width = 3.dp.toPx())
                            )
                            drawCircle(
                                color = Color.Black,
                                radius = 16.dp.toPx(),
                                center = offset,
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawCircle(
                                color = Color.Red,
                                radius = 2.dp.toPx(),
                                center = offset
                            )
                        }
                    }
                }
            }
            
            Button(
                onClick = { launcher.launch("image/*") },
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text("Pick Another Image")
            }
        }
    }
}
