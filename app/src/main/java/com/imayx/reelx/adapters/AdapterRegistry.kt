package com.imayx.reelx.adapters

object AdapterRegistry {
    private val BY_NAME: Map<String, WebsiteAdapter> = mapOf(
        "PornTokAdapter" to PornTokAdapter(),
        "TikPornAdapter" to TikPornAdapter(),
        "XXXFollowAdapter" to XXXFollowAdapter(),
        "RedGifsAdapter" to RedGifsAdapter(),
        "SharesomeAdapter" to SharesomeAdapter(),
        "ScrolllerAdapter" to ScrolllerAdapter(),
        "XVideosAdapter" to XVideosAdapter(),
        "XNXXAdapter" to XNXXAdapter(),
        "XHamsterAdapter" to XHamsterAdapter(),
        "EpornerAdapter" to EpornerAdapter(),
        "SpankBangAdapter" to SpankBangAdapter(),
        "YouPornAdapter" to YouPornAdapter(),
        "RedTubeAdapter" to RedTubeAdapter(),
        "TNAFlixAdapter" to TNAFlixAdapter(),
        "Tube8Adapter" to Tube8Adapter(),
        "BeegAdapter" to BeegAdapter(),
        "MotherlessAdapter" to MotherlessAdapter(),
        "DrTuberAdapter" to DrTuberAdapter()
    )

    private val BY_SOURCE_ID: Map<String, WebsiteAdapter> =
        BY_NAME.values.associateBy { it.sourceId }

    fun byType(adapterType: String): WebsiteAdapter =
        BY_NAME[adapterType] ?: PornTokAdapter()

    fun bySourceId(sourceId: String): WebsiteAdapter =
        BY_SOURCE_ID[sourceId] ?: PornTokAdapter()

    fun all(): List<WebsiteAdapter> = BY_NAME.values.toList()
}
