package io.appfactory.stitchtally.domain.ai

import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.StitchSpacingCalculator
import io.appfactory.stitchtally.domain.engine.YarnSubInput
import io.appfactory.stitchtally.domain.engine.YarnSubstitutionCalculator
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.YarnWeightCategory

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
    ): AiAdvisorResponse {
        val spacing =
            StitchSpacingCalculator.calculate(
                currentStitches = request.currentStitches,
                changeCount = request.changeCount,
                mode = request.shapingMode,
                craftType = request.craftType,
            )

        if (!spacing.isValid) {
            return AiAdvisorResponse(
                headline = "Adjust Shaping Numbers First",
                plainInstructions = spacing.errorMessage ?: "Check stitch count and shaping count.",
                tips =
                    listOf(
                        "Ensure stitch decreases do not exceed half your current stitch count.",
                        "Double-check your live stitch count before starting a shaping row.",
                    ),
                sourceLabel = sourceLabel,
            )
        }

        val craftAction =
            when {
                request.craftType == CraftType.KNITTING && request.shapingMode == ShapingMode.INCREASE ->
                    "Make 1 Left (M1L) or Knit Front & Back (Kfb) for clean, invisible increases"
                request.craftType == CraftType.KNITTING && request.shapingMode == ShapingMode.DECREASE ->
                    "Knit 2 Together (K2tog) for right-leaning decreases or SSK for left-leaning symmetry"
                request.craftType == CraftType.CROCHET && request.shapingMode == ShapingMode.INCREASE ->
                    "Work 2 single crochet (inc) into the same stitch"
                else ->
                    "Use invisible decrease (front loops only sc2tog) to avoid bulky bumps"
            }

        val plainRow =
            "Starting with ${spacing.startStitches} stitches, work across the row as: " +
                "${spacing.summaryInstruction}. You will finish the row with ${spacing.endStitches} stitches."

        val tips =
            buildList {
                add(craftAction)
                add("Place removable stitch markers before every 2nd repeat so you can spot miscounts early.")
                if (request.patternQuestion.isNotBlank()) {
                    add("Note on \"${request.patternQuestion.trim()}\": work shaping on Right Side rows when possible.")
                }
            }

        return AiAdvisorResponse(
            headline =
                "${request.craftType.label} Row Translation " +
                    "(${spacing.startStitches} -> ${spacing.endStitches} sts)",
            plainInstructions = plainRow,
            tips = tips,
            sourceLabel = sourceLabel,
        )
    }

    fun adviseYarnSubstitution(
        request: YarnSubAdviceRequest,
        sourceLabel: String = "Offline Smart Heuristic Engine",
    ): AiAdvisorResponse {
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
            return AiAdvisorResponse(
                headline = "Invalid Yardage Inputs",
                plainInstructions = estimate.errorMessage ?: "Enter positive skein and meter values.",
                tips = listOf("Check the yarn ball band for meters per skein (usually printed next to weight)."),
                sourceLabel = sourceLabel,
            )
        }

        val fiberTip =
            when {
                request.fiberNote.contains("cotton", ignoreCase = true) ||
                    request.fiberNote.contains("linen", ignoreCase = true) ->
                    "Plant fibers (cotton/linen) have less elasticity than wool — expect heavier drape."
                request.fiberNote.contains("alpaca", ignoreCase = true) ||
                    request.fiberNote.contains("mohair", ignoreCase = true) ->
                    "Alpaca & mohair bloom vertically after blocking — swatch and hang-weight it first."
                else ->
                    "Match ply structure (2-ply vs 4-ply) and meters/100g to preserve stitch definition."
            }

        return AiAdvisorResponse(
            headline = "${estimate.compatibility.label} — Buy ${estimate.skeinsToBuy} Skeins",
            plainInstructions =
                "Your pattern calls for ${estimate.totalPatternMeters} m of ${request.patternWeight.label}. " +
                    "With a 10% dye-lot buffer (${estimate.adjustedSubMeters} m), pick up ${estimate.skeinsToBuy} " +
                    "skeins of ${request.subWeight.label} (${request.subMetersPerSkein} m/skein). " +
                    estimate.drapeGuidance,
            tips =
                listOf(
                    fiberTip,
                    "Buy all ${estimate.skeinsToBuy} skeins from the same dye lot, or alternate skeins every 2 rows.",
                    "Recommended needle/hook starting range: ${request.subWeight.recommendedNeedleMm}.",
                ),
            sourceLabel = sourceLabel,
        )
    }
}
