package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.other.ExtensionlessFileItem
import com.example.other.OtherFolderUtils
import com.example.other.OtherTabSessionState
import com.example.player.formatToMimeType

@Composable
fun OtherTabScreen(
  state: OtherTabSessionState,
  onSelectFolder: () -> Unit,
  onRescanFolder: () -> Unit,
  onFormatChange: (String) -> Unit,
  onFileClick: (ExtensionlessFileItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (state.selectedTreeUri == null) {
    SelectFolderPromptCard(
      onSelectFolder = onSelectFolder,
      modifier = modifier,
    )
    return
  }

  val normalizedFormat = OtherFolderUtils.normalizeFormat(state.enteredFormat)
  val resolvedMimeType =
    if (normalizedFormat.isNotEmpty()) formatToMimeType(normalizedFormat) else null
  val isUnsupportedFormat = normalizedFormat.isNotEmpty() && resolvedMimeType == null
  val isAudioMode = resolvedMimeType?.startsWith("audio/") == true

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "folder_header") {
      SelectedFolderHeaderCard(
        folderName = state.folderName.ifBlank { stringResource(R.string.other_unknown_folder) },
        onChangeFolder = onSelectFolder,
      )
    }

    item(key = "format_input") {
      FormatInputCard(
        enteredFormat = state.enteredFormat,
        normalizedFormat = normalizedFormat,
        isUnsupportedFormat = isUnsupportedFormat,
        showRequiredError = state.formatRequiredError,
        onFormatChange = onFormatChange,
      )
    }

    when {
      state.isScanning -> {
        item(key = "scanning") {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator()
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = stringResource(R.string.other_scanning_folder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      state.scanError != null -> {
        item(key = "scan_error") {
          OtherFolderStatusCard(
            title = stringResource(R.string.other_error_scanning),
            subtitle = state.scanError,
            actionLabel = stringResource(R.string.action_retry),
            onAction = onRescanFolder,
          )
        }
      }

      state.files.isEmpty() -> {
        item(key = "empty_files") {
          OtherFolderStatusCard(
            title = stringResource(R.string.other_empty_files),
            subtitle = stringResource(R.string.other_empty_files_subtitle),
            actionLabel = stringResource(R.string.other_action_select_folder),
            onAction = onSelectFolder,
          )
        }
      }

      else -> {
        items(items = state.files, key = { it.uri.toString() }) { file ->
          VirtualMediaFileRow(
            displayName = OtherFolderUtils.virtualDisplayName(file.originalName, normalizedFormat),
            sizeFormatted = OtherFolderUtils.formatFileSize(file.sizeBytes),
            isAudio = isAudioMode,
            hasValidFormat = resolvedMimeType != null,
            onClick = { onFileClick(file) },
          )
        }
      }
    }
  }
}

@Composable
private fun SelectFolderPromptCard(
  onSelectFolder: () -> Unit,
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
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            modifier = Modifier.size(72.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.CreateNewFolder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(34.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          Text(
            text = stringResource(R.string.other_select_folder_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = stringResource(R.string.other_select_folder_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(24.dp))

          Button(
            onClick = onSelectFolder,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.FolderOpen,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.other_action_select_folder))
          }
        }
      }
    }
  }
}

@Composable
private fun SelectedFolderHeaderCard(
  folderName: String,
  onChangeFolder: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(
          text = folderName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = stringResource(R.string.other_session_badge),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      TextButton(onClick = onChangeFolder) {
        Text(text = stringResource(R.string.other_action_change_folder))
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatInputCard(
  enteredFormat: String,
  normalizedFormat: String,
  isUnsupportedFormat: Boolean,
  showRequiredError: Boolean,
  onFormatChange: (String) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = enteredFormat,
        onValueChange = { raw ->
          onFormatChange(OtherFolderUtils.sanitizeFormatInput(raw))
        },
        label = { Text(text = stringResource(R.string.other_format_label)) },
        placeholder = { Text(text = stringResource(R.string.other_format_placeholder)) },
        singleLine = true,
        isError = isUnsupportedFormat || (showRequiredError && normalizedFormat.isEmpty()),
        modifier = Modifier.fillMaxWidth(),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OtherFolderUtils.QUICK_FORMAT_CHIPS.forEach { chipFormat ->
          FilterChip(
            selected = normalizedFormat == chipFormat,
            onClick = { onFormatChange(chipFormat) },
            label = { Text(text = chipFormat) },
          )
        }
      }

      when {
        isUnsupportedFormat -> {
          Text(
            text = stringResource(R.string.other_format_unsupported_error, normalizedFormat),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        showRequiredError && normalizedFormat.isEmpty() -> {
          Text(
            text = stringResource(R.string.other_format_required_error),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        normalizedFormat.isEmpty() -> {
          Text(
            text = stringResource(R.string.other_format_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun VirtualMediaFileRow(
  displayName: String,
  sizeFormatted: String,
  isAudio: Boolean,
  hasValidFormat: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              when {
                !hasValidFormat -> Icons.AutoMirrored.Rounded.InsertDriveFile
                isAudio -> Icons.Rounded.MusicNote
                else -> Icons.Rounded.Movie
              },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = sizeFormatted,
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun OtherFolderStatusCard(
  title: String,
  subtitle: String,
  actionLabel: String,
  onAction: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          modifier = Modifier.size(64.dp),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.FolderOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(30.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = onAction,
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = actionLabel)
        }
      }
    }
  }
}
