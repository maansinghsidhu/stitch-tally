package io.appfactory.stitchtally.domain.engine

import androidx.annotation.StringRes
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.domain.model.CraftType
import kotlin.math.abs

enum class ShapingMode(val label: String) {
    INCREASE("Increase Evenly"),
    DECREASE("Decrease Evenly"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                INCREASE -> R.string.shaping_increase
                DECREASE -> R.string.shaping_decrease
            }
}

enum class SpacingErrorType {
    NON_POSITIVE_START,
    MAX_START_EXCEEDED,
    NON_POSITIVE_CHANGE,
    MAX_CHANGE_EXCEEDED,
    EXCESSIVE_DECREASE,
    EXCESSIVE_INCREASE,
}

enum class StitchSlotKind {
    BASE,
    ACTION,
}

data class SpacingSegment(val plainStitchesBefore: Int, val repeatTimes: Int)

data class StitchSpacingResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val errorType: SpacingErrorType? = null,
    val startStitches: Int = 0,
    val endStitches: Int = 0,
    val changeCount: Int = 0,
    val mode: ShapingMode = ShapingMode.INCREASE,
    val craftType: CraftType = CraftType.KNITTING,
    val summaryInstruction: String = "",
    val segments: List<SpacingSegment> = emptyList(),
    val trailingPlainStitches: Int = 0,
    val visualSlots: List<StitchSlotKind> = emptyList(),
)

/**
 * Pure-Kotlin Bresenham-style balanced stitch distribution calculator.
 * Computes evenly spaced increases or decreases across any row or round
 * and formats idiomatic Knitting or Crochet repeat instructions.
 */
object StitchSpacingCalculator {
    fun calculate(
        currentStitches: Int,
        changeCount: Int,
        mode: ShapingMode,
        craftType: CraftType,
    ): StitchSpacingResult {
        val validationError = validateInputs(currentStitches, changeCount, mode)
        if (validationError != null) {
            return StitchSpacingResult(
                isValid = false,
                errorMessage = validationError.second,
                errorType = validationError.first,
                startStitches = currentStitches,
                changeCount = changeCount,
                mode = mode,
                craftType = craftType,
            )
        }

        val intervals = distributeIntervals(currentStitches, changeCount, mode)
        val plainCounts = intervals.first
        val trailing = intervals.second
        val grouped = groupRuns(plainCounts)
        val instruction = formatInstruction(grouped, trailing, mode, craftType)
        val slots = buildVisualSlots(plainCounts, trailing, mode)
        val endStitches =
            if (mode == ShapingMode.INCREASE) {
                currentStitches + changeCount
            } else {
                currentStitches - changeCount
            }

        return StitchSpacingResult(
            isValid = true,
            startStitches = currentStitches,
            endStitches = endStitches,
            changeCount = changeCount,
            mode = mode,
            craftType = craftType,
            summaryInstruction = instruction,
            segments = grouped,
            trailingPlainStitches = trailing,
            visualSlots = slots,
        )
    }

    private fun validateInputs(
        currentStitches: Int,
        changeCount: Int,
        mode: ShapingMode,
    ): Pair<SpacingErrorType, String>? = when {
        currentStitches <= 0 ->
            SpacingErrorType.NON_POSITIVE_START to "Enter at least 1 starting stitch."
        currentStitches > MAX_STITCH_INPUT ->
            SpacingErrorType.MAX_START_EXCEEDED to "Keep starting stitches at or below $MAX_STITCH_INPUT."
        changeCount <= 0 ->
            SpacingErrorType.NON_POSITIVE_CHANGE to "Enter at least 1 stitch to change."
        changeCount > MAX_STITCH_INPUT ->
            SpacingErrorType.MAX_CHANGE_EXCEEDED to "Keep stitch changes at or below $MAX_STITCH_INPUT."
        mode == ShapingMode.DECREASE && changeCount.toLong() * 2L > currentStitches.toLong() ->
            SpacingErrorType.EXCESSIVE_DECREASE to
                "Cannot decrease $changeCount stitches from $currentStitches (max ${currentStitches / 2})."
        mode == ShapingMode.INCREASE && changeCount > currentStitches ->
            SpacingErrorType.EXCESSIVE_INCREASE to
                "For even single increases, keep increases at or below $currentStitches."
        else -> null
    }

    const val MAX_STITCH_LIMIT = 10_000

