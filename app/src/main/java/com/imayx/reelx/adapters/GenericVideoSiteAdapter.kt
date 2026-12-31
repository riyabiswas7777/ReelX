package com.imayx.reelx.adapters

import com.imayx.reelx.VideoSource

/**
 * Reusable content-only adapter for additional video sources that hides
 * standard site headers, nav bars, footers, promotional sidebars, and ads while
 * keeping age gates, consent banners, login walls, and native video playback intact.
 */
class GenericVideoSiteAdapter(
    override val source: VideoSource,
    override val blocksCrossOriginIframeEmbedding: Boolean = false
) : WebsiteAdapter {

    override val cleanModeHideSelectors: List<String> = listOf(
        "header:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "footer:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "nav:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"top-bar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"topbar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"navbar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"site-header\"]:not([role=\"dialog\"])",
        "[class*=\"site-footer\"]:not([role=\"dialog\"])",
        "[class*=\"bottom-nav\"]:not([role=\"dialog\"])",
        "[class*=\"bottom-bar\"]:not([role=\"dialog\"])",
        "[class*=\"promo\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"banner\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"]):not([class*=\"cookie\"]):not([class*=\"consent\"]):not([class*=\"age\"])",
        "[class*=\"sidebar\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])"
    )

    override val preservedSelectors: List<String> = listOf(
        "video",
        "[role=\"dialog\"]",
        "[aria-modal=\"true\"]",
        "[class*=\"age\"]",
        "[class*=\"consent\"]",
        "[class*=\"cookie\"]",
        "[class*=\"login\"]",
        "[class*=\"verify\"]"
    )

    override val feedContainerSelectors: List<String> = listOf("video", "main")

    override val additionalCleanCss: String = """
        video { background-color: #000000 !important; object-fit: contain !important; }
    """.trimIndent()

    override val postLoadScript: String =
        "if(document.documentElement){document.documentElement.style.backgroundColor='#000000';}" +
            "if(document.body){document.body.style.backgroundColor='#000000';}"
}
