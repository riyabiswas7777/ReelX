package com.imayx.reelx.data

import com.imayx.reelx.SecurityGuard

/**
 * Initial 18 verified candidate sources (official primary domains only).
 * All URLs and host suffixes are XOR+rotate encoded via [SecurityGuard].
 * Room scales to 1,000+ imported records without code changes.
 */
object SourceCatalog {
    fun initialSources(): List<SourceEntity> = listOf(
        SourceEntity(sourceId = "porntok", name = "PornTok", officialUrl = SecurityGuard.decode(intArrayOf(195,218,209,232,255,140,47,54,195,66,161,88,135,102,77,126,75,131,136), 16), enabled = true, sourceStatus = "UNKNOWN", adapterType = "PornTokAdapter", category = "Short Video", feedType = "Vertical / Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView only", downloadPermission = false, isDefault = true),
        SourceEntity(sourceId = "tik_porn", name = "Tik.Porn", officialUrl = SecurityGuard.decode(intArrayOf(219,50,41,0,231,164,23,30,251,26,17,50,191,78,189,84,97), 19), enabled = true, sourceStatus = "UNKNOWN", adapterType = "TikPornAdapter", category = "Short Video", feedType = "Vertical / Swiper", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView only", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "xxx_follow", name = "XXXFollow", officialUrl = SecurityGuard.decode(intArrayOf(243,10,1,24,15,92,255,6,203,210,217,42,151,142,133,12,75,74,65,96,175,124,29,133,156,145), 22), enabled = true, sourceStatus = "UNKNOWN", adapterType = "XXXFollowAdapter", category = "Short Video", feedType = "Vertical / Web", guestAccessStatus = "Age gate + guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "redgifs", name = "RedGIFs", officialUrl = SecurityGuard.decode(intArrayOf(139,98,25,48,55,116,231,238,51,58,193,2,255,78,125,108,3,114,161,66,55,94,117,110), 25), enabled = true, sourceStatus = "UNKNOWN", adapterType = "RedGifsAdapter", category = "Short Video", feedType = "Vertical / Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = true, isDefault = false),
        SourceEntity(sourceId = "sharesome", name = "Sharesome", officialUrl = SecurityGuard.decode(intArrayOf(163,122,113,72,95,108,207,214,27,34,41,250,31,62,125,252,75,194,41,32,111,76,45,84,75,96), 28), enabled = true, sourceStatus = "UNKNOWN", adapterType = "SharesomeAdapter", category = "Short Video", feedType = "Vertical / Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "scrolller", name = "Scrolller", officialUrl = SecurityGuard.decode(intArrayOf(187,82,73,96,71,4,183,190,35,170,57,216,255,246,237,172,235,0,113,24,55,44), 31), enabled = true, sourceStatus = "UNKNOWN", adapterType = "ScrolllerAdapter", category = "Short Video", feedType = "Grid / Vertical", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "xvideos", name = "XVideos", officialUrl = SecurityGuard.decode(intArrayOf(82,169,160,120,111,60,159,166,107,114,121,202,119,30,237,188,187,242,25,10,111,22,13,38), 34), enabled = true, sourceStatus = "UNKNOWN", adapterType = "XVideosAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "xnxx", name = "XNXX", officialUrl = SecurityGuard.decode(intArrayOf(106,129,184,151,150,215,135,142,83,90,97,162,15,182,125,116,217,186,225,248,245), 37), enabled = true, sourceStatus = "UNKNOWN", adapterType = "XNXXAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "xhamster", name = "xHamster", officialUrl = SecurityGuard.decode(intArrayOf(2,153,144,175,190,207,110,113,194,186,249,128,127,126,253,92,177,162,201,192,221), 40), enabled = true, sourceStatus = "UNKNOWN", adapterType = "XHamsterAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "eporner", name = "Eporner", officialUrl = SecurityGuard.decode(intArrayOf(26,241,232,199,166,231,86,89,162,169,176,117,215,118,149,116,171,250,89,178,167,206,197,222), 43), enabled = true, sourceStatus = "UNKNOWN", adapterType = "EpornerAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = true, isDefault = false),
        SourceEntity(sourceId = "spankbang", name = "SpankBang", officialUrl = SecurityGuard.decode(intArrayOf(50,201,192,223,206,159,62,65,170,169,40,111,78,29,12,140,203,152,249,160,191,180), 46), enabled = true, sourceStatus = "UNKNOWN", adapterType = "SpankBangAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "May challenge", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "youporn", name = "YouPorn", officialUrl = SecurityGuard.decode(intArrayOf(202,33,216,247,246,183,38,41,242,249,128,69,230,93,180,147,114,145,137,130,247,158,181,174), 49), enabled = true, sourceStatus = "UNKNOWN", adapterType = "YouPornAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "redtube", name = "RedTube", officialUrl = SecurityGuard.decode(intArrayOf(226,57,48,15,30,175,14,17,218,225,232,61,214,21,20,139,138,9,56,125,30,134,157,150), 52), enabled = true, sourceStatus = "UNKNOWN", adapterType = "RedTubeAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "tnaflix", name = "TNAFlix", officialUrl = SecurityGuard.decode(intArrayOf(250,17,8,39,6,71,246,249,194,201,208,21,254,37,68,115,90,121,232,85,6,109,100,121), 55), enabled = true, sourceStatus = "UNKNOWN", adapterType = "TNAFlixAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "tube8", name = "Tube8", officialUrl = SecurityGuard.decode(intArrayOf(146,105,96,63,46,127,222,225,42,49,56,13,214,197,116,115,144,59,88,71,94,87), 58), enabled = true, sourceStatus = "UNKNOWN", adapterType = "Tube8Adapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "beeg", name = "Beeg", officialUrl = SecurityGuard.decode(intArrayOf(170,65,120,87,86,23,198,201,186,137,176,175,252,157,4,27,16), 61), enabled = true, sourceStatus = "UNKNOWN", adapterType = "BeegAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "motherless", name = "Motherless", officialUrl = SecurityGuard.decode(intArrayOf(65,89,80,111,126,15,174,177,170,193,16,239,142,13,244,163,26,225,2,119,30,53,46), 64), enabled = true, sourceStatus = "UNKNOWN", adapterType = "MotherlessAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false),
        SourceEntity(sourceId = "drtuber", name = "DrTuber", officialUrl = SecurityGuard.decode(intArrayOf(89,176,175,134,102,39,150,153,98,105,112,181,158,37,12,11,138,185,24,245,102,13,4,25), 67), enabled = true, sourceStatus = "UNKNOWN", adapterType = "DrTuberAdapter", category = "Video", feedType = "Standard Web", guestAccessStatus = "Free guest", loginRequired = false, subscriptionRequired = false, ageVerificationRequired = true, embeddingPermission = "Top-level WebView", downloadPermission = false, isDefault = false)
    )

    private val HOST_SUFFIXES: Map<String, Set<String>> = mapOf(
        "porntok" to setOf(SecurityGuard.decode(intArrayOf(0,7,230,29,196,35,10,59,8,71), 112)),
        "tik_porn" to setOf(SecurityGuard.decode(intArrayOf(0,215,206,255,4,3,226,25), 116)),
        "xxx_follow" to setOf(SecurityGuard.decode(intArrayOf(0,127,118,157,220,251,242,241,56,13,110,21,12), 120), SecurityGuard.decode(intArrayOf(8,247,198,213,204,219,34,227,144,255,22), 121)),
        "redgifs" to setOf(SecurityGuard.decode(intArrayOf(112,247,246,245,140,139,42,219,184,231,254), 124)),
        "sharesome" to setOf(SecurityGuard.decode(intArrayOf(159,191,254,125,204,67,170,161,232,205,174,213,204), 128)),
        "scrolller" to setOf(SecurityGuard.decode(intArrayOf(191,6,133,116,99,155,146,193,112,173,206,181,172), 132)),
        "xvideos" to setOf(SecurityGuard.decode(intArrayOf(135,142,125,12,11,98,137,122,31,135,158), 136), SecurityGuard.decode(intArrayOf(143,246,117,20,3,90,129,122,23,38,142,135,244,155,178), 137)),
        "xnxx" to setOf(SecurityGuard.decode(intArrayOf(167,46,149,140,49,34,73,64), 140), SecurityGuard.decode(intArrayOf(175,22,157,148,33,90,25,64,93,62,101,124), 141)),
        "xhamster" to setOf(SecurityGuard.decode(intArrayOf(71,62,125,4,251,250,121,216,53,38,77,68), 144), SecurityGuard.decode(intArrayOf(79,198,117,28,243,194,113,192,47,14,141,28,89,58,97,120), 145)),
        "eporner" to setOf(SecurityGuard.decode(intArrayOf(143,30,237,28,243,82,225,26,127,38,61), 148)),
        "spankbang" to setOf(SecurityGuard.decode(intArrayOf(95,62,189,220,251,138,153,248,191,12,109,20,11), 152)),
        "youporn" to setOf(SecurityGuard.decode(intArrayOf(47,166,125,76,187,42,193,218,191,230,253), 156)),
        "redtube" to setOf(SecurityGuard.decode(intArrayOf(150,214,213,76,75,202,249,186,223,198,221), 160)),
        "tnaflix" to setOf(SecurityGuard.decode(intArrayOf(134,109,28,59,98,178,49,154,255,166,189), 164)),
        "tube8" to setOf(SecurityGuard.decode(intArrayOf(230,149,36,3,224,107,8,119,110), 168)),
        "beeg" to setOf(SecurityGuard.decode(intArrayOf(118,117,124,115,48,33,72,71), 172)),
        "motherless" to setOf(SecurityGuard.decode(intArrayOf(238,5,212,43,74,201,48,103,222,165,70,51,90,113), 176)),
        "drtuber" to setOf(SecurityGuard.decode(intArrayOf(134,13,52,35,146,81,224,29,126,37,60), 180))
    )

    private val SEARCH_TEMPLATES: Map<String, String> = mapOf(
        "porntok" to SecurityGuard.decode(intArrayOf(198,221,212,235,250,139,42,53,198,69,164,91,130,97,72,125,78,134,143,22,123,242,217,88,223,254,95), 176),
        "tik_porn" to SecurityGuard.decode(intArrayOf(214,45,36,251,234,187,26,37,246,5,28,73,178,81,176,111,108,37,196,124,147,146,113,240,45,70,47), 178),
        "xxx_follow" to SecurityGuard.decode(intArrayOf(230,61,52,11,26,171,10,21,222,229,236,57,130,249,240,31,94,125,116,115,186,136,233,144,143,164,77,228,203,42,169,232,93,22,127), 180),
        "redgifs" to SecurityGuard.decode(intArrayOf(246,13,4,27,10,91,250,5,206,213,220,41,194,97,96,7,126,29,188,105,10,113,104,130,207,166,213,68,169), 182),
        "sharesome" to SecurityGuard.decode(intArrayOf(134,29,20,43,58,75,234,245,30,61,124,251,74,193,40,39,110,79,44,83,74,99,136,39,14,110,237,172,153), 184),
        "scrolller" to SecurityGuard.decode(intArrayOf(150,109,100,59,42,123,218,229,14,149,20,3,18,9,0,119,198,63,92,67,90,83,184,55,30,157,28,188,9,98,11), 186),
        "xvideos" to SecurityGuard.decode(intArrayOf(166,125,116,75,90,107,202,213,30,37,44,249,66,201,56,79,78,37,204,57,90,65,88,85,220,69,254), 188),
        "xnxx" to SecurityGuard.decode(intArrayOf(182,77,68,91,74,27,186,197,14,21,28,233,82,249,64,191,4,117,28,51,40,209,104,55,166,53,100,97), 190),
        "xhamster" to SecurityGuard.decode(intArrayOf(69,93,84,107,122,11,170,181,6,253,188,195,58,57,184,31,244,101,12,3,24,193,120,71,214,37,116,81), 192),
        "eporner" to SecurityGuard.decode(intArrayOf(85,172,163,123,106,59,154,165,110,117,124,201,154,41,216,15,230,165,20,9,106,17,8,37,206,101,76,171,42,105,90), 194),
        "spankbang" to SecurityGuard.decode(intArrayOf(101,188,179,138,153,43,138,149,126,93,220,187,154,169,184,223,158,239,140,243,234,3,232,21), 196),
        "youporn" to SecurityGuard.decode(intArrayOf(117,140,131,154,137,218,125,133,78,85,92,169,26,177,104,63,206,61,212,233,138,241,232,5,238,69,108,203,74,9,58,197,190,133,12,139,218,227), 198),
        "redtube" to SecurityGuard.decode(intArrayOf(5,156,147,170,185,202,109,116,189,69,76,153,114,241,240,111,110,173,156,217,186,225,248,245,124,229,92,99,242,65,16,165), 200),
        "tnaflix" to SecurityGuard.decode(intArrayOf(21,236,227,186,169,250,93,100,173,180,187,137,82,153,232,239,182,133,4,201,170,209,200,229,14,165,140,235,106,41,154,231,22,69,228,209), 202),
        "tube8" to SecurityGuard.decode(intArrayOf(37,252,243,202,217,234,77,84,157,164,171,120,161,81,224,199,36,175,204,179,170,195,40,135,174,13,140,203,170,225,2,47,198,53,52,177,202,211), 204),
        "motherless" to SecurityGuard.decode(intArrayOf(197,220,211,234,249,138,45,52,45,68,147,106,9,136,119,38,157,101,134,243,154,177,170,111,238,45,220,209), 208),
        "drtuber" to SecurityGuard.decode(intArrayOf(213,44,35,250,233,186,29,36,237,244,251,72,17,184,135,182,5,36,147,137,234,145,136,165,78,229,204,43,170,233,218,47,222,173,172,3,234,19), 210)
    )

    fun allowedHostsFor(sourceId: String): Set<String> =
        HOST_SUFFIXES[sourceId] ?: emptySet()

    fun searchTemplateFor(sourceId: String): String? =
        SEARCH_TEMPLATES[sourceId]
}
