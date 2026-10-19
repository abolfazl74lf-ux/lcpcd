import re

with open('app/src/main/java/com/example/ui/components/MeasurementCanvasView.kt', 'r') as f:
    content = f.read()

# Add isAxisLocked and lockedAngle
props = """    var backgroundImage: android.graphics.Bitmap? = null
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
    private var lockedAngle = 0f"""
content = re.sub(r'    var backgroundImage.*?        }', props, content, flags=re.DOTALL)

# Add lock icon paint
paints = """    private val textBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#88000000") // Semi-transparent black
        style = Paint.Style.FILL
    }
    
    private val lockIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9800")
        style = Paint.Style.FILL
    }"""
content = re.sub(r'    private val textBgPaint = Paint\(Paint.ANTI_ALIAS_FLAG\)\.apply \{.*?\}', paints, content, flags=re.DOTALL)

# Disable dragging start when locked
action_down = """                        if (distStart <= tolerance) {
                            if (!isAxisLocked) isDraggingStart = true
                        } else if (distEnd <= tolerance) {
                            isDraggingEnd = true
                        } else if (isTouchInCaliperCorridor(event.x, event.y, startX, startY, currentX, currentY, corridorTolerancePx)) {
                            if (!isAxisLocked) {
                                isDraggingLineBody = true
                                lastTouchX = event.x
                                lastTouchY = event.y
                            }
                        }"""
content = content.replace("""                        if (distStart <= tolerance) {
                            isDraggingStart = true
                        } else if (distEnd <= tolerance) {
                            isDraggingEnd = true
                        } else if (isTouchInCaliperCorridor(event.x, event.y, startX, startY, currentX, currentY, corridorTolerancePx)) {
                            isDraggingLineBody = true
                            lastTouchX = event.x
                            lastTouchY = event.y
                        }""", action_down)

# Update ACTION_MOVE for constrained drag
action_move = """                        if (isDraggingStart) {
                            startX = event.x
                            startY = event.y
                        } else if (isDraggingEnd) {
                            if (isAxisLocked) {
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
                        } else if (isDraggingLineBody) {"""
content = content.replace("""                        if (isDraggingStart) {
                            startX = event.x
                            startY = event.y
                        } else if (isDraggingEnd) {
                            currentX = event.x
                            currentY = event.y
                        } else if (isDraggingLineBody) {""", action_move)

# Draw Lock Indicator
draw_lock = """            if (isDraggingStart) canvas.drawCircle(startX, startY, 40f, highlightPaint)
            if (isDraggingEnd) canvas.drawCircle(currentX, currentY, 40f, highlightPaint)

            if (isAxisLocked) {
                // Draw a lock indicator around start handle
                val lockPaint = Paint(linePaint).apply { color = Color.parseColor("#FF9800"); strokeWidth = 15f }
                canvas.drawCircle(startX, startY, 35f, lockPaint)
            }

            // Outer white outline / inner fill
            canvas.drawCircle(startX, startY, 25f, if (isDraggingStart) activeMarkerPaint else markerPaint)"""
content = content.replace("""            if (isDraggingStart) canvas.drawCircle(startX, startY, 40f, highlightPaint)
            if (isDraggingEnd) canvas.drawCircle(currentX, currentY, 40f, highlightPaint)

            // Outer white outline / inner fill
            canvas.drawCircle(startX, startY, 25f, if (isDraggingStart) activeMarkerPaint else markerPaint)""", draw_lock)

with open('app/src/main/java/com/example/ui/components/MeasurementCanvasView.kt', 'w') as f:
    f.write(content)
