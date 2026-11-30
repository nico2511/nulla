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

    init {
        orientation = HORIZONTAL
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
        bindBadge(badgeMaintenant, counts.maintenant)
        bindBadge(badgePersonnes, counts.personnes)
        bindBadge(badgeServices, counts.services)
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

    private fun bindBadge(label: QkTextView, count: Int) {
        if (!NullaDockBadges.shouldShowBadge(count)) {
            label.isVisible = false
            return
        }
        label.isVisible = true
        label.text = count.toString()
        label.setTextColor(context.resolveThemeColor(android.R.attr.textColorPrimary))
    }

    private fun renderActiveMode() {
        styleSegment(segmentMaintenant, iconMaintenant, activeMode == NullaDockMode.MAINTENANT)
        styleSegment(segmentPersonnes, iconPersonnes, activeMode == NullaDockMode.PERSONNES)
        styleSegment(segmentServices, iconServices, activeMode == NullaDockMode.SERVICES)
        styleComposeSegment()
    }

    private fun styleSegment(container: FrameLayout, icon: ImageView, active: Boolean) {
        container.setBackgroundResource(
            if (active) R.drawable.nulla_dock_segment_active
            else R.drawable.nulla_dock_segment_inactive
        )
        val accent = context.getColorCompat(R.color.accent)
        val inkMuted = context.resolveThemeColor(android.R.attr.textColorSecondary)
        icon.setColorFilter(if (active) accent else inkMuted)
    }

    private fun styleComposeSegment() {
        segmentCompose.setBackgroundResource(R.drawable.nulla_dock_segment_inactive)
        val ink = context.resolveThemeColor(android.R.attr.textColorPrimary)
        iconCompose.setColorFilter(ink)
    }
}