package com.imayx.reelx

/**
 * Supported third-party video viewing sources.
 * URLs and allowed host suffixes are decoded lazily at runtime via [SecurityGuard]
 * so plaintext endpoints do not appear in compiled bytecode string pools.
 */
enum class VideoSource(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val allowedHostSuffixes: Set<String>
) {
    TIK_PORN("tik_porn", "Tik.Porn", SecurityGuard.decode(intArrayOf(203,34,217,240,247,180,39,46,235,10,97,66,175,94,141,100,113), 17), setOf(SecurityGuard.decode(intArrayOf(51,194,217,10,247,22,245,44), 18))),
    XXX_FOLLOW("xxx_follow", "XXXFollow", SecurityGuard.decode(intArrayOf(219,50,41,0,231,164,23,30,227,234,241,50,255,246,237,20,99,114,105,120,64,133,246,157,180,169), 19), setOf(SecurityGuard.decode(intArrayOf(99,90,81,184,255,30,21,20,219,40,73,48,47), 20), SecurityGuard.decode(intArrayOf(107,146,225,240,239,254,197,6,115,26,49), 21))),
    PORN_TOK("porntok", "PornTok", SecurityGuard.decode(intArrayOf(243,10,1,24,15,92,255,6,243,18,241,40,247,54,29,78,123,82,91), 22), setOf(SecurityGuard.decode(intArrayOf(59,202,57,208,63,238,213,246,51,10), 23))),
    RED_GIFS("redgifs", "RedGIFs", SecurityGuard.decode(intArrayOf(131,26,17,40,63,76,239,246,59,194,201,26,247,118,117,116,11,10,169,90,63,102,125,118), 24), setOf(SecurityGuard.decode(intArrayOf(91,234,153,136,231,150,5,230,147,250,17), 25))),
    SHARESOME("sharesome", "Sharesome", SecurityGuard.decode(intArrayOf(147,106,97,56,47,124,223,230,43,50,57,10,239,46,109,204,123,210,57,80,31,92,61,100,123,112), 26), setOf(SecurityGuard.decode(intArrayOf(67,146,193,80,151,46,213,204,179,224,145,248,23), 27))),
    SCROLLLER("scrolller", "Scrolller", SecurityGuard.decode(intArrayOf(163,122,113,72,95,108,207,214,59,130,1,240,231,30,21,68,243,40,73,48,47,68), 28), setOf(SecurityGuard.decode(intArrayOf(115,250,73,168,175,166,221,156,59,208,129,232,231), 29))),
    FKBAE("fkbae", "FKBae", SecurityGuard.decode(intArrayOf(179,74,65,88,79,28,191,198,131,242,177,144,191,252,157,4,1,194,57,34), 30), setOf(SecurityGuard.decode(intArrayOf(203,170,249,232,247,164,213,188,201,26,241), 31))),
    XVIDEOS("xvideos", "XVideos", SecurityGuard.decode(intArrayOf(66,90,81,104,127,12,175,182,123,2,9,218,103,46,221,172,171,2,233,26,127,38,61,54), 32), setOf(SecurityGuard.decode(intArrayOf(202,177,177,208,199,158,69,166,211,186,209), 33), SecurityGuard.decode(intArrayOf(210,185,72,216,223,150,125,182,203,234,177,202,175,214,205), 34))),
    XNXX("xnxx", "XNXX", SecurityGuard.decode(intArrayOf(90,177,168,135,103,36,151,158,99,106,113,178,127,198,109,100,233,138,241,232,5), 35), setOf(SecurityGuard.decode(intArrayOf(226,105,208,207,116,230,141,132), 36), SecurityGuard.decode(intArrayOf(234,81,216,215,100,29,221,132,153,250,161,184), 37))),
    XHAMSTER("xhamster", "xHamster", SecurityGuard.decode(intArrayOf(114,137,128,159,142,223,126,134,51,170,233,176,79,110,237,44,193,178,217,240,237), 38), setOf(SecurityGuard.decode(intArrayOf(250,113,32,79,134,181,36,147,137,234,145,136), 39), SecurityGuard.decode(intArrayOf(130,121,56,71,190,189,60,155,98,178,65,192,149,198,173,164), 40))),
    SPANKBANG("spankbang", "SpankBang", SecurityGuard.decode(intArrayOf(10,225,152,183,182,247,102,105,146,129,241,128,183,246,213,164,243,176,161,200,199,220), 41), setOf(SecurityGuard.decode(intArrayOf(202,201,72,79,110,61,44,107,42,123,24,128,159), 42))),
    EPORNER("eporner", "EPorner", SecurityGuard.decode(intArrayOf(26,241,232,199,166,231,86,89,162,169,176,117,215,118,149,116,171,250,89,178,167,206,197,222), 43), setOf(SecurityGuard.decode(intArrayOf(74,217,40,223,54,21,164,89,58,97,120), 44))),
    YOUPORN("youporn", "YouPorn", SecurityGuard.decode(intArrayOf(42,193,248,215,214,151,70,73,146,153,160,101,198,125,85,116,147,114,169,162,215,190,213,206), 45), setOf(SecurityGuard.decode(intArrayOf(186,17,200,223,46,221,52,73,42,81,72), 46))),
    REDTUBE("redtube", "RedTube", SecurityGuard.decode(intArrayOf(58,209,200,231,198,135,54,57,130,137,144,85,142,61,44,163,83,226,193,146,199,174,165,190), 47), setOf(SecurityGuard.decode(intArrayOf(18,81,80,207,206,77,124,57,90,65,88), 48))),
    TNAFLIX("tnaflix", "TNAFlix", SecurityGuard.decode(intArrayOf(202,33,216,247,246,183,38,41,242,249,128,69,142,85,20,35,106,73,57,130,247,158,181,174), 49), setOf(SecurityGuard.decode(intArrayOf(50,249,136,79,22,37,164,41,74,49,40), 50))),
    DRTUBER("drtuber", "DrTuber", SecurityGuard.decode(intArrayOf(226,57,48,15,30,175,14,17,218,225,232,61,102,173,148,131,50,49,128,125,30,134,157,150), 52), setOf(SecurityGuard.decode(intArrayOf(138,49,56,63,158,173,236,1,114,25,48), 53))),
    TUBE8("tube8", "Tube8", SecurityGuard.decode(intArrayOf(242,9,0,31,14,95,254,1,202,209,216,45,246,229,84,19,240,91,56,103,126,119), 54), setOf(SecurityGuard.decode(intArrayOf(26,25,184,143,92,231,148,251,18), 55))),
    BEEG("beeg", "Beeg", SecurityGuard.decode(intArrayOf(130,25,16,47,62,79,238,241,146,81,88,87,20,69,44,35,56), 56), setOf(SecurityGuard.decode(intArrayOf(218,233,144,143,220,189,228,251), 57))),
    MOTHERLESS("motherless", "Motherless", SecurityGuard.decode(intArrayOf(146,105,96,63,46,127,222,225,250,241,32,63,94,253,4,115,202,209,50,39,78,69,94), 58), setOf(SecurityGuard.decode(intArrayOf(178,169,104,135,150,37,204,139,2,9,250,159,6,29), 59))),
    PORNHUB("pornhub", "Pornhub", SecurityGuard.decode(intArrayOf(162,121,112,79,94,111,206,209,26,33,40,253,6,5,228,27,34,241,64,61,94,69,92,81), 60), setOf(SecurityGuard.decode(intArrayOf(106,153,72,167,142,109,172,193,178,217,240), 61)));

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

    companion object {
        const val ID_TIK_PORN = "tik_porn"
    }
}
