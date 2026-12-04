/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.common.widget

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.widget.TooltipCompat
import androidx.core.view.isVisible
import com.jakewharton.rxbinding2.view.clicks
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.model.NullaDockMode
import io.reactivex.Observable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject

class NullaDockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    data class BadgeCounts(
        val personnes: Int = 0,
        val services: Int = 0,
    )

    private val segmentPersonnes: FrameLayout
    private val segmentServices: FrameLayout
    private val segmentArchives: FrameLayout
    private val segmentCompose: FrameLayout

    private val iconPersonnes: ImageView
    private val iconServices: ImageView
    private val iconArchives: ImageView
    private val iconCompose: ImageView

    private val badgePersonnes: QkTextView
    private val badgeServices: QkTextView

    private val modeSelectedSubject: Subject<NullaDockMode> = PublishSubject.create()
    val modeSelected: Observable<NullaDockMode> = modeSelectedSubject.hide()

    val composeClicks: Observable<Unit>
        get() = segmentCompose.clicks().map { }

    private var activeMode: NullaDockMode = NullaDockMode.PERSONNES
    private var badgeCounts = BadgeCounts()

    init {
        orientation = HORIZONTAL
        setPadding(0, 0, 0, 0)
        background = null
        clipChildren = false
        clipToPadding = false
        LayoutInflater.from(context).inflate(R.layout.nulla_dock, this, true)

        segmentPersonnes = findViewById(R.id.dockPersonnes)
        segmentServices = findViewById(R.id.dockServices)
        segmentArchives = findViewById(R.id.dockArchives)
        segmentCompose = findViewById(R.id.dockCompose)

        iconPersonnes = findViewById(R.id.dockPersonnesIcon)
        iconServices = findViewById(R.id.dockServicesIcon)
        iconArchives = findViewById(R.id.dockArchivesIcon)
        iconCompose = findViewById(R.id.dockComposeIcon)

        badgePersonnes = findViewById(R.id.dockPersonnesBadge)
        badgeServices = findViewById(R.id.dockServicesBadge)

        TooltipCompat.setTooltipText(
            segmentPersonnes,
            context.getString(R.string.nulla_dock_personnes_tooltip),
        )
        TooltipCompat.setTooltipText(
            segmentServices,
            context.getString(R.string.nulla_dock_services_tooltip),
        )
        TooltipCompat.setTooltipText(
            segmentArchives,
            context.getString(R.string.nulla_dock_archives_tooltip),
        )
        TooltipCompat.setTooltipText(
            segmentCompose,
            context.getString(R.string.nulla_dock_compose_tooltip),
        )

        segmentPersonnes.setOnClickListener { selectMode(NullaDockMode.PERSONNES) }
        segmentServices.setOnClickListener { selectMode(NullaDockMode.SERVICES) }
        segmentArchives.setOnClickListener { selectMode(NullaDockMode.ARCHIVES) }

        segmentPersonnes.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_personnes_tooltip))
            true
        }
        segmentServices.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_services_tooltip))
            true
        }
        segmentArchives.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_archives_tooltip))
            true
        }
        segmentCompose.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_compose_tooltip))
            true
        }

        renderActiveMode()
    }

    /** Segment order left-to-right for tests and screenshots. */
    fun dockSegmentModes(): List<NullaDockMode> = listOf(
        NullaDockMode.PERSONNES,
        NullaDockMode.SERVICES,
        NullaDockMode.ARCHIVES,
    )

    fun setActiveMode(mode: NullaDockMode) {
        if (activeMode == mode) return
        activeMode = mode
        renderActiveMode()
    }

    private fun selectMode(mode: NullaDockMode) {
        if (activeMode == mode) return
        activeMode = mode
        renderActiveMode()
        modeSelectedSubject.onNext(mode)
    }

    fun setBadges(counts: BadgeCounts) {
        badgeCounts = counts
        applyBadges()
    }

    private fun applyBadges() {
        val counts = badgeCounts
        val personnes = activeMode == NullaDockMode.PERSONNES
        val services = activeMode == NullaDockMode.SERVICES
        bindBadge(badgePersonnes, counts.personnes, personnes)
        bindBadge(badgeServices, counts.services, services)
        segmentPersonnes.contentDescription =
            segmentContentDescription(R.string.nulla_dock_personnes_cd, counts.personnes)
        segmentServices.contentDescription =
            segmentContentDescription(R.string.nulla_dock_services_cd, counts.services)
        segmentArchives.contentDescription = context.getString(R.string.nulla_dock_archives_cd)
    }

    private fun segmentContentDescription(labelRes: Int, unreadCount: Int): String {
        val label = context.getString(labelRes)
        return if (NullaDockBadges.shouldShowBadge(unreadCount)) {
            context.getString(R.string.nulla_dock_cd_unread, label, unreadCount)
        } else {
            label
        }
    }

    private fun bindBadge(label: QkTextView, count: Int, onActiveSegment: Boolean) {
        if (!NullaDockBadges.shouldShowBadge(count)) {
            label.isVisible = false
            return
        }
        label.isVisible = true
        label.text = count.toString()
        label.setBackgroundResource(R.drawable.nulla_dock_badge_pill)
        val density = context.resources.displayMetrics.density
        val padH = (4 * density).toInt().coerceAtLeast(4)
        val padV = (2 * density).toInt().coerceAtLeast(2)
        label.setPadding(padH, padV, padH, padV)
        label.setTextColor(context.getColorCompat(R.color.surfaceLight))
    }

    private fun renderActiveMode() {
        val personnes = activeMode == NullaDockMode.PERSONNES
        val services = activeMode == NullaDockMode.SERVICES
        val archives = activeMode == NullaDockMode.ARCHIVES
        styleSegment(segmentPersonnes, iconPersonnes, personnes)
        styleSegment(segmentServices, iconServices, services)
        styleSegment(segmentArchives, iconArchives, archives)
        styleComposeSegment()
        applyBadges()
    }

    private fun styleSegment(container: FrameLayout, icon: ImageView, active: Boolean) {
        container.setBackgroundResource(
            if (active) R.drawable.nulla_dock_segment_active
            else R.drawable.nulla_dock_segment_inactive,
        )
        val accent = context.getColorCompat(R.color.accent)
        val ink = context.getColorCompat(R.color.textPrimary)
        icon.setColorFilter(if (active) accent else ink)
    }

    private fun styleComposeSegment() {
        segmentCompose.setBackgroundResource(R.drawable.nulla_dock_compose)
        iconCompose.setColorFilter(context.getColorCompat(R.color.surfaceLight))
    }
}