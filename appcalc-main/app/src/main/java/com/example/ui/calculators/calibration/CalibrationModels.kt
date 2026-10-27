package com.example.ui.calculators.calibration

import java.util.UUID

/**
 * Represents a known standard calibration point.
 * @param id Unique identifier for the point
 * @param x Concentration (Standard independent variable)
 * @param y Instrument response, absorbance, or peak area (dependent variable)
 */
data class DataPoint(
    val id: String = UUID.randomUUID().toString(),
    val x: Double,
    val y: Double
)

/**
 * Point alias per user requirement.
 */
typealias Point = DataPoint

/**
 * Supported regression curve fit models for standard calibration curves.
 */
enum class FitType(val displayName: String, val formulaTemplate: String) {
    LINEAR("Linear", "y = mx + b"),
    QUADRATIC("Quadratic (2nd Order)", "y = ax² + bx + c"),
    EXPONENTIAL("Exponential", "y = a · e^(bx)")
}

/**
 * Saved calibration curve session for local persistence.
 */
data class CalibrationSession(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val points: List<Point>,
    val fitType: FitType = FitType.LINEAR,
    val transformX: Boolean = false,
    val transformY: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Represents an unknown sample whose concentration (X) is to be determined from its response (Y).
 * @param id Unique identifier
 * @param responseY Measured instrument response (Y)
 * @param calculatedX Determined concentration using model inverse
 */
data class UnknownSample(
    val id: String = UUID.randomUUID().toString(),
    val responseY: Double,
    val calculatedX: Double? = null
)

/**
 * Comprehensive results from calibration regression fitting.
 * Supports Linear, Quadratic (2nd Order), and Exponential models.
 */
data class RegressionResult(
    val fitType: FitType,
    val slope: Double = 0.0,       // m in linear, or b in quadratic / exponential
    val intercept: Double = 0.0,   // b in linear, or c in quadratic, or a in exponential
    val quadraticA: Double = 0.0,  // a in ax² + bx + c
    val rSquared: Double,
    val count: Int,
    val equationString: String = "",
    val transformX: Boolean = false,
    val transformY: Boolean = false
) {
    /**
     * Evaluates y at a given x on the fitted regression curve.
     */
    fun predictY(x: Double): Double {
        return when (fitType) {
            FitType.LINEAR -> slope * x + intercept
            FitType.QUADRATIC -> quadraticA * x * x + slope * x + intercept
            FitType.EXPONENTIAL -> {
                if (intercept > 0.0) intercept * kotlin.math.exp(slope * x) else 0.0
            }
        }
    }

    /**
     * Inverts the fitted model to calculate concentration x from instrument response y.
     */
    fun solveX(y: Double, minX: Double = 0.0, maxX: Double = 100.0): Double? {
        return when (fitType) {
            FitType.LINEAR -> {
                if (slope != 0.0) (y - intercept) / slope else null
            }
            FitType.QUADRATIC -> {
                val a = quadraticA
                val b = slope
                val c = intercept - y
                if (kotlin.math.abs(a) < 1e-12) {
                    if (b != 0.0) -c / b else null
                } else {
                    val disc = b * b - 4 * a * c
                    if (disc < 0.0) null
                    else {
                        val sqrtD = kotlin.math.sqrt(disc)
                        val r1 = (-b + sqrtD) / (2 * a)
                        val r2 = (-b - sqrtD) / (2 * a)
                        val inRange1 = r1 in minX..maxX
                        val inRange2 = r2 in minX..maxX
                        when {
                            inRange1 && !inRange2 -> r1
                            inRange2 && !inRange1 -> r2
                            else -> {
                                val mid = (minX + maxX) / 2.0
                                if (kotlin.math.abs(r1 - mid) <= kotlin.math.abs(r2 - mid)) r1 else r2
                            }
                        }
                    }
                }
            }
            FitType.EXPONENTIAL -> {
                val a = intercept
                val b = slope
                if (a > 0.0 && y > 0.0 && b != 0.0) {
                    kotlin.math.ln(y / a) / b
                } else null
            }
        }
    }
}

