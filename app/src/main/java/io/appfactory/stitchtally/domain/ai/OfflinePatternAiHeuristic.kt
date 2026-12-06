package io.appfactory.stitchtally.domain.ai

import android.content.Context
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.engine.CompatibilityRating
import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.SpacingErrorType
import io.appfactory.stitchtally.domain.engine.StitchSpacingCalculator
import io.appfactory.stitchtally.domain.engine.StitchSpacingResult
import io.appfactory.stitchtally.domain.engine.YarnSubInput
import io.appfactory.stitchtally.domain.engine.YarnSubResult
import io.appfactory.stitchtally.domain.engine.YarnSubstitutionCalculator
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AppLocaleManager

data class PatternAdviceRequest(
    val craftType: CraftType,
    val currentStitches: Int,
    val changeCount: Int,
    val shapingMode: ShapingMode,
    val patternQuestion: String = "",
)

data class YarnSubAdviceRequest(
    val patternWeight: YarnWeightCategory,
    val patternMetersPerSkein: Int,
    val patternSkeinsRequired: Double,
    val subWeight: YarnWeightCategory,
    val subMetersPerSkein: Int,
    val fiberNote: String = "",
)

data class AiAdvisorResponse(
    val headline: String,
    val plainInstructions: String,
    val tips: List<String>,
    val sourceLabel: String,
    val isCloudGemini: Boolean = false,
)

/**
 * 100% offline deterministic rule-based Smart Heuristic Engine.
 * Powers `src/foss/` directly and serves as automatic zero-network fallback for `src/play/`.
 */
object OfflinePatternAiHeuristic {
    fun advisePatternShaping(
        request: PatternAdviceRequest,
        sourceLabel: String = "Offline Smart Heuristic Engine",
        context: Context? = null,
    ): AiAdvisorResponse {
        val loc = context?.let(AppLocaleManager::wrapContext)
        val spacing =
            StitchSpacingCalculator.calculate(
                currentStitches = request.currentStitches,
                changeCount = request.changeCount,
                mode = request.shapingMode,
                craftType = request.craftType,
            )

        if (!spacing.isValid) {
            return invalidShapingResponse(loc, spacing, sourceLabel)
        }

        val craftAction = craftTip(loc, request.craftType, request.shapingMode)
        val plainRow =
            loc?.getString(
                R.string.ai_shaping_plain_row,
                spacing.startStitches,
                spacing.summaryInstruction,
                spacing.endStitches,
            ) ?: (
                "Starting with ${spacing.startStitches} stitches, work across the row as: " +
                    "${spacing.summaryInstruction}. You will finish the row with ${spacing.endStitches} stitches."
                )

        val tips =
            buildList {
                add(craftAction)
                add(
                    loc?.getString(R.string.ai_shaping_tip_markers)
                        ?: "Place removable stitch markers before every 2nd repeat so you can spot miscounts early.",
                )
                if (request.patternQuestion.isNotBlank()) {
                    val q = request.patternQuestion.trim()
                    add(
                        loc?.getString(R.string.ai_shaping_tip_question, q)
                            ?: "Note on \"$q\": work shaping on Right Side rows when possible.",
                    )
                }
            }

        val craftLabel = loc?.getString(request.craftType.labelRes) ?: request.craftType.label
        val headline =
            loc?.getString(R.string.ai_shaping_headline, craftLabel, spacing.startStitches, spacing.endStitches)
                ?: "$craftLabel Row Translation (${spacing.startStitches} -> ${spacing.endStitches} sts)"

        return AiAdvisorResponse(
            headline = headline,
            plainInstructions = plainRow,
            tips = tips,
            sourceLabel = sourceLabel,
        )
    }

