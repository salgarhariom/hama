package com.example.ui

import android.content.ComponentName
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.R
import com.example.media.AndroidMediaStoreRepository
import com.example.media.AudioItem
import com.example.media.MediaFolder
import com.example.media.MediaRepository
import com.example.media.MusicFolderPrefsStore
import com.example.media.SharedPrefsMusicFolderPrefsStore
import com.example.media.VideoItem
import com.example.other.DocumentFileFolderScanner
import com.example.other.ExtensionlessFileItem
import com.example.other.OtherFolderScanner
import com.example.other.OtherFolderUtils
import com.example.other.OtherTabSessionState
import com.example.permissions.MediaPermissionHelper
import com.example.permissions.MediaPermissionStatus
import com.example.permissions.findActivity
import com.example.player.AudioPlaybackModeStore
import com.example.player.LiquidGlassSettingsStore
import com.example.player.PlayableItem
import com.example.player.PlaybackService
import com.example.player.SharedPrefsAudioPlaybackModeStore
import com.example.player.SharedPrefsLiquidGlassSettingsStore
import com.example.player.findPlayableStartIndex
import com.example.player.toPlayableItem
import com.example.settings.DeveloperSettingsState
import com.example.settings.DeveloperSettingsStore
import com.example.settings.SharedPrefsDeveloperSettingsStore
import com.example.ui.components.MusicFoldersSheet
import com.example.ui.components.PermissionRequestView
import com.example.ui.navigation.MediaTab
import com.example.ui.screens.DeveloperSettingsScreen
import com.example.ui.screens.MusicListScreen
import com.example.ui.screens.OtherTabScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.VideosGalleryScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private data class ActivePlayback(
  val playlist: List<PlayableItem>,
  val startIndex: Int,
  val fromOtherTab: Boolean = false,
  val reuseExistingSession: Boolean = false,
)

private data class BackgroundAudioSession(
  val playlist: List<PlayableItem>,
  val currentIndex: Int,
  val fromOtherTab: Boolean = false,
  val isPlaying: Boolean = false,
) {
  val currentItem: PlayableItem?
    get() = playlist.getOrNull(currentIndex.coerceIn(0, (playlist.size - 1).coerceAtLeast(0)))
}

