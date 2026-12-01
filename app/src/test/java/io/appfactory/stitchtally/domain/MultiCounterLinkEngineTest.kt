package io.appfactory.stitchtally.domain

import io.appfactory.stitchtally.domain.engine.MultiCounterLinkEngine
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiCounterLinkEngineTest {
    @Test
    fun primaryIncrementCascadesToLinkedCounters() {
        val project = sampleProject(currentRow = 4, updatedAtEpochMs = 100L)
        val cable = sampleCounter(id = 1L, name = "Cable", currentValue = 2, repeatLength = 8)
        val raglan =
            sampleCounter(
                id = 2L,
                name = "Raglan",
                currentValue = 1,
                repeatLength = 6,
                stepPerRow = 2,
            )

        val result =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = listOf(cable, raglan),
                milestones = emptyList(),
                delta = 2,
                nowEpochMs = 999L,
            )

        assertEquals(6, result.project.currentRow)
        assertEquals(999L, result.project.updatedAtEpochMs)
        assertEquals(4, result.linkedCounters[0].currentValue)
        assertEquals(0, result.linkedCounters[0].completedRepeats)
        assertEquals(5, result.linkedCounters[1].currentValue)
        assertEquals(0, result.linkedCounters[1].completedRepeats)
        assertTrue(result.wrappedCounterNames.isEmpty())
    }

    @Test
    fun moduloWrapIncrementsCompletedRepeatsAndReportsWrappedNames() {
        val project = sampleProject(currentRow = 15)
        val cable =
            sampleCounter(
                id = 1L,
                name = "8-Row Cable",
                currentValue = 7,
                repeatLength = 8,
                completedRepeats = 1,
            )
        val stripe =
            sampleCounter(
                id = 2L,
                name = "Stripe",
                currentValue = 2,
                repeatLength = 4,
                completedRepeats = 0,
            )

        val result =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = listOf(cable, stripe),
                milestones = emptyList(),
                delta = 2,
            )

        assertEquals(17, result.project.currentRow)
        assertEquals(1, result.linkedCounters[0].currentValue)
        assertEquals(2, result.linkedCounters[0].completedRepeats)
        assertEquals(0, result.linkedCounters[1].currentValue)
        assertEquals(1, result.linkedCounters[1].completedRepeats)
        assertEquals(listOf("8-Row Cable", "Stripe"), result.wrappedCounterNames)
    }

    @Test
    fun nonResettingCounterAccumulatesWithoutWrapping() {
        val project = sampleProject(currentRow = 5)
        val total =
            sampleCounter(
                id = 1L,
                name = "Total Texture Rows",
                currentValue = 7,
                repeatLength = 8,
                completedRepeats = 0,
                resetOnRepeat = false,
            )

        val result =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = listOf(total),
                milestones = emptyList(),
                delta = 3,
            )

        assertEquals(10, result.linkedCounters[0].currentValue)
        assertEquals(0, result.linkedCounters[0].completedRepeats)
        assertTrue(result.wrappedCounterNames.isEmpty())
    }

    @Test
    fun primaryDecrementRewindsCompletedRepeatsCleanly() {
        val project = sampleProject(currentRow = 16)
        val cable =
            sampleCounter(
                id = 1L,
                name = "8-Row Cable",
                currentValue = 0,
                repeatLength = 8,
                completedRepeats = 2,
            )

        val result =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = listOf(cable),
                milestones = emptyList(),
                delta = -1,
            )

        assertEquals(15, result.project.currentRow)
        assertEquals(7, result.linkedCounters[0].currentValue)
        assertEquals(1, result.linkedCounters[0].completedRepeats)
        assertTrue(result.wrappedCounterNames.isEmpty())
        assertTrue(result.triggeredMilestones.isEmpty())
    }

    @Test
    fun primaryDecrementClampsAtZeroWhenRewindingPastStart() {
        val project = sampleProject(currentRow = 2)
        val cable =
            sampleCounter(
                id = 1L,
                name = "8-Row Cable",
                currentValue = 1,
                repeatLength = 8,
                completedRepeats = 0,
            )

        val clampedResult =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = listOf(cable),
                milestones = emptyList(),
                delta = -5,
            )

        assertEquals(0, clampedResult.project.currentRow)
        assertEquals(0, clampedResult.linkedCounters[0].currentValue)
        assertEquals(0, clampedResult.linkedCounters[0].completedRepeats)

        val atZeroResult =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = clampedResult.project,
                linkedCounters = clampedResult.linkedCounters,
                milestones = emptyList(),
                delta = -1,
            )

        assertEquals(0, atZeroResult.project.currentRow)
        assertEquals(0, atZeroResult.linkedCounters[0].currentValue)
        assertEquals(0, atZeroResult.linkedCounters[0].completedRepeats)
    }

    @Test
    fun unlinkedCountersRemainUntouchedAcrossIncrementsAndDecrements() {
        val project = sampleProject(currentRow = 10)
        val linked = sampleCounter(id = 1L, name = "Linked", currentValue = 3, repeatLength = 8)
        val manual =
            sampleCounter(
                id = 2L,
                name = "Manual Sleeve",
                currentValue = 5,
                repeatLength = 6,
                completedRepeats = 2,
                isLinkedToPrimary = false,
            )

        val forward =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = listOf(linked, manual),
                milestones = emptyList(),
                delta = 2,
            )
        assertEquals(5, forward.linkedCounters[0].currentValue)
        assertEquals(manual, forward.linkedCounters[1])

        val backward =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = forward.project,
                linkedCounters = forward.linkedCounters,
                milestones = emptyList(),
                delta = -3,
            )
        assertEquals(2, backward.linkedCounters[0].currentValue)
        assertEquals(manual, backward.linkedCounters[1])
    }

    @Test
    fun milestonesTriggerOnlyOnForwardCrossing() {
        val project = sampleProject(currentRow = 10)
        val alreadyPassed =
            RowMilestoneNote(
                id = 1L,
                projectId = 1L,
                triggerRow = 10,
                title = "Past",
                instruction = "x",
            )
        val row13 = RowMilestoneNote(id = 2L, projectId = 1L, triggerRow = 13, title = "Second", instruction = "y")
        val row11 = RowMilestoneNote(id = 3L, projectId = 1L, triggerRow = 11, title = "First", instruction = "z")
        val row15 = RowMilestoneNote(id = 4L, projectId = 1L, triggerRow = 15, title = "Future", instruction = "w")
        val notes = listOf(alreadyPassed, row13, row11, row15)

        val forward =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = emptyList(),
                milestones = notes,
                delta = 3,
            )
        assertEquals(listOf(row11, row13), forward.triggeredMilestones)

        val backward =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = forward.project,
                linkedCounters = emptyList(),
                milestones = notes,
                delta = -2,
            )
        assertTrue(backward.triggeredMilestones.isEmpty())

        val noOp =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = emptyList(),
                milestones = notes,
                delta = 0,
            )
        assertEquals(project, noOp.project)
        assertTrue(noOp.triggeredMilestones.isEmpty())
    }

    @Test
    fun stepSingleCounterAndResetCounterUpdateOnlyTargetFields() {
        val initial =
            sampleCounter(
                id = 7L,
                name = "Pocket Rib",
                currentValue = 4,
                repeatLength = 6,
                completedRepeats = 1,
                isLinkedToPrimary = false,
            )

        val steppedForward = MultiCounterLinkEngine.stepSingleCounter(initial, delta = 4)
        assertEquals(2, steppedForward.currentValue)
        assertEquals(2, steppedForward.completedRepeats)

        val steppedBack = MultiCounterLinkEngine.stepSingleCounter(steppedForward, delta = -3)
        assertEquals(5, steppedBack.currentValue)
        assertEquals(1, steppedBack.completedRepeats)

        val unchanged = MultiCounterLinkEngine.stepSingleCounter(steppedBack, delta = 0)
        assertEquals(steppedBack, unchanged)

        val reset = MultiCounterLinkEngine.resetCounter(steppedBack)
        assertEquals(0, reset.currentValue)
        assertEquals(0, reset.completedRepeats)
        assertEquals("Pocket Rib", reset.name)
        assertEquals(6, reset.repeatLength)
    }

    private fun sampleProject(
        currentRow: Int = 0,
        updatedAtEpochMs: Long = 0L,
    ): CounterProject =
        CounterProject(
            id = 1L,
            title = "Nordic Sweater",
            craftType = CraftType.KNITTING,
            currentRow = currentRow,
            targetRows = 60,
            updatedAtEpochMs = updatedAtEpochMs,
        )

    @Suppress("LongParameterList")
    private fun sampleCounter(
        id: Long,
        name: String,
        currentValue: Int,
        repeatLength: Int,
        completedRepeats: Int = 0,
        isLinkedToPrimary: Boolean = true,
        stepPerRow: Int = 1,
        resetOnRepeat: Boolean = true,
    ): LinkedCounter =
        LinkedCounter(
            id = id,
            projectId = 1L,
            name = name,
            currentValue = currentValue,
            repeatLength = repeatLength,
            completedRepeats = completedRepeats,
            isLinkedToPrimary = isLinkedToPrimary,
            stepPerRow = stepPerRow,
            resetOnRepeat = resetOnRepeat,
        )
}
