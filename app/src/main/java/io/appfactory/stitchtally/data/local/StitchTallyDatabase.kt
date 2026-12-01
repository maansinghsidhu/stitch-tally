package io.appfactory.stitchtally.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        LinkedCounterEntity::class,
        MilestoneNoteEntity::class,
        YarnSkeinEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class StitchTallyDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    abstract fun linkedCounterDao(): LinkedCounterDao

    abstract fun milestoneDao(): MilestoneDao

    abstract fun yarnStashDao(): YarnStashDao

    companion object {
        private const val DB_NAME = "stitch_tally.db"

        fun build(context: Context): StitchTallyDatabase =
            Room
                .databaseBuilder(
                    context.applicationContext,
                    StitchTallyDatabase::class.java,
                    DB_NAME,
                ).build()
    }
}
