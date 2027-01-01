package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupManager
import com.example.data.BreakPeriodEntity
import com.example.data.BuiltInRole
import com.example.data.DarkSurfaceTone
import com.example.data.FolioBackupPayload
import com.example.data.FolioColorDefaults
import com.example.data.FolioDatabase
import com.example.data.FolioDate
import com.example.data.FolioPreferences
import com.example.data.FolioPrefsState
import com.example.data.FolioRepository
import com.example.data.FolioTemplates
import com.example.data.HabitLogEntity
import com.example.data.HabitSectionEntity
import com.example.data.MarkerDraft
import com.example.data.PeriodCramps
import com.example.data.PeriodFlow
import com.example.data.PeriodLogEntity
import com.example.data.PeriodMood
import com.example.data.StudySessionEntity
import com.example.data.ThemeMode
import com.example.domain.BreakWithTargets
import com.example.domain.PeriodPrediction
import com.example.domain.PeriodPredictor
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import com.example.domain.SundayRecapSummary
import com.example.domain.WeeklyGoalProgress
import com.example.health.HealthConnectManager
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DayMarkRequest(
  val sectionId: Long,
  val epochDay: Long
)

data class MilestoneCelebration(
  val sectionName: String,
  val milestoneDays: Int
)

data class BubbleAlert(
  val title: String,
  val message: String,
  val isWarning: Boolean = true,
  val confirmLabel: String? = null,
  val onConfirm: (() -> Unit)? = null
)

