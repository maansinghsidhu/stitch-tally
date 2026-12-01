package io.appfactory.stitchtally.data.repository

import io.appfactory.stitchtally.data.local.ProjectDao
import io.appfactory.stitchtally.data.local.YarnStashDao
import io.appfactory.stitchtally.data.local.toDomain
import io.appfactory.stitchtally.data.local.toEntity
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.domain.engine.CounterStepResult
import io.appfactory.stitchtally.domain.engine.MultiCounterLinkEngine
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StitchTallyRepository(
    private val projectDao: ProjectDao,
    private val yarnStashDao: YarnStashDao,
    private val preferencesRepository: StitchPreferencesRepository,
) {
    fun observeProjects(): Flow<List<CounterProject>> =
        projectDao.observeProjects().map { list -> list.map { it.toDomain() } }

    fun observeLinkedCounters(projectId: Long): Flow<List<LinkedCounter>> =
        projectDao.observeLinkedCounters(projectId).map { list -> list.map { it.toDomain() } }

    fun observeMilestones(projectId: Long): Flow<List<RowMilestoneNote>> =
        projectDao.observeMilestones(projectId).map { list -> list.map { it.toDomain() } }

    fun observeYarnStash(): Flow<List<YarnSkein>> =
        yarnStashDao.observeYarnStash().map { list -> list.map { it.toDomain() } }

    suspend fun ensureStarterDataSeeded() {
        val prefs = preferencesRepository.getSync()
        if (prefs.seededStarterData) return
        val existing = projectDao.getProjectsSync()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val projectId =
                projectDao.insertProject(
                    CounterProject(
                        title = "Nordic Cable Cardigan",
                        craftType = CraftType.KNITTING,
                        currentRow = 12,
                        targetRows = 64,
                        currentStitches = 96,
                        needleOrHookLabel = "4.5 mm / US 7",
                        yarnLabel = "Unbleached Merino DK",
                        updatedAtEpochMs = now,
                    ).toEntity(),
                )
            projectDao.insertLinkedCounter(
                LinkedCounter(
                    projectId = projectId,
                    name = "8-Row Cable Twist",
                    currentValue = 4,
                    repeatLength = 8,
                    completedRepeats = 1,
                    isLinkedToPrimary = true,
                    stepPerRow = 1,
                    resetOnRepeat = true,
                ).toEntity(),
            )
            projectDao.insertLinkedCounter(
                LinkedCounter(
                    projectId = projectId,
                    name = "Raglan Inc (Every 4)",
                    currentValue = 0,
                    repeatLength = 4,
                    completedRepeats = 3,
                    isLinkedToPrimary = true,
                    stepPerRow = 1,
                    resetOnRepeat = true,
                ).toEntity(),
            )
            projectDao.insertMilestone(
                RowMilestoneNote(
                    projectId = projectId,
                    triggerRow = 16,
                    title = "Cable Crossing Row",
                    instruction = "C4F across center panel; check edge tension.",
                ).toEntity(),
            )
            projectDao.insertMilestone(
                RowMilestoneNote(
                    projectId = projectId,
                    triggerRow = 24,
                    title = "Change to Color B",
                    instruction = "Join Madder Rose contrast stripe on Right Side.",
                ).toEntity(),
            )
            projectDao.insertMilestone(
                RowMilestoneNote(
                    projectId = projectId,
                    triggerRow = 48,
                    title = "Divide Sleeves & Body",
                    instruction = "Place 34 sleeve stitches on waste yarn; cast on 6 underarm sts.",
                ).toEntity(),
            )
            yarnStashDao.insertSkein(
                YarnSkein(
                    brandName = "Atelier Merino",
                    colorway = "Unbleached Wool",
                    dyeLot = "DL-402",
                    weightCategory = YarnWeightCategory.DK,
                    fiberContent = "100% Superwash Merino",
                    totalSkeins = 6.0,
                    remainingSkeins = 4.5,
                    metersPerSkein = 225,
                    gramsPerSkein = 100,
                    allocatedProjectId = projectId,
                    notes = "Main body yarn for cardigan",
                ).toEntity(),
            )
            yarnStashDao.insertSkein(
                YarnSkein(
                    brandName = "Botanical Dye Co.",
                    colorway = "Madder Rose",
                    dyeLot = "MR-118",
                    weightCategory = YarnWeightCategory.DK,
                    fiberContent = "85% Merino, 15% Silk",
                    totalSkeins = 2.0,
                    remainingSkeins = 2.0,
                    metersPerSkein = 212,
                    gramsPerSkein = 100,
                    allocatedProjectId = projectId,
                    notes = "Contrast cuff and yoke stripe",
                ).toEntity(),
            )
            preferencesRepository.setActiveProjectId(projectId)
        }
        preferencesRepository.markStarterSeeded()
    }

    suspend fun createProject(project: CounterProject): Long {
        val now = System.currentTimeMillis()
        val id = projectDao.insertProject(project.copy(updatedAtEpochMs = now).toEntity())
        preferencesRepository.setActiveProjectId(id)
        return id
    }

    suspend fun deleteProject(projectId: Long) {
        projectDao.deleteProject(projectId)
        val remaining = projectDao.getProjectsSync()
        preferencesRepository.setActiveProjectId(remaining.firstOrNull()?.id ?: -1L)
    }

    suspend fun stepActiveProjectPrimaryRow(delta: Int): CounterStepResult? {
        val project = getActiveProjectSync() ?: return null
        return stepProjectPrimaryRow(project.id, delta)
    }

    suspend fun stepProjectPrimaryRow(projectId: Long, delta: Int): CounterStepResult? {
        val entity = projectDao.getProjectById(projectId) ?: return null
        val project = entity.toDomain()
        val counters = projectDao.getLinkedCountersSync(projectId).map { it.toDomain() }
        val milestones = projectDao.getMilestonesSync(projectId).map { it.toDomain() }
        val result =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = counters,
                milestones = milestones,
                delta = delta,
                nowEpochMs = System.currentTimeMillis(),
            )
        projectDao.updateProject(result.project.toEntity())
        projectDao.updateLinkedCounters(result.linkedCounters.map { it.toEntity() })
        return result
    }

    suspend fun restoreRowSnapshot(
        projectId: Long,
        previousRow: Int,
        previousCounters: List<LinkedCounter>,
    ) {
        val entity = projectDao.getProjectById(projectId) ?: return
        projectDao.updateProject(
            entity.copy(
                currentRow = previousRow.coerceAtLeast(0),
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
        projectDao.updateLinkedCounters(previousCounters.map { it.toEntity() })
    }

    suspend fun addLinkedCounter(counter: LinkedCounter): Long =
        projectDao.insertLinkedCounter(counter.toEntity())

    suspend fun stepLinkedCounter(counter: LinkedCounter, delta: Int) {
        val updated = MultiCounterLinkEngine.stepSingleCounter(counter, delta)
        projectDao.updateLinkedCounter(updated.toEntity())
    }

    suspend fun resetLinkedCounter(counter: LinkedCounter) {
        val reset = MultiCounterLinkEngine.resetCounter(counter)
        projectDao.updateLinkedCounter(reset.toEntity())
    }

    suspend fun toggleCounterLink(counter: LinkedCounter) {
        projectDao.updateLinkedCounter(counter.copy(isLinkedToPrimary = !counter.isLinkedToPrimary).toEntity())
    }

    suspend fun deleteLinkedCounter(counterId: Long) {
        projectDao.deleteLinkedCounter(counterId)
    }

    suspend fun addMilestone(note: RowMilestoneNote): Long =
        projectDao.insertMilestone(note.toEntity())

    suspend fun toggleMilestoneCompleted(note: RowMilestoneNote) {
        projectDao.updateMilestone(note.copy(isCompleted = !note.isCompleted).toEntity())
    }

    suspend fun deleteMilestone(noteId: Long) {
        projectDao.deleteMilestone(noteId)
    }

    suspend fun upsertYarnSkein(skein: YarnSkein): Long =
        yarnStashDao.insertSkein(skein.toEntity())

    suspend fun adjustSkeinRemaining(skein: YarnSkein, deltaSkeins: Double) {
        val next = (skein.remainingSkeins + deltaSkeins).coerceIn(0.0, skein.totalSkeins.coerceAtLeast(1.0))
        yarnStashDao.updateSkein(skein.copy(remainingSkeins = next).toEntity())
    }

    suspend fun deleteYarnSkein(skeinId: Long) {
        yarnStashDao.deleteSkein(skeinId)
    }

    suspend fun getActiveProjectSync(): CounterProject? {
        val activeId = preferencesRepository.getSync().activeProjectId
        val byId = if (activeId > 0L) projectDao.getProjectById(activeId) else null
        return (byId ?: projectDao.getProjectsSync().firstOrNull())?.toDomain()
    }

    suspend fun getLinkedCountersSync(projectId: Long): List<LinkedCounter> =
        projectDao.getLinkedCountersSync(projectId).map { it.toDomain() }

    suspend fun getMilestonesSync(projectId: Long): List<RowMilestoneNote> =
        projectDao.getMilestonesSync(projectId).map { it.toDomain() }

    suspend fun getAllYarnSync(): List<YarnSkein> =
        yarnStashDao.getAllYarnSync().map { it.toDomain() }

    suspend fun buildBackupPayload(): StitchTallyBackupPayload =
        StitchTallyBackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            projects = projectDao.getProjectsSync().map { it.toDomain() },
            linkedCounters = projectDao.getAllLinkedCountersSync().map { it.toDomain() },
            milestones = projectDao.getAllMilestonesSync().map { it.toDomain() },
            yarnStash = yarnStashDao.getAllYarnSync().map { it.toDomain() },
        )
}
