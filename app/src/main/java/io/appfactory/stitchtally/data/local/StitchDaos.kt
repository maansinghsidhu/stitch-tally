package io.appfactory.stitchtally.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtEpochMs DESC, id ASC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY updatedAtEpochMs DESC, id ASC")
    suspend fun getProjectsSync(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: Long)
}

@Dao
interface LinkedCounterDao {
    @Query("SELECT * FROM linked_counters WHERE projectId = :projectId ORDER BY id ASC")
    fun observeLinkedCounters(projectId: Long): Flow<List<LinkedCounterEntity>>

    @Query("SELECT * FROM linked_counters WHERE projectId = :projectId ORDER BY id ASC")
    suspend fun getLinkedCountersSync(projectId: Long): List<LinkedCounterEntity>

    @Query("SELECT * FROM linked_counters ORDER BY id ASC")
    suspend fun getAllLinkedCountersSync(): List<LinkedCounterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinkedCounter(counter: LinkedCounterEntity): Long

    @Update
    suspend fun updateLinkedCounters(counters: List<LinkedCounterEntity>)

    @Update
    suspend fun updateLinkedCounter(counter: LinkedCounterEntity)

    @Query("DELETE FROM linked_counters WHERE id = :counterId")
    suspend fun deleteLinkedCounter(counterId: Long)
}

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestone_notes WHERE projectId = :projectId ORDER BY triggerRow ASC, id ASC")
    fun observeMilestones(projectId: Long): Flow<List<MilestoneNoteEntity>>

    @Query("SELECT * FROM milestone_notes WHERE projectId = :projectId ORDER BY triggerRow ASC, id ASC")
    suspend fun getMilestonesSync(projectId: Long): List<MilestoneNoteEntity>

    @Query("SELECT * FROM milestone_notes ORDER BY triggerRow ASC, id ASC")
    suspend fun getAllMilestonesSync(): List<MilestoneNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(note: MilestoneNoteEntity): Long

    @Update
    suspend fun updateMilestone(note: MilestoneNoteEntity)

    @Query("DELETE FROM milestone_notes WHERE id = :noteId")
    suspend fun deleteMilestone(noteId: Long)
}

@Dao
interface YarnStashDao {
    @Query("SELECT * FROM yarn_stash ORDER BY id DESC")
    fun observeYarnStash(): Flow<List<YarnSkeinEntity>>

    @Query("SELECT * FROM yarn_stash ORDER BY id DESC")
    suspend fun getAllYarnSync(): List<YarnSkeinEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkein(skein: YarnSkeinEntity): Long

    @Update
    suspend fun updateSkein(skein: YarnSkeinEntity)

    @Query("DELETE FROM yarn_stash WHERE id = :skeinId")
    suspend fun deleteSkein(skeinId: Long)
}
