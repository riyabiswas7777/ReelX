package com.imayx.reelx

import com.imayx.reelx.data.BookmarkDao
import com.imayx.reelx.data.BookmarkEntity
import com.imayx.reelx.data.BrowsingHistoryEntity
import com.imayx.reelx.data.DownloadDao
import com.imayx.reelx.data.DownloadEntity
import com.imayx.reelx.data.HistoryDao
import com.imayx.reelx.data.SearchHistoryDao
import com.imayx.reelx.data.SearchHistoryEntity
import com.imayx.reelx.data.SourceCatalog
import com.imayx.reelx.data.SourceDao
import com.imayx.reelx.data.SourceEntity
import kotlinx.coroutines.flow.Flow
import java.net.URLEncoder

class SearchManager(
    private val sourceDao: SourceDao,
    private val bookmarkDao: BookmarkDao,
    private val downloadDao: DownloadDao,
    private val historyDao: HistoryDao,
    private val searchHistoryDao: SearchHistoryDao
) {
    data class SearchResults(
        val sources: List<SourceEntity>,
        val bookmarks: List<BookmarkEntity>,
        val downloads: List<DownloadEntity>,
        val history: List<BrowsingHistoryEntity>
    )

    fun observeRecentSearches(): Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()

    suspend fun searchAll(query: String, category: String = "ALL"): SearchResults {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            searchHistoryDao.upsert(SearchHistoryEntity(query = trimmed, category = category))
        }
        val sources = sourceDao.getAll().filter {
            it.name.contains(trimmed, true) || it.category.contains(trimmed, true)
        }
        val bookmarks = bookmarkDao.search(trimmed)
        val downloads = downloadDao.search(trimmed)
        val history = historyDao.search(trimmed)
        return SearchResults(sources, bookmarks, downloads, history)
    }

    fun buildNativeWebsiteSearchUrl(sourceId: String, query: String): String? {
        val tpl = SourceCatalog.searchTemplateFor(sourceId) ?: return null
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return tpl + encoded
    }

    suspend fun clearSearchHistory() = searchHistoryDao.clearAll()
}