    private fun distributeIntervals(currentStitches: Int, changeCount: Int, mode: ShapingMode): Pair<List<Int>, Int> {
        val plainTotal =
            if (mode == ShapingMode.DECREASE) {
                currentStitches - (changeCount * 2)
            } else {
                currentStitches
            }

        // Balance edge margins so shaping sits centered rather than bunched at one edge.
        val basePerGroup = plainTotal / changeCount
        val remainder = plainTotal % changeCount
        val leadingOffset = basePerGroup / 2
        val trailingPlain = basePerGroup - leadingOffset

        val gaps = mutableListOf<Int>()
        var errorAcc = 0
        for (index in 0 until changeCount) {
            val plainBefore =
                if (index == 0) {
                    leadingOffset
                } else {
                    var step = basePerGroup
                    errorAcc += remainder
                    if (errorAcc >= changeCount) {
                        step += 1
                        errorAcc -= changeCount
                    }
                    step
                }
            gaps.add(plainBefore)
        }

        // Adjust final trailing stitches so total plain stitches match exact budget.
        val assigned = gaps.sum() + trailingPlain
        val diff = plainTotal - assigned
        val finalTrailing = (trailingPlain + diff).coerceAtLeast(0)
        return gaps to finalTrailing
    }

    private fun groupRuns(plainCounts: List<Int>): List<SpacingSegment> {
        if (plainCounts.isEmpty()) return emptyList()
        val result = mutableListOf<SpacingSegment>()
        var current = plainCounts.first()
        var count = 1
        for (i in 1 until plainCounts.size) {
            if (plainCounts[i] == current) {
                count += 1
            } else {
                result.add(SpacingSegment(plainStitchesBefore = current, repeatTimes = count))
                current = plainCounts[i]
                count = 1
            }
        }
        result.add(SpacingSegment(plainStitchesBefore = current, repeatTimes = count))
        return result
    }

    private fun formatInstruction(
        segments: List<SpacingSegment>,
        trailingPlain: Int,
        mode: ShapingMode,
        craftType: CraftType,
    ): String {
        val baseVerb = if (craftType == CraftType.KNITTING) "K" else "sc "
        val actionVerb =
            when {
                craftType == CraftType.KNITTING && mode == ShapingMode.INCREASE -> "M1L"
                craftType == CraftType.KNITTING && mode == ShapingMode.DECREASE -> "K2tog"
                craftType == CraftType.CROCHET && mode == ShapingMode.INCREASE -> "inc"
                else -> "sc2tog"
            }

        val parts =
            segments
                .map { seg ->
                    val core =
                        if (seg.plainStitchesBefore > 0) {
                            "$baseVerb${seg.plainStitchesBefore}, $actionVerb"
                        } else {
                            actionVerb
                        }
                    if (seg.repeatTimes > 1) "[$core] x${seg.repeatTimes}" else core
                }.toMutableList()

        if (trailingPlain > 0) {
            parts.add("$baseVerb$trailingPlain")
        }
        return parts.joinToString(", ")
    }

    private fun buildVisualSlots(plainCounts: List<Int>, trailingPlain: Int, mode: ShapingMode): List<StitchSlotKind> {
        val raw = mutableListOf<StitchSlotKind>()
        plainCounts.forEach { plain ->
            repeat(plain) { raw.add(StitchSlotKind.BASE) }
            raw.add(StitchSlotKind.ACTION)
            if (mode == ShapingMode.DECREASE && raw.size < MAX_VISUAL_SLOTS) {
                // Represented by a single merged decrease bead in the visual bar.
            }
        }
        repeat(trailingPlain) { raw.add(StitchSlotKind.BASE) }
        if (raw.size <= MAX_VISUAL_SLOTS) return raw

        // Downsample deterministically for huge stitch counts while preserving action markers.
        val step = raw.size.toDouble() / MAX_VISUAL_SLOTS
        return List(MAX_VISUAL_SLOTS) { idx ->
            val start = (idx * step).toInt()
            val end = ((idx + 1) * step).toInt().coerceAtMost(raw.size)
            val slice = raw.subList(start, end.coerceAtLeast(start + 1))
            if (slice.any { it == StitchSlotKind.ACTION }) StitchSlotKind.ACTION else StitchSlotKind.BASE
        }
    }

    fun calculateDeltaAbs(start: Int, end: Int): Int = abs(end - start)

    private const val MAX_STITCH_INPUT = 10_000
    private const val MAX_VISUAL_SLOTS = 48
}
