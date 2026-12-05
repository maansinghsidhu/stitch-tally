package io.appfactory.stitchtally.ui.screens.settings

import android.content.Context
import android.net.Uri
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.domain.engine.ProjectBackupSerializer
import io.appfactory.stitchtally.platform.AppLocaleManager
import io.appfactory.stitchtally.platform.ProjectCardExporter
import io.appfactory.stitchtally.platform.StitchTallyWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

internal object AtelierExportHelper {
    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
    private const val BUFFER_SIZE = 8192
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
                val localized = AppLocaleManager.wrapContext(action.context)
                val removed = ProjectCardExporter.clearExportCache(action.context)
                statusMessage.value =
                    if (removed > 0) {
                        localized.getString(R.string.status_cache_cleared, removed)
                    } else {
                        localized.getString(R.string.status_cache_already_clean)
                    }
            }
        }
    }

    private suspend fun exportJson(
        context: Context,
        stitchRepository: StitchTallyRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        val localized = AppLocaleManager.wrapContext(context)
        val payload = stitchRepository.buildBackupPayload()
        ProjectCardExporter
            .exportJsonBackup(context, payload)
            .onSuccess { file ->
                val intent =
                    ProjectCardExporter.buildShareIntent(
                        context = context,
                        file = file,
                        mimeType = "application/json",
                        title = localized.getString(R.string.status_export_json_title),
                    )
                runCatching { context.startActivity(intent) }
                statusMessage.value = localized.getString(R.string.status_exported_json, payload.projects.size)
            }.onFailure {
                statusMessage.value = localized.getString(R.string.status_export_failed, it.message.orEmpty())
            }
    }

    private suspend fun importJson(
        context: Context,
        uri: Uri,
        stitchRepository: StitchTallyRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        val localized = AppLocaleManager.wrapContext(context)
        val rawText =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        readUtf8WithLimit(stream, MAX_BACKUP_BYTES)
                    }
                }.getOrElse { error ->
                    if (error is CancellationException) throw error
                    null
                }
            }
        if (rawText.isNullOrBlank()) {
            statusMessage.value = localized.getString(R.string.status_import_read_failed)
        } else {
            ProjectBackupSerializer
                .decodeBackup(rawText)
                .onSuccess { payload ->
                    runCatching {
                        val restored = stitchRepository.restoreFromBackupPayload(payload)
                        StitchTallyWidgetUpdater.refreshAll(context)
                        restored
                    }.onSuccess { restored ->
                        statusMessage.value =
                            if (restored > 0) {
                                localized.getString(R.string.status_imported_json, restored)
                            } else {
                                localized.getString(R.string.status_import_already_on_device)
                            }
                    }.onFailure { error ->
                        if (error is CancellationException) throw error
                        statusMessage.value = localized.getString(R.string.status_import_invalid)
                    }
                }.onFailure {
                    statusMessage.value = localized.getString(R.string.status_import_invalid)
                }
        }
    }

    private fun readUtf8WithLimit(inputStream: InputStream, maxBytes: Int): String {
        val buffer = ByteArray(BUFFER_SIZE)
        val output = ByteArrayOutputStream()
        var totalBytes = 0
        while (true) {
            val read = inputStream.read(buffer)
            if (read <= 0) break
            totalBytes += read
            require(totalBytes <= maxBytes) { "Backup file exceeds $maxBytes bytes limit" }
            output.write(buffer, 0, read)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private suspend fun exportPdf(
        context: Context,
        stitchRepository: StitchTallyRepository,
        craftExtrasRepository: CraftExtrasRepository,
        statusMessage: MutableStateFlow<String?>,
    ) {
        val localized = AppLocaleManager.wrapContext(context)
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
                        title = localized.getString(R.string.status_pdf_share_title, project.title),
                    )
                runCatching { context.startActivity(intent) }
                statusMessage.value = localized.getString(R.string.status_pdf_generated, project.title)
            }.onFailure {
                statusMessage.value = localized.getString(R.string.status_pdf_failed, it.message.orEmpty())
            }
    }
}
