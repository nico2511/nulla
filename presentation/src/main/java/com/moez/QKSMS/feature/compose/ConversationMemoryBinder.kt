/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.databinding.ConversationMemoryCapsuleBinding
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ConversationMemoryStripVisibility
import javax.inject.Inject

class ConversationMemoryBinder @Inject constructor(
    private val context: Context,
) {

    fun bind(
        strip: ConversationMemoryStripBinding,
        capsules: List<ConversationMemoryExtractor.Capsule>,
    ) {
        val show = ConversationMemoryStripVisibility.shouldShowStrip(capsules)
        if (!show) {
            ComposeMemoryStripChrome.applyStripGone(strip)
            return
        }
        ComposeMemoryStripChrome.applyStripVisible(strip)
        strip.memoryCapsuleRow.removeAllViews()
        val themedContext = strip.root.context
        val keyInk = themedContext.resolveThemeColor(R.attr.nullaMemoryKeyInk)
        val valueInk = themedContext.resolveThemeColor(R.attr.nullaMemoryValueInk)
        strip.memoryLabel.setTextColor(valueInk)
        val inflater = LayoutInflater.from(themedContext)
        capsules.forEach { capsule ->
            val capsuleBinding = ConversationMemoryCapsuleBinding.inflate(
                inflater,
                strip.memoryCapsuleRow,
                false,
            )
            capsuleBinding.memoryKey.text = capsule.keyLabel
            capsuleBinding.memoryKey.setTextColor(keyInk)
            capsuleBinding.memoryValue.setTextColor(valueInk)
            capsuleBinding.memoryValue.text = when (capsule.kind) {
                ConversationMemoryExtractor.Kind.DIGICODE,
                ConversationMemoryExtractor.Kind.CODE,
                -> capsule.valueText
                ConversationMemoryExtractor.Kind.RENDEZ_VOUS,
                ConversationMemoryExtractor.Kind.ADRESSE,
                ConversationMemoryExtractor.Kind.MMS,
                ConversationMemoryExtractor.Kind.LIEN,
                ConversationMemoryExtractor.Kind.TELEPHONE,
                -> capsule.valueText
            }
            if (capsule.kind == ConversationMemoryExtractor.Kind.DIGICODE ||
                capsule.kind == ConversationMemoryExtractor.Kind.CODE
            ) {
                capsuleBinding.memoryValue.typeface =
                    ResourcesCompat.getFont(themedContext, R.font.space_mono_bold)
            }
            capsuleBinding.root.setOnClickListener {
                when (capsule.tapAction) {
                    ConversationMemoryExtractor.TapAction.COPY -> copy(capsule.copyPayload)
                    ConversationMemoryExtractor.TapAction.OPEN_CALENDAR -> openCalendar(capsule)
                    ConversationMemoryExtractor.TapAction.OPEN_LINK -> openLink(capsule.linkUrl ?: capsule.copyPayload)
                    ConversationMemoryExtractor.TapAction.OPEN_MAPS -> openMaps(capsule.geoQuery ?: capsule.copyPayload)
                    ConversationMemoryExtractor.TapAction.DIAL -> dial(capsule.phoneUri ?: "tel:${capsule.copyPayload}")
                }
            }
            strip.memoryCapsuleRow.addView(
                capsuleBinding.root,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
    }

    private fun copy(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("memory", text))
        Toast.makeText(context, R.string.camera_pill_copied_cd, Toast.LENGTH_SHORT).show()
    }

    fun openCalendarFor(capsule: ConversationMemoryExtractor.Capsule) {
        openCalendar(capsule)
    }

    private fun openLink(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copy(url)
        }
    }

    private fun openMaps(query: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copy(query)
        }
    }

    private fun dial(uri: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse(uri))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copy(uri.removePrefix("tel:"))
        }
    }

    private fun openCalendar(capsule: ConversationMemoryExtractor.Capsule) {
        val start = capsule.calendarStartMillis
        if (start == null) {
            Toast.makeText(context, R.string.thread_detected_calendar_missing_time, Toast.LENGTH_SHORT).show()
            return
        }
        val title = capsule.calendarTitle?.takeIf { it.isNotBlank() }
            ?: capsule.valueText.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.thread_detected_calendar_default_title)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 60 * 60 * 1000)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.thread_detected_no_calendar_app, Toast.LENGTH_SHORT).show()
        }
    }
}