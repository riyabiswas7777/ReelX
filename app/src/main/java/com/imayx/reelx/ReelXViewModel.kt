package com.imayx.reelx

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imayx.reelx.data.AdvertisementEntity
import com.imayx.reelx.data.BookmarkEntity
import com.imayx.reelx.data.DownloadEntity
import com.imayx.reelx.data.SourceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReelXViewModel(app: Application) : AndroidViewModel(app) {
    val repository = ReelXRepository(app)

    val sources: Flow<List<SourceEntity>> = repository.sourceManager.observeSources()
    val bookmarks: Flow<List<BookmarkEntity>> = repository.bookmarkManager.observeAll()
    val downloads: Flow<List<DownloadEntity>> = repository.downloadManager.observeDownloads()
    val adHistory: Flow<List<AdvertisementEntity>> = repository.advertisementManager.observeHistory()
    val activeSource: StateFlow<SourceEntity?> = repository.sourceManager.activeSource

    private val _pendingUrl = MutableStateFlow<String?>(null)
    val pendingUrl: StateFlow<String?> = _pendingUrl.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sourceManager.ensureSeeded()
        }
    }

    fun openSource(sourceId: String, overrideUrl: String? = null) {
        viewModelScope.launch {
            _pendingUrl.value = overrideUrl
            repository.sourceManager.selectSource(sourceId)
        }
    }

    fun consumePendingUrl(): String? {
        val u = _pendingUrl.value
        _pendingUrl.value = null
        return u
    }

    fun checkAllSourcesHealth(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            for (s in repository.sourceManager.getAll()) {
                repository.healthMonitor.checkSource(s, maxRetries = 0)
            }
            onDone()
        }
    }

    fun checkSourceHealth(source: SourceEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.healthMonitor.checkSource(source, maxRetries = 1)
            onDone()
        }
    }
}
