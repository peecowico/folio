package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupManager
import com.example.data.BreakPeriodEntity
import com.example.data.DarkSurfaceTone
import com.example.data.FolioBackupPayload
import com.example.data.FolioColorDefaults
import com.example.data.FolioDatabase
import com.example.data.FolioDate
import com.example.data.FolioPreferences
import com.example.data.FolioPrefsState
import com.example.data.FolioRepository
import com.example.data.HabitSectionEntity
import com.example.data.MarkerDraft
import com.example.data.ThemeMode
import com.example.domain.BreakWithTargets
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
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
  val selectedCategory: String = "All",
  val selectedSectionId: Long = -1L,
  val missedQueue: List<SectionAggregate> = emptyList(),
  val missedPromptTotal: Int = 0,
  val dayMarkRequest: DayMarkRequest? = null,
  val celebration: MilestoneCelebration? = null,
  val bubbleAlert: BubbleAlert? = null,
  val pendingRestore: FolioBackupPayload? = null,
  val statusMessage: String? = null
) {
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
  private val _missedQueue = MutableStateFlow<List<SectionAggregate>>(emptyList())
  private val _missedPromptTotal = MutableStateFlow(0)
  private val _didCheckMissedThisLaunch = MutableStateFlow(false)
  private val _localSelectedSectionId = MutableStateFlow(-1L)

  private data class TransientState(
    val category: String,
    val localSelectedId: Long,
    val missedQueue: List<SectionAggregate>,
    val missedTotal: Int,
    val dayMark: DayMarkRequest?,
    val celebration: MilestoneCelebration?,
    val bubbleAlert: BubbleAlert?,
    val pendingRestore: FolioBackupPayload?,
    val statusMessage: String?
  )

  private val transientFlow = combine(
    combine(_selectedCategory, _localSelectedSectionId, _missedQueue, _missedPromptTotal) { cat, sel, q, tot ->
      listOf<Any?>(cat, sel, q, tot)
    },
    combine(_dayMarkRequest, _celebration, _bubbleAlert, _pendingRestore, _statusMessage) { dm, cel, ba, pr, sm ->
      listOf<Any?>(dm, cel, ba, pr, sm)
    }
  ) { a, b ->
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
      statusMessage = b[4] as String?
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

    // Keep missed queue items fresh if updated
    val freshQueue = t.missedQueue.mapNotNull { queued ->
      bundle.sections.find { it.section.id == queued.section.id }
    }.filter { StreakCalculator.shouldPromptYesterdayMissed(it, today) }

    val greeting = FolioDate.greetingForHour(FolioDate.currentHour(), bundle.prefs.username)

    FolioUiState(
      isLoaded = true,
      todayEpochDay = today,
      greeting = greeting,
      prefs = bundle.prefs,
      sections = bundle.sections,
      breaks = bundle.breaks,
      selectedCategory = t.category,
      selectedSectionId = effectiveSelectedId,
      missedQueue = freshQueue,
      missedPromptTotal = t.missedTotal,
      dayMarkRequest = t.dayMark,
      celebration = t.celebration,
      bubbleAlert = t.bubbleAlert,
      pendingRestore = t.pendingRestore,
      statusMessage = t.statusMessage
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

  fun markDay(
    sectionId: Long,
    epochDay: Long,
    markerId: Long,
    numericValue: Double? = null
  ) {
    viewModelScope.launch {
      repository.upsertLog(sectionId, epochDay, markerId, numericValue)
      _dayMarkRequest.value = null

      // Advance missed-day queue if this was yesterday for the top queued section
      val today = FolioDate.today()
      if (epochDay == today - 1 && _missedQueue.value.any { it.section.id == sectionId }) {
        val next = _missedQueue.value.filterNot { it.section.id == sectionId }
        _missedQueue.value = next
        if (next.isEmpty()) {
          repository.preferences.setLastMissedPromptDay(today)
        }
      }

      // Check for newly unlocked 7 / 30 / 100 milestones
      val currentState = uiState.value
      val agg = currentState.sections.find { it.section.id == sectionId } ?: return@launch
      val updatedLogs = agg.logsByDay.toMutableMap().apply {
        put(
          epochDay,
          com.example.data.HabitLogEntity(sectionId, epochDay, markerId, numericValue)
        )
      }
      val updatedAgg = agg.copy(logsByDay = updatedLogs)
      val (currentStreak, _) = StreakCalculator.computeStreaks(updatedAgg, today)
      val newlyUnlocked = StreakCalculator.findNewMilestones(currentStreak, agg.unlockedMilestones)
      if (newlyUnlocked.isNotEmpty()) {
        newlyUnlocked.forEach { repository.unlockBadge(sectionId, it) }
        val topMilestone = newlyUnlocked.maxOrNull() ?: return@launch
        _celebration.value = MilestoneCelebration(agg.section.name, topMilestone)
      }
    }
  }

  fun clearDayMark(sectionId: Long, epochDay: Long) {
    viewModelScope.launch {
      repository.clearLog(sectionId, epochDay)
      _dayMarkRequest.value = null
    }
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
