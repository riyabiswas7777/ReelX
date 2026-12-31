package com.imayx.reelx.adapters

class MotherlessAdapter : WebsiteAdapter {
    override val sourceId = "motherless"
    override val adapterName = "MotherlessAdapter"
    override val supportedFeedMode = "Standard Web"
    override val supportedPlaybackMode = "HTML5 Inline + Fullscreen"
    override val guestAccess = true
    override val searchSupport = true
    override val bookmarkSupport = true
    override val downloadPermission = false
    override val fullscreenSupport = true
    override val ageVerificationHandling = "Preserved untouched"
    override val cleanModeCompatible = true
    override val blocksCrossOriginIframeEmbedding = false

    override val cleanModeHideSelectors = listOf(
        "header:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "footer:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "nav:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"top-bar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"topbar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"navbar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"site-header\"]:not([role=\"dialog\"])",
        "[class*=\"site-footer\"]:not([role=\"dialog\"])",
        "[class*=\"bottom-nav\"]:not([role=\"dialog\"])",
        "[class*=\"promo\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"banner\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"]):not([class*=\"cookie\"]):not([class*=\"consent\"]):not([class*=\"age\"])",
        "[class*=\"sidebar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])"
    )
    override val feedContainerSelectors = listOf("video", "main")
    override val additionalCleanCss = "video{background-color:#000000 !important;object-fit:contain !important;}"
    override val postLoadScript = "if(document.documentElement){document.documentElement.style.backgroundColor='#000000';}if(document.body){document.body.style.backgroundColor='#000000';}"
}
