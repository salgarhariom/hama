package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.media.AudioItem
import com.example.media.HiddenFolderUtils
import com.example.media.MediaFolder
import com.example.media.MediaRepository
import com.example.media.MusicFolderPrefsStore
import com.example.media.MusicFolderSummary
import com.example.media.MusicFolderUtils
import com.example.media.VideoFolderUtils
import com.example.media.VideoItem
import com.example.permissions.MediaPermissionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MediaLibraryUiState(
  val rawVideos: List<VideoItem> = emptyList(),
  val videos: List<VideoItem> = emptyList(),
  val videoFolders: List<MediaFolder> = emptyList(),
  val selectedVideoFolderId: String? = null,
  val isLoadingVideos: Boolean = false,
  val isRefreshingVideos: Boolean = false,
  val hasLoadedVideos: Boolean = false,
  val videosError: String? = null,
  val allMusic: List<AudioItem> = emptyList(),
  val music: List<AudioItem> = emptyList(),
  val audioFolders: List<MediaFolder> = emptyList(),
  val selectedMusicFolderId: String? = null,
  val isLoadingMusic: Boolean = false,
  val isRefreshingMusic: Boolean = false,
  val hasLoadedMusic: Boolean = false,
  val musicError: String? = null,
  val selectedMusicFolders: Set<String> = emptySet(),
  val showRecordingFolders: Boolean = false,
  val showHiddenFolders: Boolean = false,
  val musicFolders: List<MusicFolderSummary> = emptyList(),
) {
  val selectedVideoFolder: MediaFolder?
    get() = selectedVideoFolderId?.let { folderId -> videoFolders.firstOrNull { it.id == folderId } }

  val videosInSelectedFolder: List<VideoItem>
    get() = VideoFolderUtils.videosInFolder(videos, selectedVideoFolderId)

  val selectedMusicFolder: MediaFolder?
    get() = selectedMusicFolderId?.let { folderId -> audioFolders.firstOrNull { it.id == folderId } }

  val tracksInSelectedMusicFolder: List<AudioItem>
    get() = MusicFolderUtils.tracksInFolder(music, selectedMusicFolderId)
}

