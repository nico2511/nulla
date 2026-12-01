/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding
import dev.octoshrimpy.quik.model.ondevice.ActionLabel
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.TapAction
import dev.octoshrimpy.quik.model.ondevice.ThreadCard
import timber.log.Timber
import javax.inject.Inject

class ThreadDetectedCardBinder @Inject constructor(
    private val context: Context,
    private val memoryBinder: ConversationMemoryBinder,
) {

    fun bind(slot: ThreadDetectedCardRamsBinding, card: ThreadCard?) {
        runCatching { bindInternal(slot, card) }.onFailure { error ->
            Timber.w(error, "thread detected card bind failed")
            slot.root.isVisible = false
            slot.detectedActions.removeAllViews()
        }
    }

    private fun bindInternal(slot: ThreadDetectedCardRamsBinding, card: ThreadCard?) {
        if (card == null) {
            slot.root.isVisible = false
            slot.detectedActions.removeAllViews()
            return
        }
        slot.root.isVisible = true
        slot.detectedTime.text = card.timeLabel
        slot.detectedSubtitle.text = card.title
        val copyTap = View.OnClickListener { copy(card.entity.copyPayload) }
        slot.detectedTime.setOnClickListener(copyTap)
        slot.detectedSubtitle.setOnClickListener(copyTap)
        slot.detectedLabel.setOnClickListener(copyTap)
        val actions = OnDeviceDetectionEngine.cardActions(card.entity)
        slot.detectedActions.removeAllViews()
        val inflater = LayoutInflater.from(context)
        for (action in actions) {
            val chip = inflater.inflate(R.layout.thread_detected_action_chip, slot.detectedActions, false) as TextView
            chip.text = labelFor(action.labelResKey, card)
            if (action.highlight) {
                chip.setBackgroundResource(R.drawable.rams_compose_ctx_chip_hl)
                chip.setTextColor(
                    runCatching { context.getColor(R.color.accent) }
                        .getOrElse { context.getColor(android.R.color.holo_orange_dark) },
                )
            } else {
                chip.setBackgroundResource(R.drawable.rams_compose_ctx_chip)
                chip.setTextColor(context.resolveThemeColor(android.R.attr.textColorPrimary))
            }
            chip.setOnClickListener {
                dispatch(action.action, card, action.payload)
            }
            slot.detectedActions.addView(
                chip,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        slot.detectedActions.isVisible = actions.isNotEmpty()
    }

    private fun labelFor(label: ActionLabel, card: ThreadCard): String = when (label) {
        ActionLabel.ADD_AGENDA -> context.getString(R.string.thread_detected_add_agenda, card.timeLabel)
        ActionLabel.ITINERARY -> context.getString(R.string.thread_detected_itinerary)
        ActionLabel.COPY -> context.getString(R.string.thread_detected_copy)
        ActionLabel.CALL -> context.getString(R.string.thread_detected_call)
    }

    private fun dispatch(action: TapAction, card: ThreadCard, payload: String) {
        when (action) {
            TapAction.OPEN_CALENDAR -> memoryBinder.openCalendarFor(
                dev.octoshrimpy.quik.model.ConversationMemoryExtractor.Capsule(
                    kind = dev.octoshrimpy.quik.model.ConversationMemoryExtractor.Kind.RENDEZ_VOUS,
                    keyLabel = "rendez-vous",
                    valueText = card.title,
                    copyPayload = payload,
                    tapAction = dev.octoshrimpy.quik.model.ConversationMemoryExtractor.TapAction.OPEN_CALENDAR,
                    calendarStartMillis = card.entity.calendarStartMillis,
                    calendarTitle = card.entity.calendarTitle,
                ),
            )
            TapAction.OPEN_MAPS -> openMaps(card.entity.geoQuery ?: payload)
            TapAction.COPY -> copy(payload)
            TapAction.DIAL -> dial(card.entity.phoneUri ?: "tel:$payload")
            TapAction.OPEN_LINK -> openLink(payload)
        }
    }

    private fun copy(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("detected", text))
        Toast.makeText(context, R.string.camera_pill_copied_cd, Toast.LENGTH_SHORT).show()
    }

    private fun openMaps(query: String) {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copy(query)
        }
    }

    private fun dial(uri: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copy(uri.removePrefix("tel:"))
        }
    }

    private fun openLink(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copy(url)
        }
    }
}