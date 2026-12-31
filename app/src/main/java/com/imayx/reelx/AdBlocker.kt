package com.imayx.reelx

/**
 * Standard request-level & cosmetic ad filter.
 *
 * Blocks known third-party ad-network and popunder hosts on subresource requests
 * without bypassing age verification, consent prompts, paywalls, or anti-bot checks.
 */
object AdBlocker {

    private val BLOCKED_HOST_SUFFIXES = setOf(
        "exoclick.com",
        "exosrv.com",
        "realsrv.com",
        "magsrv.com",
        "tsyndicate.com",
        "trafficjunky.com",
        "trafficjunky.net",
        "trafficfactory.biz",
        "juicyads.com",
        "popads.net",
        "popcash.net",
        "plugrush.com",
        "ero-advertising.com",
        "adxpansion.com",
        "adsterra.com",
        "highperformanceformat.com",
        "topcreativeformat.com",
        "propellerads.com",
        "onclkds.com",
        "hilltopads.net",
        "clickadu.com",
        "monetag.com",
        "mgid.com",
        "taboola.com",
        "outbrain.com",
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adnxs.com",
        "pubmatic.com",
        "rubiconproject.com",
        "criteo.com",
        "criteo.net",
        "crakrevenue.com",
        "awempire.com",
        "stripst.com",
        "xlirdr.com",
        "acscdn.com",
        "bidgear.com",
        "adform.net",
        "spotxchange.com",
        "syndication.exosrv.com",
        "syndication.realsrv.com",
        "a.magsrv.com",
        "s.magsrv.com"
    )

    fun isBlockedHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val lower = host.lowercase()
        return BLOCKED_HOST_SUFFIXES.any { suffix ->
            lower == suffix || lower.endsWith(".$suffix")
        }
    }

    val COSMETIC_AD_SELECTORS: List<String> = listOf(
        "iframe[src*=\"exoclick\"]",
        "iframe[src*=\"trafficjunky\"]",
        "iframe[src*=\"juicyads\"]",
        "iframe[src*=\"magsrv\"]",
        "iframe[src*=\"realsrv\"]",
        "iframe[src*=\"tsyndicate\"]",
        "iframe[src*=\"doubleclick\"]",
        "iframe[src*=\"googlesyndication\"]",
        "[id*=\"exoclick\"]:not([role=\"dialog\"])",
        "[id*=\"trafficjunky\"]:not([role=\"dialog\"])",
        "[id*=\"juicyads\"]:not([role=\"dialog\"])",
        "[id*=\"ad_banner\"]:not([role=\"dialog\"])",
        "[id*=\"ad-banner\"]:not([role=\"dialog\"])",
        "[class*=\"ad-banner\"]:not([role=\"dialog\"])",
        "[class*=\"ad_banner\"]:not([role=\"dialog\"])",
        "[class*=\"ad-container\"]:not([role=\"dialog\"])",
        "[class*=\"ad_container\"]:not([role=\"dialog\"])",
        "[class*=\"ads-wrapper\"]:not([role=\"dialog\"])",
        "[class*=\"popunder\"]:not([role=\"dialog\"])",
        "[class*=\"preroll-ad\"]:not([role=\"dialog\"])",
        "[class*=\"spot-ad\"]:not([role=\"dialog\"])",
        "[data-ad-slot]",
        "[data-ad-zone]"
    )
}
