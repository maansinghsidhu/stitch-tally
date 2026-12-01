package io.appfactory.stitchtally.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val craftType: String,
    val currentRow: Int,
    val targetRows: Int,
    val currentStitches: Int,
    val needleOrHookLabel: String,
    val yarnLabel: String,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "linked_counters",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId"])],
)
data class LinkedCounterEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val projectId: Long,
    val name: String,
    val currentValue: Int,
    val repeatLength: Int,
    val completedRepeats: Int,
    val isLinkedToPrimary: Boolean,
    val stepPerRow: Int,
    val resetOnRepeat: Boolean,
)

@Entity(
    tableName = "milestone_notes",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId"])],
)
data class MilestoneNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val projectId: Long,
    val triggerRow: Int,
    val title: String,
    val instruction: String,
    val isCompleted: Boolean,
)

@Entity(tableName = "yarn_stash")
data class YarnSkeinEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val brandName: String,
    val colorway: String,
    val dyeLot: String,
    val weightCategory: String,
    val fiberContent: String,
    val totalSkeins: Double,
    val remainingSkeins: Double,
    val metersPerSkein: Int,
    val gramsPerSkein: Int,
    val allocatedProjectId: Long?,
    val notes: String,
)

fun ProjectEntity.toDomain(): CounterProject =
    CounterProject(
        id = id,
        title = title,
        craftType = runCatching { CraftType.valueOf(craftType) }.getOrDefault(CraftType.KNITTING),
        currentRow = currentRow,
        targetRows = targetRows,
        currentStitches = currentStitches,
        needleOrHookLabel = needleOrHookLabel,
        yarnLabel = yarnLabel,
        updatedAtEpochMs = updatedAtEpochMs,
    )

fun CounterProject.toEntity(): ProjectEntity =
    ProjectEntity(
        id = id,
        title = title,
        craftType = craftType.name,
        currentRow = currentRow,
        targetRows = targetRows,
        currentStitches = currentStitches,
        needleOrHookLabel = needleOrHookLabel,
        yarnLabel = yarnLabel,
        updatedAtEpochMs = updatedAtEpochMs,
    )

fun LinkedCounterEntity.toDomain(): LinkedCounter =
    LinkedCounter(
        id = id,
        projectId = projectId,
        name = name,
        currentValue = currentValue,
        repeatLength = repeatLength,
        completedRepeats = completedRepeats,
        isLinkedToPrimary = isLinkedToPrimary,
        stepPerRow = stepPerRow,
        resetOnRepeat = resetOnRepeat,
    )

fun LinkedCounter.toEntity(): LinkedCounterEntity =
    LinkedCounterEntity(
        id = id,
        projectId = projectId,
        name = name,
        currentValue = currentValue,
        repeatLength = repeatLength,
        completedRepeats = completedRepeats,
        isLinkedToPrimary = isLinkedToPrimary,
        stepPerRow = stepPerRow,
        resetOnRepeat = resetOnRepeat,
    )

fun MilestoneNoteEntity.toDomain(): RowMilestoneNote =
    RowMilestoneNote(
        id = id,
        projectId = projectId,
        triggerRow = triggerRow,
        title = title,
        instruction = instruction,
        isCompleted = isCompleted,
    )

fun RowMilestoneNote.toEntity(): MilestoneNoteEntity =
    MilestoneNoteEntity(
        id = id,
        projectId = projectId,
        triggerRow = triggerRow,
        title = title,
        instruction = instruction,
        isCompleted = isCompleted,
    )

fun YarnSkeinEntity.toDomain(): YarnSkein =
    YarnSkein(
        id = id,
        brandName = brandName,
        colorway = colorway,
        dyeLot = dyeLot,
        weightCategory = runCatching { YarnWeightCategory.valueOf(weightCategory) }.getOrDefault(YarnWeightCategory.DK),
        fiberContent = fiberContent,
        totalSkeins = totalSkeins,
        remainingSkeins = remainingSkeins,
        metersPerSkein = metersPerSkein,
        gramsPerSkein = gramsPerSkein,
        allocatedProjectId = allocatedProjectId,
        notes = notes,
    )

fun YarnSkein.toEntity(): YarnSkeinEntity =
    YarnSkeinEntity(
        id = id,
        brandName = brandName,
        colorway = colorway,
        dyeLot = dyeLot,
        weightCategory = weightCategory.name,
        fiberContent = fiberContent,
        totalSkeins = totalSkeins,
        remainingSkeins = remainingSkeins,
        metersPerSkein = metersPerSkein,
        gramsPerSkein = gramsPerSkein,
        allocatedProjectId = allocatedProjectId,
        notes = notes,
    )
