package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Offset
import com.example.ui.calculators.ruler.calculateSnappedEndPoint
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class MeasurementMode { LINE, CIRCLE, MASK_ERASER, CALIBRATE }
enum class MaskState { DEFINING_RECT, ERASING }

class MeasurementCanvasView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var currentMode: MeasurementMode = MeasurementMode.LINE
    var onMeasurementUpdated: ((length: Float?, area: Float?) -> Unit)? = null
    var lastMaskResetTrigger: Int = 0
    var onCalibrationLineDrawn: ((pixelDistance: Float) -> Unit)? = null
    var customPixelsPerUnit: Float? = null
    var measurementUnit: String = "mm"
    
    var imageRotation: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    var backgroundImage: android.graphics.Bitmap? = null
        set(value) {
            field = value
            invalidate()
        }

    var isAxisLocked: Boolean = false
        set(value) {
            field = value
            if (value && isLineDrawn) {
                lockedAngle = kotlin.math.atan2((currentY - startY).toDouble(), (currentX - startX).toDouble()).toFloat()
            }
            invalidate()
        }

    var isShiftModifierActive: Boolean = false
        set(value) {
            field = value
            if (value && hasLine && isLineDrawn) {
                val snapped = calculateSnappedEndPoint(
                    start = Offset(startX, startY),
                    current = Offset(currentX, currentY)
                )
                currentX = snapped.x
                currentY = snapped.y
            }
            invalidate()
        }
    private var lockedAngle = 0f

    private var startX = 0f
    private var startY = 0f
    private var currentX = 0f
    private var currentY = 0f
    private var isDrawing = false
    private var hasLine = false
    
    // Line mode dragging state
    private var isLineDrawn = false
    private var isDraggingStart = false
    private var isDraggingEnd = false
    private var isDraggingLineBody = false
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private val TOUCH_TOLERANCE = 80f

    // Circle mode dragging state
    private var isCircleDrawn = false
    private var isDraggingCenter = false
    private var isDraggingRadius = false
    private var circleRadius = 0f

    // Mask Eraser state
    var eraserRadius: Float = 50f
    private var maskBitmap: android.graphics.Bitmap? = null
    private var maskCanvas: Canvas? = null
    private var calculatedAreaMm2 = 0f
    
    private var currentMaskState = MaskState.DEFINING_RECT
    private val rectStartPoint = PointF()
    private val rectEndPoint = PointF()
    private val ERASER_HANDLE_OFFSET = 150f
    
    private val maskBounds = android.graphics.RectF()
    private val handlePosition = PointF()
    private val eraserPosition = PointF()
    
    private val BROOM_LENGTH = 200f
    
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#880099FF")
        style = Paint.Style.FILL
    }
    
    private val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
    }
    
    private val eraserIndicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    
    private val eraserPath = Path()

    private val calibrateLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFC107") // Amber
        strokeWidth = 10f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val calibrateDashedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFC107") // Amber
        strokeWidth = 5f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(15f, 15f), 0f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4CAF50") // Green
        strokeWidth = 10f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val dashedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4CAF50") // Green
        strokeWidth = 5f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(15f, 15f), 0f)
    }

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4CAF50") // Green
        strokeWidth = 10f
        style = Paint.Style.STROKE
    }

    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F44336") // Red
        style = Paint.Style.FILL
    }
    private val activeMarkerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9800") // Orange
        style = Paint.Style.FILL
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#44F44336") // Semi-transparent Red
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 50f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val textBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#88000000") // Semi-transparent black
        style = Paint.Style.FILL
    }
    
    private val lockIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9800")
        style = Paint.Style.FILL
    }

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
    }

    /**
     * Computes the scale ratio between the original Bitmap and the rendered Canvas image bounds
     * (`bitmap.width.toFloat() / renderedImageWidth` assuming ContentScale.Fit).
     */
    fun getImageScaleRatio(): Float {
        val bmp = backgroundImage ?: return 1f
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f) return 1f
        val bmpWidth = bmp.width.toFloat()
        val bmpHeight = bmp.height.toFloat()
        val rotatedBmpWidth = if (imageRotation % 180f != 0f) bmpHeight else bmpWidth
        val rotatedBmpHeight = if (imageRotation % 180f != 0f) bmpWidth else bmpHeight
        if (rotatedBmpWidth <= 0f || rotatedBmpHeight <= 0f) return 1f

        val fitScale = kotlin.math.min(viewWidth / rotatedBmpWidth, viewHeight / rotatedBmpHeight)
        val renderedImageWidth = rotatedBmpWidth * fitScale
        return if (renderedImageWidth > 0f) rotatedBmpWidth / renderedImageWidth else 1f
    }

    private fun pixelDistanceToUnit(pixelDistance: Float): Float {
        return if (customPixelsPerUnit != null) {
            val trueBitmapLength = pixelDistance * getImageScaleRatio()
            trueBitmapLength / customPixelsPerUnit!!
        } else {
            val xdpi = resources.displayMetrics.xdpi
            (pixelDistance / xdpi) * 25.4f
        }
    }

    private fun pixelAreaToMm2(pixels: Int): Float {
        return if (customPixelsPerUnit != null) {
            val imageScaleRatio = getImageScaleRatio()
            val sideUnit = imageScaleRatio / customPixelsPerUnit!!
            pixels * (sideUnit * sideUnit)
        } else {
            val pixelWidthMm = 25.4f / resources.displayMetrics.xdpi
            val pixelHeightMm = 25.4f / resources.displayMetrics.ydpi
            pixels * pixelWidthMm * pixelHeightMm
        }
    }

    private val touchTolerancePx: Float
        get() = 32f * resources.displayMetrics.density

    private val corridorTolerancePx: Float
        get() = 180f * resources.displayMetrics.density

    private fun isTouchInCaliperCorridor(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float, maxDist: Float): Boolean {
        val l2 = (x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2)
        if (l2 == 0f) return false
        val t = ((px - x1) * (x2 - x1) + (py - y1) * (y2 - y1)) / l2
        if (t < 0f || t > 1f) return false
        val projX = x1 + t * (x2 - x1)
        val projY = y1 + t * (y2 - y1)
        return hypot(px - projX, py - projY) <= maxDist
    }

    private fun distanceToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val l2 = (x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2)
        if (l2 == 0f) return hypot(px - x1, py - y1)
        var t = ((px - x1) * (x2 - x1) + (py - y1) * (y2 - y1)) / l2
        t = max(0f, kotlin.math.min(1f, t))
        val projX = x1 + t * (x2 - x1)
        val projY = y1 + t * (y2 - y1)
        return hypot(px - projX, py - projY)
    }

    fun resetMaskArea() {
        if (width <= 0 || height <= 0) return
        
        if (maskBitmap == null) {
            maskBitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            maskCanvas = Canvas(maskBitmap!!)
        }
        
        maskCanvas?.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        
        currentMaskState = MaskState.DEFINING_RECT
        calculatedAreaMm2 = 0f
        
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && maskBitmap == null) {
            resetMaskArea()
        }
    }

    private fun updatePositions(touchX: Float, touchY: Float) {
        handlePosition.set(touchX, touchY)
        val maskCenterX = maskBounds.centerX()
        val maskCenterY = maskBounds.centerY()
        val dx = maskCenterX - touchX
        val dy = maskCenterY - touchY
        val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble())
        val eraserX = touchX + (kotlin.math.cos(angle) * BROOM_LENGTH).toFloat()
        val eraserY = touchY + (kotlin.math.sin(angle) * BROOM_LENGTH).toFloat()
        eraserPosition.set(eraserX, eraserY)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isDrawing = true
                hasLine = true
                
                if (currentMode == MeasurementMode.LINE || currentMode == MeasurementMode.CALIBRATE) {
                    if (isLineDrawn) {
                        val distStart = hypot(event.x - startX, event.y - startY)
                        val distEnd = hypot(event.x - currentX, event.y - currentY)
                        
                        val tolerance = touchTolerancePx
                        if (distStart <= tolerance) {
                            if (!isAxisLocked) isDraggingStart = true
                        } else if (distEnd <= tolerance) {
                            isDraggingEnd = true
                        } else if (isTouchInCaliperCorridor(event.x, event.y, startX, startY, currentX, currentY, corridorTolerancePx)) {
                            if (!isAxisLocked) {
                                isDraggingLineBody = true
                                lastTouchX = event.x
                                lastTouchY = event.y
                            }
                        } else {
                            startX = event.x
                            startY = event.y
                            currentX = event.x
                            currentY = event.y
                            isDraggingEnd = true
                            isLineDrawn = false
                        }
                    } else {
                        startX = event.x
                        startY = event.y
                        currentX = event.x
                        currentY = event.y
                        isDraggingEnd = true
                        isLineDrawn = false
                    }
                } else if (currentMode == MeasurementMode.CIRCLE) {
                    if (isCircleDrawn) {
                        val distCenter = hypot(event.x - startX, event.y - startY)
                        
                        val angle = Math.PI / 4
                        val handleX = startX + circleRadius * cos(angle).toFloat()
                        val handleY = startY + circleRadius * sin(angle).toFloat()
                        val distHandle = hypot(event.x - handleX, event.y - handleY)
                        
                        val tolerance = touchTolerancePx
                        
                        if (distHandle <= tolerance) {
                            isDraggingRadius = true
                        } else if (distCenter <= circleRadius + tolerance) {
                            // Touch inside the circle or very close to center
                            isDraggingCenter = true
                            lastTouchX = event.x
                            lastTouchY = event.y
                        } else {
                            startX = event.x
                            startY = event.y
                            circleRadius = 0f
                            isDraggingRadius = true
                            isCircleDrawn = false
                        }
                    } else {
                        startX = event.x
                        startY = event.y
                        circleRadius = 0f
                        isDraggingRadius = true
                        isCircleDrawn = false
                    }
                } else if (currentMode == MeasurementMode.MASK_ERASER) {
                    currentX = event.x
                    currentY = event.y
                    if (currentMaskState == MaskState.DEFINING_RECT) {
                        rectStartPoint.set(event.x, event.y)
                        rectEndPoint.set(event.x, event.y)
                    } else if (currentMaskState == MaskState.ERASING) {
                        eraserPaint.strokeWidth = eraserRadius * 2
                        eraserPath.reset()
                        updatePositions(event.x, event.y)
                        eraserPath.moveTo(eraserPosition.x, eraserPosition.y)
                    }
                }
                
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDrawing) {
                    if (currentMode == MeasurementMode.LINE || currentMode == MeasurementMode.CALIBRATE) {
                        if (isDraggingStart) {
                            if (isShiftModifierActive) {
                                val snapped = calculateSnappedEndPoint(
                                    start = Offset(currentX, currentY),
                                    current = Offset(event.x, event.y)
                                )
                                startX = snapped.x
                                startY = snapped.y
                            } else {
                                startX = event.x
                                startY = event.y
                            }
                        } else if (isDraggingEnd) {
                            if (isShiftModifierActive) {
                                val snapped = calculateSnappedEndPoint(
                                    start = Offset(startX, startY),
                                    current = Offset(event.x, event.y)
                                )
                                currentX = snapped.x
                                currentY = snapped.y
                            } else if (isAxisLocked) {
                                val dx = event.x - startX
                                val dy = event.y - startY
                                val dirX = kotlin.math.cos(lockedAngle.toDouble()).toFloat()
                                val dirY = kotlin.math.sin(lockedAngle.toDouble()).toFloat()
                                val t = dx * dirX + dy * dirY
                                currentX = startX + t * dirX
                                currentY = startY + t * dirY
                            } else {
                                currentX = event.x
                                currentY = event.y
                            }
                        } else if (isDraggingLineBody) {
                            val dx = event.x - lastTouchX
                            val dy = event.y - lastTouchY
                            startX += dx
                            startY += dy
                            currentX += dx
                            currentY += dy
                            lastTouchX = event.x
                            lastTouchY = event.y
                        }
                    } else if (currentMode == MeasurementMode.CIRCLE) {
                        if (isDraggingCenter) {
                            val dx = event.x - lastTouchX
                            val dy = event.y - lastTouchY
                            startX += dx
                            startY += dy
                            lastTouchX = event.x
                            lastTouchY = event.y
                        } else if (isDraggingRadius) {
                            circleRadius = hypot(event.x - startX, event.y - startY)
                        }
                    } else if (currentMode == MeasurementMode.MASK_ERASER) {
                        currentX = event.x
                        currentY = event.y
                        if (currentMaskState == MaskState.DEFINING_RECT) {
                            rectEndPoint.set(event.x, event.y)
                        } else if (currentMaskState == MaskState.ERASING) {
                            updatePositions(event.x, event.y)
                            eraserPath.lineTo(eraserPosition.x, eraserPosition.y)
                            maskCanvas?.drawPath(eraserPath, eraserPaint)
                            eraserPath.reset()
                            eraserPath.moveTo(eraserPosition.x, eraserPosition.y)
                        }
                    }
                    
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (isDrawing) {
                    if (currentMode == MeasurementMode.LINE || currentMode == MeasurementMode.CALIBRATE) {
                        isDraggingStart = false
                        isDraggingEnd = false
                        isDraggingLineBody = false
                        isLineDrawn = true
                        
                        if (currentMode == MeasurementMode.CALIBRATE) {
                            val pixelDistance = hypot((currentX - startX).toDouble(), (currentY - startY).toDouble()).toFloat()
                            if (pixelDistance > 0) {
                                onCalibrationLineDrawn?.invoke(pixelDistance)
                            }
                        }
                    } else if (currentMode == MeasurementMode.CIRCLE) {
                        isDraggingCenter = false
                        isDraggingRadius = false
                        isCircleDrawn = true
                    } else if (currentMode == MeasurementMode.MASK_ERASER) {
                        currentX = event.x
                        currentY = event.y
                        if (currentMaskState == MaskState.DEFINING_RECT) {
                            rectEndPoint.set(event.x, event.y)
                            val left = Math.min(rectStartPoint.x, rectEndPoint.x)
                            val top = Math.min(rectStartPoint.y, rectEndPoint.y)
                            val right = Math.max(rectStartPoint.x, rectEndPoint.x)
                            val bottom = Math.max(rectStartPoint.y, rectEndPoint.y)
                            maskBounds.set(left, top, right, bottom)
                            maskCanvas?.drawRect(maskBounds, maskPaint)
                            currentMaskState = MaskState.ERASING
                            calculatePixelArea()
                        } else if (currentMaskState == MaskState.ERASING) {
                            updatePositions(event.x, event.y)
                            eraserPath.lineTo(eraserPosition.x, eraserPosition.y)
                            maskCanvas?.drawPath(eraserPath, eraserPaint)
                            eraserPath.reset()
                            calculatePixelArea()
                        }
                    }
                    isDrawing = false
                    invalidate()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun calculatePixelArea() {
        val bitmap = maskBitmap ?: return
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        
        var coloredPixelCount = 0
        for (color in pixels) {
            if (Color.alpha(color) > 0) {
                coloredPixelCount++
            }
        }
        
        val pixelArea: Float
        if (customPixelsPerUnit != null) {
            val imageScaleRatio = getImageScaleRatio()
            val pixelSize = imageScaleRatio / customPixelsPerUnit!!
            pixelArea = pixelSize * pixelSize
        } else {
            val pixelWidthMm = 25.4f / resources.displayMetrics.xdpi
            val pixelHeightMm = 25.4f / resources.displayMetrics.ydpi
            pixelArea = pixelWidthMm * pixelHeightMm
        }
        
        calculatedAreaMm2 = coloredPixelCount * pixelArea
        onMeasurementUpdated?.invoke(null, calculatedAreaMm2)
    }

    private val imageMatrix = android.graphics.Matrix()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        backgroundImage?.let { bmp ->
            val viewWidth = width.toFloat()
            val viewHeight = height.toFloat()
            val bmpWidth = bmp.width.toFloat()
            val bmpHeight = bmp.height.toFloat()
            
            val rotatedBmpWidth = if (imageRotation % 180 != 0f) bmpHeight else bmpWidth
            val rotatedBmpHeight = if (imageRotation % 180 != 0f) bmpWidth else bmpHeight
            
            if (rotatedBmpWidth > 0 && rotatedBmpHeight > 0) {
                val scale = kotlin.math.min(viewWidth / rotatedBmpWidth, viewHeight / rotatedBmpHeight)
                
                imageMatrix.reset()
                imageMatrix.postTranslate(-bmpWidth / 2f, -bmpHeight / 2f)
                imageMatrix.postRotate(imageRotation)
                imageMatrix.postScale(scale, scale)
                imageMatrix.postTranslate(viewWidth / 2f, viewHeight / 2f)
                
                canvas.drawBitmap(bmp, imageMatrix, backgroundPaint)
            }
        }

        if (!hasLine) return

        if (currentMode == MeasurementMode.LINE || currentMode == MeasurementMode.CALIBRATE) {
            val useCalibrateColor = currentMode == MeasurementMode.CALIBRATE
            val currentLinePaint = if (useCalibrateColor) calibrateLinePaint else linePaint
            val currentDashedPaint = if (useCalibrateColor) calibrateDashedLinePaint else dashedLinePaint

            // Draw main line
            canvas.drawLine(startX, startY, currentX, currentY, currentLinePaint)

            val dx = currentX - startX
            val dy = currentY - startY
            val pixelDistance = hypot(dx.toDouble(), dy.toDouble()).toFloat()

            // Draw caliper guides (perpendicular to main line)
            if (pixelDistance > 0) {
                val px = -dy / pixelDistance
                val py = dx / pixelDistance
                val guideLength = 300f // Length of the caliper jaws

                // Start guide
                canvas.drawLine(
                    startX + px * guideLength, startY + py * guideLength,
                    startX - px * guideLength, startY - py * guideLength,
                    currentDashedPaint
                )
                // End guide
                canvas.drawLine(
                    currentX + px * guideLength, currentY + py * guideLength,
                    currentX - px * guideLength, currentY - py * guideLength,
                    currentDashedPaint
                )
            }

            // Draw start and end draggable handles
            // Highlight if active
            if (isDraggingStart) canvas.drawCircle(startX, startY, 40f, highlightPaint)
            if (isDraggingEnd) canvas.drawCircle(currentX, currentY, 40f, highlightPaint)

            if (isAxisLocked) {
                // Draw a lock indicator around start handle
                val lockPaint = Paint(linePaint).apply { color = Color.parseColor("#FF9800"); strokeWidth = 15f }
                canvas.drawCircle(startX, startY, 35f, lockPaint)
            }

            if (isShiftModifierActive) {
                // Draw 45-degree Shift lock halo indicator around both handles
                val shiftPaint = Paint(linePaint).apply { color = Color.parseColor("#2196F3"); strokeWidth = 10f }
                canvas.drawCircle(startX, startY, 35f, shiftPaint)
                canvas.drawCircle(currentX, currentY, 35f, shiftPaint)
            }

            // Outer white outline / inner fill
            canvas.drawCircle(startX, startY, 25f, if (isDraggingStart) activeMarkerPaint else markerPaint)
            canvas.drawCircle(startX, startY, 25f, currentLinePaint) // Optional border
            canvas.drawCircle(currentX, currentY, 25f, if (isDraggingEnd) activeMarkerPaint else markerPaint)
            canvas.drawCircle(currentX, currentY, 25f, currentLinePaint) // Optional border

            if (currentMode == MeasurementMode.LINE) {
                val isImageLoaded = backgroundImage != null
                val xdpi = resources.displayMetrics.xdpi
                fun pxToMm(px: Float): Float = (px / xdpi) * 25.4f

                val measurementText: String
                if (isImageLoaded) {
                    val lengthInUnit = pixelDistanceToUnit(pixelDistance)
                    onMeasurementUpdated?.invoke(lengthInUnit, null)
                    measurementText = String.format(Locale.US, "%.1f %s", lengthInUnit, measurementUnit.ifEmpty { "nm" })
                } else {
                    val mm = pxToMm(pixelDistance)
                    onMeasurementUpdated?.invoke(mm, null)
                    measurementText = if (mm >= 10f) {
                        String.format(Locale.US, "%.1f mm (%.2f cm)", mm, mm / 10f)
                    } else {
                        String.format(Locale.US, "%.1f mm", mm)
                    }
                }

                // Calculate midpoint for text
                val midX = startX + dx / 2
                val midY = startY + dy / 2

                // Text background metrics for precise centering and readability
                val textWidth = textPaint.measureText(measurementText)
                val fontMetrics = textPaint.fontMetrics
                val textHeight = fontMetrics.bottom - fontMetrics.top
                val paddingX = 30f
                val paddingY = 20f

                val bgLeft = midX - textWidth / 2 - paddingX
                val bgRight = midX + textWidth / 2 + paddingX
                val bgTop = midY - textHeight / 2 - paddingY
                val bgBottom = midY + textHeight / 2 + paddingY

                // Draw semi-transparent background to ensure readability over camera or dark screens
                canvas.drawRoundRect(bgLeft, bgTop, bgRight, bgBottom, 20f, 20f, textBgPaint)
                
                // Vertically center text perfectly
                val textBaselineY = midY - (fontMetrics.descent + fontMetrics.ascent) / 2
                canvas.drawText(measurementText, midX, textBaselineY, textPaint)
            } else if (currentMode == MeasurementMode.CALIBRATE) {
                if (pixelDistance > 0) {
                    onCalibrationLineDrawn?.invoke(pixelDistance)
                }
            }
        } else if (currentMode == MeasurementMode.CIRCLE) {
            // Draw hollow circle
            canvas.drawCircle(startX, startY, circleRadius, circlePaint)
            
            val angle = Math.PI / 4
            val edgeX = startX + circleRadius * cos(angle).toFloat()
            val edgeY = startY + circleRadius * sin(angle).toFloat()
            
            val handleX = edgeX
            val handleY = edgeY
            
            // Draw dashed radius line
            canvas.drawLine(startX, startY, handleX, handleY, dashedLinePaint)

            // Draw start (center) and end (control knob) markers
            if (isDraggingCenter) canvas.drawCircle(startX, startY, 40f, highlightPaint)
            if (isDraggingRadius) canvas.drawCircle(handleX, handleY, 40f, highlightPaint)

            canvas.drawCircle(startX, startY, 25f, if (isDraggingCenter) activeMarkerPaint else markerPaint)
            canvas.drawCircle(startX, startY, 25f, linePaint) // Optional border
            canvas.drawCircle(handleX, handleY, 25f, if (isDraggingRadius) activeMarkerPaint else markerPaint)
            canvas.drawCircle(handleX, handleY, 25f, linePaint) // Optional border

            val isImageLoaded = backgroundImage != null
            val xdpi = resources.displayMetrics.xdpi
            fun pxToMm(px: Float): Float = (px / xdpi) * 25.4f

            val textLine1: String
            val textLine2: String

            if (isImageLoaded) {
                // Mode A: Real-world conversion using calibration
                val radiusUnit = pixelDistanceToUnit(circleRadius)
                val areaUnit2 = (Math.PI * radiusUnit * radiusUnit).toFloat()
                onMeasurementUpdated?.invoke(null, areaUnit2)

                textLine1 = String.format(Locale.US, "Radius: %.1f %s", radiusUnit, measurementUnit.ifEmpty { "nm" })
                textLine2 = String.format(Locale.US, "Area: %.1f %s²", areaUnit2, measurementUnit.ifEmpty { "nm" })
            } else {
                // Mode B: Blank Canvas / Physical Ruler using device DPI
                val radiusMm = pxToMm(circleRadius)
                val areaMm2 = (Math.PI * radiusMm * radiusMm).toFloat()
                onMeasurementUpdated?.invoke(null, areaMm2)

                textLine1 = if (radiusMm >= 10f) {
                    String.format(Locale.US, "Radius: %.1f mm (%.2f cm)", radiusMm, radiusMm / 10f)
                } else {
                    String.format(Locale.US, "Radius: %.1f mm", radiusMm)
                }

                textLine2 = if (areaMm2 >= 100f) {
                    String.format(Locale.US, "Area: %.1f mm² (%.2f cm²)", areaMm2, areaMm2 / 100f)
                } else {
                    String.format(Locale.US, "Area: %.1f mm²", areaMm2)
                }
            }

            val fontMetrics = textPaint.fontMetrics
            val textHeight = fontMetrics.bottom - fontMetrics.top
            val textWidth1 = textPaint.measureText(textLine1)
            val textWidth2 = textPaint.measureText(textLine2)
            val maxTextWidth = max(textWidth1, textWidth2)

            val paddingX = 40f
            val paddingY = 25f

            // Position near the center
            val midX = startX
            val midY = startY

            val totalTextHeight = textHeight * 2
            val bgLeft = midX - maxTextWidth / 2 - paddingX
            val bgRight = midX + maxTextWidth / 2 + paddingX
            val bgTop = midY - totalTextHeight / 2 - paddingY
            val bgBottom = midY + totalTextHeight / 2 + paddingY

            canvas.drawRoundRect(bgLeft, bgTop, bgRight, bgBottom, 20f, 20f, textBgPaint)

            val text1Y = midY - textHeight / 2 - (fontMetrics.ascent + fontMetrics.descent) / 2
            val text2Y = midY + textHeight / 2 - (fontMetrics.ascent + fontMetrics.descent) / 2

            canvas.drawText(textLine1, midX, text1Y, textPaint)
            canvas.drawText(textLine2, midX, text2Y, textPaint)
            
        } else if (currentMode == MeasurementMode.MASK_ERASER) {
            maskBitmap?.let {
                canvas.drawBitmap(it, 0f, 0f, null)
            }
            
            if (currentMaskState == MaskState.DEFINING_RECT) {
                if (isDrawing) {
                    val left = Math.min(rectStartPoint.x, currentX)
                    val top = Math.min(rectStartPoint.y, currentY)
                    val right = Math.max(rectStartPoint.x, currentX)
                    val bottom = Math.max(rectStartPoint.y, currentY)
                    
                    // Draw a preview rectangle outline
                    val strokePaint = Paint(linePaint).apply {
                        color = Color.parseColor("#4CAF50")
                    }
                    canvas.drawRect(left, top, right, bottom, strokePaint)
                }
            } else if (currentMaskState == MaskState.ERASING) {
                if (isDrawing) {
                    val eraserX = eraserPosition.x
                    val eraserY = eraserPosition.y
                    
                    // 1. Draw the handle
                    canvas.drawCircle(handlePosition.x, handlePosition.y, 25f, markerPaint)
                    canvas.drawCircle(handlePosition.x, handlePosition.y, 25f, linePaint)
                    
                    // 2. Draw connector & eraser preview
                    canvas.drawLine(handlePosition.x, handlePosition.y, eraserX, eraserY, dashedLinePaint)
                    canvas.drawCircle(eraserX, eraserY, eraserRadius, eraserIndicatorPaint)
                }
            }
            
            if (currentMaskState == MaskState.ERASING) {
                val textLine = String.format("Area: %.1f %s²", calculatedAreaMm2, measurementUnit)
                
                val fontMetrics = textPaint.fontMetrics
                val textHeight = fontMetrics.bottom - fontMetrics.top
                val textWidth = textPaint.measureText(textLine)
                
                val paddingX = 40f
                val paddingY = 25f
                
                val midX = width / 2f
                val midY = 150f
                
                val bgLeft = midX - textWidth / 2 - paddingX
                val bgRight = midX + textWidth / 2 + paddingX
                val bgTop = midY - textHeight / 2 - paddingY
                val bgBottom = midY + textHeight / 2 + paddingY
                
                canvas.drawRoundRect(bgLeft, bgTop, bgRight, bgBottom, 20f, 20f, textBgPaint)
                
                val textBaselineY = midY - (fontMetrics.descent + fontMetrics.ascent) / 2
                canvas.drawText(textLine, midX, textBaselineY, textPaint)
            }
        }
    }
}
