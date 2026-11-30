package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.permissions.MediaPermissionStatus
import com.example.ui.navigation.MediaTab

@Composable
fun PermissionRequestView(
  currentTab: MediaTab,
  permissionStatus: MediaPermissionStatus,
  isPermanentlyDenied: Boolean,
  onRequestPermissions: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportHeight = maxHeight
    Box(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .heightIn(min = viewportHeight)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            modifier = Modifier.size(64.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.PermMedia,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(30.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          Text(
            text = stringResource(currentTab.labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(10.dp))

          val descriptionRes =
            when {
              isPermanentlyDenied -> R.string.permission_permanently_denied
              permissionStatus.isAndroid13Plus -> R.string.permission_description_modern
              else -> R.string.permission_description_legacy
            }

          Text(
            text = stringResource(descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(20.dp))

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
              if (permissionStatus.isAndroid13Plus) {
                PermissionStatusRow(
                  label = "Videos (READ_MEDIA_VIDEO)",
                  granted = permissionStatus.hasVideoPermission,
                )
                HorizontalDivider(
                  modifier = Modifier.padding(vertical = 10.dp),
                  color = MaterialTheme.colorScheme.outlineVariant,
                )
                PermissionStatusRow(
                  label = "Audio (READ_MEDIA_AUDIO)",
                  granted = permissionStatus.hasAudioPermission,
                )
              } else {
                PermissionStatusRow(
                  label = "Storage (READ_EXTERNAL_STORAGE)",
                  granted = permissionStatus.hasAllPermissions,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(24.dp))

          if (isPermanentlyDenied) {
            Button(
              onClick = onOpenSettings,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = stringResource(R.string.action_open_settings))
            }
          } else {
            Button(
              onClick = onRequestPermissions,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(text = stringResource(R.string.action_grant_permission))
            }
          }

          if (isPermanentlyDenied) {
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
              onClick = onRequestPermissions,
              modifier = Modifier.fillMaxWidth().height(44.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(text = stringResource(R.string.action_grant_permission))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionStatusRow(
  label: String,
  granted: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Outlined.Lock,
        contentDescription = null,
        tint =
          if (granted) MaterialTheme.colorScheme.tertiary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text =
          stringResource(
            if (granted) R.string.permission_status_granted
            else R.string.permission_status_needed
          ),
        style = MaterialTheme.typography.labelMedium,
        color =
          if (granted) MaterialTheme.colorScheme.tertiary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
