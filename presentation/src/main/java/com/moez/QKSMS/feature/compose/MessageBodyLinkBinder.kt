/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Intent
import android.net.Uri
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import android.view.View
import android.widget.TextView
import androidx.core.net.toUri
import dev.octoshrimpy.quik.model.ondevice.MessageInlineLinks
import timber.log.Timber

object MessageBodyLinkBinder {

    private const val CACHE_MAX = 512
    private val rangeCache = android.util.LruCache<Long, List<MessageInlineLinks.Match>>(CACHE_MAX)
    private val textHashCache = android.util.LruCache<Long, Int>(CACHE_MAX)

    fun bind(
        body: TextView,
        messageId: Long,
        source: CharSequence,
        linkColor: Int,
        onLinkClick: ((Uri) -> Unit)? = null,
    ) {
        val plain = source.toString()
        val ranges = rangesForMessage(messageId, plain)
        val display = if (ranges.isEmpty()) {
            source
        } else {
            val out = if (source is Spannable) SpannableString(source) else SpannableString(plain)
            for (match in ranges) {
                if (match.start < 0 || match.end > out.length || match.start >= match.end) continue
                out.setSpan(
                    RamsInlineLinkSpan(match.openUri, linkColor, onLinkClick),
                    match.start,
                    match.end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            out
        }
        body.text = display
        body.highlightColor = 0
        body.movementMethod = LinkMovementMethod.getInstance()
        body.linksClickable = true
        body.isClickable = false
        body.isFocusable = false
    }

    fun rangesForMessage(messageId: Long, plain: String): List<MessageInlineLinks.Match> {
        val hash = plain.hashCode()
        val cachedHash = textHashCache[messageId]
        val cached = rangeCache[messageId]
        if (cached != null && cachedHash == hash) return cached
        val computed = MessageInlineLinks.findAll(plain)
        rangeCache.put(messageId, computed)
        textHashCache.put(messageId, hash)
        return computed
    }

    private class RamsInlineLinkSpan(
        private val openUri: String,
        private val linkColor: Int,
        private val onLinkClick: ((Uri) -> Unit)?,
    ) : ClickableSpan() {

        override fun onClick(widget: View) {
            val uri = openUri.toUri()
            if (onLinkClick != null) {
                onLinkClick.invoke(uri)
                return
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { widget.context.startActivity(intent) }
                .onFailure { Timber.w(it, "inline link open failed uri=%s", openUri) }
        }

        override fun updateDrawState(ds: TextPaint) {
            ds.color = linkColor
            ds.isUnderlineText = true
        }
    }

    /** Tests / reset entre messages. */
    internal fun clearCacheForTests() {
        rangeCache.evictAll()
        textHashCache.evictAll()
    }
}