package io.appfactory.stitchtally.domain.engine

import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote

data class CounterStepResult(
    val project: CounterProject,
    val linkedCounters: List<LinkedCounter>,
    val triggeredMilestones: List<RowMilestoneNote>,
    val wrappedCounterNames: List<String>,
)

/**
 * Pure-Kotlin Multi-Counter Link Engine.
 * Advancing or rewinding the primary project row cascades cleanly to all linked repeat,
 * cable, shaping, and colorwork counters with deterministic modulo wrap & repeat tracking.
 */
object MultiCounterLinkEngine {
    fun applyPrimaryDelta(
        project: CounterProject,
        linkedCounters: List<LinkedCounter>,
        milestones: List<RowMilestoneNote>,
        delta: Int,
        nowEpochMs: Long = 0L,
    ): CounterStepResult {
        if (delta == 0) {
            return CounterStepResult(
                project = project,
                linkedCounters = linkedCounters,
                triggeredMilestones = emptyList(),
                wrappedCounterNames = emptyList(),
            )
        }

        val nextRow = (project.currentRow + delta).coerceAtLeast(0)
        val effectiveDelta = nextRow - project.currentRow
        if (effectiveDelta == 0) {
            return CounterStepResult(
                project = project,
                linkedCounters = linkedCounters,
                triggeredMilestones = emptyList(),
                wrappedCounterNames = emptyList(),
            )
        }

        val wrappedNames = mutableListOf<String>()
        val updatedCounters =
            linkedCounters.map { counter ->
                if (!counter.isLinkedToPrimary) {
                    counter
                } else {
                    val step = effectiveDelta * counter.stepPerRow.coerceAtLeast(1)
                    val (updated, didWrap) = stepCounterInternal(counter, step)
                    if (didWrap) {
                        wrappedNames.add(counter.name)
                    }
                    updated
                }
            }

        val triggered =
            if (effectiveDelta > 0) {
                milestones
                    .filter { it.triggerRow in (project.currentRow + 1)..nextRow }
                    .sortedBy { it.triggerRow }
            } else {
                emptyList()
            }

        return CounterStepResult(
            project =
                project.copy(
                    currentRow = nextRow,
                    updatedAtEpochMs = if (nowEpochMs > 0L) nowEpochMs else project.updatedAtEpochMs,
                ),
            linkedCounters = updatedCounters,
            triggeredMilestones = triggered,
            wrappedCounterNames = wrappedNames,
        )
    }

    fun stepSingleCounter(counter: LinkedCounter, delta: Int): LinkedCounter =
        stepCounterInternal(counter, delta).first

    fun resetCounter(counter: LinkedCounter): LinkedCounter =
        counter.copy(currentValue = 0, completedRepeats = 0)

    private fun stepCounterInternal(
        counter: LinkedCounter,
        delta: Int,
    ): Pair<LinkedCounter, Boolean> {
        if (delta == 0) return counter to false

        if (!counter.resetOnRepeat || counter.repeatLength <= 0) {
            val nextValue = (counter.currentValue + delta).coerceAtLeast(0)
            return counter.copy(currentValue = nextValue) to false
        }

        val repeat = counter.repeatLength
        val totalBefore = (counter.completedRepeats * repeat) + counter.currentValue
        val totalAfter = (totalBefore + delta).coerceAtLeast(0)
        val newRepeats = totalAfter / repeat
        val newValue = totalAfter % repeat
        val wrappedForward = delta > 0 && newRepeats > counter.completedRepeats

        return counter.copy(
            currentValue = newValue,
            completedRepeats = newRepeats,
        ) to wrappedForward
    }
}
