package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    HabitSectionEntity::class,
    HabitMarkerEntity::class,
    HabitLogEntity::class,
    BreakPeriodEntity::class,
    BreakSectionCrossRef::class,
    MilestoneBadgeEntity::class,
    StudySessionEntity::class,
    PeriodLogEntity::class
  ],
  version = 2,
  exportSchema = false
)
abstract class FolioDatabase : RoomDatabase() {
  abstract fun folioDao(): FolioDao

  companion object {
    @Volatile
    private var INSTANCE: FolioDatabase? = null

    /**
     * Preserves all existing Folio v1 data when users install the updated APK over v1.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE habit_sections ADD COLUMN weeklyGoalType TEXT NOT NULL DEFAULT 'DAYS'"
        )
        db.execSQL(
          "ALTER TABLE habit_sections ADD COLUMN weeklyGoalTarget REAL NOT NULL DEFAULT 5.0"
        )
        db.execSQL(
          "ALTER TABLE habit_sections ADD COLUMN aboveGoalExtraHours REAL NOT NULL DEFAULT 1.0"
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `study_sessions` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `sectionId` INTEGER NOT NULL,
            `epochDay` INTEGER NOT NULL,
            `durationMinutes` INTEGER NOT NULL,
            `startedAtMillis` INTEGER NOT NULL,
            `endedAtMillis` INTEGER NOT NULL,
            `breaksTaken` INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY(`sectionId`) REFERENCES `habit_sections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_sectionId` ON `study_sessions` (`sectionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_epochDay` ON `study_sessions` (`epochDay`)")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `period_logs` (
            `epochDay` INTEGER PRIMARY KEY NOT NULL,
            `flow` TEXT NOT NULL,
            `cramps` TEXT NOT NULL,
            `mood` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `updatedAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    fun getInstance(context: Context): FolioDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          FolioDatabase::class.java,
          "folio_habits.db"
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { INSTANCE = it }
      }
  }
}
