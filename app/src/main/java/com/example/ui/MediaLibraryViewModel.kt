package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.media.AudioItem
import com.example.media.MediaRepository
import com.example.media.MusicFolderPrefsStore
import com.example.media.MusicFolderSummary
import com.example.media.MusicFolderUtils
import com.example.media.VideoItem
import com.example.permissions.MediaPermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MediaLibraryUiState(
  val videos: List<VideoItem> = emptyList(),
  val isLoadingVideos: Boolean = false,
  val isRefreshingVideos: Boolean = false,
  val hasLoadedVideos: Boolean = false,
  val videosError: String? = null,
  val allMusic: List<AudioItem> = emptyList(),
  val music: List<AudioItem> = emptyList(),
  val isLoadingMusic: Boolean = false,
  val isRefreshingMusic: Boolean = false,
  val hasLoadedMusic: Boolean = false,
  val musicError: String? = null,
  val selectedMusicFolders: Set<String> = emptySet(),
  val showRecordingFolders: Boolean = false,
  val musicFolders: List<MusicFolderSummary> = emptyList(),
)

class MediaLibraryViewModel(
  private val repository: MediaRepository,
  private val folderPrefsStore: MusicFolderPrefsStore? = null,
  private val rootFolderLabel: String = "Device Storage",
) : ViewModel() {

  private val _uiState =
    MutableStateFlow(
      MediaLibraryUiState(
        selectedMusicFolders = folderPrefsStore?.loadSelectedFolders().orEmpty(),
        showRecordingFolders = folderPrefsStore?.loadShowRecordingFolders() ?: false,
      )
    )
  val uiState: StateFlow<MediaLibraryUiState> = _uiState.asStateFlow()

  fun syncPermissionsAndPrefetch(status: MediaPermissionStatus) {
    if (status.hasVideoPermission) {
      val state = _uiState.value
      if (!state.hasLoadedVideos && !state.isLoadingVideos) {
        loadVideos(isRefresh = false)
      }
    } else if (_uiState.value.hasLoadedVideos || _uiState.value.videos.isNotEmpty()) {
      _uiState.update {
        it.copy(
          videos = emptyList(),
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
      _uiState.update {
        it.copy(
          allMusic = emptyList(),
          music = emptyList(),
          musicFolders = emptyList(),
          hasLoadedMusic = false,
          isLoadingMusic = false,
          isRefreshingMusic = false,
          musicError = null,
        )
      }
    }
  }

  fun refreshVideos() {
    if (_uiState.value.isLoadingVideos || _uiState.value.isRefreshingVideos) return
    loadVideos(isRefresh = true)
  }

  fun refreshMusic() {
    if (_uiState.value.isLoadingMusic || _uiState.value.isRefreshingMusic) return
    loadMusic(isRefresh = true)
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

  private fun recomputeMusicViews(
    state: MediaLibraryUiState,
    allMusic: List<AudioItem> = state.allMusic,
    selectedFolders: Set<String> = state.selectedMusicFolders,
    showRecordingFolders: Boolean = state.showRecordingFolders,
  ): MediaLibraryUiState {
    val filteredMusic =
      MusicFolderUtils.filterMusicTracks(
        tracks = allMusic,
        selectedFolders = selectedFolders,
      )
    val folderSummaries =
      MusicFolderUtils.summarizeFolders(
        tracks = allMusic,
        includeRecordingFolders = showRecordingFolders,
        rootLabel = rootFolderLabel,
      )
    return state.copy(
      allMusic = allMusic,
      music = filteredMusic,
      selectedMusicFolders = selectedFolders,
      showRecordingFolders = showRecordingFolders,
      musicFolders = folderSummaries,
    )
  }

  private fun loadVideos(isRefresh: Boolean) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoadingVideos = !isRefresh && !it.hasLoadedVideos,
          isRefreshingVideos = isRefresh,
          videosError = null,
        )
      }
      try {
        val loadedVideos = repository.queryVideos()
        _uiState.update {
          it.copy(
            videos = loadedVideos,
            isLoadingVideos = false,
            isRefreshingVideos = false,
            hasLoadedVideos = true,
            videosError = null,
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
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoadingMusic = !isRefresh && !it.hasLoadedMusic,
          isRefreshingMusic = isRefresh,
          musicError = null,
        )
      }
      try {
        val loadedMusic = repository.queryMusic()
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
      ) as T
    }
  }
}
