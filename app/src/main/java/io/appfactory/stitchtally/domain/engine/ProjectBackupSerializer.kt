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

    private const val SUPPORTED_SCHEMA_VERSION = 1

    fun encodeBackup(payload: StitchTallyBackupPayload): String = json.encodeToString(payload)

    fun decodeBackup(rawJson: String): Result<StitchTallyBackupPayload> = runCatching {
        val payload = json.decodeFromString<StitchTallyBackupPayload>(rawJson)
        validateBackupPayload(payload)
        payload
    }

    private fun validateBackupPayload(payload: StitchTallyBackupPayload) {
        require(payload.schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${payload.schemaVersion}"
        }
        require(payload.exportedAtEpochMs >= 0L) { "Invalid backup timestamp" }
        payload.projects.forEach { project ->
            require(project.title.isNotBlank()) { "Project title must not be blank" }
            require(project.currentRow >= 0 && project.targetRows >= 0 && project.currentStitches >= 0) {
                "Project counts must be non-negative"
            }
            require(project.updatedAtEpochMs >= 0L) { "Project timestamp must be non-negative" }
        }
        payload.linkedCounters.forEach { counter ->
            require(counter.name.isNotBlank()) { "Linked counter name must not be blank" }
            require(counter.currentValue >= 0 && counter.completedRepeats >= 0) {
                "Linked counter values must be non-negative"
            }
            require(counter.repeatLength > 0 && counter.stepPerRow > 0) {
                "Linked counter repeat length and step must be positive"
            }
        }
        payload.milestones.forEach { note ->
            require(note.title.isNotBlank()) { "Milestone title must not be blank" }
            require(note.triggerRow >= 0) { "Milestone trigger row must be non-negative" }
        }
        payload.yarnStash.forEach { skein ->
            require(skein.brandName.isNotBlank()) { "Yarn brand name must not be blank" }
            require(skein.totalSkeins.isFinite() && skein.totalSkeins >= 0.0) {
                "Yarn total skeins must be non-negative"
            }
            require(skein.remainingSkeins.isFinite() && skein.remainingSkeins >= 0.0) {
                "Yarn remaining skeins must be non-negative"
            }
            require(skein.metersPerSkein >= 0 && skein.gramsPerSkein >= 0) {
                "Yarn meters and grams must be non-negative"
            }
        }
    }

    fun formatPrintableProjectCard(
        project: CounterProject,
        counters: List<LinkedCounter>,
        milestones: List<RowMilestoneNote>,
        allocatedYarn: List<YarnSkein>,
    ): String = buildString {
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
