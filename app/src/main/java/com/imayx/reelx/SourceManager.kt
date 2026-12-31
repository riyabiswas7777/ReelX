package com.imayx.reelx

import com.imayx.reelx.adapters.AdapterRegistry
import com.imayx.reelx.data.SourceCatalog
import com.imayx.reelx.data.SourceDao
import com.imayx.reelx.data.SourceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Scalable Room-backed source registry supporting 1,000+ configured records
 * with JSON import/export and dynamic switching.
 */
class SourceManager(
    private val sourceDao: SourceDao,
    private val settingsManager: SettingsManager
) {
    private val _activeSource = MutableStateFlow<SourceEntity?>(null)
    val activeSource: StateFlow<SourceEntity?> = _activeSource.asStateFlow()

    fun observeSources(): Flow<List<SourceEntity>> = sourceDao.observeAll()

    suspend fun ensureSeeded() {
        sourceDao.insertAllIgnore(SourceCatalog.initialSources())
        val initialId = if (settingsManager.autoStartLastSource) settingsManager.lastSourceId else settingsManager.defaultSourceId
        val picked = sourceDao.getById(initialId)
            ?: sourceDao.getEnabled().firstOrNull()
            ?: sourceDao.getAll().firstOrNull()
        _activeSource.value = picked
    }

    suspend fun selectSource(sourceId: String): SourceEntity? {
        val target = sourceDao.getById(sourceId) ?: return null
        settingsManager.lastSourceId = sourceId
        _activeSource.value = target
        return target
    }

    suspend fun setEnabled(sourceId: String, enabled: Boolean) {
        sourceDao.setEnabled(sourceId, enabled)
    }

    suspend fun setDefault(sourceId: String) {
        sourceDao.setDefault(sourceId)
        settingsManager.defaultSourceId = sourceId
    }

    suspend fun getAll(): List<SourceEntity> = sourceDao.getAll()

    suspend fun getEnabled(): List<SourceEntity> = sourceDao.getEnabled()

    suspend fun exportJson(): String {
        val arr = JSONArray()
        for (s in sourceDao.getAll()) {
            arr.put(
                JSONObject().apply {
                    put("sourceId", s.sourceId)
                    put("name", s.name)
                    put("officialUrl", s.officialUrl)
                    put("enabled", s.enabled)
                    put("adapterType", s.adapterType)
                    put("category", s.category)
                    put("region", s.region)
                    put("feedType", s.feedType)
                    put("guestAccessStatus", s.guestAccessStatus)
                    put("loginRequired", s.loginRequired)
                    put("subscriptionRequired", s.subscriptionRequired)
                    put("ageVerificationRequired", s.ageVerificationRequired)
                    put("embeddingPermission", s.embeddingPermission)
                    put("downloadPermission", s.downloadPermission)
                    put("officialAlternateDomain", s.officialAlternateDomain)
                }
            )
        }
        return JSONObject().put("schemaVersion", 1).put("sources", arr).toString(2)
    }

    suspend fun importJson(raw: String): Int {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("sources") ?: return 0
        val parsed = mutableListOf<SourceEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("sourceId").trim()
            val name = o.optString("name").trim()
            val url = o.optString("officialUrl").trim()
            if (id.isEmpty() || name.isEmpty() || !url.startsWith("https://")) continue
            val adapterType = o.optString("adapterType").ifBlank { AdapterRegistry.bySourceId(id).adapterName }
            parsed.add(
                SourceEntity(
                    sourceId = id,
                    name = name,
                    officialUrl = url,
                    enabled = o.optBoolean("enabled", true),
                    sourceStatus = "UNKNOWN",
                    adapterType = adapterType,
                    category = o.optString("category", "Video"),
                    region = o.optString("region", "Global"),
                    feedType = o.optString("feedType", "Standard Web"),
                    guestAccessStatus = o.optString("guestAccessStatus", "Unknown"),
                    loginRequired = o.optBoolean("loginRequired", false),
                    subscriptionRequired = o.optBoolean("subscriptionRequired", false),
                    ageVerificationRequired = o.optBoolean("ageVerificationRequired", true),
                    embeddingPermission = o.optString("embeddingPermission", "Top-level WebView"),
                    downloadPermission = o.optBoolean("downloadPermission", false),
                    officialAlternateDomain = o.optString("officialAlternateDomain", "")
                )
            )
        }
        if (parsed.isNotEmpty()) {
            sourceDao.upsertAll(parsed)
        }
        return parsed.size
    }
}
