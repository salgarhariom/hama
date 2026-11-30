package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.media.AudioItem
import com.example.media.MediaRepository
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
  val music: List<AudioItem> = emptyList(),
  val isLoadingMusic: Boolean = false,
  val isRefreshingMusic: Boolean = false,
  val hasLoadedMusic: Boolean = false,
  val musicError: String? = null,
)

class MediaLibraryViewModel(
  private val repository: MediaRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(MediaLibraryUiState())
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
    } else if (_uiState.value.hasLoadedMusic || _uiState.value.music.isNotEmpty()) {
      _uiState.update {
        it.copy(
          music = emptyList(),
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
        _uiState.update {
          it.copy(
            music = loadedMusic,
            isLoadingMusic = false,
            isRefreshingMusic = false,
            hasLoadedMusic = true,
            musicError = null,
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
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      require(modelClass.isAssignableFrom(MediaLibraryViewModel::class.java)) {
        "Unknown ViewModel class: ${modelClass.name}"
      }
      return MediaLibraryViewModel(repository) as T
    }
  }
}
