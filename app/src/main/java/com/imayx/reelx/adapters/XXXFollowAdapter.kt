package com.imayx.reelx.adapters

import com.imayx.reelx.VideoSource

class XXXFollowAdapter : WebsiteAdapter {

    override val source: VideoSource = VideoSource.XXX_FOLLOW

    override val cleanModeHideSelectors: List<String> = listOf(
        "nav[class*=\"horizontal-menu-module__nav\"]",
        "div[class*=\"horizontal-menu-module__nav\"]",
        "[class*=\"horizontal-menu-module__navLinks\"]",
        "[class*=\"horizontal-menu-module__link\"]",
        "[class*=\"index-module__headerContainer\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"index-module__feedTabs\"]",
        "[class*=\"index-module__feedLinkTabs\"]",
        "[class*=\"index-module__promoIcon\"]",
        "[class*=\"index-module__promoTxt\"]",
        "[class*=\"index-module__btnOpenMenu\"]",
        "[class*=\"index-module__btnCloseMenu\"]",
        "[class*=\"index-module__menuOpenWrap\"]",
        "[class*=\"index-module__menuOpen\"]",
        "[class*=\"index-module__menu--\"]",
        "[class*=\"index-module__languageChooser\"]",
        "[class*=\"index-module__splashLanguage\"]",
        "[class*=\"index-module__menuProfile\"]",
        "[class*=\"index-module__menuCam\"]",
        "[class*=\"index-module__buttonFollow\"]",
        "[class*=\"index-module__likeButton\"]",
        "[class*=\"index-module__bookmarkButton\"]",
        "[class*=\"index-module__commentIconWrap\"]",
        "[class*=\"index-module__btnMenu--\"]",
        "[class*=\"index-module__btnMenuVolumeWrap\"]",
        "[class*=\"index-module__noSoundBtn\"]",
        "[class*=\"index-module__noSound--\"]",
        "[class*=\"index-module__info--\"]",
        "[class*=\"index-module__title--\"]",
        "[class*=\"index-module__tags--\"]"
    )

    override val preservedSelectors: List<String> = listOf(
        "[class*=\"index-module__ageVerif\"]", "[class*=\"index-module__ageFilter\"]",
        "[class*=\"index-module__loggedOutBtn\"]", "[role=\"dialog\"]", "[aria-modal=\"true\"]",
        "[class*=\"age\"]", "[class*=\"consent\"]", "[class*=\"cookie\"]", "[class*=\"login\"]",
        "[class*=\"index-module__swipeWrap\"]", "[class*=\"index-module__video\"]", "video"
    )

    override val feedContainerSelectors: List<String> = listOf(
        "[class*=\"index-module__swipeWrap\"]", "[class*=\"index-module__videoResizer\"]", "video"
    )

    override val additionalCleanCss: String = """
        [class*="index-module__swipeWrap"],[class*="index-module__videoResizer"] {
          background-color: #000000 !important;
          padding: 0 !important; margin: 0 !important;
        }
        video { background-color: #000000 !important; object-fit: contain !important; }
        [class*="index-module__ageVerif"] { z-index: 2147483640 !important; }
    """.trimIndent()

    override val postLoadScript: String =
        "if(document.documentElement){document.documentElement.style.backgroundColor='#000000';}" +
            "if(document.body){document.body.style.backgroundColor='#000000';document.body.style.paddingTop='0';document.body.style.paddingBottom='0';}"
}