@Composable
fun SimpleMediaPlayerApp(
  modifier: Modifier = Modifier,
  permissionStatusOverride: MediaPermissionStatus? = null,
  repositoryOverride: MediaRepository? = null,
  otherFolderScannerOverride: OtherFolderScanner? = null,
  otherFolderPickerOverride: (((Uri) -> Unit) -> Unit)? = null,
  playerFactoryOverride: (() -> Player)? = null,
  developerSettingsStoreOverride: DeveloperSettingsStore? = null,
  logoPickerOverride: (((Uri) -> Unit) -> Unit)? = null,
  musicFolderPrefsStoreOverride: MusicFolderPrefsStore? = null,
  hasAllFilesAccessOverride: Boolean? = null,
  audioPlaybackModeStoreOverride: AudioPlaybackModeStore? = null,
  liquidGlassSettingsStoreOverride: LiquidGlassSettingsStore? = null,
) {
  val context = LocalContext.current
  val isInspectionMode = LocalInspectionMode.current
  val hasActivityResultRegistry = LocalActivityResultRegistryOwner.current != null
  val activity = remember(context) { context.findActivity() }
  val unknownArtistLabel = stringResource(R.string.unknown_artist)
  val unknownFolderLabel = stringResource(R.string.other_unknown_folder)
  val defaultAppName = stringResource(R.string.app_name)
  val logoReadErrorLabel = stringResource(R.string.dev_settings_logo_error)
  val rootMusicFolderLabel = stringResource(R.string.music_folders_root_label)
  val coroutineScope = rememberCoroutineScope()

  val developerSettingsStore =
    remember(context, isInspectionMode, developerSettingsStoreOverride) {
      developerSettingsStoreOverride
        ?: if (!isInspectionMode) SharedPrefsDeveloperSettingsStore(context) else null
    }
  var developerSettingsState by
    remember(developerSettingsStore) {
      mutableStateOf(developerSettingsStore?.loadState() ?: DeveloperSettingsState())
    }
  val customLogoBitmap =
    remember(developerSettingsStore, developerSettingsState.customLogoPath) {
      developerSettingsStore?.loadLogoBitmap(developerSettingsState.customLogoPath)
    }
  var logoErrorMessage by remember { mutableStateOf<String?>(null) }
  var showDeveloperSettings by rememberSaveable { mutableStateOf(false) }
  var showMusicFoldersSheet by rememberSaveable { mutableStateOf(false) }

  var selectedTab by rememberSaveable { mutableStateOf(MediaTab.VIDEOS) }
  var hasRequestedOnce by rememberSaveable { mutableStateOf(false) }
  var activePlayback by remember { mutableStateOf<ActivePlayback?>(null) }
  var backgroundAudioSession by remember { mutableStateOf<BackgroundAudioSession?>(null) }
  var persistentMediaController by remember { mutableStateOf<MediaController?>(null) }
  var persistentTestAudioPlayer by remember { mutableStateOf<Player?>(null) }

  // Strictly temporary in-memory session state for Other tab (never persisted).
  var otherTabState by remember { mutableStateOf(OtherTabSessionState()) }
  var otherScanJob by remember { mutableStateOf<Job?>(null) }
  var isAwaitingFolderPicker by remember { mutableStateOf(false) }

  var systemPermissionStatus by remember {
    mutableStateOf(
      if (isInspectionMode) {
        MediaPermissionStatus(
          hasVideoPermission = false,
          hasAudioPermission = false,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      } else {
        MediaPermissionHelper.checkStatus(context)
      }
    )
  }

  val permissionStatus = permissionStatusOverride ?: systemPermissionStatus

  val repository =
    remember(context, repositoryOverride, unknownArtistLabel) {
      repositoryOverride
        ?: AndroidMediaStoreRepository(
          contentResolver = context.applicationContext.contentResolver,
          unknownArtistLabel = unknownArtistLabel,
          context = context.applicationContext,
        )
    }

  val musicFolderPrefsStore =
    remember(context, isInspectionMode, musicFolderPrefsStoreOverride) {
      musicFolderPrefsStoreOverride
        ?: if (!isInspectionMode) SharedPrefsMusicFolderPrefsStore(context) else null
    }

  val audioPlaybackModeStore =
    remember(context, isInspectionMode, audioPlaybackModeStoreOverride) {
      audioPlaybackModeStoreOverride
        ?: if (!isInspectionMode) SharedPrefsAudioPlaybackModeStore(context) else null
    }

  val liquidGlassSettingsStore =
    remember(context, isInspectionMode, liquidGlassSettingsStoreOverride) {
      liquidGlassSettingsStoreOverride
        ?: if (!isInspectionMode) SharedPrefsLiquidGlassSettingsStore(context) else null
    }

  val otherScanner =
    remember(context, otherFolderScannerOverride, unknownFolderLabel) {
      otherFolderScannerOverride
        ?: DocumentFileFolderScanner(
          context = context.applicationContext,
          fallbackFolderName = unknownFolderLabel,
        )
    }

  var systemAllFilesAccess by remember {
    mutableStateOf(
      if (isInspectionMode) false else MediaPermissionHelper.hasAllFilesAccess(context)
    )
  }
  val hasAllFilesAccess = hasAllFilesAccessOverride ?: systemAllFilesAccess

  val libraryViewModel: MediaLibraryViewModel =
    viewModel(
      factory =
        MediaLibraryViewModel.Factory(
          repository = repository,
          folderPrefsStore = musicFolderPrefsStore,
          rootFolderLabel = rootMusicFolderLabel,
          initialShowHiddenFolders = developerSettingsState.showHiddenFolders,
        )
    )
  val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()

  fun scanOtherFolder(treeUri: Uri) {
    otherScanJob?.cancel()
    otherTabState =
      otherTabState.copy(
        selectedTreeUri = treeUri,
        folderName = unknownFolderLabel,
        files = emptyList(),
        isScanning = true,
        scanError = null,
        formatRequiredError = false,
      )
    otherScanJob =
      coroutineScope.launch {
        try {
          val result = otherScanner.scan(treeUri)
          if (selectedTab == MediaTab.OTHER) {
            otherTabState =
              otherTabState.copy(
                selectedTreeUri = treeUri,
                folderName = result.folderName,
                files = result.files,
                isScanning = false,
                scanError = null,
              )
          }
        } catch (ce: CancellationException) {
          throw ce
        } catch (e: Exception) {
          if (selectedTab == MediaTab.OTHER) {
            otherTabState =
              otherTabState.copy(
                selectedTreeUri = treeUri,
                isScanning = false,
                scanError = e.message ?: "Unable to read selected folder",
              )
          }
        }
      }
  }

  LaunchedEffect(permissionStatus) {
    if (!isInspectionMode) {
      libraryViewModel.syncPermissionsAndPrefetch(permissionStatus)
    }
  }

  LaunchedEffect(developerSettingsState.showHiddenFolders) {
    if (!isInspectionMode) {
      libraryViewModel.setShowHiddenFolders(developerSettingsState.showHiddenFolders)
    }
  }

  LaunchedEffect(selectedTab) {
    if (selectedTab != MediaTab.OTHER &&
      (otherTabState.selectedTreeUri != null ||
        otherTabState.enteredFormat.isNotEmpty() ||
        otherTabState.files.isNotEmpty())
    ) {
      otherScanJob?.cancel()
      otherScanJob = null
      otherTabState = OtherTabSessionState()
    }
  }

  val permissionLauncher =
    if (!isInspectionMode && hasActivityResultRegistry) {
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
      ) { _ ->
        hasRequestedOnce = true
        systemPermissionStatus = MediaPermissionHelper.checkStatus(context)
      }
    } else {
      null
    }

  val folderPickerLauncher =
    if (!isInspectionMode && hasActivityResultRegistry) {
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
      ) { treeUri ->
        isAwaitingFolderPicker = false
        // Privacy guarantee: do NOT call takePersistableUriPermission or save URI.
        if (treeUri != null && selectedTab == MediaTab.OTHER) {
          scanOtherFolder(treeUri)
        }
      }
    } else {
      null
    }

  fun handlePickedLogoUri(uri: Uri) {
    val updated = developerSettingsStore?.saveCustomLogoFromUri(uri)
    if (updated != null) {
      developerSettingsState = updated
      logoErrorMessage = null
    } else {
      logoErrorMessage = logoReadErrorLabel
    }
  }

  val logoPickerLauncher =
    if (!isInspectionMode && hasActivityResultRegistry) {
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
      ) { uri ->
        if (uri != null) {
          handlePickedLogoUri(uri)
        }
      }
    } else {
      null
    }

  val hasBackgroundAudioSession = backgroundAudioSession != null
  if (!isInspectionMode && playerFactoryOverride == null && hasBackgroundAudioSession) {
    DisposableEffect(context) {
      val sessionToken =
        SessionToken(context, ComponentName(context, PlaybackService::class.java))
      val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
      controllerFuture.addListener(
        {
          runCatching { controllerFuture.get() }.getOrNull()?.let { controller ->
            audioPlaybackModeStore?.loadMode()?.applyTo(controller)
            persistentMediaController = controller
          }
        },
        ContextCompat.getMainExecutor(context),
      )
      onDispose {
        persistentMediaController = null
        MediaController.releaseFuture(controllerFuture)
      }
    }
  }

  val activeAudioPlayer: Player? =
    if (hasBackgroundAudioSession) {
      persistentTestAudioPlayer ?: persistentMediaController
    } else {
      null
    }

  if (activeAudioPlayer != null) {
    DisposableEffect(activeAudioPlayer) {
      val listener =
        object : Player.Listener {
          override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val currentSession = backgroundAudioSession ?: return
            val liveIdx = activeAudioPlayer.currentMediaItemIndex
            if (liveIdx in currentSession.playlist.indices && liveIdx != currentSession.currentIndex) {
              backgroundAudioSession = currentSession.copy(currentIndex = liveIdx)
            }
          }

          override fun onIsPlayingChanged(isPlaying: Boolean) {
            val currentSession = backgroundAudioSession ?: return
            if (activeAudioPlayer.playbackState != Player.STATE_IDLE || isPlaying) {
              backgroundAudioSession = currentSession.copy(isPlaying = isPlaying)
            }
          }

          override fun onPlaybackStateChanged(playbackState: Int) {
            val currentSession = backgroundAudioSession ?: return
            if (playbackState == Player.STATE_ENDED) {
              backgroundAudioSession = currentSession.copy(isPlaying = false)
            }
          }
        }
      activeAudioPlayer.addListener(listener)
      onDispose { activeAudioPlayer.removeListener(listener) }
    }
  }

  fun stopBackgroundAudioSession() {
    val player = activeAudioPlayer
    player?.pause()
    player?.stop()
    player?.clearMediaItems()
    backgroundAudioSession = null
    persistentTestAudioPlayer = null
  }

  fun startAudioPlayback(
    playlist: List<PlayableItem>,
    startIndex: Int,
    fromOtherTab: Boolean,
  ) {
    if (playerFactoryOverride != null && persistentTestAudioPlayer == null) {
      persistentTestAudioPlayer = playerFactoryOverride.invoke()
    }
    backgroundAudioSession =
      BackgroundAudioSession(
        playlist = playlist,
        currentIndex = startIndex,
        fromOtherTab = fromOtherTab,
        isPlaying = true,
      )
    activePlayback =
      ActivePlayback(
        playlist = playlist,
        startIndex = startIndex,
        fromOtherTab = fromOtherTab,
        reuseExistingSession = false,
      )
  }

  fun startVideoPlayback(
    playlist: List<PlayableItem>,
    startIndex: Int,
    fromOtherTab: Boolean,
  ) {
    stopBackgroundAudioSession()
    activePlayback =
      ActivePlayback(
        playlist = playlist,
        startIndex = startIndex,
        fromOtherTab = fromOtherTab,
        reuseExistingSession = false,
      )
  }

  if (!isInspectionMode) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
      systemPermissionStatus = MediaPermissionHelper.checkStatus(context)
      val previousAllFilesAccess = systemAllFilesAccess
      val updatedAllFilesAccess = MediaPermissionHelper.hasAllFilesAccess(context)
      systemAllFilesAccess = updatedAllFilesAccess
      if (!previousAllFilesAccess &&
        updatedAllFilesAccess &&
        developerSettingsState.showHiddenFolders
      ) {
        if (uiState.hasLoadedVideos) {
          libraryViewModel.refreshVideos()
        }
        if (uiState.hasLoadedMusic) {
          libraryViewModel.refreshMusic()
        }
      }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
      if (!isAwaitingFolderPicker) {
        otherScanJob?.cancel()
        otherScanJob = null
        otherTabState = OtherTabSessionState()
        val currentPlayback = activePlayback
        val isCurrentAudio =
          currentPlayback?.let { pb ->
            pb.playlist.getOrNull(pb.startIndex)?.isAudio == true
          } == true
        if (currentPlayback?.fromOtherTab == true && !isCurrentAudio) {
          activePlayback = null
        }
      }
    }
  }

  val requestMediaPermissions: () -> Unit = {
    permissionLauncher?.launch(MediaPermissionHelper.requiredPermissions())
  }

  val isPermanentlyDenied =
    MediaPermissionHelper.isPermanentlyDenied(
      activity = activity,
      hasRequestedOnce = hasRequestedOnce,
      status = permissionStatus,
    )

  val playback = activePlayback
  if (playback != null) {
    val isAudioSession = playback.playlist.getOrNull(playback.startIndex)?.isAudio == true
    key(playback) {
      val screenPlayerOverride =
        if (isAudioSession) {
          activeAudioPlayer
        } else {
          remember(playback, playerFactoryOverride) { playerFactoryOverride?.invoke() }
        }
      PlayerScreen(
        playlist = playback.playlist,
        startIndex = playback.startIndex,
        onBack = { activePlayback = null },
        playerOverride = screenPlayerOverride,
        reuseExistingPlayback = playback.reuseExistingSession,
        connectToPlaybackService = !isAudioSession,
        audioPlaybackModeStoreOverride = audioPlaybackModeStore,
        liquidGlassSettingsStoreOverride = liquidGlassSettingsStore,
        modifier = modifier,
      )
    }
  } else if (showDeveloperSettings) {
    DeveloperSettingsScreen(
      state = developerSettingsState,
      logoBitmap = customLogoBitmap,
      logoErrorMessage = logoErrorMessage,
      onBack = {
        logoErrorMessage = null
        showDeveloperSettings = false
      },
      onSaveTitle = { newTitle ->
        developerSettingsState =
          developerSettingsStore?.saveCustomTitle(newTitle)
            ?: developerSettingsState.copy(customAppTitle = newTitle.trim())
      },
      onPickLogo = {
        logoErrorMessage = null
        if (logoPickerOverride != null) {
          logoPickerOverride { uri -> handlePickedLogoUri(uri) }
        } else {
          logoPickerLauncher?.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        }
      },
      onClearLogo = {
        logoErrorMessage = null
        developerSettingsState =
          developerSettingsStore?.clearCustomLogo()
            ?: developerSettingsState.copy(customLogoPath = null)
      },
      onSelectPreset = { preset ->
        developerSettingsState =
          developerSettingsStore?.selectLauncherPreset(preset)
            ?: developerSettingsState.copy(launcherPreset = preset)
      },
      onToggleShowHiddenFolders = { enabled ->
        developerSettingsState =
          developerSettingsStore?.setShowHiddenFolders(enabled)
            ?: developerSettingsState.copy(showHiddenFolders = enabled)
      },
      showAllFilesAccessOption = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
      hasAllFilesAccess = hasAllFilesAccess,
      onRequestAllFilesAccess = {
        if (!isInspectionMode) {
          MediaPermissionHelper.openAllFilesAccessSettings(context)
        }
      },
      onResetDefaults = {
        logoErrorMessage = null
        developerSettingsState =
          developerSettingsStore?.resetToDefaults() ?: DeveloperSettingsState()
      },
      modifier = modifier,
    )
  } else {
    SimpleMediaPlayerContent(
      selectedTab = selectedTab,
      onSelectTab = { newTab ->
        if (selectedTab == MediaTab.OTHER && newTab != MediaTab.OTHER) {
          otherScanJob?.cancel()
          otherScanJob = null
          otherTabState = OtherTabSessionState()
        }
        selectedTab = newTab
      },
      permissionStatus = permissionStatus,
      uiState = uiState,
      otherTabState = otherTabState,
      isPermanentlyDenied = isPermanentlyDenied,
      appTitle = developerSettingsState.resolveAppTitle(defaultAppName),
      appLogoBitmap = customLogoBitmap,
      onOpenDeveloperSettings = { showDeveloperSettings = true },
      onRequestPermissions = requestMediaPermissions,
      onOpenSettings = {
        if (!isInspectionMode) {
          MediaPermissionHelper.openAppSettings(context)
        }
      },
      onRefreshVideos = { libraryViewModel.refreshVideos() },
      onRefreshMusic = { libraryViewModel.refreshMusic() },
      onRefreshOther = {
        val currentTreeUri = otherTabState.selectedTreeUri
        if (currentTreeUri != null) {
          scanOtherFolder(currentTreeUri)
        }
      },
      onSelectOtherFolder = {
        if (otherFolderPickerOverride != null) {
          otherFolderPickerOverride { treeUri ->
            if (selectedTab == MediaTab.OTHER) {
              scanOtherFolder(treeUri)
            }
          }
        } else {
          isAwaitingFolderPicker = true
          folderPickerLauncher?.launch(null)
        }
      },
      onOtherFormatChange = { newFormat ->
        otherTabState =
          otherTabState.copy(
            enteredFormat = newFormat,
            formatRequiredError = false,
          )
      },
      onOtherFileClick = { clickedFile ->
        val playlist =
          OtherFolderUtils.buildVirtualPlaylist(
            files = otherTabState.files,
            format = otherTabState.enteredFormat,
          )
        if (playlist == null) {
          otherTabState = otherTabState.copy(formatRequiredError = true)
        } else if (playlist.isNotEmpty()) {
          val fallbackIdx = otherTabState.files.indexOfFirst { it === clickedFile }.coerceAtLeast(0)
          val startIndex =
            findPlayableStartIndex(
              playlist = playlist,
              targetUri = clickedFile.uri,
              fallbackIndex = fallbackIdx,
            )
          if (playlist.firstOrNull()?.isAudio == true) {
            startAudioPlayback(
              playlist = playlist,
              startIndex = startIndex,
              fromOtherTab = true,
            )
          } else {
            startVideoPlayback(
              playlist = playlist,
              startIndex = startIndex,
              fromOtherTab = true,
            )
          }
        }
      },
      onVideoClick = { video ->
        val folderVideos =
          if (uiState.selectedVideoFolder != null) {
            uiState.videosInSelectedFolder
          } else {
            uiState.videos
          }
        val playlist = folderVideos.map { it.toPlayableItem() }
        if (playlist.isNotEmpty()) {
          val fallbackIdx = folderVideos.indexOfFirst { it.id == video.id }.coerceAtLeast(0)
          val startIndex =
            findPlayableStartIndex(
              playlist = playlist,
              targetUri = video.contentUri,
              fallbackIndex = fallbackIdx,
            )
          startVideoPlayback(
            playlist = playlist,
            startIndex = startIndex,
            fromOtherTab = false,
          )
        }
      },
      onTrackClick = { track ->
        val folderTracks =
          if (uiState.selectedMusicFolder != null) {
            uiState.tracksInSelectedMusicFolder
          } else {
            uiState.music
          }
        val playlist = folderTracks.map { it.toPlayableItem() }
        if (playlist.isNotEmpty()) {
          val fallbackIdx = folderTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
          val startIndex =
            findPlayableStartIndex(
              playlist = playlist,
              targetUri = track.contentUri,
              fallbackIndex = fallbackIdx,
            )
          startAudioPlayback(
            playlist = playlist,
            startIndex = startIndex,
            fromOtherTab = false,
          )
        }
      },
      miniPlayerTitle = backgroundAudioSession?.currentItem?.displayName,
      miniPlayerIsPlaying = backgroundAudioSession?.isPlaying == true,
      miniPlayerCanSkipNext = (backgroundAudioSession?.playlist?.size ?: 0) > 1,
      onMiniPlayerClick = {
        val session = backgroundAudioSession
        if (session != null) {
          activePlayback =
            ActivePlayback(
              playlist = session.playlist,
              startIndex = session.currentIndex.coerceIn(0, (session.playlist.size - 1).coerceAtLeast(0)),
              fromOtherTab = session.fromOtherTab,
              reuseExistingSession = true,
            )
        }
      },
      onMiniPlayerPlayPause = {
        val session = backgroundAudioSession
        val player = activeAudioPlayer
        if (session != null && player != null) {
          if (player.isPlaying) {
            player.pause()
            backgroundAudioSession = session.copy(isPlaying = false)
          } else {
            player.play()
            backgroundAudioSession = session.copy(isPlaying = true)
          }
        }
      },
      onMiniPlayerNext = {
        val session = backgroundAudioSession
        val player = activeAudioPlayer
        if (session != null && player != null && session.playlist.size > 1) {
          if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
          } else {
            val target = (session.currentIndex + 1) % session.playlist.size
            player.seekTo(target, 0L)
          }
          val resolvedIndex =
            player.currentMediaItemIndex.takeIf { it in session.playlist.indices }
              ?: ((session.currentIndex + 1) % session.playlist.size)
          backgroundAudioSession = session.copy(currentIndex = resolvedIndex)
        }
      },
      onMiniPlayerClose = { stopBackgroundAudioSession() },
      onOpenVideoFolder = { folder -> libraryViewModel.openVideoFolder(folder.id) },
      onCloseVideoFolder = { libraryViewModel.closeVideoFolder() },
      onOpenMusicFolder = { folder -> libraryViewModel.openMusicFolder(folder.id) },
      onCloseMusicFolder = { libraryViewModel.closeMusicFolder() },
      onOpenMusicFolders = { showMusicFoldersSheet = true },
      onClearMusicFolderFilter = { libraryViewModel.clearMusicFolderSelection() },
      modifier = modifier,
    )

    if (showMusicFoldersSheet) {
      MusicFoldersSheet(
        folders = uiState.musicFolders,
        selectedFolders = uiState.selectedMusicFolders,
        showRecordingFolders = uiState.showRecordingFolders,
        onToggleFolder = { libraryViewModel.toggleMusicFolder(it) },
        onSelectAllVisible = { libraryViewModel.selectAllVisibleMusicFolders() },
        onClearSelection = { libraryViewModel.clearMusicFolderSelection() },
        onShowRecordingFoldersChange = { libraryViewModel.setShowRecordingFolders(it) },
        onDismiss = { showMusicFoldersSheet = false },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleMediaPlayerContent(
  selectedTab: MediaTab,
  onSelectTab: (MediaTab) -> Unit,
  permissionStatus: MediaPermissionStatus,
  uiState: MediaLibraryUiState,
  otherTabState: OtherTabSessionState,
  isPermanentlyDenied: Boolean,
  onRequestPermissions: () -> Unit,
  onOpenSettings: () -> Unit,
  onRefreshVideos: () -> Unit,
  onRefreshMusic: () -> Unit,
  onRefreshOther: () -> Unit,
  onSelectOtherFolder: () -> Unit,
  onOtherFormatChange: (String) -> Unit,
  onOtherFileClick: (ExtensionlessFileItem) -> Unit,
  onVideoClick: (VideoItem) -> Unit,
  onTrackClick: (AudioItem) -> Unit,
  modifier: Modifier = Modifier,
  appTitle: String? = null,
  appLogoBitmap: ImageBitmap? = null,
  onOpenDeveloperSettings: () -> Unit = {},
  onOpenVideoFolder: (MediaFolder) -> Unit = {},
  onCloseVideoFolder: () -> Unit = {},
  onOpenMusicFolder: (MediaFolder) -> Unit = {},
  onCloseMusicFolder: () -> Unit = {},
  onOpenMusicFolders: () -> Unit = {},
  onClearMusicFolderFilter: () -> Unit = {},
  miniPlayerTitle: String? = null,
  miniPlayerIsPlaying: Boolean = false,
  miniPlayerCanSkipNext: Boolean = false,
  onMiniPlayerClick: () -> Unit = {},
  onMiniPlayerPlayPause: () -> Unit = {},
  onMiniPlayerNext: () -> Unit = {},
  onMiniPlayerClose: () -> Unit = {},
) {
  val selectedVideoFolder = uiState.selectedVideoFolder
  val selectedMusicFolder = uiState.selectedMusicFolder
  val activeVideoFolder =
    if (selectedTab == MediaTab.VIDEOS && permissionStatus.hasVideoPermission) {
      selectedVideoFolder
    } else {
      null
    }
  val activeMusicFolder =
    if (selectedTab == MediaTab.MUSIC && permissionStatus.hasAudioPermission) {
      selectedMusicFolder
    } else {
      null
    }
  val activeFolder = activeVideoFolder ?: activeMusicFolder
  val onCloseActiveFolder: () -> Unit = {
    if (activeVideoFolder != null) {
      onCloseVideoFolder()
    } else if (activeMusicFolder != null) {
      onCloseMusicFolder()
    }
  }

  BackHandler(enabled = activeFolder != null) {
    onCloseActiveFolder()
  }

  val canRefreshCurrentTab =
    when (selectedTab) {
      MediaTab.VIDEOS -> permissionStatus.hasVideoPermission
      MediaTab.MUSIC -> permissionStatus.hasAudioPermission
      MediaTab.OTHER -> otherTabState.selectedTreeUri != null
    }
  val resolvedTitle = appTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_name)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      CenterAlignedTopAppBar(
        navigationIcon = {
          if (activeFolder != null) {
            IconButton(onClick = onCloseActiveFolder) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
              )
            }
          }
        },
        title = {
          if (activeFolder != null) {
            Text(
              text = activeFolder.name,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (appLogoBitmap != null) {
                Image(
                  bitmap = appLogoBitmap,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
                )
              }
              Text(
                text = resolvedTitle,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          if (selectedTab == MediaTab.MUSIC && permissionStatus.hasAudioPermission) {
            IconButton(onClick = onOpenMusicFolders) {
              Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = stringResource(R.string.music_action_folders),
                tint =
                  if (uiState.selectedMusicFolders.isNotEmpty()) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    LocalContentColor.current
                  },
              )
            }
          }
          if (canRefreshCurrentTab) {
            IconButton(
              onClick = {
                when (selectedTab) {
                  MediaTab.VIDEOS -> onRefreshVideos()
                  MediaTab.MUSIC -> onRefreshMusic()
                  MediaTab.OTHER -> onRefreshOther()
                }
              }
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.action_refresh),
              )
            }
          }
          IconButton(onClick = onOpenDeveloperSettings) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = stringResource(R.string.action_developer_settings),
            )
          }
        },
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
      )
    },
    bottomBar = {
      Column(modifier = Modifier.fillMaxWidth()) {
        if (!miniPlayerTitle.isNullOrBlank()) {
          AudioMiniPlayerBar(
            title = miniPlayerTitle,
            isPlaying = miniPlayerIsPlaying,
            canSkipNext = miniPlayerCanSkipNext,
            onClick = onMiniPlayerClick,
            onPlayPauseClick = onMiniPlayerPlayPause,
            onNextClick = onMiniPlayerNext,
            onCloseClick = onMiniPlayerClose,
          )
        }
        NavigationBar(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 0.dp,
        ) {
          MediaTab.entries.forEach { tab ->
            val isSelected = selectedTab == tab
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
              selected = isSelected,
              onClick = { onSelectTab(tab) },
              icon = {
                Icon(
                  imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = null,
                )
              },
              label = {
                Text(
                  text = label,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  selectedTextColor = MaterialTheme.colorScheme.onSurface,
                  indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Crossfade(
      targetState = selectedTab,
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      label = "MediaTabCrossfade",
    ) { tab ->
      if (tab != MediaTab.OTHER && !permissionStatus.isGrantedFor(tab)) {
        PermissionRequestView(
          currentTab = tab,
          permissionStatus = permissionStatus,
          isPermanentlyDenied = isPermanentlyDenied,
          onRequestPermissions = onRequestPermissions,
          onOpenSettings = onOpenSettings,
        )
      } else {
        when (tab) {
          MediaTab.VIDEOS ->
            VideosGalleryScreen(
              videos = uiState.videos,
              videoFolders = uiState.videoFolders,
              selectedFolder = selectedVideoFolder,
              isLoading = uiState.isLoadingVideos,
              isRefreshing = uiState.isRefreshingVideos,
              errorMessage = uiState.videosError,
              isPartialVideoAccess = permissionStatus.isPartialVideoOnly,
              onRefresh = onRefreshVideos,
              onManageSelectedMedia = onRequestPermissions,
              onFolderClick = onOpenVideoFolder,
              onVideoClick = onVideoClick,
            )

          MediaTab.MUSIC ->
            MusicListScreen(
              tracks = uiState.music,
              audioFolders = uiState.audioFolders,
              selectedFolder = selectedMusicFolder,
              isLoading = uiState.isLoadingMusic,
              isRefreshing = uiState.isRefreshingMusic,
              errorMessage = uiState.musicError,
              selectedFoldersCount = uiState.selectedMusicFolders.size,
              hasAnyAudioOnDevice = uiState.allMusic.isNotEmpty(),
              onRefresh = onRefreshMusic,
              onFolderClick = onOpenMusicFolder,
              onTrackClick = onTrackClick,
              onOpenFolderFilter = onOpenMusicFolders,
              onClearFolderFilter = onClearMusicFolderFilter,
            )

          MediaTab.OTHER ->
            OtherTabScreen(
              state = otherTabState,
              onSelectFolder = onSelectOtherFolder,
              onRescanFolder = onRefreshOther,
              onFormatChange = onOtherFormatChange,
              onFileClick = onOtherFileClick,
            )
        }
      }
    }
  }
}

@Composable
private fun AudioMiniPlayerBar(
  title: String,
  isPlaying: Boolean,
  canSkipNext: Boolean,
  onClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onNextClick: () -> Unit,
  onCloseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("audio_mini_player")
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    color = Color(0xFF10141E).copy(alpha = 0.78f),
    border =
      BorderStroke(
        1.dp,
        Brush.linearGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.42f),
              Color.White.copy(alpha = 0.08f),
              Color.White.copy(alpha = 0.24f),
            )
        ),
      ),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(Color.White.copy(alpha = 0.10f))
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color(0xFF67E8F9),
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            stringResource(
              if (isPlaying) R.string.mini_player_playing else R.string.mini_player_paused
            ),
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.72f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Surface(
        onClick = onPlayPauseClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
        modifier = Modifier.size(36.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription =
              stringResource(
                if (isPlaying) R.string.player_action_pause else R.string.player_action_play
              ),
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      IconButton(
        onClick = onNextClick,
        enabled = canSkipNext,
        modifier = Modifier.size(36.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.SkipNext,
          contentDescription = stringResource(R.string.player_action_next),
          tint = if (canSkipNext) Color.White else Color.White.copy(alpha = 0.36f),
          modifier = Modifier.size(20.dp),
        )
      }
      IconButton(
        onClick = onCloseClick,
        modifier = Modifier.size(36.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.mini_player_close),
          tint = Color.White.copy(alpha = 0.78f),
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
