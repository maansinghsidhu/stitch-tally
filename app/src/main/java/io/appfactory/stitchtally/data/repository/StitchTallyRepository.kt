package io.appfactory.stitchtally.data.repository

import androidx.room.withTransaction
import io.appfactory.stitchtally.data.local.LinkedCounterDao
import io.appfactory.stitchtally.data.local.MilestoneDao
import io.appfactory.stitchtally.data.local.ProjectDao
import io.appfactory.stitchtally.data.local.StitchTallyDatabase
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StitchTallyRepository(
    private val projectDao: ProjectDao,
    private val linkedCounterDao: LinkedCounterDao,
    private val milestoneDao: MilestoneDao,
    private val yarnStashDao: YarnStashDao,
    private val preferencesRepository: StitchPreferencesRepository,
    private val database: StitchTallyDatabase? = null,
) {
    private val rowMutationMutex = Mutex()
    private val seedMutex = Mutex()

    fun observeProjects(): Flow<List<CounterProject>> =
        projectDao.observeProjects().map { list -> list.map { it.toDomain() } }

    suspend fun ensureStarterDataSeeded() {
        if (preferencesRepository.getSync().seededStarterData) return
        seedMutex.withLock {
            if (preferencesRepository.getSync().seededStarterData) return@withLock
            val seededProjectId =
                database.runInTransaction {
                    if (projectDao.getProjectsSync().isEmpty()) {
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
                                    updatedAtEpochMs = System.currentTimeMillis(),
                                ).toEntity(),
                            )
                        seedStarterCountersAndNotes(linkedCounterDao, milestoneDao, projectId)
                        seedStarterYarn(yarnStashDao, projectId)
                        projectId
                    } else {
                        null
                    }
                }
            if (seededProjectId != null) {
                preferencesRepository.setActiveProjectId(seededProjectId)
            }
            preferencesRepository.markStarterSeeded()
        }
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

    suspend fun stepProjectPrimaryRow(projectId: Long, delta: Int): CounterStepResult? = rowMutationMutex.withLock {
        val entity = projectDao.getProjectById(projectId) ?: return@withLock null
        val project = entity.toDomain()
        val counters = linkedCounterDao.getLinkedCountersSync(projectId).map { it.toDomain() }
        val milestones = milestoneDao.getMilestonesSync(projectId).map { it.toDomain() }
        val result =
            MultiCounterLinkEngine.applyPrimaryDelta(
                project = project,
                linkedCounters = counters,
                milestones = milestones,
                delta = delta,
                nowEpochMs = System.currentTimeMillis(),
            )
        projectDao.updateProject(result.project.toEntity())
        linkedCounterDao.updateLinkedCounters(result.linkedCounters.map { it.toEntity() })
        result
    }

    suspend fun restoreRowSnapshot(projectId: Long, previousRow: Int, previousCounters: List<LinkedCounter>) {
        rowMutationMutex.withLock {
            val entity = projectDao.getProjectById(projectId) ?: return@withLock
            projectDao.updateProject(
                entity.copy(
                    currentRow = previousRow.coerceAtLeast(0),
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
            linkedCounterDao.updateLinkedCounters(previousCounters.map { it.toEntity() })
        }
    }

    suspend fun getActiveProjectSync(): CounterProject? {
        val activeId = preferencesRepository.getSync().activeProjectId
        val byId = if (activeId > 0L) projectDao.getProjectById(activeId) else null
        return (byId ?: projectDao.getProjectsSync().firstOrNull())?.toDomain()
    }

    suspend fun buildBackupPayload(): StitchTallyBackupPayload = StitchTallyBackupPayload(
        exportedAtEpochMs = System.currentTimeMillis(),
        projects = projectDao.getProjectsSync().map { it.toDomain() },
        linkedCounters = linkedCounterDao.getAllLinkedCountersSync().map { it.toDomain() },
        milestones = milestoneDao.getAllMilestonesSync().map { it.toDomain() },
        yarnStash = yarnStashDao.getAllYarnSync().map { it.toDomain() },
    )

    suspend fun restoreFromBackupPayload(payload: StitchTallyBackupPayload): Int = rowMutationMutex.withLock {
        val (restoredTotal, firstProjectId) =
            database.runInTransaction {
                val (projectIdMap, insertedProjectIds, restoredProjects) = restoreProjects(projectDao, payload)
                restoreCountersAndMilestones(linkedCounterDao, milestoneDao, payload, projectIdMap, insertedProjectIds)
                val restoredSkeins = restoreYarnSkeins(yarnStashDao, payload, projectIdMap)
                val fallbackProjectId = projectDao.getProjectsSync().firstOrNull()?.id
                (restoredProjects + restoredSkeins) to fallbackProjectId
            }

        val currentActive = preferencesRepository.getSync().activeProjectId
        if (currentActive <= 0L && firstProjectId != null) {
            preferencesRepository.setActiveProjectId(firstProjectId)
        }
        restoredTotal
    }
}

private suspend fun <T> StitchTallyDatabase?.runInTransaction(block: suspend () -> T): T = if (this != null) {
    withTransaction { block() }
} else {
    block()
}

private suspend fun restoreProjects(
    projectDao: ProjectDao,
    payload: StitchTallyBackupPayload,
): Triple<Map<Long, Long>, Set<Long>, Int> {
    val existingProjects = projectDao.getProjectsSync()
    val projectIdMap = mutableMapOf<Long, Long>()
    val insertedProjectIds = mutableSetOf<Long>()
    var restored = 0
    payload.projects.forEach { project ->
        val duplicate =
            existingProjects.firstOrNull {
                it.title == project.title && it.updatedAtEpochMs == project.updatedAtEpochMs
            }
        if (duplicate != null) {
            projectIdMap[project.id] = duplicate.id
        } else {
            val newId = projectDao.insertProject(project.copy(id = 0L).toEntity())
            projectIdMap[project.id] = newId
            insertedProjectIds += project.id
            restored += 1
        }
    }
    return Triple(projectIdMap, insertedProjectIds, restored)
}

private suspend fun restoreCountersAndMilestones(
    linkedCounterDao: LinkedCounterDao,
    milestoneDao: MilestoneDao,
    payload: StitchTallyBackupPayload,
    projectIdMap: Map<Long, Long>,
    insertedProjectIds: Set<Long>,
) {
    payload.linkedCounters.forEach { counter ->
        val mappedId = projectIdMap[counter.projectId]
        if (mappedId != null && counter.projectId in insertedProjectIds) {
            linkedCounterDao.insertLinkedCounter(counter.copy(id = 0L, projectId = mappedId).toEntity())
        }
    }
    payload.milestones.forEach { note ->
        val mappedId = projectIdMap[note.projectId]
        if (mappedId != null && note.projectId in insertedProjectIds) {
            milestoneDao.insertMilestone(note.copy(id = 0L, projectId = mappedId).toEntity())
        }
    }
}

private suspend fun restoreYarnSkeins(
    yarnStashDao: YarnStashDao,
    payload: StitchTallyBackupPayload,
    projectIdMap: Map<Long, Long>,
): Int {
    val existingSkeins = yarnStashDao.getAllYarnSync()
    var restored = 0
    payload.yarnStash.forEach { skein ->
        val duplicate =
            existingSkeins.any {
                it.brandName == skein.brandName &&
                    it.colorway == skein.colorway &&
                    it.dyeLot == skein.dyeLot
            }
        if (!duplicate) {
            val mappedProject = skein.allocatedProjectId?.let { projectIdMap[it] }
            yarnStashDao.insertSkein(skein.copy(id = 0L, allocatedProjectId = mappedProject).toEntity())
            restored += 1
        }
    }
    return restored
}

private suspend fun seedStarterCountersAndNotes(
    linkedCounterDao: LinkedCounterDao,
    milestoneDao: MilestoneDao,
    projectId: Long,
) {
    linkedCounterDao.insertLinkedCounter(
        LinkedCounter(
            projectId = projectId,
            name = "8-Row Cable Twist",
            currentValue = 4,
            repeatLength = 8,
            completedRepeats = 1,
            isLinkedToPrimary = true,
        ).toEntity(),
    )
    linkedCounterDao.insertLinkedCounter(
        LinkedCounter(
            projectId = projectId,
            name = "Raglan Inc (Every 4)",
            currentValue = 0,
            repeatLength = 4,
            completedRepeats = 3,
            isLinkedToPrimary = true,
        ).toEntity(),
    )
    milestoneDao.insertMilestone(
        RowMilestoneNote(
            projectId = projectId,
            triggerRow = 16,
            title = "Cable Crossing Row",
            instruction = "C4F across center panel; check edge tension.",
        ).toEntity(),
    )
    milestoneDao.insertMilestone(
        RowMilestoneNote(
            projectId = projectId,
            triggerRow = 24,
            title = "Change to Color B",
            instruction = "Join Madder Rose contrast stripe on Right Side.",
        ).toEntity(),
    )
    milestoneDao.insertMilestone(
        RowMilestoneNote(
            projectId = projectId,
            triggerRow = 48,
            title = "Divide Sleeves & Body",
            instruction = "Place 34 sleeve sts on waste yarn; cast on 6 underarm sts.",
        ).toEntity(),
    )
}

private suspend fun seedStarterYarn(yarnStashDao: YarnStashDao, projectId: Long) {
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
            allocatedProjectId = projectId,
            notes = "Contrast cuff and yoke stripe",
        ).toEntity(),
    )
}
