package io.appfactory.stitchtally.data.repository

import io.appfactory.stitchtally.data.local.LinkedCounterDao
import io.appfactory.stitchtally.data.local.MilestoneDao
import io.appfactory.stitchtally.data.local.YarnStashDao
import io.appfactory.stitchtally.data.local.toDomain
import io.appfactory.stitchtally.data.local.toEntity
import io.appfactory.stitchtally.domain.engine.MultiCounterLinkEngine
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CraftExtrasRepository(
    private val linkedCounterDao: LinkedCounterDao,
    private val milestoneDao: MilestoneDao,
    private val yarnStashDao: YarnStashDao,
) {
    fun observeLinkedCounters(projectId: Long): Flow<List<LinkedCounter>> =
        linkedCounterDao.observeLinkedCounters(projectId).map { list -> list.map { it.toDomain() } }

    fun observeMilestones(projectId: Long): Flow<List<RowMilestoneNote>> =
        milestoneDao.observeMilestones(projectId).map { list -> list.map { it.toDomain() } }

    fun observeYarnStash(): Flow<List<YarnSkein>> =
        yarnStashDao.observeYarnStash().map { list -> list.map { it.toDomain() } }

    suspend fun getLinkedCountersSync(projectId: Long): List<LinkedCounter> =
        linkedCounterDao.getLinkedCountersSync(projectId).map { it.toDomain() }

    suspend fun getMilestonesSync(projectId: Long): List<RowMilestoneNote> =
        milestoneDao.getMilestonesSync(projectId).map { it.toDomain() }

    suspend fun getAllYarnSync(): List<YarnSkein> = yarnStashDao.getAllYarnSync().map { it.toDomain() }

    suspend fun saveLinkedCounter(counter: LinkedCounter): Long =
        linkedCounterDao.insertLinkedCounter(counter.toEntity())

    suspend fun mutateLinkedCounter(
        counter: LinkedCounter,
        delta: Int = 0,
        reset: Boolean = false,
        toggleLink: Boolean = false,
        delete: Boolean = false,
    ) {
        when {
            delete -> linkedCounterDao.deleteLinkedCounter(counter.id)
            reset -> linkedCounterDao.updateLinkedCounter(MultiCounterLinkEngine.resetCounter(counter).toEntity())
            toggleLink ->
                linkedCounterDao.updateLinkedCounter(
                    counter.copy(isLinkedToPrimary = !counter.isLinkedToPrimary).toEntity(),
                )
            delta != 0 ->
                linkedCounterDao.updateLinkedCounter(
                    MultiCounterLinkEngine.stepSingleCounter(counter, delta).toEntity(),
                )
        }
    }

    suspend fun mutateMilestone(
        note: RowMilestoneNote,
        insert: Boolean = false,
        toggleComplete: Boolean = false,
        delete: Boolean = false,
    ) {
        when {
            insert -> milestoneDao.insertMilestone(note.toEntity())
            toggleComplete -> milestoneDao.updateMilestone(note.copy(isCompleted = !note.isCompleted).toEntity())
            delete -> milestoneDao.deleteMilestone(note.id)
        }
    }

    suspend fun mutateYarnSkein(
        skein: YarnSkein,
        insert: Boolean = false,
        deltaSkeins: Double = 0.0,
        delete: Boolean = false,
    ) {
        when {
            insert -> yarnStashDao.insertSkein(skein.toEntity())
            delete -> yarnStashDao.deleteSkein(skein.id)
            deltaSkeins != 0.0 -> {
                val maxSkeins = skein.totalSkeins.coerceAtLeast(0.5)
                val next = (skein.remainingSkeins + deltaSkeins).coerceIn(0.0, maxSkeins)
                yarnStashDao.updateSkein(skein.copy(remainingSkeins = next).toEntity())
            }
        }
    }
}