class MediaLibraryViewModel(
  private val repository: MediaRepository,
  private val folderPrefsStore: MusicFolderPrefsStore? = null,
  private val rootFolderLabel: String = "Device Storage",
  initialShowHiddenFolders: Boolean = false,
) : ViewModel() {

  private val _uiState =
    MutableStateFlow(
      MediaLibraryUiState(
        selectedMusicFolders = folderPrefsStore?.loadSelectedFolders().orEmpty(),
        showRecordingFolders = folderPrefsStore?.loadShowRecordingFolders() ?: false,
        showHiddenFolders = initialShowHiddenFolders,
      )
    )
  val uiState: StateFlow<MediaLibraryUiState> = _uiState.asStateFlow()

  private var videoLoadJob: Job? = null
  private var musicLoadJob: Job? = null

  fun syncPermissionsAndPrefetch(status: MediaPermissionStatus) {
    if (status.hasVideoPermission) {
      val state = _uiState.value
      if (!state.hasLoadedVideos && !state.isLoadingVideos) {
        loadVideos(isRefresh = false)
      }
    } else if (_uiState.value.hasLoadedVideos ||
      _uiState.value.videos.isNotEmpty() ||
      _uiState.value.rawVideos.isNotEmpty()
    ) {
      videoLoadJob?.cancel()
      _uiState.update {
        it.copy(
          rawVideos = emptyList(),
          videos = emptyList(),
          videoFolders = emptyList(),
          selectedVideoFolderId = null,
          hasLoadedVideos = false,
          isLoadingVideos = false,
          isRefreshingVideos = false,
          videosError = null,
        )
      }
    }

    if (status.hasAudioPermission) {
      val state = _uiState.value
      if (!state.hasLoadedMusic && !state.isLoadingMusic) {
        loadMusic(isRefresh = false)
      }
    } else if (_uiState.value.hasLoadedMusic ||
      _uiState.value.music.isNotEmpty() ||
      _uiState.value.allMusic.isNotEmpty()
    ) {
      musicLoadJob?.cancel()
      _uiState.update {
        it.copy(
          allMusic = emptyList(),
          music = emptyList(),
          audioFolders = emptyList(),
          selectedMusicFolderId = null,
          musicFolders = emptyList(),
          hasLoadedMusic = false,
          isLoadingMusic = false,
          isRefreshingMusic = false,
          musicError = null,
        )
      }
    }
  }

  fun setShowHiddenFolders(
    show: Boolean,
    refreshLoaded: Boolean = true,
  ) {
    val current = _uiState.value
    if (current.showHiddenFolders == show) return

    _uiState.update { state ->
      val updatedVideosState =
        recomputeVideoViews(
          state = state.copy(showHiddenFolders = show),
          rawVideos = state.rawVideos,
          showHiddenFolders = show,
        )
      recomputeMusicViews(
        state = updatedVideosState,
        allMusic = state.allMusic,
        showHiddenFolders = show,
      )
    }

    if (refreshLoaded) {
      val afterState = _uiState.value
      if (afterState.hasLoadedVideos) {
        loadVideos(isRefresh = true)
      }
      if (afterState.hasLoadedMusic) {
        loadMusic(isRefresh = true)
      }
    }
  }

  fun refreshVideos() {
    if (_uiState.value.isLoadingVideos || _uiState.value.isRefreshingVideos) return
    loadVideos(isRefresh = true)
  }

  fun openVideoFolder(folderId: String) {
    _uiState.update { state ->
      if (state.videoFolders.any { it.id == folderId }) {
        state.copy(selectedVideoFolderId = folderId)
      } else {
        state
      }
    }
  }

  fun closeVideoFolder() {
    _uiState.update { it.copy(selectedVideoFolderId = null) }
  }

  fun refreshMusic() {
    if (_uiState.value.isLoadingMusic || _uiState.value.isRefreshingMusic) return
    loadMusic(isRefresh = true)
  }

  fun openMusicFolder(folderId: String) {
    _uiState.update { state ->
      if (state.audioFolders.any { it.id == folderId }) {
        state.copy(selectedMusicFolderId = folderId)
      } else {
        state
      }
    }
  }

  fun closeMusicFolder() {
    _uiState.update { it.copy(selectedMusicFolderId = null) }
  }

  fun toggleMusicFolder(folderPath: String) {
    val normalized = MusicFolderUtils.normalizeFolderPath(folderPath)
    _uiState.update { state ->
      val updatedSelected =
        if (normalized in state.selectedMusicFolders) {
          state.selectedMusicFolders - normalized
        } else {
          state.selectedMusicFolders + normalized
        }
      folderPrefsStore?.saveSelectedFolders(updatedSelected)
      recomputeMusicViews(
        state = state,
        selectedFolders = updatedSelected,
      )
    }
  }

  fun selectAllVisibleMusicFolders() {
    _uiState.update { state ->
      val visiblePaths = state.musicFolders.map { it.folderPath }.toSet()
      val updatedSelected = visiblePaths
      folderPrefsStore?.saveSelectedFolders(updatedSelected)
      recomputeMusicViews(
        state = state,
        selectedFolders = updatedSelected,
      )
    }
  }

  fun clearMusicFolderSelection() {
    _uiState.update { state ->
      val updatedSelected = emptySet<String>()
      folderPrefsStore?.saveSelectedFolders(updatedSelected)
      recomputeMusicViews(
        state = state,
        selectedFolders = updatedSelected,
      )
    }
  }

  fun setShowRecordingFolders(show: Boolean) {
    folderPrefsStore?.saveShowRecordingFolders(show)
    _uiState.update { state ->
      recomputeMusicViews(
        state = state,
        showRecordingFolders = show,
      )
    }
  }

  private fun recomputeVideoViews(
    state: MediaLibraryUiState,
    rawVideos: List<VideoItem> = state.rawVideos,
    showHiddenFolders: Boolean = state.showHiddenFolders,
  ): MediaLibraryUiState {
    val visibleVideos =
      HiddenFolderUtils.filterVisibleVideos(
        videos = rawVideos,
        showHiddenFolders = showHiddenFolders,
      )
    val folders =
      VideoFolderUtils.groupVideoFolders(
        videos = visibleVideos,
        rootLabel = rootFolderLabel,
      )
    val retainedFolderId =
      state.selectedVideoFolderId?.takeIf { folderId -> folders.any { it.id == folderId } }
    return state.copy(
      rawVideos = rawVideos,
      videos = visibleVideos,
      videoFolders = folders,
      selectedVideoFolderId = retainedFolderId,
      showHiddenFolders = showHiddenFolders,
    )
  }

  private fun recomputeMusicViews(
    state: MediaLibraryUiState,
    allMusic: List<AudioItem> = state.allMusic,
    selectedFolders: Set<String> = state.selectedMusicFolders,
    showRecordingFolders: Boolean = state.showRecordingFolders,
    showHiddenFolders: Boolean = state.showHiddenFolders,
  ): MediaLibraryUiState {
    val visibleAudio =
      HiddenFolderUtils.filterVisibleAudio(
        tracks = allMusic,
        showHiddenFolders = showHiddenFolders,
      )
    val filteredMusic =
      MusicFolderUtils.filterMusicTracks(
        tracks = visibleAudio,
        selectedFolders = selectedFolders,
      )
    val groupedAudioFolders =
      MusicFolderUtils.groupAudioFolders(
        tracks = filteredMusic,
        rootLabel = rootFolderLabel,
      )
    val retainedMusicFolderId =
      state.selectedMusicFolderId?.takeIf { folderId -> groupedAudioFolders.any { it.id == folderId } }
    val folderSummaries =
      MusicFolderUtils.summarizeFolders(
        tracks = visibleAudio,
        includeRecordingFolders = showRecordingFolders,
        rootLabel = rootFolderLabel,
      )
    return state.copy(
      allMusic = allMusic,
      music = filteredMusic,
      audioFolders = groupedAudioFolders,
      selectedMusicFolderId = retainedMusicFolderId,
      selectedMusicFolders = selectedFolders,
      showRecordingFolders = showRecordingFolders,
      showHiddenFolders = showHiddenFolders,
      musicFolders = folderSummaries,
    )
  }

  private fun loadVideos(isRefresh: Boolean) {
    videoLoadJob?.cancel()
    val includeHidden = _uiState.value.showHiddenFolders
    videoLoadJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            isLoadingVideos = !isRefresh && !it.hasLoadedVideos,
            isRefreshingVideos = isRefresh,
            videosError = null,
          )
        }
        try {
          val loadedVideos = repository.queryVideos(includeHiddenFolders = includeHidden)
          _uiState.update { state ->
            recomputeVideoViews(
              state =
                state.copy(
                  isLoadingVideos = false,
                  isRefreshingVideos = false,
                  hasLoadedVideos = true,
                  videosError = null,
                ),
              rawVideos = loadedVideos,
            )
          }
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              isLoadingVideos = false,
              isRefreshingVideos = false,
              hasLoadedVideos = true,
              videosError = e.message ?: "Unable to read videos",
            )
          }
        }
      }
  }

  private fun loadMusic(isRefresh: Boolean) {
    musicLoadJob?.cancel()
    val includeHidden = _uiState.value.showHiddenFolders
    musicLoadJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            isLoadingMusic = !isRefresh && !it.hasLoadedMusic,
            isRefreshingMusic = isRefresh,
            musicError = null,
          )
        }
        try {
          val loadedMusic = repository.queryMusic(includeHiddenFolders = includeHidden)
          _uiState.update { state ->
            recomputeMusicViews(
              state =
                state.copy(
                  isLoadingMusic = false,
                  isRefreshingMusic = false,
                  hasLoadedMusic = true,
                  musicError = null,
                ),
              allMusic = loadedMusic,
            )
          }
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              isLoadingMusic = false,
              isRefreshingMusic = false,
              hasLoadedMusic = true,
              musicError = e.message ?: "Unable to read audio files",
            )
          }
        }
      }
  }

  class Factory(
    private val repository: MediaRepository,
    private val folderPrefsStore: MusicFolderPrefsStore? = null,
    private val rootFolderLabel: String = "Device Storage",
    private val initialShowHiddenFolders: Boolean = false,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      require(modelClass.isAssignableFrom(MediaLibraryViewModel::class.java)) {
        "Unknown ViewModel class: ${modelClass.name}"
      }
      return MediaLibraryViewModel(
        repository = repository,
        folderPrefsStore = folderPrefsStore,
        rootFolderLabel = rootFolderLabel,
        initialShowHiddenFolders = initialShowHiddenFolders,
      ) as T
    }
  }
}
