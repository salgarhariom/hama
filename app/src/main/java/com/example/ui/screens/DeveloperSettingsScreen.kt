package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.settings.DeveloperSettingsState
import com.example.settings.LauncherIconPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperSettingsScreen(
  state: DeveloperSettingsState,
  logoBitmap: ImageBitmap?,
  logoErrorMessage: String?,
  onBack: () -> Unit,
  onSaveTitle: (String) -> Unit,
  onPickLogo: () -> Unit,
  onClearLogo: () -> Unit,
  onSelectPreset: (LauncherIconPreset) -> Unit,
  onResetDefaults: () -> Unit,
  modifier: Modifier = Modifier,
  onToggleShowHiddenFolders: (Boolean) -> Unit = {},
  showAllFilesAccessOption: Boolean = false,
  hasAllFilesAccess: Boolean = false,
  onRequestAllFilesAccess: () -> Unit = {},
) {
  BackHandler(onBack = onBack)

  val defaultAppName = stringResource(R.string.app_name)
  var draftTitle by remember(state.customAppTitle) { mutableStateOf(state.customAppTitle) }
  var titleSavedNotice by remember(state.customAppTitle) { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.dev_settings_title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "preview") {
        IdentityPreviewCard(
          effectiveTitle = state.resolveAppTitle(defaultAppName),
          preset = state.launcherPreset,
          logoBitmap = logoBitmap,
        )
      }

      item(key = "custom_title") {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.dev_settings_custom_title_section),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
              value = draftTitle,
              onValueChange = {
                draftTitle = it
                titleSavedNotice = false
              },
              label = { Text(text = stringResource(R.string.dev_settings_custom_title_label)) },
              placeholder = {
                Text(text = stringResource(R.string.dev_settings_custom_title_placeholder))
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (titleSavedNotice) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.dev_settings_title_saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              } else {
                Spacer(modifier = Modifier.width(1.dp))
              }

              Button(
                onClick = {
                  onSaveTitle(draftTitle)
                  titleSavedNotice = true
                },
                shape = RoundedCornerShape(12.dp),
              ) {
                Text(text = stringResource(R.string.dev_settings_save_title))
              }
            }
          }
        }
      }

      item(key = "custom_logo") {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.dev_settings_logo_section),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text = stringResource(R.string.dev_settings_logo_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (logoErrorMessage != null) {
              Text(
                text = logoErrorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FilledTonalButton(
                onClick = onPickLogo,
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Image,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.dev_settings_pick_logo))
              }

              if (state.customLogoPath != null) {
                TextButton(onClick = onClearLogo) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(text = stringResource(R.string.dev_settings_remove_logo))
                }
              }
            }
          }
        }
      }

      item(key = "launcher_presets") {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.dev_settings_launcher_section),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text = stringResource(R.string.dev_settings_launcher_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LauncherIconPreset.entries.forEach { preset ->
              LauncherPresetRow(
                preset = preset,
                isSelected = state.launcherPreset == preset,
                onClick = { onSelectPreset(preset) },
              )
            }
          }
        }
      }

      item(key = "hidden_folders") {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.dev_settings_hidden_folders_section),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
              onClick = { onToggleShowHiddenFolders(!state.showHiddenFolders) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                  Text(
                    text = stringResource(R.string.dev_settings_hidden_folders_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = stringResource(R.string.dev_settings_hidden_folders_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Switch(
                  checked = state.showHiddenFolders,
                  onCheckedChange = onToggleShowHiddenFolders,
                  modifier = Modifier.testTag("show_hidden_folders_switch"),
                )
              }
            }

            if (showAllFilesAccessOption && !hasAllFilesAccess) {
              FilledTonalButton(
                onClick = onRequestAllFilesAccess,
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.FolderOpen,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.dev_settings_all_files_access_button))
              }
            } else if (showAllFilesAccessOption && hasAllFilesAccess) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = stringResource(R.string.dev_settings_all_files_granted),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      item(key = "reset") {
        OutlinedButton(
          onClick = {
            draftTitle = ""
            titleSavedNotice = false
            onResetDefaults()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = stringResource(R.string.dev_settings_reset_defaults))
        }
      }
    }
  }
}

@Composable
private fun IdentityPreviewCard(
  effectiveTitle: String,
  preset: LauncherIconPreset,
  logoBitmap: ImageBitmap?,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (logoBitmap != null) {
        Image(
          bitmap = logoBitmap,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
        )
      } else {
        PresetBadgeIcon(preset = preset, sizeDp = 48)
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.dev_settings_preview_label),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = effectiveTitle,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = stringResource(preset.labelRes),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun LauncherPresetRow(
  preset: LauncherIconPreset,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color =
      if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceContainerLow,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PresetBadgeIcon(preset = preset, sizeDp = 40)

      Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(
          text = stringResource(preset.labelRes),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(preset.subtitleRes),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (isSelected) {
        Text(
          text = stringResource(R.string.dev_settings_preset_active),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(end = 4.dp),
        )
      }

      RadioButton(selected = isSelected, onClick = onClick)
    }
  }
}

@Composable
private fun PresetBadgeIcon(
  preset: LauncherIconPreset,
  sizeDp: Int,
) {
  if (preset == LauncherIconPreset.DEFAULT) {
    Box(
      modifier =
        Modifier.size(sizeDp.dp)
          .clip(RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(R.drawable.hama_launcher_background),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Image(
        painter = painterResource(R.drawable.hama_launcher_foreground),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    return
  }

  val containerColor: Color
  val iconTint: Color
  val icon =
    when (preset) {
      LauncherIconPreset.DEFAULT -> {
        containerColor = Color(0xFF3E0A10)
        iconTint = Color(0xFFFF7A18)
        Icons.Rounded.PlayArrow
      }

      LauncherIconPreset.SIMPLE_GALLERY -> {
        containerColor = Color(0xFF193336)
        iconTint = Color(0xFF26A69A)
        Icons.Rounded.PhotoLibrary
      }

      LauncherIconPreset.CINEMA -> {
        containerColor = Color(0xFF1D2945)
        iconTint = Color(0xFFFFD54F)
        Icons.Rounded.Movie
      }
    }

  Box(
    modifier =
      Modifier.size(sizeDp.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size((sizeDp * 0.56f).dp),
    )
  }
}
