package io.appfactory.stitchtally.ui.screens.settings

import android.content.Context
import android.net.Uri
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.domain.engine.ProjectBackupSerializer
import io.appfactory.stitchtally.platform.ProjectCardExporter
import io.appfactory.stitchtally.platform.StitchTallyWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

internal object AtelierExportHelper {
    suspend fun handleAction(
        action: DataExportAction,
        stitchRepository: StitchTallyRepository,
        craftExtrasRepository: CraftExtrasRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        when (action) {
            is DataExportAction.ExportJson -> exportJson(action.context, stitchRepository, statusMessage)
            is DataExportAction.ImportJson -> importJson(action.context, action.uri, stitchRepository, statusMessage)
            is DataExportAction.ExportPdfCard ->
                exportPdf(action.context, stitchRepository, craftExtrasRepository, statusMessage)
            is DataExportAction.ClearCache -> {
                val removed = ProjectCardExporter.clearExportCache(action.context)
                statusMessage.value =
                    if (removed > 0) "Cleared $removed temporary export file(s)" else "Export cache is already clean"
            }
        }
    }

    private suspend fun exportJson(
        context: Context,
        stitchRepository: StitchTallyRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        val payload = stitchRepository.buildBackupPayload()
        ProjectCardExporter
            .exportJsonBackup(context, payload)
            .onSuccess { file ->
                val intent =
                    ProjectCardExporter.buildShareIntent(
                        context = context,
                        file = file,
                        mimeType = "application/json",
                        title = "Export StitchTally JSON Backup",
                    )
                runCatching { context.startActivity(intent) }
                statusMessage.value = "Exported JSON backup (${payload.projects.size} projects)"
            }.onFailure { statusMessage.value = "Backup export failed: ${it.message}" }
    }

    private suspend fun importJson(
        context: Context,
        uri: Uri,
        stitchRepository: StitchTallyRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        val rawText =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
        if (rawText.isNullOrBlank()) {
            statusMessage.value = "Could not read selected backup file."
        } else {
            ProjectBackupSerializer
                .decodeBackup(rawText)
                .onSuccess { payload ->
                    val restored = stitchRepository.restoreFromBackupPayload(payload)
                    StitchTallyWidgetUpdater.refreshAll(context)
                    statusMessage.value =
                        if (restored > 0) {
                            "Restored $restored item(s) from JSON backup"
                        } else {
                            "All projects and skeins in this backup are already on device"
                        }
                }.onFailure {
                    statusMessage.value = "Invalid StitchTally backup JSON file."
                }
        }
    }

    private suspend fun exportPdf(
        context: Context,
        stitchRepository: StitchTallyRepository,
        craftExtrasRepository: CraftExtrasRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        val project = stitchRepository.getActiveProjectSync() ?: return
        val counters = craftExtrasRepository.getLinkedCountersSync(project.id)
        val milestones = craftExtrasRepository.getMilestonesSync(project.id)
        val allocated = craftExtrasRepository.getAllYarnSync().filter { it.allocatedProjectId == project.id }
        ProjectCardExporter
            .exportPrintableProjectCardPdf(
                context = context,
                project = project,
                counters = counters,
                milestones = milestones,
                allocatedYarn = allocated,
            ).onSuccess { file ->
                val intent =
                    ProjectCardExporter.buildShareIntent(
                        context = context,
                        file = file,
                        mimeType = "application/pdf",
                        title = "Share ${project.title} Project Card PDF",
                    )
                runCatching { context.startActivity(intent) }
                statusMessage.value = "Generated PDF card for ${project.title}"
            }.onFailure {
                statusMessage.value = "PDF export failed: ${it.message}"
            }
    }
}
