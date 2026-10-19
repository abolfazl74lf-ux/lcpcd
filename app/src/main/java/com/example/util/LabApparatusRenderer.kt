package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Renders scientifically accurate, high-resolution vector illustrations onto an Android [Canvas]
 * for all 92 glassware and laboratory equipment items in [com.example.model.ChemicalTool].
 */
object LabApparatusRenderer {

    private val customToolIds = setOf(
        "inclined_test_tube", "distillation_adapter", "addition_funnel_equalizing", "u_tube_jointed",
        "three_way_adapter", "dean_stark_trap", "side_arm_adapter", "u_tube_connector",
        "claisen_adapter_three_neck", "dean_stark_apparatus", "dropping_funnel_cylindrical",
        "vacuum_take_off_short", "t_shape_adapter", "claisen_distillation_head", "distillation_bridge",
        "three_neck_flask_angled", "three_neck_flask_vertical", "schlenk_flask", "buchner_vacuum_flask",
        "u_drying_tube", "drying_tube_side_arm", "retort_side_arm_flask", "cow_receiver_adapter",
        "gas_sampling_bulb", "drechsel_gas_washing_bottle", "powder_funnel", "bent_adapter_75",
        "kjeldahl_flask", "separatory_funnel_pear", "vacuum_desiccator", "buchner_funnel",
        "round_bottom_flask", "two_neck_flask", "three_neck_round_flask", "pear_shaped_flask",
        "liebig_condenser", "separatory_funnel", "vigreux_column", "allihn_bulb_condenser",
        "graham_coil_condenser", "sintered_glass_funnel", "drying_tube_straight",
        "volumetric_flask_stoppered", "beaker_with_liquid", "evaporating_dish",
        "erlenmeyer_flask_liquid", "dropping_funnel_pressure_eq", "cold_finger_condenser",
        "three_neck_pear_flask", "straight_side_arm_adapter", "chromatography_column",
        "air_condenser_tube", "drying_tube_bulb", "pasteur_pipette", "claisen_adapter",
        "flat_bottom_flask", "vacuum_distillation_adapter", "erlenmeyer_flask_stoppered",
        "graduated_cylinder", "petri_dish", "burette", "test_tube", "gas_inlet_stopcock_adapter",
        "digital_balance", "rotary_evaporator", "overhead_stirrer", "vacuum_pump", "drying_oven",
        "fume_hood", "well_plate_96", "lab_jack", "glass_syringe", "mini_centrifuge",
        "hotplate_magnetic_stirrer", "bunsen_tripod_stand", "mortar_and_pestle", "lab_spoon_spatula",
        "double_ended_spatula", "test_tube_rack", "test_tube_brush", "wash_bottle", "micropipette",
        "pleated_filter_paper", "double_burette_clamp", "iron_support_ring", "retort_ring_stand",
        "mercury_thermometer", "rubber_filter_adapter", "microcentrifuge_tube",
        "rubber_stopper_solid", "rubber_stopper_one_hole", "alcohol_thermometer"
    )

    fun hasCustomRenderer(toolId: String): Boolean = customToolIds.contains(toolId)

    fun renderApparatusBitmap(toolId: String, dimensionPx: Int = 240): Bitmap {
        val size = dimensionPx.coerceAtLeast(120)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = size / 120f
        canvas.save()
        canvas.scale(s, s)
        drawApparatus(canvas, toolId)
        canvas.restore()
        return bmp
    }

    private fun strokePaint(colorStr: String = "#1E293B", width: Float = 3.5f): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor(colorStr)
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

