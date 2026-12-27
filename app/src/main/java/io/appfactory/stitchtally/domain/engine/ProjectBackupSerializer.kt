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
    private const val MAX_PROJECTS = 500
    private const val MAX_COUNTERS = 2_000
    private const val MAX_MILESTONES = 5_000
    private const val MAX_YARN_SKEINS = 2_000
    private const val MAX_LABEL_LEN = 240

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
        require(payload.projects.size <= MAX_PROJECTS) { "Too many projects in backup" }
        require(payload.linkedCounters.size <= MAX_COUNTERS) { "Too many counters in backup" }
        require(payload.milestones.size <= MAX_MILESTONES) { "Too many milestones in backup" }
        require(payload.yarnStash.size <= MAX_YARN_SKEINS) { "Too many yarn skeins in backup" }
        validateProjectsAndCounters(payload)
        validateMilestonesAndYarn(payload)
    }

    private fun validateProjectsAndCounters(payload: StitchTallyBackupPayload) {
        payload.projects.forEach { project ->
            require(project.title.isNotBlank() && project.title.length <= MAX_LABEL_LEN) { "Project title is invalid" }
            require(project.currentRow >= 0 && project.targetRows >= 0 && project.currentStitches >= 0) {
                "Project counts must be non-negative"
            }
            require(project.updatedAtEpochMs >= 0L) { "Project timestamp must be non-negative" }
        }
        payload.linkedCounters.forEach { counter ->
            require(counter.name.isNotBlank() && counter.name.length <= MAX_LABEL_LEN) {
                "Linked counter name is invalid"
            }
            require(counter.currentValue >= 0 && counter.completedRepeats >= 0) {
                "Linked counter values must be non-negative"
            }
            require(counter.repeatLength > 0 && counter.stepPerRow > 0) {
                "Linked counter repeat length and step must be positive"
            }
        }
    }

    private fun validateMilestonesAndYarn(payload: StitchTallyBackupPayload) {
        payload.milestones.forEach { note ->
            require(note.title.isNotBlank() && note.title.length <= MAX_LABEL_LEN) { "Milestone title is invalid" }
            require(note.triggerRow >= 0) { "Milestone trigger row must be non-negative" }
        }
        payload.yarnStash.forEach { skein ->
            require(skein.brandName.isNotBlank() && skein.brandName.length <= MAX_LABEL_LEN) {
                "Yarn brand name is invalid"
            }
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
