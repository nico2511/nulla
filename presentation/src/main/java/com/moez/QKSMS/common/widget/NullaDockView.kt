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
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.model.NullaDockMode
import io.reactivex.Observable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject

class NullaDockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    data class BadgeCounts(
        val maintenant: Int = 0,
        val personnes: Int = 0,
        val services: Int = 0,
    )

    private val segmentMaintenant: FrameLayout
    private val segmentPersonnes: FrameLayout
    private val segmentServices: FrameLayout
    private val segmentCompose: FrameLayout

    private val iconMaintenant: ImageView
    private val iconPersonnes: ImageView
    private val iconServices: ImageView
    private val iconCompose: ImageView

    private val badgeMaintenant: QkTextView
    private val badgePersonnes: QkTextView
    private val badgeServices: QkTextView

    private val modeSelectedSubject: Subject<NullaDockMode> = PublishSubject.create()
    val modeSelected: Observable<NullaDockMode> = modeSelectedSubject.hide()

    val composeClicks: Observable<Unit>
        get() = segmentCompose.clicks().map { }

    private var activeMode: NullaDockMode = NullaDockMode.MAINTENANT
    private var badgeCounts = BadgeCounts()

    init {
        orientation = HORIZONTAL
        val pad = (6 * resources.displayMetrics.density).toInt()
        setPadding(pad, pad, pad, pad)
        setBackgroundResource(R.drawable.nulla_dock_frame)
        LayoutInflater.from(context).inflate(R.layout.nulla_dock, this, true)

        segmentMaintenant = findViewById(R.id.dockMaintenant)
        segmentPersonnes = findViewById(R.id.dockPersonnes)
        segmentServices = findViewById(R.id.dockServices)
        segmentCompose = findViewById(R.id.dockCompose)

        iconMaintenant = findViewById(R.id.dockMaintenantIcon)
        iconPersonnes = findViewById(R.id.dockPersonnesIcon)
        iconServices = findViewById(R.id.dockServicesIcon)
        iconCompose = findViewById(R.id.dockComposeIcon)

        badgeMaintenant = findViewById(R.id.dockMaintenantBadge)
        badgePersonnes = findViewById(R.id.dockPersonnesBadge)
        badgeServices = findViewById(R.id.dockServicesBadge)

        TooltipCompat.setTooltipText(
            segmentMaintenant,
            context.getString(R.string.nulla_dock_maintenant_tooltip)
        )
        TooltipCompat.setTooltipText(
            segmentPersonnes,
            context.getString(R.string.nulla_dock_personnes_tooltip)
        )
        TooltipCompat.setTooltipText(
            segmentServices,
            context.getString(R.string.nulla_dock_services_tooltip)
        )
        TooltipCompat.setTooltipText(
            segmentCompose,
            context.getString(R.string.nulla_dock_compose_tooltip),
        )

        segmentMaintenant.setOnClickListener { selectMode(NullaDockMode.MAINTENANT) }
        segmentPersonnes.setOnClickListener { selectMode(NullaDockMode.PERSONNES) }
        segmentServices.setOnClickListener { selectMode(NullaDockMode.SERVICES) }

        segmentMaintenant.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_maintenant_tooltip))
            true
        }
        segmentPersonnes.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_personnes_tooltip))
            true
        }
        segmentServices.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_services_tooltip))
            true
        }
        segmentCompose.setOnLongClickListener {
            NullaDockTooltip.show(it, context.getString(R.string.nulla_dock_compose_tooltip))
            true
        }

        renderActiveMode()
    }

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
        val maintenant = activeMode == NullaDockMode.MAINTENANT
        val personnes = activeMode == NullaDockMode.PERSONNES
        val services = activeMode == NullaDockMode.SERVICES
        bindBadge(badgeMaintenant, counts.maintenant, maintenant)
        bindBadge(badgePersonnes, counts.personnes, personnes)
        bindBadge(badgeServices, counts.services, services)
        segmentMaintenant.contentDescription =
            segmentContentDescription(R.string.nulla_dock_maintenant_cd, counts.maintenant)
        segmentPersonnes.contentDescription =
            segmentContentDescription(R.string.nulla_dock_personnes_cd, counts.personnes)
        segmentServices.contentDescription =
            segmentContentDescription(R.string.nulla_dock_services_cd, counts.services)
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
        val activeColor = context.getColorCompat(R.color.surfaceLight)
        val idleColor = context.getColorCompat(R.color.nulla_dock_badge_idle)
        label.setTextColor(if (onActiveSegment) activeColor else idleColor)
    }

    private fun renderActiveMode() {
        val maintenant = activeMode == NullaDockMode.MAINTENANT
        val personnes = activeMode == NullaDockMode.PERSONNES
        val services = activeMode == NullaDockMode.SERVICES
        styleSegment(segmentMaintenant, iconMaintenant, maintenant)
        styleSegment(segmentPersonnes, iconPersonnes, personnes)
        styleSegment(segmentServices, iconServices, services)
        styleComposeSegment()
        applyBadges()
    }

    private fun styleSegment(container: FrameLayout, icon: ImageView, active: Boolean) {
        container.setBackgroundResource(
            if (active) R.drawable.nulla_dock_segment_active
            else R.drawable.nulla_dock_segment_inactive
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