    fun adviseYarnSubstitution(
        request: YarnSubAdviceRequest,
        sourceLabel: String = "Offline Smart Heuristic Engine",
        context: Context? = null,
    ): AiAdvisorResponse {
        val loc = context?.let(AppLocaleManager::wrapContext)
        val estimate =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = request.patternWeight,
                    patternMetersPerSkein = request.patternMetersPerSkein,
                    patternSkeinsRequired = request.patternSkeinsRequired,
                    subWeight = request.subWeight,
                    subMetersPerSkein = request.subMetersPerSkein,
                ),
            )

        if (!estimate.isValid) {
            return invalidYarnSubResponse(loc, estimate, sourceLabel)
        }

        val compatLabel = loc?.getString(estimate.compatibility.labelRes) ?: estimate.compatibility.label
        val patWeightLabel = loc?.getString(request.patternWeight.labelRes) ?: request.patternWeight.label
        val subWeightLabel = loc?.getString(request.subWeight.labelRes) ?: request.subWeight.label
        val guidance = localizedDrapeGuidance(loc, estimate, patWeightLabel, subWeightLabel)
        val plain =
            loc?.getString(
                R.string.ai_yarnsub_plain,
                estimate.totalPatternMeters,
                patWeightLabel,
                estimate.adjustedSubMeters,
                estimate.skeinsToBuy,
                subWeightLabel,
                request.subMetersPerSkein,
                guidance,
            ) ?: (
                "Your pattern calls for ${estimate.totalPatternMeters} m of ${request.patternWeight.label}. " +
                    "With a 10% dye-lot buffer (${estimate.adjustedSubMeters} m), pick up ${estimate.skeinsToBuy} " +
                    "skeins of ${request.subWeight.label} (${request.subMetersPerSkein} m/skein). $guidance"
                )

        val headline =
            loc?.getString(R.string.ai_yarnsub_headline, compatLabel, estimate.skeinsToBuy)
                ?: "$compatLabel — Buy ${estimate.skeinsToBuy} Skeins"

        return AiAdvisorResponse(
            headline = headline,
            plainInstructions = plain,
            tips = buildYarnSubTips(loc, request, estimate),
            sourceLabel = sourceLabel,
        )
    }

    private fun invalidShapingResponse(
        loc: Context?,
        spacing: StitchSpacingResult,
        sourceLabel: String,
    ): AiAdvisorResponse {
        val errorText =
            if (loc != null && spacing.errorType != null) {
                localizedSpacingError(loc, spacing)
            } else {
                spacing.errorMessage ?: "Check stitch count and shaping count."
            }
        return AiAdvisorResponse(
            headline = loc?.getString(R.string.ai_shaping_invalid_headline) ?: "Adjust Shaping Numbers First",
            plainInstructions = errorText,
            tips =
            listOf(
                loc?.getString(R.string.ai_shaping_invalid_tip1)
                    ?: "Ensure stitch decreases do not exceed half your current stitch count.",
                loc?.getString(R.string.ai_shaping_invalid_tip2)
                    ?: "Double-check your live stitch count before starting a shaping row.",
            ),
            sourceLabel = sourceLabel,
        )
    }

    private fun invalidYarnSubResponse(
        loc: Context?,
        estimate: YarnSubResult,
        sourceLabel: String,
    ): AiAdvisorResponse = AiAdvisorResponse(
        headline = loc?.getString(R.string.ai_yarnsub_invalid_headline) ?: "Invalid Yardage Inputs",
        plainInstructions =
        loc?.getString(R.string.yarn_sub_error_invalid)
            ?: estimate.errorMessage
            ?: "Enter positive skein and meter values.",
        tips =
        listOf(
            loc?.getString(R.string.ai_yarnsub_invalid_tip)
                ?: "Check the yarn ball band for meters per skein (usually printed next to weight).",
        ),
        sourceLabel = sourceLabel,
    )

    private fun craftTip(loc: Context?, craft: CraftType, mode: ShapingMode): String = when {
        craft == CraftType.KNITTING && mode == ShapingMode.INCREASE ->
            loc?.getString(R.string.ai_shaping_tip_knit_inc)
                ?: "Make 1 Left (M1L) or Knit Front & Back (Kfb) for clean, invisible increases"
        craft == CraftType.KNITTING && mode == ShapingMode.DECREASE ->
            loc?.getString(R.string.ai_shaping_tip_knit_dec)
                ?: "Knit 2 Together (K2tog) for right-leaning decreases or SSK for left-leaning symmetry"
        craft == CraftType.CROCHET && mode == ShapingMode.INCREASE ->
            loc?.getString(R.string.ai_shaping_tip_crochet_inc)
                ?: "Work 2 single crochet (inc) into the same stitch"
        else ->
            loc?.getString(R.string.ai_shaping_tip_crochet_dec)
                ?: "Use invisible decrease (front loops only sc2tog) to avoid bulky bumps"
    }

    private fun buildYarnSubTips(
        loc: Context?,
        request: YarnSubAdviceRequest,
        estimate: YarnSubResult,
    ): List<String> {
        val fiberTip =
            when {
                request.fiberNote.contains("cotton", ignoreCase = true) ||
                    request.fiberNote.contains("linen", ignoreCase = true) ->
                    loc?.getString(R.string.ai_yarnsub_tip_plant)
                        ?: "Plant fibers (cotton/linen) have less elasticity than wool — expect heavier drape."
                request.fiberNote.contains("alpaca", ignoreCase = true) ||
                    request.fiberNote.contains("mohair", ignoreCase = true) ->
                    loc?.getString(R.string.ai_yarnsub_tip_alpaca)
                        ?: "Alpaca & mohair bloom vertically after blocking — swatch and hang-weight it first."
                else ->
                    loc?.getString(R.string.ai_yarnsub_tip_ply)
                        ?: "Match ply structure (2-ply vs 4-ply) and meters/100g to preserve stitch definition."
            }
        val dyeLotTip =
            loc?.getString(R.string.ai_yarnsub_tip_dyelot, estimate.skeinsToBuy)
                ?: "Buy all ${estimate.skeinsToBuy} skeins from the same dye lot, or alternate skeins every 2 rows."
        val needleTip =
            loc?.getString(R.string.ai_yarnsub_tip_needle, request.subWeight.recommendedNeedleMm)
                ?: "Recommended needle/hook starting range: ${request.subWeight.recommendedNeedleMm}."
        return listOf(fiberTip, dyeLotTip, needleTip)
    }

    private fun localizedDrapeGuidance(
        loc: Context?,
        estimate: YarnSubResult,
        patWeightLabel: String,
        subWeightLabel: String,
    ): String {
        if (loc == null) return estimate.drapeGuidance
        val pct = estimate.gristRatioPercent.toInt()
        return when (estimate.compatibility) {
            CompatibilityRating.EXACT_MATCH -> loc.getString(R.string.yarn_sub_drape_exact, pct)
            CompatibilityRating.HOLD_DOUBLE -> loc.getString(R.string.yarn_sub_drape_hold_double)
            CompatibilityRating.CLOSE_SWATCH -> loc.getString(R.string.yarn_sub_drape_close, pct)
            CompatibilityRating.MISMATCH ->
                loc.getString(R.string.yarn_sub_drape_mismatch, patWeightLabel, subWeightLabel)
        }
    }

    private fun localizedSpacingError(loc: Context, result: StitchSpacingResult): String = when (result.errorType) {
        SpacingErrorType.NON_POSITIVE_START -> loc.getString(R.string.spacing_err_start_min)
        SpacingErrorType.MAX_START_EXCEEDED ->
            loc.getString(R.string.spacing_err_start_max, StitchSpacingCalculator.MAX_STITCH_LIMIT)
        SpacingErrorType.NON_POSITIVE_CHANGE -> loc.getString(R.string.spacing_err_change_min)
        SpacingErrorType.MAX_CHANGE_EXCEEDED ->
            loc.getString(R.string.spacing_err_change_max, StitchSpacingCalculator.MAX_STITCH_LIMIT)
        SpacingErrorType.EXCESSIVE_DECREASE ->
            loc.getString(
                R.string.spacing_err_excess_dec,
                result.changeCount,
                result.startStitches,
                result.startStitches / 2,
            )
        SpacingErrorType.EXCESSIVE_INCREASE ->
            loc.getString(R.string.spacing_err_excess_inc, result.startStitches)
        null -> result.errorMessage.orEmpty()
    }
}
