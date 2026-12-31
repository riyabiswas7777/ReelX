package com.imayx.reelx

import com.imayx.reelx.data.BookmarkDao
import com.imayx.reelx.data.BookmarkEntity
import kotlinx.coroutines.flow.Flow

class BookmarkManager(private val bookmarkDao: BookmarkDao) {
    fun observeAll(): Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    fun observeCount(): Flow<Int> = bookmarkDao.observeCount()

    suspend fun isBookmarked(url: String): Boolean = bookmarkDao.findByUrl(url) != null

    /**
     * Local-only bookmark toggle. Never submits a fake like to third-party sites.
     */
    suspend fun toggle(sourceId: String, originalUrl: String, title: String, thumbnail: String): Boolean {
        val existing = bookmarkDao.findByUrl(originalUrl)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.bookmarkId)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    sourceId = sourceId,
                    originalUrl = originalUrl,
                    title = title.ifBlank { sourceId },
                    thumbnail = thumbnail
                )
            )
            true
        }
    }

    suspend fun remove(id: Long) = bookmarkDao.deleteById(id)
    suspend fun clearAll() = bookmarkDao.clearAll()
}
