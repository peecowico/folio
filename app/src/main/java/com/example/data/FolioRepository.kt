package com.example.data

import com.example.domain.BreakWithTargets
import com.example.domain.SectionAggregate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class FolioDataBundle(
  val sections: List<SectionAggregate>,
  val breaks: List<BreakWithTargets>,
  val prefs: FolioPrefsState
)

class FolioRepository(
  private val dao: FolioDao,
  val preferences: FolioPreferences
) {

  val dataBundleFlow: Flow<FolioDataBundle> = combine(
    combine(
      dao.observeSections(),
      dao.observeAllMarkers(),
      dao.observeAllLogs()
    ) { sections, markers, logs -> Triple(sections, markers, logs) },
    combine(
      dao.observeBreaks(),
      dao.observeBreakCrossRefs(),
      dao.observeAllBadges()
    ) { breaks, refs, badges -> Triple(breaks, refs, badges) },
    preferences.prefsFlow
  ) { (sections, markers, logs), (breaks, refs, badges), prefs ->
    val refsByBreak = refs.groupBy({ it.breakId }, { it.sectionId })
      .mapValues { it.value.toSet() }
    val breaksWithTargets = breaks.map { bp ->
      BreakWithTargets(period = bp, targetSectionIds = refsByBreak[bp.id] ?: emptySet())
    }
    val markersBySection = markers.groupBy { it.sectionId }
    val logsBySection = logs.groupBy { it.sectionId }
    val badgesBySection = badges.groupBy { it.sectionId }

    val aggregates = sections.map { section ->
      val secMarkers = (markersBySection[section.id] ?: emptyList()).sortedBy { it.sortOrder }
      val secLogs = (logsBySection[section.id] ?: emptyList()).associateBy { it.epochDay }
      val secBadges = (badgesBySection[section.id] ?: emptyList()).map { it.milestoneDays }.toSet()
      val secBreaks = breaksWithTargets.filter { it.appliesTo(section.id) }
      SectionAggregate(
        section = section,
        markers = secMarkers,
        logsByDay = secLogs,
        breaks = secBreaks,
        unlockedMilestones = secBadges
      )
    }

    FolioDataBundle(
      sections = aggregates,
      breaks = breaksWithTargets,
      prefs = prefs
    )
  }

  suspend fun saveSectionWithMarkers(
    section: HabitSectionEntity,
    markerDrafts: List<MarkerDraft>
  ): Long {
    val isNew = section.id == 0L
    val sectionId = if (isNew) {
      val nextOrder = dao.getMaxSortOrder() + 1
      dao.insertSection(section.copy(sortOrder = nextOrder))
    } else {
      dao.updateSection(section)
      section.id
    }

    val existingMarkers = if (isNew) emptyList() else dao.getMarkersSnapshot().filter { it.sectionId == sectionId }
    val keptIds = mutableSetOf<Long>()

    markerDrafts.forEachIndexed { index, draft ->
      val entity = HabitMarkerEntity(
        id = draft.id,
        sectionId = sectionId,
        label = draft.label.trim().ifEmpty { "Mark" },
        colorArgb = draft.colorArgb,
        faceStyle = draft.faceStyle.name,
        streakEffect = draft.streakEffect.name,
        builtInRole = draft.builtInRole.name,
        sortOrder = index,
        minNumericValue = draft.minNumericValue
      )
      if (draft.id == 0L || existingMarkers.none { it.id == draft.id }) {
        val insertedId = dao.insertMarker(entity.copy(id = 0L))
        keptIds.add(insertedId)
      } else {
        dao.updateMarker(entity)
        keptIds.add(draft.id)
      }
    }

    // Reassign logs before deleting removed custom markers so history is never wiped accidentally
    val fallbackMarkerId = keptIds.firstOrNull()
    existingMarkers.filter { it.id !in keptIds }.forEach { removed ->
      if (fallbackMarkerId != null) {
        dao.reassignLogsMarker(removed.id, fallbackMarkerId)
      }
      dao.deleteMarkerById(removed.id)
    }

    if (isNew) {
      preferences.setActiveSectionId(sectionId)
    }
    return sectionId
  }

  suspend fun deleteSection(sectionId: Long) {
    dao.deleteSectionById(sectionId)
  }

  suspend fun reorderSections(orderedIds: List<Long>) {
    dao.reorderSections(orderedIds)
  }

  suspend fun upsertLog(
    sectionId: Long,
    epochDay: Long,
    markerId: Long,
    numericValue: Double? = null
  ) {
    dao.upsertLog(
      HabitLogEntity(
        sectionId = sectionId,
        epochDay = epochDay,
        markerId = markerId,
        numericValue = numericValue,
        updatedAt = System.currentTimeMillis()
      )
    )
  }

  suspend fun clearLog(sectionId: Long, epochDay: Long) {
    dao.deleteLog(sectionId, epochDay)
  }

  suspend fun unlockBadge(sectionId: Long, milestoneDays: Int) {
    dao.insertBadge(MilestoneBadgeEntity(sectionId = sectionId, milestoneDays = milestoneDays))
  }

  suspend fun saveBreak(period: BreakPeriodEntity, targetSectionIds: List<Long>): Long =
    dao.saveBreakWithSections(period, targetSectionIds)

  suspend fun deleteBreak(breakId: Long) {
    dao.deleteBreakById(breakId)
  }

  suspend fun exportBackupJson(): String {
    val prefs = preferences.getSnapshot()
    val payload = FolioBackupPayload(
      schemaVersion = 1,
      exportedAtMillis = System.currentTimeMillis(),
      username = prefs.username,
      themeMode = prefs.themeMode.name,
      darkSurfaceTone = prefs.darkSurfaceTone.name,
      breakColorArgb = prefs.breakColorArgb,
      sections = dao.getSectionsSnapshot().map {
        BackupSection(
          it.id, it.name, it.iconKey, it.category, it.sortOrder,
          it.habitType, it.unitLabel, it.dailyTarget, it.aboveGoalTarget,
          it.littleThreshold, it.scheduleType, it.weekdaysMask,
          it.timesPerWeekTarget, it.countdownDateEpochDay, it.countdownLabel,
          it.createdDateEpochDay
        )
      },
      markers = dao.getMarkersSnapshot().map {
        BackupMarker(
          it.id, it.sectionId, it.label, it.colorArgb, it.faceStyle,
          it.streakEffect, it.builtInRole, it.sortOrder, it.minNumericValue
        )
      },
      logs = dao.getLogsSnapshot().map {
        BackupLog(it.sectionId, it.epochDay, it.markerId, it.numericValue, it.updatedAt)
      },
      breaks = dao.getBreaksSnapshot().map {
        BackupBreak(it.id, it.name, it.startEpochDay, it.endEpochDay, it.appliesToAll)
      },
      breakRefs = dao.getBreakCrossRefsSnapshot().map {
        BackupBreakRef(it.breakId, it.sectionId)
      },
      badges = dao.getBadgesSnapshot().map {
        BackupBadge(it.sectionId, it.milestoneDays, it.unlockedAt)
      }
    )
    return BackupManager.encode(payload)
  }

  suspend fun importBackup(payload: FolioBackupPayload) {
    dao.replaceAllData(
      sections = payload.sections.map {
        HabitSectionEntity(
          it.id, it.name, it.iconKey, it.category, it.sortOrder,
          it.habitType, it.unitLabel, it.dailyTarget, it.aboveGoalTarget,
          it.littleThreshold, it.scheduleType, it.weekdaysMask,
          it.timesPerWeekTarget, it.countdownDateEpochDay, it.countdownLabel,
          it.createdDateEpochDay
        )
      },
      markers = payload.markers.map {
        HabitMarkerEntity(
          it.id, it.sectionId, it.label, it.colorArgb, it.faceStyle,
          it.streakEffect, it.builtInRole, it.sortOrder, it.minNumericValue
        )
      },
      logs = payload.logs.map {
        HabitLogEntity(it.sectionId, it.epochDay, it.markerId, it.numericValue, it.updatedAt)
      },
      breaks = payload.breaks.map {
        BreakPeriodEntity(it.id, it.name, it.startEpochDay, it.endEpochDay, it.appliesToAll)
      },
      breakRefs = payload.breakRefs.map {
        BreakSectionCrossRef(it.breakId, it.sectionId)
      },
      badges = payload.badges.map {
        MilestoneBadgeEntity(it.sectionId, it.milestoneDays, it.unlockedAt)
      }
    )

    val mode = runCatching { ThemeMode.valueOf(payload.themeMode) }.getOrDefault(ThemeMode.LIGHT)
    val tone = runCatching { DarkSurfaceTone.valueOf(payload.darkSurfaceTone) }.getOrDefault(DarkSurfaceTone.SOFT_NAVY)
    preferences.restorePrefs(
      username = payload.username,
      themeMode = mode,
      darkSurfaceTone = tone,
      breakColorArgb = payload.breakColorArgb
    )
  }
}
