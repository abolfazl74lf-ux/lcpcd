package com.example.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.R
import java.util.UUID

enum class ToolCategory(val title: String) {
    FLASKS("Flasks"),
    CONDENSERS("Condensers & Columns"),
    ADAPTERS("Adapters & Joints"),
    FUNNELS("Funnels"),
    DRYING_TUBES("Drying & Gas Tubes"),
    GENERAL("General & Measuring"),
    MACHINES("Machines & Equipment"),
    HARDWARE("Hardware & Supports"),
    ACCESSORIES("Accessories")
}

data class LabTool(
    val id: String,
    val name: String,
    val iconRes: Int,
    val category: ToolCategory
)

sealed class ChemicalTool(
    val id: String,
    val name: String,
    val category: ToolCategory,
    val iconRes: Int? = null,
    val defaultText: String? = null
) {
    // --- 1. FLASKS (15 items) ---
    object RoundBottomFlask : ChemicalTool("round_bottom_flask", "Round Bottom Flask", ToolCategory.FLASKS, R.drawable.round_bottom_flask)
    object FlatBottomFlask : ChemicalTool("flat_bottom_flask", "Flat Bottom Flask", ToolCategory.FLASKS, R.drawable.flat_bottom_flask)
    object PearShapedFlask : ChemicalTool("pear_shaped_flask", "Pear-Shaped Flask", ToolCategory.FLASKS, R.drawable.pear_shaped_flask)
    object TwoNeckFlask : ChemicalTool("two_neck_flask", "2-Neck Flask", ToolCategory.FLASKS, R.drawable.two_neck_flask)
    object ThreeNeckRoundFlask : ChemicalTool("three_neck_round_flask", "3-Neck Round Flask", ToolCategory.FLASKS, R.drawable.three_neck_round_flask)
    object ThreeNeckFlaskVertical : ChemicalTool("three_neck_flask_vertical", "3-Neck Flask", ToolCategory.FLASKS, R.drawable.three_neck_flask_vertical)
    object ThreeNeckFlaskAngled : ChemicalTool("three_neck_flask_angled", "3-Neck Flask (Angled)", ToolCategory.FLASKS, R.drawable.three_neck_flask_angled)
    object ThreeNeckPearFlask : ChemicalTool("three_neck_pear_flask", "3-Neck Pear Flask", ToolCategory.FLASKS, R.drawable.three_neck_pear_flask)
    object SchlenkFlask : ChemicalTool("schlenk_flask", "Schlenk Flask", ToolCategory.FLASKS, R.drawable.schlenk_flask)
    object BuchnerVacuumFlask : ChemicalTool("buchner_vacuum_flask", "Vacuum Flask", ToolCategory.FLASKS, R.drawable.buchner_vacuum_flask)
    object RetortSideArmFlask : ChemicalTool("retort_side_arm_flask", "Side-Arm Flask", ToolCategory.FLASKS, R.drawable.retort_side_arm_flask)
    object KjeldahlFlask : ChemicalTool("kjeldahl_flask", "Kjeldahl Flask", ToolCategory.FLASKS, R.drawable.kjeldahl_flask)
    object ErlenmeyerFlaskLiquid : ChemicalTool("erlenmeyer_flask_liquid", "Erlenmeyer Flask", ToolCategory.FLASKS, R.drawable.erlenmeyer_flask_liquid)
    object ErlenmeyerFlaskStoppered : ChemicalTool("erlenmeyer_flask_stoppered", "Stoppered Erlenmeyer", ToolCategory.FLASKS, R.drawable.erlenmeyer_flask_stoppered)
    object VolumetricFlaskStoppered : ChemicalTool("volumetric_flask_stoppered", "Volumetric Flask", ToolCategory.FLASKS, R.drawable.volumetric_flask_stoppered)

    // --- 2. CONDENSERS & COLUMNS (7 items) ---
    object LiebigCondenser : ChemicalTool("liebig_condenser", "Liebig Condenser", ToolCategory.CONDENSERS, R.drawable.liebig_condenser)
    object AllihnBulbCondenser : ChemicalTool("allihn_bulb_condenser", "Allihn Condenser", ToolCategory.CONDENSERS, R.drawable.allihn_bulb_condenser)
    object GrahamCoilCondenser : ChemicalTool("graham_coil_condenser", "Graham Condenser", ToolCategory.CONDENSERS, R.drawable.graham_coil_condenser)
    object ColdFingerCondenser : ChemicalTool("cold_finger_condenser", "Cold Finger", ToolCategory.CONDENSERS, R.drawable.cold_finger_condenser)
    object AirCondenserTube : ChemicalTool("air_condenser_tube", "Air Condenser", ToolCategory.CONDENSERS, R.drawable.air_condenser_tube)
    object VigreuxColumn : ChemicalTool("vigreux_column", "Vigreux Column", ToolCategory.CONDENSERS, R.drawable.vigreux_column)
    object ChromatographyColumn : ChemicalTool("chromatography_column", "Chromatography Column", ToolCategory.CONDENSERS, R.drawable.chromatography_column)

    // --- 3. ADAPTERS & JOINTS (18 items) ---
    object DistillationAdapter : ChemicalTool("distillation_adapter", "Distillation Adapter", ToolCategory.ADAPTERS, R.drawable.distillation_adapter)
    object ThreeWayAdapter : ChemicalTool("three_way_adapter", "3-Way Adapter", ToolCategory.ADAPTERS, R.drawable.three_way_adapter)
    object SideArmAdapter : ChemicalTool("side_arm_adapter", "Side-Arm Adapter", ToolCategory.ADAPTERS, R.drawable.side_arm_adapter)
    object StraightSideArmAdapter : ChemicalTool("straight_side_arm_adapter", "Side-Arm Tube", ToolCategory.ADAPTERS, R.drawable.straight_side_arm_adapter)
    object ClaisenAdapter : ChemicalTool("claisen_adapter", "Claisen Adapter", ToolCategory.ADAPTERS, R.drawable.claisen_adapter)
    object ClaisenAdapterThreeNeck : ChemicalTool("claisen_adapter_three_neck", "3-Neck Claisen Adapter", ToolCategory.ADAPTERS, R.drawable.claisen_adapter_three_neck)
    object ClaisenDistillationHead : ChemicalTool("claisen_distillation_head", "Claisen Head", ToolCategory.ADAPTERS, R.drawable.claisen_distillation_head)
    object DistillationBridge : ChemicalTool("distillation_bridge", "Distillation Bridge", ToolCategory.ADAPTERS, R.drawable.distillation_bridge)
    object VacuumDistillationAdapter : ChemicalTool("vacuum_distillation_adapter", "Vacuum Take-Off Adapter", ToolCategory.ADAPTERS, R.drawable.vacuum_distillation_adapter)
    object VacuumTakeOffShort : ChemicalTool("vacuum_take_off_short", "Short Vacuum Adapter", ToolCategory.ADAPTERS, R.drawable.vacuum_take_off_short)
    object CowReceiverAdapter : ChemicalTool("cow_receiver_adapter", "Cow Receiver", ToolCategory.ADAPTERS, R.drawable.cow_receiver_adapter)
    object BentAdapter75 : ChemicalTool("bent_adapter_75", "Bent Adapter (75°)", ToolCategory.ADAPTERS, R.drawable.bent_adapter_75)
    object TShapeAdapter : ChemicalTool("t_shape_adapter", "T-Adapter", ToolCategory.ADAPTERS, R.drawable.t_shape_adapter)
    object UTubeConnector : ChemicalTool("u_tube_connector", "U-Tube Connector", ToolCategory.ADAPTERS, R.drawable.u_tube_connector)
    object UTubeJointed : ChemicalTool("u_tube_jointed", "Jointed U-Tube", ToolCategory.ADAPTERS, R.drawable.u_tube_jointed)
    object DeanStarkTrap : ChemicalTool("dean_stark_trap", "Dean-Stark Trap", ToolCategory.ADAPTERS, R.drawable.dean_stark_trap)
    object DeanStarkApparatus : ChemicalTool("dean_stark_apparatus", "Dean-Stark w/ Tap", ToolCategory.ADAPTERS, R.drawable.dean_stark_apparatus)
    object GasInletStopcockAdapter : ChemicalTool("gas_inlet_stopcock_adapter", "Stopcock Adapter", ToolCategory.ADAPTERS, R.drawable.gas_inlet_stopcock_adapter)

    // --- 4. FUNNELS (8 items) ---
    object AdditionFunnelEqualizing : ChemicalTool("addition_funnel_equalizing", "Addition Funnel", ToolCategory.FUNNELS, R.drawable.addition_funnel_equalizing)
    object DroppingFunnelCylindrical : ChemicalTool("dropping_funnel_cylindrical", "Cylindrical Funnel", ToolCategory.FUNNELS, R.drawable.dropping_funnel_cylindrical)
    object DroppingFunnelPressureEq : ChemicalTool("dropping_funnel_pressure_eq", "Pressure-Eq Funnel", ToolCategory.FUNNELS, R.drawable.dropping_funnel_pressure_eq)
    object SeparatoryFunnel : ChemicalTool("separatory_funnel", "Separatory Funnel", ToolCategory.FUNNELS, R.drawable.separatory_funnel)
    object SeparatoryFunnelPear : ChemicalTool("separatory_funnel_pear", "Separatory Funnel (Pear)", ToolCategory.FUNNELS, R.drawable.separatory_funnel_pear)
    object BuchnerFunnel : ChemicalTool("buchner_funnel", "Buchner Funnel", ToolCategory.FUNNELS, R.drawable.buchner_funnel)
    object SinteredGlassFunnel : ChemicalTool("sintered_glass_funnel", "Sintered Funnel", ToolCategory.FUNNELS, R.drawable.sintered_glass_funnel)
    object PowderFunnel : ChemicalTool("powder_funnel", "Powder Funnel", ToolCategory.FUNNELS, R.drawable.powder_funnel)

    // --- 5. DRYING & GAS TUBES (6 items) ---
    object UDryingTube : ChemicalTool("u_drying_tube", "U-Drying Tube", ToolCategory.DRYING_TUBES, R.drawable.u_drying_tube)
    object DryingTubeStraight : ChemicalTool("drying_tube_straight", "Straight Drying Tube", ToolCategory.DRYING_TUBES, R.drawable.drying_tube_straight)
    object DryingTubeBulb : ChemicalTool("drying_tube_bulb", "Bulb Drying Tube", ToolCategory.DRYING_TUBES, R.drawable.drying_tube_bulb)
    object DryingTubeSideArm : ChemicalTool("drying_tube_side_arm", "Side-Arm Drying Tube", ToolCategory.DRYING_TUBES, R.drawable.drying_tube_side_arm)
    object GasSamplingBulb : ChemicalTool("gas_sampling_bulb", "Gas Sampling Bulb", ToolCategory.DRYING_TUBES, R.drawable.gas_sampling_bulb)
    object DrechselGasWashingBottle : ChemicalTool("drechsel_gas_washing_bottle", "Gas Washing Bottle", ToolCategory.DRYING_TUBES, R.drawable.drechsel_gas_washing_bottle)

    // --- 6. GENERAL & MEASURING (14 items) ---
    object BeakerWithLiquid : ChemicalTool("beaker_with_liquid", "Beaker", ToolCategory.GENERAL, R.drawable.beaker_with_liquid)
    object GraduatedCylinder : ChemicalTool("graduated_cylinder", "Graduated Cylinder", ToolCategory.GENERAL, R.drawable.graduated_cylinder)
    object Burette : ChemicalTool("burette", "Burette", ToolCategory.GENERAL, R.drawable.burette)
    object TestTube : ChemicalTool("test_tube", "Test Tube", ToolCategory.GENERAL, R.drawable.test_tube)
    object InclinedTestTube : ChemicalTool("inclined_test_tube", "Inclined Tube", ToolCategory.GENERAL, R.drawable.inclined_test_tube)
    object EvaporatingDish : ChemicalTool("evaporating_dish", "Evaporating Dish", ToolCategory.GENERAL, R.drawable.evaporating_dish)
    object PetriDish : ChemicalTool("petri_dish", "Petri Dish", ToolCategory.GENERAL, R.drawable.petri_dish)
    object VacuumDesiccator : ChemicalTool("vacuum_desiccator", "Desiccator", ToolCategory.GENERAL, R.drawable.vacuum_desiccator)
    object PasteurPipette : ChemicalTool("pasteur_pipette", "Pasteur Pipette", ToolCategory.GENERAL, R.drawable.pasteur_pipette)
    object Micropipette : ChemicalTool("micropipette", "Micropipette", ToolCategory.GENERAL, R.drawable.micropipette)
    object GlassSyringe : ChemicalTool("glass_syringe", "Syringe", ToolCategory.GENERAL, R.drawable.glass_syringe)
    object MercuryThermometer : ChemicalTool("mercury_thermometer", "Thermometer (Hg)", ToolCategory.GENERAL, R.drawable.mercury_thermometer)
    object AlcoholThermometer : ChemicalTool("alcohol_thermometer", "Thermometer", ToolCategory.GENERAL, R.drawable.alcohol_thermometer)
    object WellPlate96 : ChemicalTool("well_plate_96", "96-Well Plate", ToolCategory.GENERAL, R.drawable.well_plate_96)

    // --- 7. MACHINES & EQUIPMENT (8 items) ---
    object RotaryEvaporator : ChemicalTool("rotary_evaporator", "Rotary Evaporator", ToolCategory.MACHINES, R.drawable.rotary_evaporator)
    object DigitalBalance : ChemicalTool("digital_balance", "Digital Balance", ToolCategory.MACHINES, R.drawable.digital_balance)
    object HotplateMagneticStirrer : ChemicalTool("hotplate_magnetic_stirrer", "Hotplate Stirrer", ToolCategory.MACHINES, R.drawable.hotplate_magnetic_stirrer)
    object OverheadStirrer : ChemicalTool("overhead_stirrer", "Overhead Stirrer", ToolCategory.MACHINES, R.drawable.overhead_stirrer)
    object VacuumPump : ChemicalTool("vacuum_pump", "Vacuum Pump", ToolCategory.MACHINES, R.drawable.vacuum_pump)
    object DryingOven : ChemicalTool("drying_oven", "Drying Oven", ToolCategory.MACHINES, R.drawable.drying_oven)
    object FumeHood : ChemicalTool("fume_hood", "Fume Hood", ToolCategory.MACHINES, R.drawable.fume_hood)
    object MiniCentrifuge : ChemicalTool("mini_centrifuge", "Mini Centrifuge", ToolCategory.MACHINES, R.drawable.mini_centrifuge)

    // --- 8. HARDWARE & SUPPORTS (6 items) ---
    object RetortRingStand : ChemicalTool("retort_ring_stand", "Retort Stand", ToolCategory.HARDWARE, R.drawable.retort_ring_stand)
    object DoubleBuretteClamp : ChemicalTool("double_burette_clamp", "Burette Clamp", ToolCategory.HARDWARE, R.drawable.double_burette_clamp)
    object IronSupportRing : ChemicalTool("iron_support_ring", "Support Ring", ToolCategory.HARDWARE, R.drawable.iron_support_ring)
    object BunsenTripodStand : ChemicalTool("bunsen_tripod_stand", "Tripod Stand", ToolCategory.HARDWARE, R.drawable.bunsen_tripod_stand)
    object LabJack : ChemicalTool("lab_jack", "Lab Jack", ToolCategory.HARDWARE, R.drawable.lab_jack)
    object TestTubeRack : ChemicalTool("test_tube_rack", "Test Tube Rack", ToolCategory.HARDWARE, R.drawable.test_tube_rack)

    // --- 9. ACCESSORIES (10 lab accessories + schematic symbols/labels) ---
    object MortarAndPestle : ChemicalTool("mortar_and_pestle", "Mortar & Pestle", ToolCategory.ACCESSORIES, R.drawable.mortar_and_pestle)
    object LabSpoonSpatula : ChemicalTool("lab_spoon_spatula", "Lab Spoon", ToolCategory.ACCESSORIES, R.drawable.lab_spoon_spatula)
    object DoubleEndedSpatula : ChemicalTool("double_ended_spatula", "Spatula", ToolCategory.ACCESSORIES, R.drawable.double_ended_spatula)
    object TestTubeBrush : ChemicalTool("test_tube_brush", "Tube Brush", ToolCategory.ACCESSORIES, R.drawable.test_tube_brush)
    object WashBottle : ChemicalTool("wash_bottle", "Wash Bottle", ToolCategory.ACCESSORIES, R.drawable.wash_bottle)
    object PleatedFilterPaper : ChemicalTool("pleated_filter_paper", "Filter Paper", ToolCategory.ACCESSORIES, R.drawable.pleated_filter_paper)
    object RubberFilterAdapter : ChemicalTool("rubber_filter_adapter", "Filter Adapter Cone", ToolCategory.ACCESSORIES, R.drawable.rubber_filter_adapter)
    object MicrocentrifugeTube : ChemicalTool("microcentrifuge_tube", "Eppendorf Tube", ToolCategory.ACCESSORIES, R.drawable.microcentrifuge_tube)
    object RubberStopperSolid : ChemicalTool("rubber_stopper_solid", "Rubber Stopper", ToolCategory.ACCESSORIES, R.drawable.rubber_stopper_solid)
    object RubberStopperOneHole : ChemicalTool("rubber_stopper_one_hole", "1-Hole Stopper", ToolCategory.ACCESSORIES, R.drawable.rubber_stopper_one_hole)

    // Reaction Arrows & Schematic Symbols
    object ArrowRight : ChemicalTool("arrow_right", "Reaction Arrow (→)", ToolCategory.ACCESSORIES, R.drawable.arrow)
    object Equilibrium : ChemicalTool("equilibrium", "Equilibrium (⇌)", ToolCategory.ACCESSORIES, R.drawable.equilibrium_arrow)
    object CurvedArrow : ChemicalTool("curved_arrow", "Curved Arrow (↷)", ToolCategory.ACCESSORIES, R.drawable.curved_arrow)
    object PlusSign : ChemicalTool("plus_sign", "Plus Sign (+)", ToolCategory.ACCESSORIES, R.drawable.plus_sign)
    object HeatDelta : ChemicalTool("heat_delta", "Heat Symbol (Δ)", ToolCategory.ACCESSORIES, R.drawable.heat_delta)
    object Benzene : ChemicalTool("benzene", "Benzene Ring", ToolCategory.ACCESSORIES, R.drawable.benzene)
    object Molecule : ChemicalTool("molecule", "Molecule Bond", ToolCategory.ACCESSORIES, R.drawable.molecule)
    object Hazard : ChemicalTool("hazard", "Hazard Diamond", ToolCategory.ACCESSORIES, R.drawable.hazard)
    object TextFormula : ChemicalTool("text_formula", "Formula / Label", ToolCategory.ACCESSORIES, null, "H₂O")
    object ImportedMoleculeTool : ChemicalTool("imported_molecule", "Imported Molecule", ToolCategory.ACCESSORIES)

    companion object {
        val ALL_TOOLS: List<ChemicalTool> = listOf(
            // 1. Flasks (15)
            RoundBottomFlask,
            FlatBottomFlask,
            PearShapedFlask,
            TwoNeckFlask,
            ThreeNeckRoundFlask,
            ThreeNeckFlaskVertical,
            ThreeNeckFlaskAngled,
            ThreeNeckPearFlask,
            SchlenkFlask,
            BuchnerVacuumFlask,
            RetortSideArmFlask,
            KjeldahlFlask,
            ErlenmeyerFlaskLiquid,
            ErlenmeyerFlaskStoppered,
            VolumetricFlaskStoppered,

            // 2. Condensers & Columns (7)
            LiebigCondenser,
            AllihnBulbCondenser,
            GrahamCoilCondenser,
            ColdFingerCondenser,
            AirCondenserTube,
            VigreuxColumn,
            ChromatographyColumn,

            // 3. Adapters & Joints (18)
            DistillationAdapter,
            ThreeWayAdapter,
            SideArmAdapter,
            StraightSideArmAdapter,
            ClaisenAdapter,
            ClaisenAdapterThreeNeck,
            ClaisenDistillationHead,
            DistillationBridge,
            VacuumDistillationAdapter,
            VacuumTakeOffShort,
            CowReceiverAdapter,
            BentAdapter75,
            TShapeAdapter,
            UTubeConnector,
            UTubeJointed,
            DeanStarkTrap,
            DeanStarkApparatus,
            GasInletStopcockAdapter,

            // 4. Funnels (8)
            AdditionFunnelEqualizing,
            DroppingFunnelCylindrical,
            DroppingFunnelPressureEq,
            SeparatoryFunnel,
            SeparatoryFunnelPear,
            BuchnerFunnel,
            SinteredGlassFunnel,
            PowderFunnel,

            // 5. Drying & Gas Tubes (6)
            UDryingTube,
            DryingTubeStraight,
            DryingTubeBulb,
            DryingTubeSideArm,
            GasSamplingBulb,
            DrechselGasWashingBottle,

            // 6. General & Measuring (14)
            BeakerWithLiquid,
            GraduatedCylinder,
            Burette,
            TestTube,
            InclinedTestTube,
            EvaporatingDish,
            PetriDish,
            VacuumDesiccator,
            PasteurPipette,
            Micropipette,
            GlassSyringe,
            MercuryThermometer,
            AlcoholThermometer,
            WellPlate96,

            // 7. Machines & Equipment (8)
            RotaryEvaporator,
            DigitalBalance,
            HotplateMagneticStirrer,
            OverheadStirrer,
            VacuumPump,
            DryingOven,
            FumeHood,
            MiniCentrifuge,

            // 8. Hardware & Supports (6)
            RetortRingStand,
            DoubleBuretteClamp,
            IronSupportRing,
            BunsenTripodStand,
            LabJack,
            TestTubeRack,

            // 9. Accessories (10 + schematic symbols)
            MortarAndPestle,
            LabSpoonSpatula,
            DoubleEndedSpatula,
            TestTubeBrush,
            WashBottle,
            PleatedFilterPaper,
            RubberFilterAdapter,
            MicrocentrifugeTube,
            RubberStopperSolid,
            RubberStopperOneHole,
            ArrowRight,
            Equilibrium,
            CurvedArrow,
            PlusSign,
            HeatDelta,
            Benzene,
            Molecule,
            Hazard,
            TextFormula
        )

        val LAB_TOOLS_92: List<LabTool> = ALL_TOOLS
            .filter { it.iconRes != null && it !in listOf(ArrowRight, Equilibrium, CurvedArrow, PlusSign, HeatDelta, Benzene, Molecule, Hazard) }
            .map { tool ->
                LabTool(
                    id = tool.id,
                    name = tool.name,
                    iconRes = tool.iconRes!!,
                    category = tool.category
                )
            }
    }
}

