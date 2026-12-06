package io.appfactory.stitchtally.domain.engine

import androidx.annotation.StringRes
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class GaugeAdviceType(@StringRes val resId: Int) {
    BLOCK_SWATCH(R.string.gauge_advice_block),
    CLOSE_MATCH(R.string.gauge_advice_match),
    TIGHT_GO_UP(R.string.gauge_advice_tight),
    LOOSE_GO_DOWN(R.string.gauge_advice_loose),
}

enum class WeightHintKey(@StringRes val resId: Int) {
    LACE_FINGERING(R.string.weight_hint_lace_fingering),
    FINGERING_SOCK(R.string.weight_hint_fingering_sock),
    SPORT_SOCK(R.string.weight_hint_sport_sock),
    SPORT_BABY(R.string.weight_hint_sport_baby),
    SPORT_DK(R.string.weight_hint_sport_dk),
    DK(R.string.weight_hint_dk),
    DK_WORSTED(R.string.weight_hint_dk_worsted),
    WORSTED(R.string.weight_hint_worsted),
    WORSTED_ARAN(R.string.weight_hint_worsted_aran),
    ARAN_BULKY(R.string.weight_hint_aran_bulky),
    BULKY(R.string.weight_hint_bulky),
    BULKY_CHUNKY(R.string.weight_hint_bulky_chunky),
    SUPER_BULKY(R.string.weight_hint_super_bulky),
    JUMBO_ROVING(R.string.weight_hint_jumbo_roving),
    JUMBO_ARM_KNIT(R.string.weight_hint_jumbo_arm),
}

data class GaugeCalculationInput(
    val swatchStitches: Double,
    val swatchRows: Double,
    val swatchWidth: Double,
    val swatchHeight: Double,
    val targetWidth: Double,
    val targetLength: Double,
    val patternStitchesPer10Cm: Double? = null,
    val unit: MeasurementUnit = MeasurementUnit.METRIC_CM,
)

data class GaugeCalculationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val stitchesPer10Cm: Double = 0.0,
    val rowsPer10Cm: Double = 0.0,
    val stitchesPer4In: Double = 0.0,
    val rowsPer4In: Double = 0.0,
    val castOnStitches: Int = 0,
    val totalRowsNeeded: Int = 0,
    val gaugeDriftPercent: Double = 0.0,
    val needleAdvice: String = "",
    val adviceType: GaugeAdviceType = GaugeAdviceType.BLOCK_SWATCH,
)

data class NeedleHookSizeEntry(
    val metricMm: Double,
    val usKnitting: String,
    val usCrochet: String,
    val ukSize: String,
    val yarnWeightHint: String,
    val weightHintKey: WeightHintKey,
)

/**
 * Pure-Kotlin Gauge Swatch Estimator & US / Metric / UK Needle & Hook Conversion Chart.
 */
object GaugeAndNeedleCalculator {
    private const val CM_PER_INCH = 2.54
    private const val REFERENCE_CM = 10.0
    private const val REFERENCE_IN = 4.0
    private const val MAX_DIMENSION = 100_000.0

    fun calculateGauge(input: GaugeCalculationInput): GaugeCalculationResult {
        if (!hasPositiveDimensions(input)) {
            return GaugeCalculationResult(
                isValid = false,
                errorMessage = "Enter positive swatch and target dimensions.",
            )
        }

        val widthCm =
            if (input.unit == MeasurementUnit.METRIC_CM) input.swatchWidth else input.swatchWidth * CM_PER_INCH
        val heightCm =
            if (input.unit == MeasurementUnit.METRIC_CM) input.swatchHeight else input.swatchHeight * CM_PER_INCH
        val targetWidthCm =
            if (input.unit == MeasurementUnit.METRIC_CM) input.targetWidth else input.targetWidth * CM_PER_INCH
        val targetLengthCm =
            if (input.unit == MeasurementUnit.METRIC_CM) input.targetLength else input.targetLength * CM_PER_INCH

        val stsPerCm = input.swatchStitches / widthCm
        val rowsPerCm = input.swatchRows / heightCm
        val stsPer10Cm = stsPerCm * REFERENCE_CM
        val rowsPer10Cm = rowsPerCm * REFERENCE_CM
        val stsPer4In = stsPerCm * (REFERENCE_IN * CM_PER_INCH)
        val rowsPer4In = rowsPerCm * (REFERENCE_IN * CM_PER_INCH)

        val castOn = (stsPerCm * targetWidthCm).roundToInt().coerceAtLeast(1)
        val totalRows = (rowsPerCm * targetLengthCm).roundToInt().coerceAtLeast(1)

        val (driftPct, advicePair) = evaluateGaugeDrift(stsPer10Cm, input.patternStitchesPer10Cm)

        return GaugeCalculationResult(
            isValid = true,
            stitchesPer10Cm = stsPer10Cm,
            rowsPer10Cm = rowsPer10Cm,
            stitchesPer4In = stsPer4In,
            rowsPer4In = rowsPer4In,
            castOnStitches = castOn,
            totalRowsNeeded = totalRows,
            gaugeDriftPercent = driftPct,
            needleAdvice = advicePair.second,
            adviceType = advicePair.first,
        )
    }

    private fun isValidDimension(value: Double): Boolean = value.isFinite() && value > 0.0 && value <= MAX_DIMENSION

