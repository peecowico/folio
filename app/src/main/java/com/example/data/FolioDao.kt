package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolioDao {

  @Query("SELECT * FROM habit_sections ORDER BY sortOrder ASC, id ASC")
  fun observeSections(): Flow<List<HabitSectionEntity>>

  @Query("SELECT * FROM habit_markers ORDER BY sortOrder ASC, id ASC")
  fun observeAllMarkers(): Flow<List<HabitMarkerEntity>>

  @Query("SELECT * FROM habit_logs ORDER BY epochDay ASC")
  fun observeAllLogs(): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM break_periods ORDER BY startEpochDay DESC, id DESC")
  fun observeBreaks(): Flow<List<BreakPeriodEntity>>

  @Query("SELECT * FROM break_section_cross_ref")
  fun observeBreakCrossRefs(): Flow<List<BreakSectionCrossRef>>

  @Query("SELECT * FROM milestone_badges ORDER BY milestoneDays ASC")
  fun observeAllBadges(): Flow<List<MilestoneBadgeEntity>>

  @Query("SELECT * FROM study_sessions ORDER BY startedAtMillis DESC")
  fun observeAllStudySessions(): Flow<List<StudySessionEntity>>

  @Query("SELECT * FROM period_logs ORDER BY epochDay DESC")
  fun observePeriodLogs(): Flow<List<PeriodLogEntity>>

  @Query("SELECT * FROM daily_reflections ORDER BY epochDay DESC")
  fun observeDailyReflections(): Flow<List<DailyReflectionEntity>>

  // Snapshots for backup/restore and widget readers
  @Query("SELECT * FROM habit_sections ORDER BY sortOrder ASC, id ASC")
  suspend fun getSectionsSnapshot(): List<HabitSectionEntity>

  @Query("SELECT * FROM habit_markers ORDER BY sortOrder ASC, id ASC")
  suspend fun getMarkersSnapshot(): List<HabitMarkerEntity>

  @Query("SELECT * FROM habit_logs ORDER BY epochDay ASC")
  suspend fun getLogsSnapshot(): List<HabitLogEntity>

  @Query("SELECT * FROM break_periods ORDER BY startEpochDay DESC, id DESC")
  suspend fun getBreaksSnapshot(): List<BreakPeriodEntity>

  @Query("SELECT * FROM break_section_cross_ref")
  suspend fun getBreakCrossRefsSnapshot(): List<BreakSectionCrossRef>

  @Query("SELECT * FROM milestone_badges ORDER BY milestoneDays ASC")
  suspend fun getBadgesSnapshot(): List<MilestoneBadgeEntity>

  @Query("SELECT * FROM study_sessions ORDER BY startedAtMillis DESC")
  suspend fun getStudySessionsSnapshot(): List<StudySessionEntity>

  @Query("SELECT * FROM period_logs ORDER BY epochDay DESC")
  suspend fun getPeriodLogsSnapshot(): List<PeriodLogEntity>

  @Query("SELECT * FROM daily_reflections ORDER BY epochDay DESC")
  suspend fun getDailyReflectionsSnapshot(): List<DailyReflectionEntity>

  @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM habit_sections")
  suspend fun getMaxSortOrder(): Int

  // Sections
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSection(section: HabitSectionEntity): Long

  @Update
  suspend fun updateSection(section: HabitSectionEntity)

  @Query("DELETE FROM habit_sections WHERE id = :sectionId")
  suspend fun deleteSectionById(sectionId: Long)

  @Query("UPDATE habit_sections SET category = :newCategory WHERE LOWER(category) = LOWER(:oldCategory)")
  suspend fun renameCategory(oldCategory: String, newCategory: String)

  @Query("UPDATE habit_sections SET sortOrder = :sortOrder WHERE id = :sectionId")
  suspend fun updateSectionOrder(sectionId: Long, sortOrder: Int)

  @Query("UPDATE habit_sections SET folderColorArgb = :colorArgb WHERE id = :sectionId")
  suspend fun updateSectionColor(sectionId: Long, colorArgb: Long)

  @Transaction
  suspend fun reorderSections(orderedIds: List<Long>) {
    orderedIds.forEachIndexed { index, id ->
      updateSectionOrder(id, index)
    }
  }

  // Markers
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMarker(marker: HabitMarkerEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMarkers(markers: List<HabitMarkerEntity>)

  @Update
  suspend fun updateMarker(marker: HabitMarkerEntity)

  @Query("DELETE FROM habit_markers WHERE id = :markerId")
  suspend fun deleteMarkerById(markerId: Long)

  @Query("DELETE FROM habit_markers WHERE sectionId = :sectionId")
  suspend fun deleteMarkersForSection(sectionId: Long)

  // Logs
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLog(log: HabitLogEntity)

  @Query("DELETE FROM habit_logs WHERE sectionId = :sectionId AND epochDay = :epochDay")
  suspend fun deleteLog(sectionId: Long, epochDay: Long)

  @Query("UPDATE habit_logs SET markerId = :newMarkerId WHERE markerId = :oldMarkerId")
  suspend fun reassignLogsMarker(oldMarkerId: Long, newMarkerId: Long)

  // Study sessions
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudySession(session: StudySessionEntity): Long

  @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM study_sessions WHERE sectionId = :sectionId AND epochDay = :epochDay")
  suspend fun getStudyMinutesForDay(sectionId: Long, epochDay: Long): Int

  @Query("SELECT COUNT(*) FROM study_sessions WHERE sectionId = :sectionId AND epochDay = :epochDay")
  suspend fun getStudySessionCountForDay(sectionId: Long, epochDay: Long): Int

  // Period logs
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPeriodLog(log: PeriodLogEntity)

  @Query("DELETE FROM period_logs WHERE epochDay = :epochDay")
  suspend fun deletePeriodLog(epochDay: Long)

  // Daily reflections
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyReflection(reflection: DailyReflectionEntity)

  @Query("DELETE FROM daily_reflections WHERE epochDay = :epochDay")
  suspend fun deleteDailyReflection(epochDay: Long)

  // Breaks
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBreak(period: BreakPeriodEntity): Long

  @Update
  suspend fun updateBreak(period: BreakPeriodEntity)

  @Query("DELETE FROM break_periods WHERE id = :breakId")
  suspend fun deleteBreakById(breakId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBreakCrossRefs(refs: List<BreakSectionCrossRef>)

  @Query("DELETE FROM break_section_cross_ref WHERE breakId = :breakId")
  suspend fun deleteBreakCrossRefs(breakId: Long)

  @Transaction
  suspend fun saveBreakWithSections(
    period: BreakPeriodEntity,
    targetSectionIds: List<Long>
  ): Long {
    val breakId = if (period.id == 0L) {
      insertBreak(period)
    } else {
      updateBreak(period)
      deleteBreakCrossRefs(period.id)
      period.id
    }
    if (!period.appliesToAll && targetSectionIds.isNotEmpty()) {
      insertBreakCrossRefs(targetSectionIds.distinct().map { BreakSectionCrossRef(breakId, it) })
    }
    return breakId
  }

  // Milestones
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertBadge(badge: MilestoneBadgeEntity)

  // Backup / Restore atomic replace
  @Query("DELETE FROM study_sessions")
  suspend fun clearStudySessions()

  @Query("DELETE FROM period_logs")
  suspend fun clearPeriodLogs()

  @Query("DELETE FROM daily_reflections")
  suspend fun clearDailyReflections()

  @Query("DELETE FROM milestone_badges")
  suspend fun clearBadges()

  @Query("DELETE FROM habit_logs")
  suspend fun clearLogs()

  @Query("DELETE FROM break_section_cross_ref")
  suspend fun clearBreakCrossRefs()

  @Query("DELETE FROM break_periods")
  suspend fun clearBreaks()

  @Query("DELETE FROM habit_markers")
  suspend fun clearMarkers()

  @Query("DELETE FROM habit_sections")
  suspend fun clearSections()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSectionsRaw(items: List<HabitSectionEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLogsRaw(items: List<HabitLogEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBreaksRaw(items: List<BreakPeriodEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBadgesRaw(items: List<MilestoneBadgeEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudySessionsRaw(items: List<StudySessionEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPeriodLogsRaw(items: List<PeriodLogEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDailyReflectionsRaw(items: List<DailyReflectionEntity>)

  @Transaction
  suspend fun replaceAllData(
    sections: List<HabitSectionEntity>,
    markers: List<HabitMarkerEntity>,
    logs: List<HabitLogEntity>,
    breaks: List<BreakPeriodEntity>,
    breakRefs: List<BreakSectionCrossRef>,
    badges: List<MilestoneBadgeEntity>,
    studySessions: List<StudySessionEntity>,
    periodLogs: List<PeriodLogEntity>,
    dailyReflections: List<DailyReflectionEntity> = emptyList()
  ) {
    clearStudySessions()
    clearPeriodLogs()
    clearDailyReflections()
    clearBadges()
    clearLogs()
    clearBreakCrossRefs()
    clearBreaks()
    clearMarkers()
    clearSections()
    if (sections.isNotEmpty()) insertSectionsRaw(sections)
    if (markers.isNotEmpty()) insertMarkers(markers)
    if (logs.isNotEmpty()) insertLogsRaw(logs)
    if (breaks.isNotEmpty()) insertBreaksRaw(breaks)
    if (breakRefs.isNotEmpty()) insertBreakCrossRefs(breakRefs)
    if (badges.isNotEmpty()) insertBadgesRaw(badges)
    if (studySessions.isNotEmpty()) insertStudySessionsRaw(studySessions)
    if (periodLogs.isNotEmpty()) insertPeriodLogsRaw(periodLogs)
    if (dailyReflections.isNotEmpty()) insertDailyReflectionsRaw(dailyReflections)
  }
}