data class FolioUiState(
  val isLoaded: Boolean = false,
  val todayEpochDay: Long = FolioDate.today(),
  val greeting: String = FolioDate.greetingForHour(FolioDate.currentHour(), ""),
  val prefs: FolioPrefsState = FolioPrefsState(),
  val sections: List<SectionAggregate> = emptyList(),
  val breaks: List<BreakWithTargets> = emptyList(),
  val studySessions: List<StudySessionEntity> = emptyList(),
  val periodLogs: List<PeriodLogEntity> = emptyList(),
  val periodPrediction: PeriodPrediction? = null,
  val weeklyGoalProgresses: List<WeeklyGoalProgress> = emptyList(),
  val selectedCategory: String = "All",
  val selectedSectionId: Long = -1L,
  val missedQueue: List<SectionAggregate> = emptyList(),
  val missedPromptTotal: Int = 0,
  val dayMarkRequest: DayMarkRequest? = null,
  val celebration: MilestoneCelebration? = null,
  val bubbleAlert: BubbleAlert? = null,
  val pendingRestore: FolioBackupPayload? = null,
  val statusMessage: String? = null,
  val healthSyncStatus: String? = null,
  val isQuickFlowActive: Boolean = false,
  val dailyWrapUpVisible: Boolean = false,
  val sundayRecap: SundayRecapSummary? = null,
  val reflectionsByDay: Map<Long, String> = emptyMap()
) {
  val todayReflection: String
    get() = reflectionsByDay[todayEpochDay] ?: ""
  val categories: List<String>
    get() = listOf("All") + sections.map { it.section.category.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
      .sorted()

  val filteredSections: List<SectionAggregate>
    get() = if (selectedCategory == "All") sections
    else sections.filter { it.section.category.equals(selectedCategory, ignoreCase = true) }

  val activeSection: SectionAggregate?
    get() = filteredSections.firstOrNull { it.section.id == selectedSectionId }
      ?: filteredSections.firstOrNull()
      ?: sections.firstOrNull()

  val unmarkedTodaySections: List<SectionAggregate>
    get() = sections.filter { !StreakCalculator.isTodayMarked(it, todayEpochDay) }

  val todayStudyMinutesTotal: Int
    get() = studySessions.filter { it.epochDay == todayEpochDay }.sumOf { it.durationMinutes }
}

class FolioViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: FolioRepository = FolioRepository(
    dao = FolioDatabase.getInstance(application).folioDao(),
    preferences = FolioPreferences(application)
  )

  private val _selectedCategory = MutableStateFlow("All")
  private val _dayMarkRequest = MutableStateFlow<DayMarkRequest?>(null)
  private val _celebration = MutableStateFlow<MilestoneCelebration?>(null)
  private val _bubbleAlert = MutableStateFlow<BubbleAlert?>(null)
  private val _pendingRestore = MutableStateFlow<FolioBackupPayload?>(null)
  private val _statusMessage = MutableStateFlow<String?>(null)
  private val _healthSyncStatus = MutableStateFlow<String?>(null)
  private val _missedQueue = MutableStateFlow<List<SectionAggregate>>(emptyList())
  private val _missedPromptTotal = MutableStateFlow(0)
  private val _didCheckMissedThisLaunch = MutableStateFlow(false)
  private val _localSelectedSectionId = MutableStateFlow(-1L)
  private val _isQuickFlowActive = MutableStateFlow(false)
  private val _dailyWrapUpVisible = MutableStateFlow(false)
  private val _sundayRecap = MutableStateFlow<SundayRecapSummary?>(null)
  private val _didCheckSundayThisLaunch = MutableStateFlow(false)
  private val _didAttemptSeedDefaultStudy = MutableStateFlow(false)

  private data class TransientState(
    val category: String,
    val localSelectedId: Long,
    val missedQueue: List<SectionAggregate>,
    val missedTotal: Int,
    val dayMark: DayMarkRequest?,
    val celebration: MilestoneCelebration?,
    val bubbleAlert: BubbleAlert?,
    val pendingRestore: FolioBackupPayload?,
    val statusMessage: String?,
    val healthSyncStatus: String?,
    val isQuickFlowActive: Boolean,
    val dailyWrapUpVisible: Boolean,
    val sundayRecap: SundayRecapSummary?
  )

  private val transientFlow = combine(
    combine(_selectedCategory, _localSelectedSectionId, _missedQueue, _missedPromptTotal) { cat, sel, q, tot ->
      listOf<Any?>(cat, sel, q, tot)
    },
    combine(_dayMarkRequest, _celebration, _bubbleAlert, _pendingRestore, _statusMessage) { dm, cel, ba, pr, sm ->
      listOf<Any?>(dm, cel, ba, pr, sm)
    },
    combine(_healthSyncStatus, _isQuickFlowActive, _dailyWrapUpVisible, _sundayRecap) { hs, qf, wrap, rec ->
      listOf<Any?>(hs, qf, wrap, rec)
    }
  ) { a, b, c ->
    @Suppress("UNCHECKED_CAST")
    TransientState(
      category = a[0] as String,
      localSelectedId = a[1] as Long,
      missedQueue = a[2] as List<SectionAggregate>,
      missedTotal = a[3] as Int,
      dayMark = b[0] as DayMarkRequest?,
      celebration = b[1] as MilestoneCelebration?,
      bubbleAlert = b[2] as BubbleAlert?,
      pendingRestore = b[3] as FolioBackupPayload?,
      statusMessage = b[4] as String?,
      healthSyncStatus = c[0] as String?,
      isQuickFlowActive = c[1] as Boolean,
      dailyWrapUpVisible = c[2] as Boolean,
      sundayRecap = c[3] as SundayRecapSummary?
    )
  }

  val uiState: StateFlow<FolioUiState> = combine(
    repository.dataBundleFlow,
    transientFlow
  ) { bundle, t ->
    val today = FolioDate.today()
    val effectiveSelectedId = when {
      t.localSelectedId > 0L && bundle.sections.any { it.section.id == t.localSelectedId } -> t.localSelectedId
      bundle.prefs.activeSectionId > 0L && bundle.sections.any { it.section.id == bundle.prefs.activeSectionId } -> bundle.prefs.activeSectionId
      else -> bundle.sections.firstOrNull()?.section?.id ?: -1L
    }

    val validCategory = if (
      t.category == "All" ||
      bundle.sections.any { it.section.category.equals(t.category, ignoreCase = true) }
    ) t.category else "All"

    // Automatically seed the built-in Studies template once on a fresh install
    if (!_didAttemptSeedDefaultStudy.value && !bundle.prefs.hasSeededDefaultStudy) {
      _didAttemptSeedDefaultStudy.value = true
      if (bundle.sections.isEmpty()) {
        seedBuiltInStudyInternal()
      } else {
        viewModelScope.launch { repository.preferences.setDefaultStudySeeded(true) }
      }
    }

    // Check missed yesterday once per launch after data & onboarding load
    if (!_didCheckMissedThisLaunch.value && bundle.prefs.hasSeenMascotIntro && bundle.sections.isNotEmpty()) {
      _didCheckMissedThisLaunch.value = true
      if (bundle.prefs.lastMissedPromptEpochDay != today) {
        val unmarked = bundle.sections.filter {
          StreakCalculator.shouldPromptYesterdayMissed(it, today)
        }
        if (unmarked.isNotEmpty()) {
          _missedQueue.value = unmarked
          _missedPromptTotal.value = unmarked.size
        }
      }
    }

    // Check Sunday weekly recap once per Sunday when reminders setting is on
    if (!_didCheckSundayThisLaunch.value && bundle.prefs.hasSeenMascotIntro && bundle.sections.isNotEmpty()) {
      _didCheckSundayThisLaunch.value = true
      if (bundle.prefs.remindersEnabled &&
        FolioDate.dayOfWeek(today) == 7 &&
        bundle.prefs.lastSundayRecapEpochDay != today
      ) {
        val recap = StreakCalculator.computeSundayRecap(bundle.sections, today)
        if (recap.totalLogged > 0) {
          _sundayRecap.value = recap
        }
      }
    }

    // Keep missed queue items fresh if updated
    val freshQueue = t.missedQueue.mapNotNull { queued ->
      bundle.sections.find { it.section.id == queued.section.id }
    }.filter { StreakCalculator.shouldPromptYesterdayMissed(it, today) }

    val weeklyProgresses = bundle.sections.map {
      StreakCalculator.computeWeeklyGoalProgress(it, today)
    }

    val periodPrediction = if (bundle.prefs.periodTrackerEnabled) {
      PeriodPredictor.predict(bundle.periodLogs, today)
    } else null

    val greeting = FolioDate.greetingForHour(FolioDate.currentHour(), bundle.prefs.username)

    FolioUiState(
      isLoaded = true,
      todayEpochDay = today,
      greeting = greeting,
      prefs = bundle.prefs,
      sections = bundle.sections,
      breaks = bundle.breaks,
      studySessions = bundle.studySessions,
      periodLogs = bundle.periodLogs,
      periodPrediction = periodPrediction,
      weeklyGoalProgresses = weeklyProgresses,
      selectedCategory = validCategory,
      selectedSectionId = effectiveSelectedId,
      missedQueue = freshQueue,
      missedPromptTotal = t.missedTotal,
      dayMarkRequest = t.dayMark,
      celebration = t.celebration,
      bubbleAlert = t.bubbleAlert,
      pendingRestore = t.pendingRestore,
      statusMessage = t.statusMessage,
      healthSyncStatus = t.healthSyncStatus,
      isQuickFlowActive = t.isQuickFlowActive,
      dailyWrapUpVisible = t.dailyWrapUpVisible,
      sundayRecap = t.sundayRecap,
      reflectionsByDay = bundle.reflectionsByDay
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = FolioUiState(isLoaded = false)
  )

  fun completeOnboarding(username: String) {
    viewModelScope.launch {
      repository.preferences.completeOnboarding(username)
    }
  }

  private fun seedBuiltInStudyInternal() {
    val studyTemplate = FolioTemplates.all.firstOrNull { it.key == "studies" } ?: return
    viewModelScope.launch {
      val section = HabitSectionEntity(
        name = studyTemplate.name,
        iconKey = studyTemplate.iconKey,
        category = studyTemplate.category,
        habitType = studyTemplate.habitType.name,
        unitLabel = studyTemplate.unitLabel,
        dailyTarget = studyTemplate.dailyTarget,
        aboveGoalTarget = studyTemplate.aboveGoalTarget,
        littleThreshold = studyTemplate.littleThreshold,
        scheduleType = studyTemplate.scheduleType.name,
        weekdaysMask = studyTemplate.weekdaysMask,
        timesPerWeekTarget = studyTemplate.timesPerWeekTarget,
        createdDateEpochDay = FolioDate.today(),
        weeklyGoalType = studyTemplate.weeklyGoalType.name,
        weeklyGoalTarget = studyTemplate.weeklyGoalTarget,
        aboveGoalExtraHours = studyTemplate.aboveGoalExtraHours
      )
      val markers = FolioTemplates.defaultMarkerDrafts(
        habitType = studyTemplate.habitType,
        dailyTarget = studyTemplate.dailyTarget,
        aboveGoalTarget = studyTemplate.aboveGoalTarget,
        littleThreshold = studyTemplate.littleThreshold
      )
      repository.saveSectionWithMarkers(section, markers)
      repository.preferences.setDefaultStudySeeded(true)
    }
  }

  fun addBuiltInStudySection() {
    val studyTemplate = FolioTemplates.all.firstOrNull { it.key == "studies" } ?: return
    viewModelScope.launch {
      val section = HabitSectionEntity(
        name = studyTemplate.name,
        iconKey = studyTemplate.iconKey,
        category = studyTemplate.category,
        habitType = studyTemplate.habitType.name,
        unitLabel = studyTemplate.unitLabel,
        dailyTarget = studyTemplate.dailyTarget,
        aboveGoalTarget = studyTemplate.aboveGoalTarget,
        littleThreshold = studyTemplate.littleThreshold,
        scheduleType = studyTemplate.scheduleType.name,
        weekdaysMask = studyTemplate.weekdaysMask,
        timesPerWeekTarget = studyTemplate.timesPerWeekTarget,
        createdDateEpochDay = FolioDate.today(),
        weeklyGoalType = studyTemplate.weeklyGoalType.name,
        weeklyGoalTarget = studyTemplate.weeklyGoalTarget,
        aboveGoalExtraHours = studyTemplate.aboveGoalExtraHours
      )
      val markers = FolioTemplates.defaultMarkerDrafts(
        habitType = studyTemplate.habitType,
        dailyTarget = studyTemplate.dailyTarget,
        aboveGoalTarget = studyTemplate.aboveGoalTarget,
        littleThreshold = studyTemplate.littleThreshold
      )
      val newId = repository.saveSectionWithMarkers(section, markers)
      repository.preferences.setDefaultStudySeeded(true)
      _localSelectedSectionId.value = newId
      repository.preferences.setActiveSectionId(newId)
      _statusMessage.value = "Built-in Study section added"
    }
  }

  fun updateUsername(username: String) {
    viewModelScope.launch {
      repository.preferences.setUsername(username)
      _statusMessage.value = "Greeting updated"
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      repository.preferences.setThemeMode(mode)
    }
  }

  fun setDarkSurfaceTone(tone: DarkSurfaceTone) {
    viewModelScope.launch {
      repository.preferences.setDarkSurfaceTone(tone)
    }
  }

  fun setBreakColor(argb: Long) {
    viewModelScope.launch {
      repository.preferences.setBreakColor(argb)
    }
  }

  fun setPeriodTrackerEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.preferences.setPeriodTrackerEnabled(enabled)
      _statusMessage.value = if (enabled) "Period tracker enabled" else "Period tracker hidden"
    }
  }

  fun setHealthConnectAutoSync(enabled: Boolean) {
    viewModelScope.launch {
      repository.preferences.setHealthConnectAutoSync(enabled)
    }
  }

  fun setStudyAllowedApps(packages: Set<String>) {
    viewModelScope.launch {
      repository.preferences.setStudyAllowedApps(packages)
    }
  }

  fun setRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.preferences.setRemindersEnabled(enabled)
      ReminderScheduler.syncSchedule(getApplication(), enabled)
      _statusMessage.value = if (enabled) "Reminders & Sunday recap on" else "Reminders turned off"
    }
  }

  fun dismissSundayRecap() {
    _sundayRecap.value = null
    viewModelScope.launch {
      repository.preferences.setLastSundayRecapEpochDay(FolioDate.today())
    }
  }

  fun previewSundayRecapDialog() {
    val today = FolioDate.today()
    val recap = StreakCalculator.computeSundayRecap(uiState.value.sections, today)
    _sundayRecap.value = recap
  }

  fun saveDailyReflection(epochDay: Long, text: String) {
    viewModelScope.launch {
      repository.saveDailyReflection(epochDay, text)
    }
  }

  /**
   * Fast one-tap status cycle for today:
   * Unmarked -> Green (Done) -> Yellow (Little) -> Red (Missed) -> Unmarked.
   */
  fun cycleTodayStatus(sectionId: Long) {
    val agg = uiState.value.sections.find { it.section.id == sectionId } ?: return
    val today = FolioDate.today()
    val ordered = listOfNotNull(
      agg.markers.firstOrNull { it.roleEnum == BuiltInRole.DONE },
      agg.markers.firstOrNull { it.roleEnum == BuiltInRole.LITTLE },
      agg.markers.firstOrNull { it.roleEnum == BuiltInRole.MISSED }
    ).ifEmpty { agg.markers.take(3) }
    if (ordered.isEmpty()) return

    val currentMarkerId = agg.logsByDay[today]?.markerId
    val currentIndex = ordered.indexOfFirst { it.id == currentMarkerId }
    when {
      currentIndex == -1 -> markDay(sectionId, today, ordered[0].id, null)
      currentIndex < ordered.lastIndex -> markDay(sectionId, today, ordered[currentIndex + 1].id, null)
      else -> clearDayMark(sectionId, today)
    }
  }

  fun selectCategory(category: String) {
    _selectedCategory.value = category
  }

  fun selectSection(sectionId: Long) {
    _localSelectedSectionId.value = sectionId
    viewModelScope.launch {
      repository.preferences.setActiveSectionId(sectionId)
    }
  }

  fun openDayMarkDialog(sectionId: Long, epochDay: Long) {
    _dayMarkRequest.value = DayMarkRequest(sectionId, epochDay)
  }

  fun dismissDayMarkDialog() {
    _dayMarkRequest.value = null
  }

  fun startQuickFlow() {
    if (uiState.value.unmarkedTodaySections.isEmpty()) {
      _dailyWrapUpVisible.value = true
    } else {
      _isQuickFlowActive.value = true
    }
  }

  fun exitQuickFlow(openWrapUp: Boolean) {
    _isQuickFlowActive.value = false
    if (openWrapUp) {
      _dailyWrapUpVisible.value = true
    }
  }

  fun openDailyWrapUp() {
    _dailyWrapUpVisible.value = true
  }

  fun dismissDailyWrapUp() {
    _dailyWrapUpVisible.value = false
  }

  fun markDay(
    sectionId: Long,
    epochDay: Long,
    markerId: Long,
    numericValue: Double? = null
  ) {
    viewModelScope.launch {
      repository.upsertLog(sectionId, epochDay, markerId, numericValue)
      _dayMarkRequest.value = null

      val today = FolioDate.today()
      if (epochDay == today - 1 && _missedQueue.value.any { it.section.id == sectionId }) {
        val next = _missedQueue.value.filterNot { it.section.id == sectionId }
        _missedQueue.value = next
        if (next.isEmpty()) {
          repository.preferences.setLastMissedPromptDay(today)
        }
      }

      checkMilestones(sectionId, epochDay, markerId, numericValue, today)
    }
  }

  private suspend fun checkMilestones(
    sectionId: Long,
    epochDay: Long,
    markerId: Long,
    numericValue: Double?,
    today: Long
  ) {
    val agg = uiState.value.sections.find { it.section.id == sectionId } ?: return
    val updatedLogs = agg.logsByDay.toMutableMap().apply {
      put(epochDay, HabitLogEntity(sectionId, epochDay, markerId, numericValue))
    }
    val updatedAgg = agg.copy(logsByDay = updatedLogs)
    val (currentStreak, _) = StreakCalculator.computeStreaks(updatedAgg, today)
    val newlyUnlocked = StreakCalculator.findNewMilestones(currentStreak, agg.unlockedMilestones)
    if (newlyUnlocked.isNotEmpty()) {
      newlyUnlocked.forEach { repository.unlockBadge(sectionId, it) }
      val topMilestone = newlyUnlocked.maxOrNull() ?: return
      _celebration.value = MilestoneCelebration(agg.section.name, topMilestone)
    }
  }

  fun clearDayMark(sectionId: Long, epochDay: Long) {
    viewModelScope.launch {
      repository.clearLog(sectionId, epochDay)
      _dayMarkRequest.value = null
    }
  }

  fun completeStudySession(
    sectionId: Long,
    durationMinutes: Int,
    startedAtMillis: Long,
    endedAtMillis: Long,
    breaksTaken: Int,
    openWrapUp: Boolean,
    onDone: () -> Unit = {}
  ) {
    viewModelScope.launch {
      val today = FolioDate.today()
      val existingCount = repository.getStudySessionCountForDay(sectionId, today)
      if (existingCount == 0 && durationMinutes < 10) {
        _bubbleAlert.value = BubbleAlert(
          title = "10 min minimum",
          message = "Your first study session of the day needs at least 10 minutes before saving.",
          isWarning = true
        )
        return@launch
      }
      val safeMins = durationMinutes.coerceAtLeast(1)
      val totalMinutes = repository.recordStudySession(
        StudySessionEntity(
          sectionId = sectionId,
          epochDay = today,
          durationMinutes = safeMins,
          startedAtMillis = startedAtMillis,
          endedAtMillis = endedAtMillis,
          breaksTaken = breaksTaken
        )
      )

      val agg = uiState.value.sections.find { it.section.id == sectionId }
      if (agg != null) {
        val marker = StreakCalculator.matchStudyMarker(agg.section, agg.markers, totalMinutes)
        if (marker != null) {
          val isMin = agg.section.unitLabel.equals("min", ignoreCase = true)
          val numeric = if (isMin) totalMinutes.toDouble() else totalMinutes / 60.0
          repository.upsertLog(sectionId, today, marker.id, numeric)
          checkMilestones(sectionId, today, marker.id, numeric, today)
        }
      }

      _statusMessage.value = "Saved ${safeMins}m study session (${totalMinutes}m today)"
      onDone()
      if (openWrapUp) {
        _dailyWrapUpVisible.value = true
      }
    }
  }

  fun savePeriodLog(
    epochDay: Long,
    flow: PeriodFlow,
    cramps: PeriodCramps,
    mood: PeriodMood,
    note: String
  ) {
    viewModelScope.launch {
      repository.upsertPeriodLog(
        PeriodLogEntity(
          epochDay = epochDay,
          flow = flow.name,
          cramps = cramps.name,
          mood = mood.name,
          note = note.trim()
        )
      )
      _statusMessage.value = "Period log saved"
    }
  }

  fun deletePeriodLog(epochDay: Long) {
    viewModelScope.launch {
      repository.deletePeriodLog(epochDay)
      _statusMessage.value = "Period log removed"
    }
  }

  fun syncHealthConnect(context: Context, silentIfUnavailable: Boolean = false) {
    viewModelScope.launch {
      if (!HealthConnectManager.hasPermissions(context)) {
        if (!silentIfUnavailable) {
          _healthSyncStatus.value = "Grant Health Connect permission to sync steps & sleep."
        }
        return@launch
      }
      val snapshot = HealthConnectManager.readTodayStepsAndSleep(context)
      if (snapshot.errorMessage != null) {
        if (!silentIfUnavailable) {
          _healthSyncStatus.value = snapshot.errorMessage
        }
        return@launch
      }

      val today = FolioDate.today()
      val updatedParts = mutableListOf<String>()
      val sections = uiState.value.sections

      snapshot.steps?.let { steps ->
        val stepsSection = sections.firstOrNull {
          it.section.name.contains("step", ignoreCase = true) ||
            it.section.unitLabel.equals("steps", ignoreCase = true)
        }
        if (stepsSection != null) {
          val marker = StreakCalculator.matchMarkerForValue(stepsSection.markers, steps.toDouble())
          if (marker != null) {
            repository.upsertLog(stepsSection.section.id, today, marker.id, steps.toDouble())
            updatedParts.add("$steps steps")
          }
        } else {
          updatedParts.add("$steps steps (add a Steps habit to auto-log)")
        }
      }

      snapshot.sleepHours?.let { hrs ->
        val sleepSection = sections.firstOrNull {
          it.section.name.contains("sleep", ignoreCase = true) ||
            it.section.iconKey == "bedtime"
        }
        if (sleepSection != null) {
          val marker = StreakCalculator.matchMarkerForValue(sleepSection.markers, hrs)
          if (marker != null) {
            repository.upsertLog(sleepSection.section.id, today, marker.id, hrs)
            updatedParts.add("%.1f hrs sleep".format(hrs))
          }
        } else {
          updatedParts.add("%.1f hrs sleep (add a Sleep habit to auto-log)".format(hrs))
        }
      }

      repository.preferences.setLastHealthSyncMillis(System.currentTimeMillis())
      _healthSyncStatus.value = if (updatedParts.isNotEmpty()) {
        "Synced: ${updatedParts.joinToString(" • ")}"
      } else {
        "Connected — no steps or sleep logged yet today."
      }
    }
  }

  fun clearHealthSyncStatus() {
    _healthSyncStatus.value = null
  }

  fun dismissCurrentMissedPrompt() {
    viewModelScope.launch {
      val remaining = _missedQueue.value.drop(1)
      _missedQueue.value = remaining
      if (remaining.isEmpty()) {
        repository.preferences.setLastMissedPromptDay(FolioDate.today())
      }
    }
  }

  fun dismissAllMissedPrompts() {
    viewModelScope.launch {
      _missedQueue.value = emptyList()
      repository.preferences.setLastMissedPromptDay(FolioDate.today())
    }
  }

  fun dismissCelebration() {
    _celebration.value = null
  }

  fun showBubbleWarning(title: String, message: String) {
    _bubbleAlert.value = BubbleAlert(title = title, message = message, isWarning = true)
  }

  fun showBubbleConfirm(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit
  ) {
    _bubbleAlert.value = BubbleAlert(
      title = title,
      message = message,
      isWarning = true,
      confirmLabel = confirmLabel,
      onConfirm = onConfirm
    )
  }

  fun dismissBubbleAlert() {
    _bubbleAlert.value = null
  }

  fun updateSectionColor(sectionId: Long, colorArgb: Long) {
    viewModelScope.launch {
      repository.updateSectionColor(sectionId, colorArgb)
    }
  }

  fun saveSection(
    section: HabitSectionEntity,
    markers: List<MarkerDraft>,
    onSaved: (Long) -> Unit = {}
  ) {
    viewModelScope.launch {
      val id = repository.saveSectionWithMarkers(section, markers)
      _localSelectedSectionId.value = id
      if (_selectedCategory.value != "All" &&
        !_selectedCategory.value.equals(section.category, ignoreCase = true)
      ) {
        _selectedCategory.value = "All"
      }
      onSaved(id)
    }
  }

  fun deleteSection(sectionId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deleteSection(sectionId)
      _statusMessage.value = "Section deleted"
      onDeleted()
    }
  }

  fun deleteCategory(category: String) {
    viewModelScope.launch {
      repository.deleteCategory(category)
      if (_selectedCategory.value.equals(category, ignoreCase = true)) {
        _selectedCategory.value = "All"
      }
      _statusMessage.value = "Category removed"
    }
  }

  fun reorderSections(orderedIds: List<Long>) {
    viewModelScope.launch {
      repository.reorderSections(orderedIds)
    }
  }

  fun saveBreak(period: BreakPeriodEntity, targetSectionIds: List<Long>, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveBreak(period, targetSectionIds)
      _statusMessage.value = "Break saved"
      onSaved()
    }
  }

  fun deleteBreak(breakId: Long) {
    viewModelScope.launch {
      repository.deleteBreak(breakId)
      _statusMessage.value = "Break removed"
    }
  }

  suspend fun buildBackupJson(): String = repository.exportBackupJson()

  suspend fun buildCsvExport(): String = repository.exportHabitsCsv()

  fun prepareRestoreFromJson(json: String) {
    BackupManager.decode(json)
      .onSuccess { payload -> _pendingRestore.value = payload }
      .onFailure { err ->
        _bubbleAlert.value = BubbleAlert(
          title = "Couldn't read backup",
          message = err.message ?: "That file doesn't look like a valid Folio backup.",
          isWarning = true
        )
      }
  }

  fun cancelRestore() {
    _pendingRestore.value = null
  }

  fun confirmRestore() {
    val payload = _pendingRestore.value ?: return
    viewModelScope.launch {
      repository.importBackup(payload)
      _pendingRestore.value = null
      _selectedCategory.value = "All"
      _statusMessage.value = "Backup restored (${payload.sections.size} sections)"
    }
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  fun resetBreakColorDefault() {
    setBreakColor(FolioColorDefaults.DEFAULT_BREAK_LAVENDER)
  }
}
