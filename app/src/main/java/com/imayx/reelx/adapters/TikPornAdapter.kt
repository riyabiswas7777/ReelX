package com.imayx.reelx.adapters

import com.imayx.reelx.VideoSource

class TikPornAdapter : WebsiteAdapter {

    override val source: VideoSource = VideoSource.TIK_PORN
    override val blocksCrossOriginIframeEmbedding: Boolean = true
    override val extraAllowedNavigationHosts: Set<String> = setOf("accounts.google.com")

    override val cleanModeHideSelectors: List<String> = listOf(
        "header[class*=\"-5kXAG_header\"]",
        "header[class*=\"_header\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"-5kXAG_menuIcon\"]",
        "[class*=\"-5kXAG_buttons\"]",
        "[class*=\"-5kXAG_profileIcon\"]",
        "[class*=\"-5kXAG_premiumButton\"]",
        "nav[class*=\"-5kXAG_nav\"]",
        "nav[class*=\"_nav\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"-5kXAG_navCloseWrapper\"]",
        "[class*=\"-5kXAG_navGroup\"]",
        "[class*=\"-5kXAG_navMenuFooter\"]",
        "[class*=\"-5kXAG_navMenuAfterFooter\"]",
        "[class*=\"tMG-6W_menu_bottom_container\"]",
        "[class*=\"tMG-6W_menuWrapper\"]",
        "[class*=\"tMG-6W_menu_item\"]",
        "[class*=\"menu_bottom_container\"]",
        "[class*=\"menuWrapper\"]",
        "[class*=\"lXbNoq_sidebar\"]",
        "[class*=\"lXbNoq_icon\"]",
        "[class*=\"lXbNoq_likeIcon\"]",
        "[class*=\"lXbNoq_commentIcon\"]",
        "[class*=\"lXbNoq_moreIcon\"]",
        "[class*=\"lXbNoq_mutedIcon\"]",
        "[class*=\"lXbNoq_producerImage\"]",
        "[class*=\"TrEHZW_footer\"]",
        "[class*=\"TrEHZW_footer_text_wrapper\"]",
        "[class*=\"JlqO6q_footer\"]",
        "[class*=\"JlqO6q_header\"]",
        "[class*=\"JlqO6q_videoTitle\"]",
        "[class*=\"Xn8lUa_invisible_footer_container\"]",
        "[class*=\"_1YoiFW_nav\"]",
        "[class*=\"azA6jG_forcedTitle\"]",
        "[class*=\"_Vz8qG_header\"]",
        "[class*=\"ElWS6q_title\"]",
        "[class*=\"Ug1RYW_subtitleContainer\"]",
        "[class*=\"seekBarContainerTarget\"]",
        "aside[class*=\"KPkzdq_comment_container\"]",
        "[class*=\"KPkzdq_comment_wrapper\"]",
        "[class*=\"InitialCommentWrapper\"]",
        "aside[class*=\"_2Ex63a_more_options_container\"]",
        "[class*=\"_2Ex63a_more_options_wrapper\"]",
        "[class*=\"comment_container\"]",
        "[class*=\"more_options_container\"]",
        "[class*=\"qozPJW_\"]",
        "[class*=\"BQa4BG_\"]",
        "[class*=\"IMpWvW_fullscreen-lock-rounded-top\"]",
        "[class*=\"promo\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])",
        "[class*=\"banner\"]:not([role=\"dialog\"]):not([aria-modal=\"true\"])"
    )

    override val preservedSelectors: List<String> = listOf(
        "video", ".swiper", ".swiper-wrapper", ".swiper-slide",
        "[class*=\"_player_wrapper\"]", "[class*=\"_player\"]", "[class*=\"videoContainer\"]",
        "[role=\"dialog\"]", "[aria-modal=\"true\"]",
        "[class*=\"age\"]", "[class*=\"consent\"]", "[class*=\"cookie\"]",
        "[class*=\"verify\"]", "[class*=\"login\"]"
    )

    override val feedContainerSelectors: List<String> = listOf(
        ".swiper-container-threepane", ".swiper", "[class*=\"_player_wrapper\"]",
        "[class*=\"videoContainer\"]", "video"
    )

    override val additionalCleanCss: String = """
        .swiper,.swiper-container-threepane,.swiper-wrapper,.swiper-slide,
        [class*="_player_wrapper"],[class*="_player"],[class*="azA6jG_multiplayer"],[class*="videoContainer"] {
          background-color: #000000 !important;
          padding-top: 0 !important; padding-bottom: 0 !important;
          margin-top: 0 !important; margin-bottom: 0 !important;
        }
        .swiper-slide { height: 100vh !important; height: 100dvh !important; }
        video { background-color: #000000 !important; object-fit: contain !important; }
    """.trimIndent()

    override val postLoadScript: String =
        "if(document.documentElement){document.documentElement.style.backgroundColor='#000000';}" +
            "if(document.body){document.body.style.backgroundColor='#000000';document.body.style.paddingTop='0';document.body.style.paddingBottom='0';}" +
            // Hide/skip ONLY the optional promotional "Create an account in a single tap" card
            // inside the feed when it has no <video> (never touches age gates or mandatory login).
            "(function(){function hidePromoSignup(){" +
            "var slides=document.querySelectorAll('.swiper-slide');" +
            "for(var i=0;i<slides.length;i++){" +
            "var s=slides[i];if(s.querySelector('video'))continue;" +
            "var t=(s.innerText||'').toLowerCase();" +
            "if(t.indexOf('create an account in a single tap')!==-1&&(t.indexOf('upload your own videos')!==-1||t.indexOf('quick sign up')!==-1||t.indexOf('keep your likes')!==-1)){" +
            "s.style.setProperty('display','none','important');" +
            "var sw=document.querySelector('.swiper');if(sw&&sw.swiper&&s.classList.contains('swiper-slide-active')){try{sw.swiper.slideNext(0);}catch(e){}}" +
            "}}}" +
            "hidePromoSignup();" +
            "if(!window.__reelxSkipPromoObs&&'MutationObserver' in window){" +
            "var po=new MutationObserver(hidePromoSignup);" +
            "po.observe(document.documentElement,{childList:true,subtree:true});" +
            "window.__reelxSkipPromoObs=po;}})();"
}
