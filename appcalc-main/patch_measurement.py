import re

with open('app/src/main/java/com/example/ui/components/MeasurementCanvasView.kt', 'r') as f:
    content = f.read()

# Replace variables
vars_new = """    var onMeasurementUpdated: ((length: Float?, area: Float?) -> Unit)? = null
    var lastMaskResetTrigger: Int = 0
    var onCalibrationLineDrawn: ((pixelDistance: Float) -> Unit)? = null
    var customPixelsPerUnit: Float? = null
    var measurementUnit: String = "mm"
    
    var imageRotation: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    var backgroundImage: android.graphics.Bitmap? = null"""
content = re.sub(r'    var onMeasurementUpdated.*?var backgroundImage: android.graphics.Bitmap\? = null', vars_new, content, flags=re.DOTALL)

# Replace pixelDistanceToMm
content = content.replace("pixelDistanceToMm", "pixelDistanceToUnit")
content = content.replace("customPixelsPerMm", "customPixelsPerUnit")
content = content.replace("val pixelsPerMm = customPixelsPerUnit ?: (resources.displayMetrics.xdpi / 25.4f)", 
                          "val pixelsPerUnit = customPixelsPerUnit ?: (resources.displayMetrics.xdpi / 25.4f)")
content = content.replace("return pixels / pixelsPerMm", "return pixels / pixelsPerUnit")

# Replace calculatePixelArea logic
area_logic_old = """        val pixelWidthMm = 25.4f / resources.displayMetrics.xdpi
        val pixelHeightMm = 25.4f / resources.displayMetrics.ydpi
        val singlePixelAreaMm2 = pixelWidthMm * pixelHeightMm
        
        calculatedAreaMm2 = coloredPixelCount * singlePixelAreaMm2"""
area_logic_new = """        val pixelArea: Float
        if (customPixelsPerUnit != null) {
            val pixelSize = 1f / customPixelsPerUnit!!
            pixelArea = pixelSize * pixelSize
        } else {
            val pixelWidthMm = 25.4f / resources.displayMetrics.xdpi
            val pixelHeightMm = 25.4f / resources.displayMetrics.ydpi
            pixelArea = pixelWidthMm * pixelHeightMm
        }
        
        calculatedAreaMm2 = coloredPixelCount * pixelArea"""
content = content.replace(area_logic_old, area_logic_new)

# Replace drawing logic
draw_logic_old = """        backgroundImage?.let { bmp ->
            val viewWidth = width.toFloat()
            val viewHeight = height.toFloat()
            val bmpWidth = bmp.width.toFloat()
            val bmpHeight = bmp.height.toFloat()
            if (bmpWidth > 0 && bmpHeight > 0) {
                val scale = kotlin.math.min(viewWidth / bmpWidth, viewHeight / bmpHeight)
                val dx = (viewWidth - bmpWidth * scale) / 2f
                val dy = (viewHeight - bmpHeight * scale) / 2f
                imageMatrix.reset()
                imageMatrix.postScale(scale, scale)
                imageMatrix.postTranslate(dx, dy)
                canvas.drawBitmap(bmp, imageMatrix, backgroundPaint)
            }
        }"""
draw_logic_new = """        backgroundImage?.let { bmp ->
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
        }"""
content = content.replace(draw_logic_old, draw_logic_new)

# Replace LINE string format
content = content.replace('val lengthInMm = pixelDistanceToUnit(pixelDistance)', 'val lengthInUnit = pixelDistanceToUnit(pixelDistance)')
content = content.replace('onMeasurementUpdated?.invoke(lengthInMm, null)', 'onMeasurementUpdated?.invoke(lengthInUnit, null)')
content = content.replace('val measurementText = String.format("%.1f mm", lengthInMm)', 'val measurementText = String.format("%.1f %s", lengthInUnit, measurementUnit)')

# Replace CIRCLE string format
circle_old = """            // Real-world conversion
            val radiusMm = pixelDistanceToUnit(circleRadius)
            val areaMm2 = (Math.PI * radiusMm * radiusMm).toFloat()
            val areaCm2 = areaMm2 / 100.0f
            
            onMeasurementUpdated?.invoke(null, areaMm2)

            val textLine1 = String.format("Radius: %.1f mm", radiusMm)
            val textLine2 = String.format("Area: %.1f mm² (%.2f cm²)", areaMm2, areaCm2)"""
circle_new = """            // Real-world conversion
            val radiusUnit = pixelDistanceToUnit(circleRadius)
            val areaUnit2 = (Math.PI * radiusUnit * radiusUnit).toFloat()
            
            onMeasurementUpdated?.invoke(null, areaUnit2)

            val textLine1 = String.format("Radius: %.1f %s", radiusUnit, measurementUnit)
            val textLine2 = String.format("Area: %.1f %s²", areaUnit2, measurementUnit)"""
content = content.replace(circle_old, circle_new)

# Replace ERASER string format
eraser_old = """            if (currentMaskState == MaskState.ERASING) {
                val areaCm2 = calculatedAreaMm2 / 100f
                val textLine = String.format("Area: %.1f mm² (%.2f cm²)", calculatedAreaMm2, areaCm2)"""
eraser_new = """            if (currentMaskState == MaskState.ERASING) {
                val textLine = String.format("Area: %.1f %s²", calculatedAreaMm2, measurementUnit)"""
content = content.replace(eraser_old, eraser_new)

with open('app/src/main/java/com/example/ui/components/MeasurementCanvasView.kt', 'w') as f:
    f.write(content)