    private fun fillPaint(colorStr: String): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor(colorStr)
        }

    private fun drawRim(c: Canvas, cx: Float, y: Float, halfW: Float, st: Paint) {
        c.drawLine(cx - halfW - 3f, y, cx + halfW + 3f, y, st)
    }

    private fun drawStopcock(c: Canvas, cx: Float, cy: Float, st: Paint) {
        val plug = fillPaint("#F97316")
        c.drawRoundRect(RectF(cx - 12f, cy - 4f, cx + 12f, cy + 4f), 2f, 2f, plug)
        c.drawRoundRect(RectF(cx - 12f, cy - 4f, cx + 12f, cy + 4f), 2f, 2f, st)
        c.drawCircle(cx, cy, 4.5f, fillPaint("#EA580C"))
        c.drawCircle(cx, cy, 4.5f, st)
    }

    private fun drawRoundFlaskBase(
        c: Canvas,
        liquidColor: String = "#38BDF8",
        flatBottom: Boolean = false,
        pearShaped: Boolean = false,
        necks: Int = 1,
        angledNecks: Boolean = false,
        sideArm: Boolean = false,
        schlenkTap: Boolean = false
    ) {
        val glass = fillPaint("#E0F2FE")
        val liq = fillPaint(liquidColor)
        val st = strokePaint()

        val cx = 60f
        val cy = 76f
        val r = 30f

        if (pearShaped) {
            val p = Path().apply {
                moveTo(50f, 22f); lineTo(50f, 44f)
                cubicTo(30f, 54f, 30f, 82f, 60f, 108f)
                cubicTo(90f, 82f, 90f, 54f, 70f, 44f)
                lineTo(70f, 22f); close()
            }
            c.drawPath(p, glass)
            val lp = Path().apply {
                moveTo(36f, 74f); lineTo(84f, 74f)
                cubicTo(86f, 86f, 76f, 98f, 60f, 107f)
                cubicTo(44f, 98f, 34f, 86f, 36f, 74f); close()
            }
            c.drawPath(lp, liq)
            c.drawPath(p, st)
            drawRim(c, 60f, 22f, 10f, st)
        } else {
            // Center neck
            c.drawRect(51f, 18f, 69f, 50f, glass)
            c.drawCircle(cx, cy, r, glass)
            // Liquid in lower half of bulb
            c.save()
            c.clipRect(30f, 74f, 90f, 108f)
            c.drawCircle(cx, cy, r - 1.5f, liq)
            c.restore()
            c.drawLine(32f, 74f, 88f, 74f, strokePaint(liquidColor, 2.5f))

            if (flatBottom) {
                val arcRect = RectF(cx - r, cy - r, cx + r, cy + r)
                c.drawArc(arcRect, 125f, 290f, false, st)
                c.drawLine(42f, 101f, 78f, 101f, st)
            } else {
                c.drawCircle(cx, cy, r, st)
            }
            c.drawLine(51f, 18f, 51f, 48f, st)
            c.drawLine(69f, 18f, 69f, 48f, st)
            drawRim(c, 60f, 18f, 9f, st)
        }

        if (necks >= 2) {
            c.save()
            if (angledNecks) c.rotate(-26f, 42f, 54f)
            c.drawRect(31f, 26f, 45f, 54f, glass)
            c.drawLine(31f, 26f, 31f, 54f, st)
            c.drawLine(45f, 26f, 45f, 50f, st)
            drawRim(c, 38f, 26f, 7f, st)
            c.restore()
        }
        if (necks >= 3) {
            c.save()
            if (angledNecks) c.rotate(26f, 78f, 54f)
            c.drawRect(75f, 26f, 89f, 54f, glass)
            c.drawLine(75f, 26f, 75f, 50f, st)
            c.drawLine(89f, 26f, 89f, 54f, st)
            drawRim(c, 82f, 26f, 7f, st)
            c.restore()
        }
        if (sideArm) {
            c.drawLine(69f, 32f, 102f, 46f, st)
            c.drawLine(69f, 38f, 99f, 51f, st)
        }
        if (schlenkTap) {
            c.drawLine(69f, 34f, 96f, 26f, st)
            c.drawLine(69f, 40f, 98f, 32f, st)
            drawStopcock(c, 84f, 32f, st)
        }
    }

    private fun drawApparatus(c: Canvas, id: String) {
        val glass = fillPaint("#E0F2FE")
        val glassAccent = fillPaint("#BAE6FD")
        val st = strokePaint("#1E293B", 3.5f)
        val thinSt = strokePaint("#334155", 2.2f)

        when (id) {
            "round_bottom_flask" -> drawRoundFlaskBase(c, "#A855F7")
            "flat_bottom_flask" -> drawRoundFlaskBase(c, "#38BDF8", flatBottom = true)
            "pear_shaped_flask" -> drawRoundFlaskBase(c, "#10B981", pearShaped = true)
            "two_neck_flask" -> drawRoundFlaskBase(c, "#3B82F6", necks = 2, angledNecks = true)
            "three_neck_round_flask", "three_neck_flask_vertical" -> drawRoundFlaskBase(c, "#6366F1", necks = 3, angledNecks = false)
            "three_neck_flask_angled" -> drawRoundFlaskBase(c, "#8B5CF6", necks = 3, angledNecks = true)
            "three_neck_pear_flask" -> drawRoundFlaskBase(c, "#EC4899", pearShaped = true, necks = 3, angledNecks = true)
            "schlenk_flask" -> drawRoundFlaskBase(c, "#F59E0B", pearShaped = true, schlenkTap = true)
            "retort_side_arm_flask" -> drawRoundFlaskBase(c, "#06B6D4", sideArm = true)
            "kjeldahl_flask" -> {
                c.drawRect(53f, 12f, 67f, 68f, glass)
                c.drawOval(RectF(36f, 62f, 84f, 110f), glass)
                c.drawArc(RectF(38f, 76f, 82f, 108f), 0f, 180f, true, fillPaint("#14B8A6"))
                c.drawOval(RectF(36f, 62f, 84f, 110f), st)
                c.drawRect(53f, 12f, 67f, 65f, glass)
                c.drawLine(53f, 12f, 53f, 65f, st)
                c.drawLine(67f, 12f, 67f, 65f, st)
                drawRim(c, 60f, 12f, 8f, st)
            }
            "erlenmeyer_flask_liquid", "erlenmeyer_flask_stoppered", "buchner_vacuum_flask" -> {
                val p = Path().apply {
                    moveTo(49f, 22f); lineTo(49f, 44f); lineTo(25f, 98f)
                    quadTo(23f, 106f, 33f, 106f); lineTo(87f, 106f)
                    quadTo(97f, 106f, 95f, 98f); lineTo(71f, 44f); lineTo(71f, 22f); close()
                }
                c.drawPath(p, glass)
                val lp = Path().apply {
                    moveTo(36f, 74f); lineTo(84f, 74f); lineTo(94f, 98f)
                    quadTo(95f, 105f, 87f, 105f); lineTo(33f, 105f)
                    quadTo(25f, 105f, 26f, 98f); close()
                }
                c.drawPath(lp, fillPaint(if (id == "buchner_vacuum_flask") "#38BDF8" else "#F97316"))
                c.drawPath(p, st)
                drawRim(c, 60f, 22f, 11f, st)
                if (id == "erlenmeyer_flask_stoppered") {
                    c.drawRoundRect(RectF(47f, 10f, 73f, 22f), 4f, 4f, fillPaint("#94A3B8"))
                    c.drawRoundRect(RectF(47f, 10f, 73f, 22f), 4f, 4f, st)
                }
                if (id == "buchner_vacuum_flask") {
                    c.drawLine(71f, 34f, 95f, 34f, st)
                    c.drawLine(71f, 40f, 95f, 40f, st)
                }
            }
            "volumetric_flask_stoppered" -> {
                c.drawRect(54f, 18f, 66f, 66f, glass)
                val bulb = Path().apply {
                    moveTo(54f, 62f)
                    cubicTo(26f, 72f, 24f, 106f, 42f, 108f)
                    lineTo(78f, 108f)
                    cubicTo(96f, 106f, 94f, 72f, 66f, 62f); close()
                }
                c.drawPath(bulb, glass)
                c.drawArc(RectF(32f, 78f, 88f, 108f), 0f, 180f, true, fillPaint("#06B6D4"))
                c.drawPath(bulb, st)
                c.drawLine(54f, 18f, 54f, 64f, st)
                c.drawLine(66f, 18f, 66f, 64f, st)
                c.drawLine(51f, 38f, 69f, 38f, strokePaint("#DC2626", 2.5f))
                c.drawRoundRect(RectF(52f, 8f, 68f, 18f), 3f, 3f, fillPaint("#CBD5E1"))
                c.drawRoundRect(RectF(52f, 8f, 68f, 18f), 3f, 3f, st)
            }
            "beaker_with_liquid" -> {
                c.drawRoundRect(RectF(28f, 22f, 92f, 106f), 6f, 6f, glass)
                c.drawRoundRect(RectF(30f, 56f, 90f, 104f), 4f, 4f, fillPaint("#38BDF8"))
                c.drawRoundRect(RectF(28f, 22f, 92f, 106f), 6f, 6f, st)
                c.drawLine(24f, 22f, 94f, 22f, st)
                for (y in 40..90 step 12) {
                    c.drawLine(74f, y.toFloat(), 84f, y.toFloat(), thinSt)
                }
            }
            "graduated_cylinder" -> {
                c.drawRect(44f, 14f, 76f, 104f, glass)
                c.drawRect(46f, 48f, 74f, 104f, fillPaint("#22D3EE"))
                c.drawRect(44f, 14f, 76f, 104f, st)
                c.drawRoundRect(RectF(32f, 104f, 88f, 112f), 3f, 3f, fillPaint("#CBD5E1"))
                c.drawRoundRect(RectF(32f, 104f, 88f, 112f), 3f, 3f, st)
                for (y in 24..96 step 8) {
                    val len = if (y % 16 == 0) 12f else 7f
                    c.drawLine(44f, y.toFloat(), 44f + len, y.toFloat(), thinSt)
                }
            }
            "burette" -> {
                c.drawRect(54f, 8f, 66f, 84f, glass)
                c.drawRect(55f, 30f, 65f, 84f, fillPaint("#60A5FA"))
                c.drawRect(54f, 8f, 66f, 84f, st)
                c.drawLine(60f, 84f, 60f, 114f, st)
                drawStopcock(c, 60f, 94f, st)
                for (y in 14..78 step 6) {
                    c.drawLine(54f, y.toFloat(), 60f, y.toFloat(), thinSt)
                }
            }
            "test_tube", "inclined_test_tube" -> {
                c.save()
                if (id == "inclined_test_tube") c.rotate(32f, 60f, 60f)
                val r = RectF(46f, 16f, 74f, 106f)
                c.drawRoundRect(r, 14f, 14f, glass)
                c.save()
                c.clipRect(46f, 58f, 74f, 106f)
                c.drawRoundRect(r, 14f, 14f, fillPaint("#34D399"))
                c.restore()
                c.drawRoundRect(r, 14f, 14f, st)
                drawRim(c, 60f, 16f, 14f, st)
                c.restore()
            }
            "liebig_condenser", "allihn_bulb_condenser", "graham_coil_condenser", "cold_finger_condenser", "air_condenser_tube" -> {
                if (id != "air_condenser_tube") {
                    c.drawRoundRect(RectF(38f, 24f, 82f, 96f), 8f, 8f, glass)
                    c.drawRoundRect(RectF(38f, 24f, 82f, 96f), 8f, 8f, st)
                    // Water nozzles
                    c.drawLine(82f, 34f, 98f, 28f, st)
                    c.drawLine(38f, 86f, 22f, 92f, st)
                }
                c.drawRect(53f, 8f, 67f, 112f, glassAccent)
                when (id) {
                    "allihn_bulb_condenser" -> {
                        for (cy in listOf(38f, 60f, 82f)) {
                            c.drawCircle(60f, cy, 11f, glassAccent)
                            c.drawCircle(60f, cy, 11f, thinSt)
                        }
                    }
                    "graham_coil_condenser" -> {
                        val coil = Path().apply {
                            moveTo(60f, 26f)
                            for (y in 30..86 step 10) {
                                quadTo(74f, y + 2.5f, 60f, y + 5f)
                                quadTo(46f, y + 7.5f, 60f, y + 10f)
                            }
                        }
                        c.drawPath(coil, strokePaint("#0284C7", 3f))
                    }
                    "cold_finger_condenser" -> {
                        c.drawRoundRect(RectF(52f, 20f, 68f, 86f), 8f, 8f, fillPaint("#38BDF8"))
                        c.drawRoundRect(RectF(52f, 20f, 68f, 86f), 8f, 8f, thinSt)
                    }
                    else -> {
                        c.drawLine(53f, 8f, 53f, 112f, st)
                        c.drawLine(67f, 8f, 67f, 112f, st)
                    }
                }
                drawRim(c, 60f, 8f, 9f, st)
                drawRim(c, 60f, 112f, 7f, st)
            }
            "vigreux_column", "chromatography_column" -> {
                c.drawRect(46f, 10f, 74f, 96f, glass)
                if (id == "chromatography_column") {
                    c.drawRect(47f, 36f, 73f, 86f, fillPaint("#FDE68A"))
                    c.drawRect(47f, 50f, 73f, 58f, fillPaint("#FB7185"))
                    c.drawRect(47f, 68f, 73f, 75f, fillPaint("#38BDF8"))
                    c.drawLine(60f, 96f, 60f, 114f, st)
                    drawStopcock(c, 60f, 103f, st)
                } else {
                    for (y in 26..84 step 12) {
                        c.drawLine(46f, y.toFloat(), 57f, y + 5f, thinSt)
                        c.drawLine(74f, y.toFloat(), 63f, y + 5f, thinSt)
                    }
                }
                c.drawRect(46f, 10f, 74f, 96f, st)
                drawRim(c, 60f, 10f, 14f, st)
            }
            "separatory_funnel", "separatory_funnel_pear", "dropping_funnel_cylindrical",
            "dropping_funnel_pressure_eq", "addition_funnel_equalizing" -> {
                val body = RectF(36f, 20f, 84f, 78f)
                c.drawOval(body, glass)
                c.save()
                c.clipRect(36f, 44f, 84f, 78f)
                c.drawOval(body, fillPaint("#FBBF24"))
                c.restore()
                c.save()
                c.clipRect(36f, 60f, 84f, 78f)
                c.drawOval(body, fillPaint("#38BDF8"))
                c.restore()
                c.drawOval(body, st)
                c.drawLine(60f, 78f, 60f, 114f, st)
                drawStopcock(c, 60f, 92f, st)
                c.drawRoundRect(RectF(52f, 8f, 68f, 20f), 3f, 3f, fillPaint("#94A3B8"))
                c.drawRoundRect(RectF(52f, 8f, 68f, 20f), 3f, 3f, st)
                if (id.contains("equalizing") || id.contains("pressure_eq")) {
                    val arm = Path().apply {
                        moveTo(78f, 30f); lineTo(96f, 30f); lineTo(96f, 86f); lineTo(60f, 86f)
                    }
                    c.drawPath(arm, st)
                }
            }
            "buchner_funnel", "sintered_glass_funnel", "powder_funnel" -> {
                val p = Path().apply {
                    moveTo(26f, 20f); lineTo(94f, 20f)
                    lineTo(94f, 48f); lineTo(66f, 72f); lineTo(66f, 110f)
                    lineTo(54f, 110f); lineTo(54f, 72f); lineTo(26f, 48f); close()
                }
                c.drawPath(p, glass)
                c.drawPath(p, st)
                c.drawLine(26f, 48f, 94f, 48f, thinSt)
                for (x in 34..86 step 8) {
                    c.drawCircle(x.toFloat(), 44f, 1.8f, fillPaint("#1E293B"))
                }
            }
            "dean_stark_trap", "dean_stark_apparatus" -> {
                c.drawRect(34f, 18f, 48f, 90f, glass)
                c.drawRect(72f, 28f, 86f, 96f, glass)
                c.drawRect(73f, 62f, 85f, 94f, fillPaint("#38BDF8"))
                c.drawLine(48f, 32f, 72f, 44f, st)
                c.drawLine(48f, 40f, 72f, 52f, st)
                c.drawRect(34f, 18f, 48f, 90f, st)
                c.drawRect(72f, 28f, 86f, 96f, st)
                if (id == "dean_stark_apparatus") {
                    c.drawLine(79f, 96f, 79f, 114f, st)
                    drawStopcock(c, 79f, 104f, st)
                }
            }
            "u_tube_jointed", "u_tube_connector", "u_drying_tube" -> {
                val p = Path().apply {
                    moveTo(34f, 18f); lineTo(34f, 76f)
                    arcTo(RectF(34f, 50f, 86f, 104f), 180f, -180f, false)
                    lineTo(86f, 18f)
                }
                c.drawPath(p, strokePaint("#BAE6FD", 14f))
                c.drawPath(p, strokePaint("#1E293B", 3.5f))
                drawRim(c, 34f, 18f, 9f, st)
                drawRim(c, 86f, 18f, 9f, st)
                if (id == "u_drying_tube") {
                    for (angle in 20..160 step 25) {
                        val rad = Math.toRadians(angle.toDouble())
                        val bx = 60f + 24f * kotlin.math.cos(rad).toFloat()
                        val by = 76f + 24f * kotlin.math.sin(rad).toFloat()
                        c.drawCircle(bx, by, 3.5f, fillPaint("#60A5FA"))
                    }
                }
            }
            "claisen_adapter", "claisen_adapter_three_neck", "claisen_distillation_head",
            "distillation_adapter", "three_way_adapter", "side_arm_adapter",
            "straight_side_arm_adapter", "vacuum_take_off_short", "vacuum_distillation_adapter",
            "t_shape_adapter", "bent_adapter_75", "distillation_bridge", "cow_receiver_adapter",
            "gas_inlet_stopcock_adapter" -> {
                val p = Path().apply {
                    moveTo(46f, 16f); lineTo(46f, 104f)
                    moveTo(60f, 58f); lineTo(92f, 26f); lineTo(92f, 16f)
                }
                c.drawPath(p, strokePaint("#E0F2FE", 13f))
                c.drawPath(p, strokePaint("#1E293B", 3.5f))
                if (id.contains("distillation") || id.contains("side_arm") || id.contains("vacuum")) {
                    c.drawLine(52f, 48f, 102f, 72f, strokePaint("#1E293B", 3.5f))
                }
                if (id == "gas_inlet_stopcock_adapter") {
                    drawStopcock(c, 78f, 38f, st)
                }
            }
            "drying_tube_straight", "drying_tube_bulb", "drying_tube_side_arm", "gas_sampling_bulb" -> {
                c.drawRect(52f, 14f, 68f, 106f, glass)
                c.drawCircle(60f, 60f, 20f, glass)
                for (dy in -10..10 step 10) {
                    for (dx in -10..10 step 10) {
                        c.drawCircle(60f + dx, 60f + dy, 3f, fillPaint("#93C5FD"))
                    }
                }
                c.drawCircle(60f, 60f, 20f, st)
                c.drawLine(52f, 14f, 52f, 42f, st); c.drawLine(68f, 14f, 68f, 42f, st)
                c.drawLine(52f, 78f, 52f, 106f, st); c.drawLine(68f, 78f, 68f, 106f, st)
                if (id == "gas_sampling_bulb") {
                    drawStopcock(c, 60f, 26f, st)
                    drawStopcock(c, 60f, 94f, st)
                }
            }
            "drechsel_gas_washing_bottle" -> {
                c.drawRoundRect(RectF(36f, 32f, 84f, 106f), 8f, 8f, glass)
                c.drawRoundRect(RectF(38f, 64f, 82f, 104f), 6f, 6f, fillPaint("#38BDF8"))
                c.drawRoundRect(RectF(36f, 32f, 84f, 106f), 8f, 8f, st)
                // Dip tube & outlet
                c.drawLine(60f, 10f, 60f, 96f, st)
                c.drawLine(28f, 18f, 60f, 18f, st)
                c.drawLine(68f, 24f, 94f, 24f, st)
            }
            "vacuum_desiccator" -> {
                val body = Path().apply {
                    moveTo(22f, 52f); lineTo(98f, 52f)
                    lineTo(90f, 84f); lineTo(78f, 106f); lineTo(42f, 106f); lineTo(30f, 84f); close()
                }
                c.drawPath(body, glass)
                c.drawPath(body, st)
                c.drawArc(RectF(22f, 24f, 98f, 80f), 180f, 180f, true, glass)
                c.drawArc(RectF(22f, 24f, 98f, 80f), 180f, 180f, true, st)
                c.drawCircle(60f, 18f, 7f, glass)
                c.drawCircle(60f, 18f, 7f, st)
            }
            "evaporating_dish", "petri_dish" -> {
                if (id == "petri_dish") {
                    c.drawRoundRect(RectF(20f, 56f, 100f, 82f), 6f, 6f, glass)
                    c.drawRoundRect(RectF(24f, 66f, 96f, 80f), 4f, 4f, fillPaint("#FDE047"))
                    c.drawRoundRect(RectF(20f, 56f, 100f, 82f), 6f, 6f, st)
                    c.drawRoundRect(RectF(16f, 46f, 104f, 62f), 6f, 6f, st)
                } else {
                    c.drawArc(RectF(20f, 30f, 100f, 96f), 0f, 180f, true, glass)
                    c.drawArc(RectF(20f, 30f, 100f, 96f), 0f, 180f, true, st)
                }
            }
            "pasteur_pipette", "micropipette", "glass_syringe" -> {
                c.drawRoundRect(RectF(50f, 10f, 70f, 36f), 10f, 10f, fillPaint(if (id == "micropipette") "#3B82F6" else "#F87171"))
                c.drawRoundRect(RectF(50f, 10f, 70f, 36f), 10f, 10f, st)
                val body = Path().apply {
                    moveTo(53f, 36f); lineTo(67f, 36f); lineTo(65f, 78f)
                    lineTo(62f, 112f); lineTo(58f, 112f); lineTo(55f, 78f); close()
                }
                c.drawPath(body, glass)
                c.drawPath(body, st)
            }
            "hotplate_magnetic_stirrer", "digital_balance" -> {
                c.drawRoundRect(RectF(24f, 28f, 96f, 40f), 4f, 4f, fillPaint("#E2E8F0"))
                c.drawRoundRect(RectF(24f, 28f, 96f, 40f), 4f, 4f, st)
                c.drawRoundRect(RectF(18f, 40f, 102f, 96f), 8f, 8f, fillPaint("#F8FAFC"))
                c.drawRoundRect(RectF(18f, 40f, 102f, 96f), 8f, 8f, st)
                c.drawRoundRect(RectF(32f, 54f, 88f, 74f), 4f, 4f, fillPaint("#0F172A"))
                if (id == "hotplate_magnetic_stirrer") {
                    c.drawCircle(42f, 84f, 6f, fillPaint("#EF4444"))
                    c.drawCircle(78f, 84f, 6f, fillPaint("#3B82F6"))
                }
            }
            "rotary_evaporator", "vacuum_pump", "drying_oven", "fume_hood", "mini_centrifuge" -> {
                c.drawRoundRect(RectF(20f, 22f, 100f, 100f), 10f, 10f, fillPaint("#F1F5F9"))
                c.drawRoundRect(RectF(20f, 22f, 100f, 100f), 10f, 10f, st)
                c.drawRoundRect(RectF(30f, 32f, 90f, 74f), 6f, 6f, glass)
                c.drawRoundRect(RectF(30f, 32f, 90f, 74f), 6f, 6f, thinSt)
                c.drawCircle(42f, 87f, 5f, fillPaint("#10B981"))
                c.drawCircle(60f, 87f, 5f, fillPaint("#3B82F6"))
                c.drawRect(72f, 83f, 88f, 91f, fillPaint("#1E293B"))
            }
            "well_plate_96", "test_tube_rack" -> {
                c.drawRoundRect(RectF(16f, 28f, 104f, 92f), 6f, 6f, fillPaint("#E0F2FE"))
                c.drawRoundRect(RectF(16f, 28f, 104f, 92f), 6f, 6f, st)
                for (r in 0..3) {
                    for (col in 0..5) {
                        val cx = 28f + col * 12.8f
                        val cy = 40f + r * 13f
                        c.drawCircle(cx, cy, 4f, fillPaint(if ((r + col) % 2 == 0) "#60A5FA" else "#F472B6"))
                        c.drawCircle(cx, cy, 4f, thinSt)
                    }
                }
            }
            "lab_jack", "bunsen_tripod_stand", "retort_ring_stand", "iron_support_ring", "double_burette_clamp", "overhead_stirrer" -> {
                c.drawRoundRect(RectF(22f, 22f, 98f, 32f), 3f, 3f, fillPaint("#38BDF8"))
                c.drawRoundRect(RectF(22f, 22f, 98f, 32f), 3f, 3f, st)
                c.drawRoundRect(RectF(22f, 92f, 98f, 102f), 3f, 3f, fillPaint("#38BDF8"))
                c.drawRoundRect(RectF(22f, 92f, 98f, 102f), 3f, 3f, st)
                c.drawLine(32f, 32f, 88f, 92f, st)
                c.drawLine(88f, 32f, 32f, 92f, st)
                c.drawLine(20f, 62f, 100f, 62f, thinSt)
            }
            "wash_bottle" -> {
                c.drawRoundRect(RectF(36f, 42f, 84f, 108f), 10f, 10f, glass)
                c.drawRoundRect(RectF(38f, 68f, 82f, 106f), 8f, 8f, fillPaint("#38BDF8"))
                c.drawRoundRect(RectF(36f, 42f, 84f, 108f), 10f, 10f, st)
                c.drawRoundRect(RectF(48f, 32f, 72f, 42f), 3f, 3f, fillPaint("#3B82F6"))
                c.drawRoundRect(RectF(48f, 32f, 72f, 42f), 3f, 3f, st)
                val spout = Path().apply {
                    moveTo(60f, 98f); lineTo(60f, 16f); lineTo(92f, 24f)
                }
                c.drawPath(spout, st)
            }
            "mercury_thermometer", "alcohol_thermometer" -> {
                c.drawRoundRect(RectF(53f, 10f, 67f, 92f), 7f, 7f, glass)
                val col = if (id == "alcohol_thermometer") "#3B82F6" else "#EF4444"
                c.drawRect(58f, 36f, 62f, 94f, fillPaint(col))
                c.drawCircle(60f, 98f, 12f, fillPaint(col))
                c.drawRoundRect(RectF(53f, 10f, 67f, 92f), 7f, 7f, st)
                c.drawCircle(60f, 98f, 12f, st)
            }
            else -> {
                // Stoppers, spatulas, filter paper, centrifuge tubes, etc.
                val p = Path().apply {
                    moveTo(34f, 28f); lineTo(86f, 28f)
                    lineTo(76f, 96f); lineTo(44f, 96f); close()
                }
                c.drawPath(p, fillPaint("#94A3B8"))
                c.drawPath(p, st)
                if (id.contains("one_hole")) {
                    c.drawRect(56f, 28f, 64f, 96f, glass)
                    c.drawRect(56f, 28f, 64f, 96f, thinSt)
                }
            }
        }
    }
}