interface CanvasObject {
    val id: String
    val x: Float
    val y: Float
    val scale: Float
    val rotation: Float
    val alpha: Float
    val isFlippedHorizontally: Boolean
}

typealias LabItem = Sticker

data class Sticker(
    override val id: String = UUID.randomUUID().toString(),
    val tool: ChemicalTool,
    override val x: Float = 0f,
    override val y: Float = 0f,
    override val scale: Float = 1.0f,
    override val rotation: Float = 0f,
    val customText: String = "",
    val tintColor: Color? = null,
    override val isFlippedHorizontally: Boolean = false,
    override val alpha: Float = 1f,
    val arrowLength: Float = 140f,
    val curvature: Float = 50f,
    val customBitmap: ImageBitmap? = null
) : CanvasObject {
    val offsetX: Float get() = x
    val offsetY: Float get() = y
    val isArrow: Boolean get() = tool == ChemicalTool.ArrowRight || tool.id == "arrow_right"
    val isCurvedArrow: Boolean get() = tool == ChemicalTool.CurvedArrow || tool.id == "curved_arrow"
    val isAnyArrow: Boolean get() = isArrow || isCurvedArrow
    val isImportedMolecule: Boolean get() = customBitmap != null || tool == ChemicalTool.ImportedMoleculeTool

    // Arrow coordinate helpers: start point (x1, y1) and end point (x2, y2)
    val startX: Float get() = x
    val startY: Float get() = y
    val startPoint: Offset get() = Offset(x, y)
    val endPoint: Offset
        get() {
            val rad = Math.toRadians(rotation.toDouble())
            val effLength = arrowLength * (if (isFlippedHorizontally) -1f else 1f)
            return Offset(
                x = (x + effLength * kotlin.math.cos(rad)).toFloat(),
                y = (y + effLength * kotlin.math.sin(rad)).toFloat()
            )
        }
    val endX: Float get() = endPoint.x
    val endY: Float get() = endPoint.y

    constructor(
        tool: ChemicalTool,
        offsetX: Float,
        offsetY: Float,
        id: String = UUID.randomUUID().toString(),
        scale: Float = 1.0f,
        rotation: Float = 0f,
        customText: String = "",
        tintColor: Color? = null,
        isFlippedHorizontally: Boolean = false,
        alpha: Float = 1f,
        arrowLength: Float = 140f,
        curvature: Float = 50f,
        customBitmap: ImageBitmap? = null
    ) : this(
        id = id,
        tool = tool,
        x = offsetX,
        y = offsetY,
        scale = scale,
        rotation = rotation,
        customText = customText,
        tintColor = tintColor,
        isFlippedHorizontally = isFlippedHorizontally,
        alpha = alpha,
        arrowLength = arrowLength,
        curvature = curvature,
        customBitmap = customBitmap
    )

    companion object {
        fun fromImportedMolecule(
            bitmap: ImageBitmap,
            x: Float,
            y: Float,
            id: String = UUID.randomUUID().toString(),
            scale: Float = 1.0f,
            rotation: Float = 0f,
            alpha: Float = 1.0f,
            isFlippedHorizontally: Boolean = false
        ): Sticker {
            return Sticker(
                id = id,
                tool = ChemicalTool.ImportedMoleculeTool,
                x = x,
                y = y,
                scale = scale,
                rotation = rotation,
                alpha = alpha,
                isFlippedHorizontally = isFlippedHorizontally,
                customBitmap = bitmap
            )
        }

        fun createArrow(
            startX: Float,
            startY: Float,
            endX: Float,
            endY: Float,
            customText: String = "",
            tintColor: Color? = null,
            alpha: Float = 1f
        ): Sticker {
            val dx = endX - startX
            val dy = endY - startY
            val length = kotlin.math.sqrt(dx * dx + dy * dy).coerceIn(50f, 800f)
            val angleDeg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
            return Sticker(
                tool = ChemicalTool.ArrowRight,
                x = startX,
                y = startY,
                rotation = angleDeg,
                arrowLength = length,
                customText = customText,
                tintColor = tintColor,
                alpha = alpha
            )
        }

        fun createCurvedArrow(
            startX: Float,
            startY: Float,
            endX: Float,
            endY: Float,
            curvature: Float = 50f,
            customText: String = "",
            tintColor: Color? = null,
            alpha: Float = 1f
        ): Sticker {
            val dx = endX - startX
            val dy = endY - startY
            val length = kotlin.math.sqrt(dx * dx + dy * dy).coerceIn(50f, 800f)
            val angleDeg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
            return Sticker(
                tool = ChemicalTool.CurvedArrow,
                x = startX,
                y = startY,
                rotation = angleDeg,
                arrowLength = length,
                curvature = curvature,
                customText = customText,
                tintColor = tintColor,
                alpha = alpha
            )
        }
    }
}

data class SchematicItem(
    val id: String = UUID.randomUUID().toString(),
    val tool: ChemicalTool,
    val position: Offset = Offset.Zero,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val customText: String = "",
    val tintColor: Color? = null,
    val isFlippedHorizontally: Boolean = false,
    val alpha: Float = 1f,
    val arrowLength: Float = 140f,
    val curvature: Float = 50f
) {
    val isArrow: Boolean get() = tool == ChemicalTool.ArrowRight || tool.id == "arrow_right"
    val isCurvedArrow: Boolean get() = tool == ChemicalTool.CurvedArrow || tool.id == "curved_arrow"
    val isAnyArrow: Boolean get() = isArrow || isCurvedArrow
}
