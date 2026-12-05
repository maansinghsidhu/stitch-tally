package io.appfactory.stitchtally.domain

import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.StitchSlotKind
import io.appfactory.stitchtally.domain.engine.StitchSpacingCalculator
import io.appfactory.stitchtally.domain.model.CraftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StitchSpacingCalculatorTest {
    @Test
    fun knittingDecreaseEvenlyCalculatesExpectedEndCountAndK2tog() {
        val result =
            StitchSpacingCalculator.calculate(
                currentStitches = 48,
                changeCount = 6,
                mode = ShapingMode.DECREASE,
                craftType = CraftType.KNITTING,
            )

        assertTrue(result.isValid)
        assertEquals(48, result.startStitches)
        assertEquals(42, result.endStitches)
        assertTrue(result.summaryInstruction.contains("K2tog"))
        assertEquals(6, result.segments.sumOf { it.repeatTimes })
        assertTrue(result.visualSlots.isNotEmpty())
        assertEquals(6, result.visualSlots.count { it == StitchSlotKind.ACTION })
    }

    @Test
    fun knittingIncreaseEvenlyCalculatesExpectedEndCountAndM1l() {
        val result =
            StitchSpacingCalculator.calculate(
                currentStitches = 40,
                changeCount = 8,
                mode = ShapingMode.INCREASE,
                craftType = CraftType.KNITTING,
            )

        assertTrue(result.isValid)
        assertEquals(40, result.startStitches)
        assertEquals(48, result.endStitches)
        assertTrue(result.summaryInstruction.contains("M1L"))
        assertEquals(8, result.segments.sumOf { it.repeatTimes })
        assertEquals(
            40,
            result.segments.sumOf { it.plainStitchesBefore * it.repeatTimes } + result.trailingPlainStitches,
        )
    }

    @Test
    fun crochetIncreaseAndDecreaseUseIdiomaticCrochetVerbs() {
        val increase =
            StitchSpacingCalculator.calculate(
                currentStitches = 24,
                changeCount = 6,
                mode = ShapingMode.INCREASE,
                craftType = CraftType.CROCHET,
            )
        assertTrue(increase.isValid)
        assertEquals(30, increase.endStitches)
        assertTrue(increase.summaryInstruction.contains("inc"))
        assertTrue(increase.summaryInstruction.contains("sc "))

        val decrease =
            StitchSpacingCalculator.calculate(
                currentStitches = 30,
                changeCount = 5,
                mode = ShapingMode.DECREASE,
                craftType = CraftType.CROCHET,
            )
        assertTrue(decrease.isValid)
        assertEquals(25, decrease.endStitches)
        assertTrue(decrease.summaryInstruction.contains("sc2tog"))
        assertTrue(decrease.summaryInstruction.contains("sc "))
    }

    @Test
    fun unevenRemainderPreservesExactStitchBudgetAndNonEmptyVisualSlots() {
        val result =
            StitchSpacingCalculator.calculate(
                currentStitches = 53,
                changeCount = 7,
                mode = ShapingMode.INCREASE,
                craftType = CraftType.KNITTING,
            )

        assertTrue(result.isValid)
        assertEquals(60, result.endStitches)
        assertEquals(7, result.segments.sumOf { it.repeatTimes })
        val assignedPlain =
            result.segments.sumOf { it.plainStitchesBefore * it.repeatTimes } + result.trailingPlainStitches
        assertEquals(53, assignedPlain)
        assertTrue(result.visualSlots.isNotEmpty())
        assertTrue(result.visualSlots.any { it == StitchSlotKind.ACTION })
    }

    @Test
    fun unevenRemainderDecreasePreservesExactPlainBudget() {
        val result =
            StitchSpacingCalculator.calculate(
                currentStitches = 53,
                changeCount = 7,
                mode = ShapingMode.DECREASE,
                craftType = CraftType.KNITTING,
            )

        assertTrue(result.isValid)
        assertEquals(46, result.endStitches)
        val assignedPlain =
            result.segments.sumOf { it.plainStitchesBefore * it.repeatTimes } + result.trailingPlainStitches
        assertEquals(53 - (7 * 2), assignedPlain)
    }

    @Test
    fun invalidInputsReturnValidationErrors() {
        val zeroStart =
            StitchSpacingCalculator.calculate(
                currentStitches = 0,
                changeCount = 4,
                mode = ShapingMode.INCREASE,
                craftType = CraftType.KNITTING,
            )
        assertFalse(zeroStart.isValid)
        assertNotNull(zeroStart.errorMessage)

        val zeroChange =
            StitchSpacingCalculator.calculate(
                currentStitches = 20,
                changeCount = 0,
                mode = ShapingMode.DECREASE,
                craftType = CraftType.KNITTING,
            )
        assertFalse(zeroChange.isValid)
        assertNotNull(zeroChange.errorMessage)

        val excessiveDecrease =
            StitchSpacingCalculator.calculate(
                currentStitches = 20,
                changeCount = 11,
                mode = ShapingMode.DECREASE,
                craftType = CraftType.KNITTING,
            )
        assertFalse(excessiveDecrease.isValid)
        assertNotNull(excessiveDecrease.errorMessage)

        val excessiveIncrease =
            StitchSpacingCalculator.calculate(
                currentStitches = 20,
                changeCount = 21,
                mode = ShapingMode.INCREASE,
                craftType = CraftType.CROCHET,
            )
        assertFalse(excessiveIncrease.isValid)
        assertNotNull(excessiveIncrease.errorMessage)
    }

    @Test
    fun calculateDeltaAbsReturnsAbsoluteDifference() {
        assertEquals(6, StitchSpacingCalculator.calculateDeltaAbs(48, 42))
        assertEquals(8, StitchSpacingCalculator.calculateDeltaAbs(40, 48))
    }

    @Test
    fun hugeChangeCountRejectsWithoutIntOverflowOrOom() {
        val hugeDecrease =
            StitchSpacingCalculator.calculate(
                currentStitches = 100,
                changeCount = 1_500_000_000,
                mode = ShapingMode.DECREASE,
                craftType = CraftType.KNITTING,
            )
        assertFalse(hugeDecrease.isValid)
        assertNotNull(hugeDecrease.errorMessage)

        val hugeIncrease =
            StitchSpacingCalculator.calculate(
                currentStitches = 100,
                changeCount = 1_500_000_000,
                mode = ShapingMode.INCREASE,
                craftType = CraftType.CROCHET,
            )
        assertFalse(hugeIncrease.isValid)
        assertNotNull(hugeIncrease.errorMessage)
    }
}
