package io.appfactory.stitchtally.domain.engine

import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StitchTallyBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val projects: List<CounterProject>,
    val linkedCounters: List<LinkedCounter>,
    val milestones: List<RowMilestoneNote>,
    val yarnStash: List<YarnSkein>,
)

object ProjectBackupSerializer {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encodeBackup(payload: StitchTallyBackupPayload): String = json.encodeToString(payload)

    fun decodeBackup(rawJson: String): Result<StitchTallyBackupPayload> =
        runCatching {
            json.decodeFromString<StitchTallyBackupPayload>(rawJson)
        }

    fun formatPrintableProjectCard(
        project: CounterProject,
        counters: List<LinkedCounter>,
        milestones: List<RowMilestoneNote>,
        allocatedYarn: List<YarnSkein>,
    ): String =
        buildString {
            appendLine("STITCHTALLY — ATELIER PROJECT CARD")
            appendLine("==================================")
            appendLine("Project: ${project.title}")
            appendLine("Craft: ${project.craftType.label}")
            appendLine("Progress: Row ${project.currentRow} of ${project.targetRows}")
            appendLine("Stitches: ${project.currentStitches} sts")
            appendLine("Tools: ${project.needleOrHookLabel}")
            appendLine("Yarn: ${project.yarnLabel}")
            appendLine()
            appendLine("Linked Repeats & Shaping Counters:")
            if (counters.isEmpty()) {
                appendLine("  - None configured")
            } else {
                counters.forEach { counter ->
                    val mode = if (counter.isLinkedToPrimary) "Linked" else "Manual"
                    appendLine(
                        "  - ${counter.name}: ${counter.currentValue}/${counter.repeatLength} " +
                            "(Completed: ${counter.completedRepeats}, $mode)",
                    )
                }
            }
            appendLine()
            appendLine("Row Milestones:")
            if (milestones.isEmpty()) {
                appendLine("  - No row notes yet")
            } else {
                milestones.sortedBy { it.triggerRow }.forEach { note ->
                    val marker = if (note.isCompleted || project.currentRow >= note.triggerRow) "[x]" else "[ ]"
                    appendLine("  $marker Row ${note.triggerRow} — ${note.title}: ${note.instruction}")
                }
            }
            if (allocatedYarn.isNotEmpty()) {
                appendLine()
                appendLine("Allocated Yarn Stash:")
                allocatedYarn.forEach { skein ->
                    appendLine(
                        "  - ${skein.brandName} ${skein.colorway} (${skein.weightCategory.label}) " +
                            "— ${skein.remainingSkeins}/${skein.totalSkeins} skeins (${skein.remainingMeters} m)",
                    )
                }
            }
        }
}