    private fun hasPositiveDimensions(input: GaugeCalculationInput): Boolean {
        val swatchValid =
            isValidDimension(input.swatchStitches) &&
                isValidDimension(input.swatchRows) &&
                isValidDimension(input.swatchWidth) &&
                isValidDimension(input.swatchHeight)
        val targetValid =
            isValidDimension(input.targetWidth) &&
                isValidDimension(input.targetLength)
        val patternValid =
            input.patternStitchesPer10Cm == null ||
                (input.patternStitchesPer10Cm.isFinite() && input.patternStitchesPer10Cm <= MAX_DIMENSION)
        return swatchValid && targetValid && patternValid
    }

    private fun evaluateGaugeDrift(
        actualStsPer10Cm: Double,
        patternStsPer10Cm: Double?,
    ): Pair<Double, Pair<GaugeAdviceType, String>> {
        if (patternStsPer10Cm == null || !patternStsPer10Cm.isFinite() || patternStsPer10Cm <= 0.0) {
            return 0.0 to (
                GaugeAdviceType.BLOCK_SWATCH to
                    "Block and dry your swatch flat before finalizing cast-on count."
                )
        }
        val drift = ((patternStsPer10Cm - actualStsPer10Cm) / patternStsPer10Cm) * 100.0
        val advice =
            when {
                abs(drift) <= 2.5 ->
                    GaugeAdviceType.CLOSE_MATCH to
                        "Gauge matches pattern closely (within 2.5%). Ready to cast on!"
                actualStsPer10Cm > patternStsPer10Cm ->
                    GaugeAdviceType.TIGHT_GO_UP to
                        "Your tension is tighter than pattern — go UP 0.5 mm needle/hook size."
                else ->
                    GaugeAdviceType.LOOSE_GO_DOWN to
                        "Your tension is looser than pattern — go DOWN 0.5 mm needle/hook size."
            }
        return drift to advice
    }

    fun filterSizes(
        craftType: CraftType,
        query: String,
        localizedHintProvider: (WeightHintKey) -> String = { "" },
    ): List<NeedleHookSizeEntry> {
        val trimmed = query.trim().lowercase()
        return sizeChart.filter { entry ->
            val hasCraftSize =
                if (craftType == CraftType.KNITTING) entry.usKnitting != "—" else entry.usCrochet != "—"
            if (!hasCraftSize) {
                false
            } else if (trimmed.isEmpty()) {
                true
            } else {
                "${entry.metricMm}mm".contains(trimmed) ||
                    entry.usKnitting.lowercase().contains(trimmed) ||
                    entry.usCrochet.lowercase().contains(trimmed) ||
                    entry.ukSize.lowercase().contains(trimmed) ||
                    entry.yarnWeightHint.lowercase().contains(trimmed) ||
                    localizedHintProvider(entry.weightHintKey).lowercase().contains(trimmed)
            }
        }
    }

    val sizeChart: List<NeedleHookSizeEntry> =
        listOf(
            NeedleHookSizeEntry(2.0, "US 0", "B/1 (2.25)", "UK 14", "Lace / Fingering", WeightHintKey.LACE_FINGERING),
            NeedleHookSizeEntry(2.25, "US 1", "B/1", "UK 13", "Fingering / Sock", WeightHintKey.FINGERING_SOCK),
            NeedleHookSizeEntry(2.75, "US 2", "C/2", "UK 12", "Fingering / Sock", WeightHintKey.FINGERING_SOCK),
            NeedleHookSizeEntry(3.25, "US 3", "D/3", "UK 10", "Sport / Sock", WeightHintKey.SPORT_SOCK),
            NeedleHookSizeEntry(3.5, "US 4", "E/4", "UK 9", "Sport / Baby", WeightHintKey.SPORT_BABY),
            NeedleHookSizeEntry(3.75, "US 5", "F/5", "UK 9", "Sport / DK", WeightHintKey.SPORT_DK),
            NeedleHookSizeEntry(4.0, "US 6", "G/6", "UK 8", "DK", WeightHintKey.DK),
            NeedleHookSizeEntry(4.5, "US 7", "7 (4.5 mm)", "UK 7", "DK / Worsted", WeightHintKey.DK_WORSTED),
            NeedleHookSizeEntry(5.0, "US 8", "H/8", "UK 6", "Worsted", WeightHintKey.WORSTED),
            NeedleHookSizeEntry(5.5, "US 9", "I/9", "UK 5", "Worsted / Aran", WeightHintKey.WORSTED_ARAN),
            NeedleHookSizeEntry(6.0, "US 10", "J/10", "UK 4", "Aran / Bulky", WeightHintKey.ARAN_BULKY),
            NeedleHookSizeEntry(6.5, "US 10.5", "K/10.5", "UK 3", "Bulky", WeightHintKey.BULKY),
            NeedleHookSizeEntry(8.0, "US 11", "L/11", "UK 0", "Bulky / Chunky", WeightHintKey.BULKY_CHUNKY),
            NeedleHookSizeEntry(9.0, "US 13", "M/N-13", "UK 00", "Super Bulky", WeightHintKey.SUPER_BULKY),
            NeedleHookSizeEntry(10.0, "US 15", "N/P-15", "UK 000", "Super Bulky", WeightHintKey.SUPER_BULKY),
            NeedleHookSizeEntry(12.0, "US 17", "P/Q", "—", "Jumbo / Roving", WeightHintKey.JUMBO_ROVING),
            NeedleHookSizeEntry(15.0, "US 19", "Q", "—", "Jumbo / Arm Knit", WeightHintKey.JUMBO_ARM_KNIT),
        )
}
