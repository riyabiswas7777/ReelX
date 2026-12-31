package com.imayx.reelx

/**
 * Supported third-party video viewing sources.
 */
enum class VideoSource(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val allowedHostSuffixes: Set<String>
) {
    TIK_PORN("tik_porn", "Tik.Porn", "https://tik.porn/", setOf("tik.porn")),
    XXX_FOLLOW("xxx_follow", "XXXFollow", "https://www.xxxfollow.com/", setOf("xxxfollow.com", "xfollow.com")),
    PORN_TOK("porntok", "PornTok", "https://porntok.io/", setOf("porntok.io")),
    RED_GIFS("redgifs", "RedGIFs", "https://www.redgifs.com/", setOf("redgifs.com")),
    SHARESOME("sharesome", "Sharesome", "https://www.sharesome.com/", setOf("sharesome.com")),
    SCROLLLER("scrolller", "Scrolller", "https://scrolller.com/", setOf("scrolller.com")),
    FKBAE("fkbae", "FKBae", "https://fkbae.co.uk/", setOf("fkbae.co.uk")),
    XVIDEOS("xvideos", "XVideos", "https://www.xvideos.com/", setOf("xvideos.com", "xvideos-cdn.com")),
    XNXX("xnxx", "XNXX", "https://www.xnxx.com/", setOf("xnxx.com", "xnxx-cdn.com")),
    XHAMSTER("xhamster", "xHamster", "https://xhamster.com/", setOf("xhamster.com", "xhamsterlive.com")),
    SPANKBANG("spankbang", "SpankBang", "https://spankbang.com/", setOf("spankbang.com")),
    EPORNER("eporner", "EPorner", "https://www.eporner.com/", setOf("eporner.com")),
    YOUPORN("youporn", "YouPorn", "https://www.youporn.com/", setOf("youporn.com")),
    REDTUBE("redtube", "RedTube", "https://www.redtube.com/", setOf("redtube.com")),
    TNAFLIX("tnaflix", "TNAFlix", "https://www.tnaflix.com/", setOf("tnaflix.com")),
    DRTUBER("drtuber", "DrTuber", "https://www.drtuber.com/", setOf("drtuber.com")),
    TUBE8("tube8", "Tube8", "https://www.tube8.com/", setOf("tube8.com")),
    BEEG("beeg", "Beeg", "https://beeg.com/", setOf("beeg.com")),
    MOTHERLESS("motherless", "Motherless", "https://motherless.com/", setOf("motherless.com")),
    PORNHUB("pornhub", "Pornhub", "https://www.pornhub.com/", setOf("pornhub.com"));

    fun matchesHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.lowercase()
        return allowedHostSuffixes.any { suffix ->
            normalized == suffix || normalized.endsWith(".$suffix")
        }
    }

    companion object {
        fun fromId(id: String?): VideoSource =
            entries.firstOrNull { it.id == id } ?: TIK_PORN
    }
}

class SourceManager(private val settingsManager: SettingsManager) {

    interface Listener {
        fun onSourceChanged(source: VideoSource, previous: VideoSource)
    }

    private val listeners = mutableSetOf<Listener>()

    var currentSource: VideoSource = VideoSource.fromId(settingsManager.lastSourceId)
        private set

    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    fun switchTo(source: VideoSource): Boolean {
        if (source == currentSource) return false
        val previous = currentSource
        currentSource = source
        settingsManager.lastSourceId = source.id
        listeners.forEach { it.onSourceChanged(source, previous) }
        return true
    }

    fun otherSource(): VideoSource {
        val list = VideoSource.entries
        val nextIdx = (list.indexOf(currentSource) + 1) % list.size
        return list[nextIdx]
    }
}
