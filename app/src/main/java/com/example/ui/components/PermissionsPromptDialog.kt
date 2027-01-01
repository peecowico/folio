package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.FolioColorDefaults
import com.example.health.HealthAvailability
import com.example.health.HealthConnectManager
import com.example.study.StudyUsageGuard
import com.example.ui.theme.folioExtras

/**
 * Checks whether any permission needed by Folio features is still missing.
 */
object FolioPermissionsCheck {
  fun hasNotifications(context: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
  }

  fun hasOverlay(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Settings.canDrawOverlays(context)
    } else true
  }

  fun hasUsageAccess(context: Context): Boolean = StudyUsageGuard.hasUsageAccess(context)

  fun hasDndAccess(context: Context): Boolean = StudyUsageGuard.hasDndAccess(context)

  suspend fun hasAllNeededPermissions(context: Context): Boolean {
    val hcAvailable = HealthConnectManager.availability(context) == HealthAvailability.AVAILABLE
    val hcOk = !hcAvailable || HealthConnectManager.hasPermissions(context)
    return hasNotifications(context) &&
      hcOk &&
      hasOverlay(context) &&
      hasUsageAccess(context) &&
      hasDndAccess(context)
  }
}

/**
 * Non-blocking bubble-mascot prompt asking for all needed permissions when opening a new section.
 * Users can grant each permission in one tap or continue immediately without being blocked.
 */
@Composable
fun NewSectionPermissionsDialog(
  onDismiss: () -> Unit,
  onHealthGranted: () -> Unit = {}
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val extras = MaterialTheme.folioExtras

  val hcAvailable = remember {
    HealthConnectManager.availability(context) == HealthAvailability.AVAILABLE
  }

  var notifGranted by remember { mutableStateOf(FolioPermissionsCheck.hasNotifications(context)) }
  var hcGranted by remember { mutableStateOf(!hcAvailable) }
  var overlayGranted by remember { mutableStateOf(FolioPermissionsCheck.hasOverlay(context)) }
  var usageGranted by remember { mutableStateOf(FolioPermissionsCheck.hasUsageAccess(context)) }
  var dndGranted by remember { mutableStateOf(FolioPermissionsCheck.hasDndAccess(context)) }

  LaunchedEffect(hcAvailable) {
    if (hcAvailable) {
      hcGranted = HealthConnectManager.hasPermissions(context)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        notifGranted = FolioPermissionsCheck.hasNotifications(context)
        overlayGranted = FolioPermissionsCheck.hasOverlay(context)
        usageGranted = FolioPermissionsCheck.hasUsageAccess(context)
        dndGranted = FolioPermissionsCheck.hasDndAccess(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  val notifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    notifGranted = granted
  }

  val hcLauncher = rememberLauncherForActivityResult(
    contract = HealthConnectManager.permissionContract()
  ) { granted ->
    hcGranted = granted.containsAll(HealthConnectManager.permissions)
    if (hcGranted) onHealthGranted()
  }

  val allGranted = notifGranted && hcGranted && overlayGranted && usageGranted && dndGranted

  // Auto-close softly once every listed permission is turned on
  LaunchedEffect(allGranted) {
    if (allGranted) onDismiss()
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = extras.cardSurface,
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .border(1.2.dp, extras.hairline, RoundedCornerShape(26.dp))
        .testTag("new_section_permissions_dialog")
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp)
      ) {
        BubbleMascot(mood = BubbleMood.REMINDER, size = 56.dp, wobble = true)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Quick permission setup",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Allow these so reminders, Study Mode, and health sync work smoothly. Everything stays on your phone.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          PermissionPromptRow(
            icon = Icons.Rounded.Notifications,
            title = "Notifications",
            subtitle = "Reminders & Study timer",
            granted = notifGranted,
            onAllow = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            testTag = "perm_prompt_notifications"
          )
          Spacer(modifier = Modifier.height(8.dp))
        }

        if (hcAvailable) {
          PermissionPromptRow(
            icon = Icons.Rounded.FavoriteBorder,
            title = "Health Connect",
            subtitle = "Auto-log steps & sleep",
            granted = hcGranted,
            onAllow = { hcLauncher.launch(HealthConnectManager.permissions) },
            testTag = "perm_prompt_health"
          )
          Spacer(modifier = Modifier.height(8.dp))
        }

        PermissionPromptRow(
          icon = Icons.Rounded.Layers,
          title = "Draw over other apps",
          subtitle = "Floating Study Mode banner",
          granted = overlayGranted,
          onAllow = {
            val intent = Intent(
              Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
              Uri.parse("package:${context.packageName}")
            )
            runCatching { context.startActivity(intent) }
          },
          testTag = "perm_prompt_overlay"
        )
        Spacer(modifier = Modifier.height(8.dp))

        PermissionPromptRow(
          icon = Icons.Rounded.Shield,
          title = "Usage Access",
          subtitle = "Pause Study timer on distractions",
          granted = usageGranted,
          onAllow = { StudyUsageGuard.openUsageAccessSettings(context) },
          testTag = "perm_prompt_usage"
        )
        Spacer(modifier = Modifier.height(8.dp))

        PermissionPromptRow(
          icon = Icons.Rounded.DoNotDisturbOn,
          title = "Quiet alerts (DND)",
          subtitle = "Silence distractions during Study",
          granted = dndGranted,
          onAllow = { StudyUsageGuard.openDndSettings(context) },
          testTag = "perm_prompt_dnd"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // One-tap button to prompt the next missing permission right away
        Button(
          onClick = {
            when {
              !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              hcAvailable && !hcGranted ->
                hcLauncher.launch(HealthConnectManager.permissions)
              !overlayGranted -> {
                val intent = Intent(
                  Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                  Uri.parse("package:${context.packageName}")
                )
                runCatching { context.startActivity(intent) }
              }
              !usageGranted -> StudyUsageGuard.openUsageAccessSettings(context)
              !dndGranted -> StudyUsageGuard.openDndSettings(context)
              else -> onDismiss()
            }
          },
          shape = CircleShape,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("perm_prompt_allow_next")
        ) {
          Text(if (allGranted) "All set" else "Allow next", fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("perm_prompt_continue")
        ) {
          Text("Continue to section", color = extras.mutedInk)
        }
      }
    }
  }
}

@Composable
private fun PermissionPromptRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  granted: Boolean,
  onAllow: () -> Unit,
  testTag: String
) {
  val extras = MaterialTheme.folioExtras
  val doneColor = Color(FolioColorDefaults.DONE_GREEN.toInt())
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
      .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Icon(
        imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
        contentDescription = null,
        tint = if (granted) doneColor else extras.accentPrimary,
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
      }
    }
    Spacer(modifier = Modifier.width(6.dp))
    if (granted) {
      Text(
        text = "On",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = doneColor,
        modifier = Modifier.padding(horizontal = 12.dp)
      )
    } else {
      OutlinedButton(
        onClick = onAllow,
        shape = CircleShape,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag(testTag)
      ) {
        Text("Allow", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}
