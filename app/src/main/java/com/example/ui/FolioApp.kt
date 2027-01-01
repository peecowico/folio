package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FolioDate
import com.example.data.SectionTemplate
import com.example.domain.BreakWithTargets
import com.example.domain.SectionAggregate
import com.example.notifications.ReminderScheduler
import com.example.study.StudySessionController
import com.example.ui.components.BubbleAlertDialog
import com.example.ui.components.DayMarkDialog
import com.example.ui.components.FirstLaunchIntroDialog
import com.example.ui.components.FolioPermissionsCheck
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.MissedDayMiniDialog
import com.example.ui.components.NewSectionPermissionsDialog
import com.example.ui.components.PaperBackground
import com.example.ui.components.RestoreConfirmDialog
import com.example.ui.components.SundayWeeklyRecapDialog
import com.example.ui.screens.BreakEditorDialog
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.DailyWrapUpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonthViewScreen
import com.example.ui.screens.PeriodTrackerScreen
import com.example.ui.screens.QuickFlowDialog
import com.example.ui.screens.ReorderSectionsDialog
import com.example.ui.screens.SectionEditorDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyModeScreen
import com.example.ui.screens.YearViewScreen
import com.example.ui.theme.FolioTheme
import com.example.ui.theme.folioExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FolioTab(
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
  val routeTag: String
) {
  HOME("Home", Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_home"),
  YEAR("Year", Icons.Rounded.CalendarViewMonth, Icons.Outlined.CalendarViewMonth, "nav_year"),
  CHARTS("Charts", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_charts"),
  SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun FolioApp(viewModel: FolioViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var currentTab by remember { mutableStateOf(FolioTab.HOME) }
  var monthViewSectionId by remember { mutableStateOf<Long?>(null) }
  var studyModeSectionId by remember { mutableStateOf<Long?>(null) }
  var showPeriodTracker by remember { mutableStateOf(false) }

  var showSectionEditor by remember { mutableStateOf(false) }
  var showNewSectionPermPrompt by remember { mutableStateOf(false) }
  var editingSection by remember { mutableStateOf<SectionAggregate?>(null) }
  var editorTemplate by remember { mutableStateOf<SectionTemplate?>(null) }

  val openNewSectionWithPerms: (SectionTemplate?) -> Unit = { template ->
    editingSection = null
    editorTemplate = template
    showSectionEditor = true
    scope.launch {
      if (!FolioPermissionsCheck.hasAllNeededPermissions(context)) {
        showNewSectionPermPrompt = true
      }
    }
  }

  var showReorderDialog by remember { mutableStateOf(false) }
  var showBreakEditor by remember { mutableStateOf(false) }
  var editingBreak by remember { mutableStateOf<BreakWithTargets?>(null) }

  // Auto-sync Health Connect steps & sleep when app resumes (if user enabled & granted)
  DisposableEffect(lifecycleOwner, uiState.prefs.healthConnectAutoSync) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && uiState.prefs.healthConnectAutoSync) {
        viewModel.syncHealthConnect(context, silentIfUnavailable = true)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val json = viewModel.buildBackupJson()
          withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Could not open output file.")
          }
        }.onSuccess {
          snackbarHostState.showSnackbar("Backup exported")
        }.onFailure { err ->
          viewModel.showBubbleWarning(
            "Export failed",
            err.message ?: "Could not save your backup file."
          )
        }
      }
    }
  }

  val csvExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val csv = viewModel.buildCsvExport()
          withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Could not open output file.")
          }
        }.onSuccess {
          snackbarHostState.showSnackbar("CSV exported")
        }.onFailure { err ->
          viewModel.showBubbleWarning(
            "Export failed",
            err.message ?: "Could not save your CSV file."
          )
        }
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        runCatching {
          withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
              ?: throw IllegalStateException("Could not read selected file.")
          }
        }.onSuccess { json ->
          viewModel.prepareRestoreFromJson(json)
        }.onFailure { err ->
          viewModel.showBubbleWarning(
            "Couldn't open file",
            err.message ?: "Please select a valid Folio JSON backup."
          )
        }
      }
    }
  }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearStatusMessage()
  }

  LaunchedEffect(uiState.isLoaded, uiState.prefs.remindersEnabled) {
    if (uiState.isLoaded) {
      ReminderScheduler.syncSchedule(context, uiState.prefs.remindersEnabled)
    }
  }

  val studyRuntime by StudySessionController.state.collectAsStateWithLifecycle()
  LaunchedEffect(studyRuntime.isActive, studyRuntime.sectionId) {
    if (studyRuntime.isActive && studyRuntime.sectionId > 0L && studyModeSectionId == null) {
      studyModeSectionId = studyRuntime.sectionId
    }
  }

  val confirmDeleteSection: (SectionAggregate, (() -> Unit)?) -> Unit = { agg, onAfter ->
    viewModel.showBubbleConfirm(
      title = "Delete ${agg.section.name}?",
      message = "This removes its section, custom markers, and history from this phone.",
      confirmLabel = "Delete"
    ) {
      viewModel.deleteSection(agg.section.id) {
        onAfter?.invoke()
      }
    }
  }

  val confirmDeleteCategory: (String) -> Unit = { category ->
    val fallback = if (category.equals("Life", ignoreCase = true)) "General" else "Life"
    viewModel.showBubbleConfirm(
      title = "Delete category \"$category\"?",
      message = "Sections in this category will move to \"$fallback\". No habit history will be lost.",
      confirmLabel = "Delete"
    ) {
      viewModel.deleteCategory(category)
    }
  }

  val inSubScreen = monthViewSectionId != null ||
    studyModeSectionId != null ||
    showPeriodTracker ||
    uiState.dailyWrapUpVisible

  FolioTheme(
    themeMode = uiState.prefs.themeMode,
    darkSurfaceTone = uiState.prefs.darkSurfaceTone
  ) {
    val extras = MaterialTheme.folioExtras

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 840.dp

      PaperBackground {
        Row(modifier = Modifier.fillMaxSize()) {
          if (useRail && !inSubScreen) {
            NavigationRail(
              containerColor = extras.navPillSurface,
              modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
              Spacer(modifier = Modifier.height(16.dp))
              FolioTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                      contentDescription = tab.label
                    )
                  },
                  label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                  modifier = Modifier.testTag(tab.routeTag)
                )
              }
            }
          }

          Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
              if (!useRail && !inSubScreen) {
                FolioBottomBar(
                  currentTab = currentTab,
                  onSelectTab = { currentTab = it }
                )
              }
            }
          ) { innerPadding ->
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
            ) {
              val studyAgg = studyModeSectionId?.let { id ->
                uiState.sections.find { it.section.id == id }
              }
              val monthAggregate = monthViewSectionId?.let { id ->
                uiState.sections.find { it.section.id == id }
              }

              when {
                uiState.dailyWrapUpVisible -> {
                  DailyWrapUpScreen(
                    uiState = uiState,
                    onSaveReflection = { text ->
                      viewModel.saveDailyReflection(uiState.todayEpochDay, text)
                    },
                    onDone = viewModel::dismissDailyWrapUp
                  )
                }

                studyAgg != null -> {
                  val prevMins = studyAgg.studyMinutesOnDay(uiState.todayEpochDay)
                  val prevCount = uiState.studySessions.count {
                    it.sectionId == studyAgg.section.id && it.epochDay == uiState.todayEpochDay
                  }
                  StudyModeScreen(
                    aggregate = studyAgg,
                    todayEpochDay = uiState.todayEpochDay,
                    previousMinutesToday = prevMins,
                    previousSessionsToday = prevCount,
                    allowedPackages = uiState.prefs.studyAllowedApps,
                    onUpdateAllowedPackages = viewModel::setStudyAllowedApps,
                    onSaveSession = { mins, start, end, breaks, openWrapUp ->
                      viewModel.completeStudySession(
                        sectionId = studyAgg.section.id,
                        durationMinutes = mins,
                        startedAtMillis = start,
                        endedAtMillis = end,
                        breaksTaken = breaks,
                        openWrapUp = openWrapUp,
                        onDone = { studyModeSectionId = null }
                      )
                    },
                    onShowMinWarning = viewModel::showBubbleWarning,
                    onBack = { studyModeSectionId = null }
                  )
                }

                showPeriodTracker -> {
                  PeriodTrackerScreen(
                    todayEpochDay = uiState.todayEpochDay,
                    logs = uiState.periodLogs,
                    prediction = uiState.periodPrediction,
                    onSaveLog = viewModel::savePeriodLog,
                    onDeleteLog = { day ->
                      viewModel.showBubbleConfirm(
                        title = "Delete period log?",
                        message = "Remove the log saved for ${FolioDate.formatShortDay(day)}?",
                        confirmLabel = "Delete"
                      ) {
                        viewModel.deletePeriodLog(day)
                      }
                    },
                    onBack = { showPeriodTracker = false }
                  )
                }

                monthAggregate != null -> {
                  MonthViewScreen(
                    aggregate = monthAggregate,
                    todayEpochDay = uiState.todayEpochDay,
                    breakColorArgb = uiState.prefs.breakColorArgb,
                    onBack = { monthViewSectionId = null },
                    onDayClick = { day -> viewModel.openDayMarkDialog(monthAggregate.section.id, day) },
                    onEdit = {
                      editingSection = monthAggregate
                      editorTemplate = null
                      showSectionEditor = true
                    },
                    onDelete = {
                      confirmDeleteSection(monthAggregate) {
                        monthViewSectionId = null
                      }
                    },
                    onOpenStudyMode = { id -> studyModeSectionId = id }
                  )
                }

                else -> {
                  Crossfade(targetState = currentTab, label = "folio_tab_switch") { tab ->
                    when (tab) {
                      FolioTab.HOME -> HomeScreen(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onDeleteCategory = confirmDeleteCategory,
                        onSelectSection = viewModel::selectSection,
                        onDeleteSection = { agg -> confirmDeleteSection(agg, null) },
                        onChangeSectionColor = viewModel::updateSectionColor,
                        onMarkToday = { secId, markerId ->
                          viewModel.markDay(secId, uiState.todayEpochDay, markerId, null)
                        },
                        onClearToday = { secId ->
                          viewModel.clearDayMark(secId, uiState.todayEpochDay)
                        },
                        onOpenDayMark = viewModel::openDayMarkDialog,
                        onOpenMonthView = { monthViewSectionId = it },
                        onEditSection = { id ->
                          editingSection = uiState.sections.find { it.section.id == id }
                          editorTemplate = null
                          showSectionEditor = true
                        },
                        onAddCustomSection = { openNewSectionWithPerms(null) },
                        onStartFromTemplate = { template -> openNewSectionWithPerms(template) },
                        onOpenReorder = { showReorderDialog = true },
                        onStartQuickFlow = viewModel::startQuickFlow,
                        onOpenDailyWrapUp = viewModel::openDailyWrapUp,
                        onOpenStudyMode = { id -> studyModeSectionId = id },
                        onAddBuiltInStudy = viewModel::addBuiltInStudySection,
                        onOpenPeriodTracker = { showPeriodTracker = true }
                      )

                      FolioTab.YEAR -> YearViewScreen(
                        uiState = uiState,
                        onSelectSection = viewModel::selectSection,
                        onOpenDayMark = viewModel::openDayMarkDialog
                      )

                      FolioTab.CHARTS -> ChartsScreen(
                        uiState = uiState,
                        onSelectSection = viewModel::selectSection
                      )

                      FolioTab.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        onSaveUsername = viewModel::updateUsername,
                        onThemeModeChange = viewModel::setThemeMode,
                        onDarkToneChange = viewModel::setDarkSurfaceTone,
                        onBreakColorChange = viewModel::setBreakColor,
                        onPeriodTrackerToggle = viewModel::setPeriodTrackerEnabled,
                        onOpenPeriodTracker = { showPeriodTracker = true },
                        onHealthAutoSyncToggle = viewModel::setHealthConnectAutoSync,
                        onSyncHealthNow = { viewModel.syncHealthConnect(context) },
                        onRemindersToggle = viewModel::setRemindersEnabled,
                        onPreview9pmNotification = {
                          ReminderScheduler.triggerPreview9pm(context)
                          scope.launch { snackbarHostState.showSnackbar("Sent 9 p.m. preview") }
                        },
                        onPreviewSundayRecap = {
                          ReminderScheduler.triggerPreviewSundayRecap(context)
                          viewModel.previewSundayRecapDialog()
                        },
                        onAddBreak = {
                          editingBreak = null
                          showBreakEditor = true
                        },
                        onEditBreak = { b ->
                          editingBreak = b
                          showBreakEditor = true
                        },
                        onDeleteBreak = { id ->
                          viewModel.showBubbleConfirm(
                            title = "Delete this break?",
                            message = "Days in this break will return to your normal schedule.",
                            confirmLabel = "Delete"
                          ) {
                            viewModel.deleteBreak(id)
                          }
                        },
                        onExportBackup = {
                          val stamp = FolioDate.fromEpochDay(FolioDate.today()).formatIso()
                          exportLauncher.launch("folio-backup-$stamp.json")
                        },
                        onImportBackup = {
                          importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onExportCsv = {
                          val stamp = FolioDate.fromEpochDay(FolioDate.today()).formatIso()
                          csvExportLauncher.launch("folio-habits-$stamp.csv")
                        }
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // First-launch bubble mascot intro + username prompt
    if (uiState.isLoaded && !uiState.prefs.hasSeenMascotIntro) {
      FirstLaunchIntroDialog(onComplete = viewModel::completeOnboarding)
    }

    // Quick-flow dialog
    if (uiState.isQuickFlowActive) {
      QuickFlowDialog(
        allSections = uiState.sections,
        unmarkedSections = uiState.unmarkedTodaySections,
        onMark = { secId, markerId ->
          viewModel.markDay(secId, uiState.todayEpochDay, markerId, null)
        },
        onExit = { openWrapUp ->
          viewModel.exitQuickFlow(openWrapUp)
        }
      )
    }

    // Day marking menu
    uiState.dayMarkRequest?.let { req ->
      val agg = uiState.sections.find { it.section.id == req.sectionId }
      if (agg != null) {
        DayMarkDialog(
          aggregate = agg,
          epochDay = req.epochDay,
          breakColorArgb = uiState.prefs.breakColorArgb,
          onDismiss = viewModel::dismissDayMarkDialog,
          onMark = { markerId, num ->
            viewModel.markDay(req.sectionId, req.epochDay, markerId, num)
          },
          onClear = {
            viewModel.clearDayMark(req.sectionId, req.epochDay)
          }
        )
      }
    }

    // Missed yesterday mini dialog with gentle bubble wobble
    val shouldShowMissed = uiState.isLoaded &&
      uiState.prefs.hasSeenMascotIntro &&
      uiState.missedQueue.isNotEmpty() &&
      uiState.dayMarkRequest == null &&
      uiState.celebration == null &&
      uiState.bubbleAlert == null &&
      !uiState.isQuickFlowActive &&
      !uiState.dailyWrapUpVisible &&
      studyModeSectionId == null &&
      !showSectionEditor &&
      !showBreakEditor &&
      !showReorderDialog &&
      uiState.pendingRestore == null

    if (shouldShowMissed) {
      val topMissed = uiState.missedQueue.first()
      val total = uiState.missedPromptTotal
      val currentNumber = (total - uiState.missedQueue.size + 1).coerceAtLeast(1)
      val indexText = if (total > 1) "$currentNumber OF $total" else null
      MissedDayMiniDialog(
        aggregate = topMissed,
        yesterdayEpochDay = uiState.todayEpochDay - 1,
        indexText = indexText,
        onMark = { markerId ->
          viewModel.markDay(topMissed.section.id, uiState.todayEpochDay - 1, markerId, null)
        },
        onLater = viewModel::dismissCurrentMissedPrompt,
        onOpenCountPicker = {
          viewModel.dismissCurrentMissedPrompt()
          viewModel.openDayMarkDialog(topMissed.section.id, uiState.todayEpochDay - 1)
        }
      )
    }

    // Sunday weekly recap dialog from the bubble mascot
    val shouldShowSundayRecap = uiState.isLoaded &&
      uiState.prefs.hasSeenMascotIntro &&
      uiState.sundayRecap != null &&
      !shouldShowMissed &&
      uiState.dayMarkRequest == null &&
      uiState.celebration == null &&
      uiState.bubbleAlert == null &&
      !uiState.isQuickFlowActive &&
      !uiState.dailyWrapUpVisible &&
      studyModeSectionId == null &&
      !showSectionEditor &&
      !showBreakEditor &&
      !showReorderDialog &&
      uiState.pendingRestore == null

    if (shouldShowSundayRecap) {
      uiState.sundayRecap?.let { recap ->
        SundayWeeklyRecapDialog(
          recap = recap,
          onDismiss = viewModel::dismissSundayRecap
        )
      }
    }

    // Section Add / Edit sheet with visible delete icon
    if (showSectionEditor) {
      val currentEditing = editingSection
      SectionEditorDialog(
        existing = currentEditing,
        template = editorTemplate,
        onDismiss = {
          showSectionEditor = false
          editingSection = null
          editorTemplate = null
        },
        onSave = { section, markers ->
          viewModel.saveSection(section, markers)
          showSectionEditor = false
          editingSection = null
          editorTemplate = null
        },
        onDelete = if (currentEditing != null) {
          {
            confirmDeleteSection(currentEditing) {
              showSectionEditor = false
              editingSection = null
              editorTemplate = null
              monthViewSectionId = null
            }
          }
        } else null,
        onValidationError = { title, message ->
          viewModel.showBubbleWarning(title, message)
        }
      )
    }

    // Ask for all needed permissions when opening a new section (non-blocking)
    if (showNewSectionPermPrompt) {
      NewSectionPermissionsDialog(
        onDismiss = { showNewSectionPermPrompt = false },
        onHealthGranted = { viewModel.syncHealthConnect(context, silentIfUnavailable = true) }
      )
    }

    if (showReorderDialog) {
      ReorderSectionsDialog(
        sections = uiState.sections,
        onDismiss = { showReorderDialog = false },
        onSaveOrder = { ids ->
          viewModel.reorderSections(ids)
          showReorderDialog = false
        }
      )
    }

    if (showBreakEditor) {
      BreakEditorDialog(
        existing = editingBreak,
        sections = uiState.sections,
        breakColorArgb = uiState.prefs.breakColorArgb,
        onDismiss = {
          showBreakEditor = false
          editingBreak = null
        },
        onSave = { period, targetIds ->
          viewModel.saveBreak(period, targetIds)
          showBreakEditor = false
          editingBreak = null
        },
        onValidationError = { title, message ->
          viewModel.showBubbleWarning(title, message)
        }
      )
    }

    uiState.celebration?.let { cel ->
      MilestoneCelebrationDialog(
        celebration = cel,
        onDismiss = viewModel::dismissCelebration
      )
    }

    uiState.bubbleAlert?.let { alert ->
      BubbleAlertDialog(
        alert = alert,
        onDismiss = viewModel::dismissBubbleAlert
      )
    }

    uiState.pendingRestore?.let { payload ->
      RestoreConfirmDialog(
        payload = payload,
        onConfirm = viewModel::confirmRestore,
        onDismiss = viewModel::cancelRestore
      )
    }
  }
}

@Composable
private fun FolioBottomBar(
  currentTab: FolioTab,
  onSelectTab: (FolioTab) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 24.dp, vertical = 10.dp)
  ) {
    Surface(
      shape = CircleShape,
      color = extras.navPillSurface,
      shadowElevation = 8.dp,
      tonalElevation = 4.dp,
      modifier = Modifier
        .height(60.dp)
        .fillMaxWidth()
        .border(1.dp, extras.hairline, CircleShape)
    ) {
      Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 6.dp)
      ) {
        FolioTab.entries.forEach { tab ->
          val selected = currentTab == tab
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(CircleShape)
              .background(if (selected) extras.navPillActive else Color.Transparent)
              .clickable { onSelectTab(tab) }
              .testTag(tab.routeTag)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 6.dp)
            ) {
              Icon(
                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                contentDescription = tab.label,
                tint = if (selected) extras.navPillActiveInk else extras.mutedInk,
                modifier = Modifier.size(21.dp)
              )
              if (selected) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = tab.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = extras.navPillActiveInk,
                  maxLines = 1
                )
              }
            }
          }
        }
      }
    }
  }
}
