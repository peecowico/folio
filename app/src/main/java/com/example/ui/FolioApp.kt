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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FolioDate
import com.example.data.SectionTemplate
import com.example.domain.BreakWithTargets
import com.example.domain.SectionAggregate
import com.example.ui.components.BubbleAlertDialog
import com.example.ui.components.DayMarkDialog
import com.example.ui.components.FirstLaunchIntroDialog
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.MissedDayMiniDialog
import com.example.ui.components.PaperBackground
import com.example.ui.components.RestoreConfirmDialog
import com.example.ui.screens.BreakEditorDialog
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonthViewScreen
import com.example.ui.screens.ReorderSectionsDialog
import com.example.ui.screens.SectionEditorDialog
import com.example.ui.screens.SettingsScreen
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
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var currentTab by remember { mutableStateOf(FolioTab.HOME) }
  var monthViewSectionId by remember { mutableStateOf<Long?>(null) }

  var showSectionEditor by remember { mutableStateOf(false) }
  var editingSection by remember { mutableStateOf<SectionAggregate?>(null) }
  var editorTemplate by remember { mutableStateOf<SectionTemplate?>(null) }

  var showReorderDialog by remember { mutableStateOf(false) }

  var showBreakEditor by remember { mutableStateOf(false) }
  var editingBreak by remember { mutableStateOf<BreakWithTargets?>(null) }

  // Backup SAF launchers (zero storage permission needed)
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

  FolioTheme(
    themeMode = uiState.prefs.themeMode,
    darkSurfaceTone = uiState.prefs.darkSurfaceTone
  ) {
    val extras = MaterialTheme.folioExtras

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 840.dp

      PaperBackground {
        Row(modifier = Modifier.fillMaxSize()) {
          if (useRail && monthViewSectionId == null) {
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
              if (!useRail && monthViewSectionId == null) {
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
              val monthAggregate = monthViewSectionId?.let { id ->
                uiState.sections.find { it.section.id == id }
              }

              if (monthAggregate != null) {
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
                    viewModel.showBubbleConfirm(
                      title = "Delete ${monthAggregate.section.name}?",
                      message = "This removes its folder tab, custom markers, and history from this phone.",
                      confirmLabel = "Delete"
                    ) {
                      viewModel.deleteSection(monthAggregate.section.id) {
                        monthViewSectionId = null
                      }
                    }
                  }
                )
              } else {
                Crossfade(targetState = currentTab, label = "folio_tab_switch") { tab ->
                  when (tab) {
                    FolioTab.HOME -> HomeScreen(
                      uiState = uiState,
                      onSelectCategory = viewModel::selectCategory,
                      onSelectSection = viewModel::selectSection,
                      onOpenDayMark = viewModel::openDayMarkDialog,
                      onOpenMonthView = { monthViewSectionId = it },
                      onEditSection = { id ->
                        editingSection = uiState.sections.find { it.section.id == id }
                        editorTemplate = null
                        showSectionEditor = true
                      },
                      onAddCustomSection = {
                        editingSection = null
                        editorTemplate = null
                        showSectionEditor = true
                      },
                      onStartFromTemplate = { template ->
                        editingSection = null
                        editorTemplate = template
                        showSectionEditor = true
                      },
                      onOpenReorder = { showReorderDialog = true }
                    )

                    FolioTab.YEAR -> YearViewScreen(
                      uiState = uiState,
                      onSelectSection = viewModel::selectSection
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

    // First-launch friendly bubble mascot intro + username prompt
    if (uiState.isLoaded && !uiState.prefs.hasSeenMascotIntro) {
      FirstLaunchIntroDialog(onComplete = viewModel::completeOnboarding)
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

    // Missed yesterday mini dialog with gentle bubble wobble (only when no other modal active)
    val shouldShowMissed = uiState.isLoaded &&
      uiState.prefs.hasSeenMascotIntro &&
      uiState.missedQueue.isNotEmpty() &&
      uiState.dayMarkRequest == null &&
      uiState.celebration == null &&
      uiState.bubbleAlert == null &&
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

    // Section Add / Edit sheet
    if (showSectionEditor) {
      SectionEditorDialog(
        existing = editingSection,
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
        onValidationError = { title, message ->
          viewModel.showBubbleWarning(title, message)
        }
      )
    }

    // Reorder Sections dialog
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

    // Break Add / Edit dialog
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

    // Milestone confetti & badge dialog
    uiState.celebration?.let { cel ->
      MilestoneCelebrationDialog(
        celebration = cel,
        onDismiss = viewModel::dismissCelebration
      )
    }

    // Bubble mascot warning / mistake / delete confirmation
    uiState.bubbleAlert?.let { alert ->
      BubbleAlertDialog(
        alert = alert,
        onDismiss = viewModel::dismissBubbleAlert
      )
    }

    // Restore confirmation
    uiState.pendingRestore?.let { payload ->
      RestoreConfirmDialog(
        payload = payload,
        onConfirm = viewModel::confirmRestore,
        onDismiss = viewModel::cancelRestore
      )
    }
  }
}

/**
 * Modern floating capsule pill bottom navigation bar with solid active indicator
 * (no pink dots, respects system navigation bar insets).
 */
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
