package com.imayx.reelx

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.ImageButton

/**
 * Handles the minimal floating right-side video overlay actions (animated
 * local bookmark heart, download, share, fullscreen) without submitting fake
 * actions to third-party websites.
 */
class VideoOverlayManager(private val context: Context) {

    fun animateHeart(button: ImageButton, bookmarked: Boolean) {
        button.setImageResource(if (bookmarked) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
        button.animate().cancel()
        button.scaleX = 0.72f
        button.scaleY = 0.72f
        button.animate()
            .scaleX(1.18f)
            .scaleY(1.18f)
            .setDuration(140L)
            .withEndAction {
                button.animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
            }
            .start()
    }

    fun setOverlayVisible(overlay: View, visible: Boolean) {
        overlay.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun shareUrl(url: String, title: String) {
        if (!url.startsWith("https://")) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { context.getString(R.string.app_name) })
            putExtra(Intent.EXTRA_TEXT, url)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)))
    }
}
