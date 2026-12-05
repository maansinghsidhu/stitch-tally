package io.appfactory.stitchtally.domain

import io.appfactory.stitchtally.domain.ai.OfflinePatternAiHeuristic
import io.appfactory.stitchtally.domain.ai.PatternAdviceRequest
import io.appfactory.stitchtally.domain.ai.YarnSubAdviceRequest
import io.appfactory.stitchtally.domain.engine.CompatibilityRating
import io.appfactory.stitchtally.domain.engine.GaugeAndNeedleCalculator
import io.appfactory.stitchtally.domain.engine.GaugeCalculationInput
import io.appfactory.stitchtally.domain.engine.ProjectBackupSerializer
import io.appfactory.stitchtally.domain.engine.ShapingMode
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import io.appfactory.stitchtally.domain.engine.YarnSubInput
import io.appfactory.stitchtally.domain.engine.YarnSubstitutionCalculator
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GaugeAndYarnSubTest {
    @Test
    fun metricSwatchCalculatesCastOnRowsAndMatchingAdvice() {
        val result =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = 22.0,
                    swatchRows = 30.0,
                    swatchWidth = 10.0,
                    swatchHeight = 10.0,
                    targetWidth = 50.0,
                    targetLength = 60.0,
                    patternStitchesPer10Cm = 22.0,
                    unit = MeasurementUnit.METRIC_CM,
                ),
            )

        assertTrue(result.isValid)
        assertEquals(22.0, result.stitchesPer10Cm, 0.01)
        assertEquals(30.0, result.rowsPer10Cm, 0.01)
        assertEquals(110, result.castOnStitches)
        assertEquals(180, result.totalRowsNeeded)
        assertEquals(0.0, result.gaugeDriftPercent, 0.01)
        assertTrue(result.needleAdvice.contains("matches pattern closely"))
    }

    @Test
    fun imperialSwatchCalculatesPer4InAndTargetCounts() {
        val result =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = 18.0,
                    swatchRows = 24.0,
                    swatchWidth = 4.0,
                    swatchHeight = 4.0,
                    targetWidth = 20.0,
                    targetLength = 24.0,
                    unit = MeasurementUnit.IMPERIAL_IN,
                ),
            )

        assertTrue(result.isValid)
        assertEquals(18.0, result.stitchesPer4In, 0.01)
        assertEquals(24.0, result.rowsPer4In, 0.01)
        assertEquals(90, result.castOnStitches)
        assertEquals(144, result.totalRowsNeeded)
        assertTrue(result.needleAdvice.contains("Block and dry"))
    }

    @Test
    fun tightAndLooseGaugeSuggestOppositeNeedleAdjustments() {
        val tight =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = 26.0,
                    swatchRows = 32.0,
                    swatchWidth = 10.0,
                    swatchHeight = 10.0,
                    targetWidth = 40.0,
                    targetLength = 50.0,
                    patternStitchesPer10Cm = 22.0,
                ),
            )
        assertTrue(tight.needleAdvice.contains("tighter"))
        assertTrue(tight.needleAdvice.contains("UP 0.5 mm"))

        val loose =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = 18.0,
                    swatchRows = 26.0,
                    swatchWidth = 10.0,
                    swatchHeight = 10.0,
                    targetWidth = 40.0,
                    targetLength = 50.0,
                    patternStitchesPer10Cm = 22.0,
                ),
            )
        assertTrue(loose.needleAdvice.contains("looser"))
        assertTrue(loose.needleAdvice.contains("DOWN 0.5 mm"))
    }

    @Test
    fun invalidGaugeInputsReturnValidationError() {
        val result =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = 0.0,
                    swatchRows = 24.0,
                    swatchWidth = 10.0,
                    swatchHeight = 10.0,
                    targetWidth = 40.0,
                    targetLength = 50.0,
                ),
            )

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun filterSizesMatchesKnittingAndCrochetQueries() {
        val knittingUs7 = GaugeAndNeedleCalculator.filterSizes(CraftType.KNITTING, "US 7")
        assertEquals(1, knittingUs7.size)
        assertEquals(4.5, knittingUs7.first().metricMm, 0.01)

        val crochetH8 = GaugeAndNeedleCalculator.filterSizes(CraftType.CROCHET, "H/8")
        assertEquals(1, crochetH8.size)
        assertEquals(5.0, crochetH8.first().metricMm, 0.01)

        val allKnitting = GaugeAndNeedleCalculator.filterSizes(CraftType.KNITTING, "")
        assertEquals(GaugeAndNeedleCalculator.sizeChart.size, allKnitting.size)
    }

    @Test
    fun yarnSubExactMatchWithAndWithoutBuffer() {
        val withBuffer =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 220,
                    patternSkeinsRequired = 4.0,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 230,
                    includeSafetyBuffer = true,
                ),
            )

        assertTrue(withBuffer.isValid)
        assertEquals(880, withBuffer.totalPatternMeters)
        assertEquals(968, withBuffer.adjustedSubMeters)
        assertEquals(5, withBuffer.skeinsToBuy)
        assertEquals(100.0, withBuffer.gristRatioPercent, 0.01)
        assertEquals(CompatibilityRating.EXACT_MATCH, withBuffer.compatibility)

        val withoutBuffer =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 220,
                    patternSkeinsRequired = 4.0,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 220,
                    includeSafetyBuffer = false,
                ),
            )

        assertTrue(withoutBuffer.isValid)
        assertEquals(880, withoutBuffer.adjustedSubMeters)
        assertEquals(4, withoutBuffer.skeinsToBuy)
    }

    @Test
    fun yarnSubRecommendsHoldingDoubleWhenSubstituteIsHalfWeight() {
        val result =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.WORSTED,
                    patternMetersPerSkein = 180,
                    patternSkeinsRequired = 5.0,
                    subWeight = YarnWeightCategory.FINGERING,
                    subMetersPerSkein = 400,
                    includeSafetyBuffer = true,
                ),
            )

        assertTrue(result.isValid)
        assertEquals(CompatibilityRating.HOLD_DOUBLE, result.compatibility)
        assertTrue(result.drapeGuidance.contains("hold two strands together"))
    }

    @Test
    fun yarnSubRejectsNonPositiveInputs() {
        val result =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 0,
                    patternSkeinsRequired = 3.0,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 200,
                ),
            )

        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun backupSerializerRoundTripsPayloadAndFormatsProjectCard() {
        val project =
            CounterProject(
                id = 1L,
                title = "Brioche Shawl",
                craftType = CraftType.KNITTING,
                currentRow = 18,
                targetRows = 120,
                currentStitches = 92,
                needleOrHookLabel = "4.0 mm / US 6",
                yarnLabel = "Malabrigo Rios",
                updatedAtEpochMs = 1700000000000L,
            )
        val counter =
            LinkedCounter(
                id = 2L,
                projectId = 1L,
                name = "Lace Edge",
                currentValue = 2,
                repeatLength = 6,
                completedRepeats = 3,
                isLinkedToPrimary = true,
            )
        val milestone =
            RowMilestoneNote(
                id = 3L,
                projectId = 1L,
                triggerRow = 24,
                title = "Border Transition",
                instruction = "Switch to 3.75 mm needle.",
            )
        val skein =
            YarnSkein(
                id = 4L,
                brandName = "Malabrigo",
                colorway = "Teal Feather",
                weightCategory = YarnWeightCategory.WORSTED,
                totalSkeins = 3.0,
                remainingSkeins = 2.5,
                metersPerSkein = 192,
                allocatedProjectId = 1L,
            )

        val payload =
            StitchTallyBackupPayload(
                exportedAtEpochMs = 1700000000000L,
                projects = listOf(project),
                linkedCounters = listOf(counter),
                milestones = listOf(milestone),
                yarnStash = listOf(skein),
            )

        val encoded = ProjectBackupSerializer.encodeBackup(payload)
        val decoded = ProjectBackupSerializer.decodeBackup(encoded)
        assertTrue(decoded.isSuccess)
        assertEquals(payload, decoded.getOrThrow())
        assertTrue(ProjectBackupSerializer.decodeBackup("{not valid json").isFailure)

        val card =
            ProjectBackupSerializer.formatPrintableProjectCard(
                project = project,
                counters = listOf(counter),
                milestones = listOf(milestone),
                allocatedYarn = listOf(skein),
            )
        assertTrue(card.contains("Brioche Shawl"))
        assertTrue(card.contains("Row 18 of 120"))
        assertTrue(card.contains("Lace Edge: 2/6"))
        assertTrue(card.contains("Row 24 — Border Transition"))
        assertTrue(card.contains("Malabrigo Teal Feather"))
    }

    @Test
    fun offlineHeuristicProvidesShapingAndYarnSubAdvice() {
        val shaping =
            OfflinePatternAiHeuristic.advisePatternShaping(
                PatternAdviceRequest(
                    craftType = CraftType.KNITTING,
                    currentStitches = 40,
                    changeCount = 8,
                    shapingMode = ShapingMode.INCREASE,
                    patternQuestion = "raglan yoke",
                ),
            )
        assertTrue(shaping.headline.contains("40 -> 48 sts"))
        assertTrue(shaping.plainInstructions.contains("M1L"))
        assertTrue(shaping.tips.any { it.contains("raglan yoke") })

        val invalidShaping =
            OfflinePatternAiHeuristic.advisePatternShaping(
                PatternAdviceRequest(
                    craftType = CraftType.KNITTING,
                    currentStitches = 10,
                    changeCount = 8,
                    shapingMode = ShapingMode.DECREASE,
                ),
            )
        assertEquals("Adjust Shaping Numbers First", invalidShaping.headline)

        val yarnAdvice =
            OfflinePatternAiHeuristic.adviseYarnSubstitution(
                YarnSubAdviceRequest(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 220,
                    patternSkeinsRequired = 4.0,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 200,
                    fiberNote = "100% Pima Cotton",
                ),
            )
        assertTrue(yarnAdvice.headline.contains("Buy 5 Skeins"))
        assertTrue(yarnAdvice.tips.any { it.contains("Plant fibers") })
    }

    @Test
    fun yarnSubRejectsNonFiniteAndHugeInputsWithoutOverflow() {
        val infResult =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 220,
                    patternSkeinsRequired = Double.POSITIVE_INFINITY,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 200,
                ),
            )
        assertFalse(infResult.isValid)

        val nanResult =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 220,
                    patternSkeinsRequired = Double.NaN,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 200,
                ),
            )
        assertFalse(nanResult.isValid)

        val hugeSkeins =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 220,
                    patternSkeinsRequired = 1e15,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 200,
                ),
            )
        assertFalse(hugeSkeins.isValid)

        val maxValid =
            YarnSubstitutionCalculator.estimate(
                YarnSubInput(
                    patternWeight = YarnWeightCategory.DK,
                    patternMetersPerSkein = 100_000,
                    patternSkeinsRequired = 10_000.0,
                    subWeight = YarnWeightCategory.DK,
                    subMetersPerSkein = 100_000,
                    includeSafetyBuffer = true,
                ),
            )
        assertTrue(maxValid.isValid)
        assertTrue(maxValid.adjustedSubMeters > 0)
        assertTrue(maxValid.skeinsToBuy > 0)
    }

    @Test
    fun gaugeRejectsNonFiniteAndHugeInputs() {
        val infGauge =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = Double.POSITIVE_INFINITY,
                    swatchRows = 24.0,
                    swatchWidth = 10.0,
                    swatchHeight = 10.0,
                    targetWidth = 40.0,
                    targetLength = 50.0,
                ),
            )
        assertFalse(infGauge.isValid)

        val hugeGauge =
            GaugeAndNeedleCalculator.calculateGauge(
                GaugeCalculationInput(
                    swatchStitches = 22.0,
                    swatchRows = 24.0,
                    swatchWidth = 10.0,
                    swatchHeight = 10.0,
                    targetWidth = 1e9,
                    targetLength = 50.0,
                ),
            )
        assertFalse(hugeGauge.isValid)
    }

    @Test
    fun backupSerializerRejectsInvalidSchemaNegativeCountsAndBlankTitles() {
        val validProject = CounterProject(id = 1L, title = "Cardigan", updatedAtEpochMs = 100L)
        val badSchema =
            StitchTallyBackupPayload(
                schemaVersion = 99,
                exportedAtEpochMs = 100L,
                projects = listOf(validProject),
                linkedCounters = emptyList(),
                milestones = emptyList(),
                yarnStash = emptyList(),
            )
        assertTrue(ProjectBackupSerializer.decodeBackup(ProjectBackupSerializer.encodeBackup(badSchema)).isFailure)

        val blankTitle =
            badSchema.copy(
                schemaVersion = 1,
                projects = listOf(validProject.copy(title = "   ")),
            )
        assertTrue(ProjectBackupSerializer.decodeBackup(ProjectBackupSerializer.encodeBackup(blankTitle)).isFailure)

        val negativeRow =
            badSchema.copy(
                schemaVersion = 1,
                projects = listOf(validProject.copy(currentRow = -1)),
            )
        assertTrue(ProjectBackupSerializer.decodeBackup(ProjectBackupSerializer.encodeBackup(negativeRow)).isFailure)

        val badRepeat =
            badSchema.copy(
                schemaVersion = 1,
                projects = listOf(validProject),
                linkedCounters = listOf(LinkedCounter(id = 1L, projectId = 1L, name = "Cable", repeatLength = 0)),
            )
        assertTrue(ProjectBackupSerializer.decodeBackup(ProjectBackupSerializer.encodeBackup(badRepeat)).isFailure)

        val badSkein =
            badSchema.copy(
                schemaVersion = 1,
                projects = listOf(validProject),
                yarnStash = listOf(YarnSkein(id = 1L, brandName = "Wool", colorway = "Red", remainingSkeins = -1.0)),
            )
        assertTrue(ProjectBackupSerializer.decodeBackup(ProjectBackupSerializer.encodeBackup(badSkein)).isFailure)
    }
}
