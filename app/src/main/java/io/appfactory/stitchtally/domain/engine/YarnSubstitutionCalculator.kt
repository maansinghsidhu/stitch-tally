package io.appfactory.stitchtally.domain.engine

import androidx.annotation.StringRes
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import kotlin.math.abs
import kotlin.math.ceil

enum class CompatibilityRating(val label: String) {
    EXACT_MATCH("Exact Weight Match"),
    CLOSE_SWATCH("Close Match — Swatch First"),
    HOLD_DOUBLE("Consider Holding Double"),
    MISMATCH("Significant Weight Mismatch"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                EXACT_MATCH -> R.string.compat_exact_match
                CLOSE_SWATCH -> R.string.compat_close_swatch
                HOLD_DOUBLE -> R.string.compat_hold_double
                MISMATCH -> R.string.compat_mismatch
            }
}

data class YarnSubInput(
    val patternWeight: YarnWeightCategory,
    val patternMetersPerSkein: Int,
    val patternSkeinsRequired: Double,
    val patternMetersPer100g: Int = patternWeight.typicalMetersPer100g,
    val subWeight: YarnWeightCategory,
    val subMetersPerSkein: Int,
    val subMetersPer100g: Int = subWeight.typicalMetersPer100g,
    val includeSafetyBuffer: Boolean = true,
)

data class YarnSubResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val totalPatternMeters: Int = 0,
    val adjustedSubMeters: Int = 0,
    val skeinsToBuy: Int = 0,
    val gristRatioPercent: Double = 100.0,
    val compatibility: CompatibilityRating = CompatibilityRating.EXACT_MATCH,
    val drapeGuidance: String = "",
    val patternWeight: YarnWeightCategory = YarnWeightCategory.DK,
    val subWeight: YarnWeightCategory = YarnWeightCategory.DK,
)

/**
 * Pure-Kotlin Yarn Substitution & Total Project Yardage Estimator (Pro Feature).
 * Compares yarn grist (meters per 100g) and calculates exact skeins needed with optional 10% buffer.
 */
object YarnSubstitutionCalculator {
    private const val SAFETY_BUFFER_PERCENT = 110L
    private const val MAX_METERS_PER_SKEIN = 100_000
    private const val MAX_SKEINS_REQUIRED = 10_000.0
    private const val MAX_METERS_PER_100G = 100_000
    private const val MAX_SAFE_TOTAL_METERS = Long.MAX_VALUE / 200L

    fun estimate(input: YarnSubInput): YarnSubResult {
        if (!hasValidPositiveInputs(input)) {
            return YarnSubResult(
                isValid = false,
                errorMessage = "Enter realistic positive skein counts and meterage values.",
            )
        }

        val totalPatternMetersDouble = ceil(input.patternMetersPerSkein.toDouble() * input.patternSkeinsRequired)
        val totalPatternMetersLong =
            totalPatternMetersDouble
                .coerceIn(1.0, MAX_SAFE_TOTAL_METERS.toDouble())
                .toLong()
        val gristRatio = input.subMetersPer100g.toDouble() / input.patternMetersPer100g.toDouble()
        val gristPercent = gristRatio * 100.0

        val adjustedMetersLong =
            if (input.includeSafetyBuffer) {
                ((totalPatternMetersLong * SAFETY_BUFFER_PERCENT) + 99L) / 100L
            } else {
                totalPatternMetersLong
            }
        val adjustedMeters = adjustedMetersLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val skeinsToBuy =
            ceil(adjustedMetersLong.toDouble() / input.subMetersPerSkein.toDouble())
                .coerceIn(1.0, Int.MAX_VALUE.toDouble())
                .toInt()

        val (rating, guidance) = evaluateCompatibility(gristRatio, input.patternWeight, input.subWeight)

        return YarnSubResult(
            isValid = true,
            totalPatternMeters = totalPatternMetersLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            adjustedSubMeters = adjustedMeters,
            skeinsToBuy = skeinsToBuy,
            gristRatioPercent = gristPercent,
            compatibility = rating,
            drapeGuidance = guidance,
            patternWeight = input.patternWeight,
            subWeight = input.subWeight,
        )
    }

    private fun hasValidPositiveInputs(input: YarnSubInput): Boolean {
        val patternValid =
            input.patternMetersPerSkein in 1..MAX_METERS_PER_SKEIN &&
                input.patternSkeinsRequired.isFinite() &&
                input.patternSkeinsRequired > 0.0 &&
                input.patternSkeinsRequired <= MAX_SKEINS_REQUIRED &&
                input.patternMetersPer100g in 1..MAX_METERS_PER_100G
        val subValid =
            input.subMetersPerSkein in 1..MAX_METERS_PER_SKEIN &&
                input.subMetersPer100g in 1..MAX_METERS_PER_100G
        return patternValid && subValid
    }

    private fun evaluateCompatibility(
        gristRatio: Double,
        patternWeight: YarnWeightCategory,
        subWeight: YarnWeightCategory,
    ): Pair<CompatibilityRating, String> {
        val diffFromOne = abs(gristRatio - 1.0)
        return when {
            diffFromOne <= 0.12 && abs(patternWeight.code - subWeight.code) <= 1 ->
                CompatibilityRating.EXACT_MATCH to
                    "Grist closely matches (${(gristRatio * 100).toInt()}%). Expect nearly identical stitch definition."
            gristRatio in 1.75..2.35 ->
                CompatibilityRating.HOLD_DOUBLE to
                    "Substitute yarn is ~2x finer — hold two strands together (double total meterage) to hit gauge."
            diffFromOne <= 0.28 ->
                CompatibilityRating.CLOSE_SWATCH to
                    "Moderate grist difference (${(gristRatio * 100).toInt()}%). Swatch and adjust needle size 0.5 mm."
            else ->
                CompatibilityRating.MISMATCH to
                    "Large weight gap between ${patternWeight.label} and ${subWeight.label}. Recalculate garment gauge."
        }
    }
}
