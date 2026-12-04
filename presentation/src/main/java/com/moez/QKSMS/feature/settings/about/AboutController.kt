/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.feature.settings.about

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.appcompat.app.AlertDialog
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import com.bluelinelabs.conductor.RouterTransaction
import com.jakewharton.rxbinding2.view.clicks
import dev.octoshrimpy.quik.BuildConfig
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.QkChangeHandler
import dev.octoshrimpy.quik.common.base.QkController
import dev.octoshrimpy.quik.common.widget.PreferenceView
import dev.octoshrimpy.quik.databinding.AboutControllerBinding
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugHarness
import dev.octoshrimpy.quik.injection.appComponent
import io.reactivex.Observable
import javax.inject.Inject

class AboutController : QkController<AboutControllerBinding, AboutView, Unit, AboutPresenter>(), AboutView {

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup): AboutControllerBinding =
        AboutControllerBinding.inflate(inflater, container, false)

    @Inject override lateinit var presenter: AboutPresenter

    @Inject lateinit var cameraPillDebugHarness: CameraPillDebugHarness

    init {
        appComponent.inject(this)
    }

    override fun onViewCreated() {
        binding.version.summary = BuildConfig.VERSION_NAME
        binding.version.setOnLongClickListener {
            val ctx = activity ?: binding.root.context
            dev.octoshrimpy.quik.feature.camerapill.CameraCutoutDiagnostics.copyFromAbout(ctx)
            true
        }
        refreshCrashReportSummary()
        binding.memoryDiagnostic.isVisible = BuildConfig.DEBUG
        binding.cameraPillDebugSection.isVisible = AboutCameraPillDebugVisibility.showCameraPillDebugSection()
        wireCameraPillCalibrationControls()
        val diag = dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripLastDiagnostic.last
        binding.memoryDiagnostic.summary = diag?.formatForDebug()?.lineSequence()?.firstOrNull()
            ?: binding.root.context.getString(R.string.about_memory_diagnostic_empty)
    }

    override fun onAttach(view: View) {
        super.onAttach(view)
        presenter.bindIntents(this)
        setTitle(R.string.about_title)
        showBackButton(true)
    }

    override fun hostActivity(): androidx.appcompat.app.AppCompatActivity? = activity as? androidx.appcompat.app.AppCompatActivity

    override fun preferenceClicks(): Observable<PreferenceView> = (0 until binding.preferences.childCount)
        .flatMap { index ->
            val child = binding.preferences.getChildAt(index)
            if (child is ViewGroup) {
                (0 until child.childCount).map { child.getChildAt(it) }
            } else {
                listOf(child)
            }
        }
        .mapNotNull { view -> view as? PreferenceView }
        .map { preference -> preference.clicks().map { preference } }
        .let { preferences -> Observable.merge(preferences) }

    override fun render(state: Unit) {
        // No special rendering required
    }

    override fun showOpenSourceLicenses() {
        router.pushController(
            RouterTransaction.with(OpenSourceLicensesController())
                .pushChangeHandler(QkChangeHandler())
                .popChangeHandler(QkChangeHandler())
        )
    }

    override fun showMemoryDiagnostic() {
        val act = activity ?: return
        val text: CharSequence = dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripLastDiagnostic.last
            ?.formatForDebug()
            ?: act.getString(R.string.about_memory_diagnostic_empty)
        AlertDialog.Builder(act)
            .setTitle(R.string.about_memory_diagnostic_title)
            .setMessage(text)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun wireCameraPillCalibrationControls() {
        if (!AboutCameraPillDebugVisibility.showCameraPillDebugSection()) return
        fun refreshOffsetLabels() {
            binding.cameraPillDebugOffsetXValue.text = cameraPillDebugHarness.holeOffsetX().toString()
            binding.cameraPillDebugOffsetYValue.text = cameraPillDebugHarness.holeOffsetY().toString()
        }
        refreshOffsetLabels()
        binding.cameraPillDebugSlowAnim.summary = binding.root.context.getString(
            if (cameraPillDebugHarness.slowAnimationsEnabled()) {
                R.string.about_camera_pill_debug_slow_anim_on
            } else {
                R.string.about_camera_pill_debug_slow_anim_summary
            },
        )
        val act = { block: () -> Unit ->
            block()
            refreshOffsetLabels()
        }
        binding.cameraPillDebugOffsetYMinus.setOnClickListener {
            val activity = hostActivity() ?: return@setOnClickListener
            act { cameraPillDebugHarness.nudgeHoleOffset(activity, 0, -1) }
        }
        binding.cameraPillDebugOffsetYPlus.setOnClickListener {
            val activity = hostActivity() ?: return@setOnClickListener
            act { cameraPillDebugHarness.nudgeHoleOffset(activity, 0, 1) }
        }
        binding.cameraPillDebugOffsetXMinus.setOnClickListener {
            val activity = hostActivity() ?: return@setOnClickListener
            act { cameraPillDebugHarness.nudgeHoleOffset(activity, -1, 0) }
        }
        binding.cameraPillDebugOffsetXPlus.setOnClickListener {
            val activity = hostActivity() ?: return@setOnClickListener
            act { cameraPillDebugHarness.nudgeHoleOffset(activity, 1, 0) }
        }
        binding.cameraPillDebugOffsetReset.setOnClickListener {
            val activity = hostActivity() ?: return@setOnClickListener
            act { cameraPillDebugHarness.resetHoleOffset(activity) }
        }
    }

    override fun onCameraPillSlowAnimToggled() {
        val enabled = cameraPillDebugHarness.toggleSlowAnimations()
        binding.cameraPillDebugSlowAnim.summary = binding.root.context.getString(
            if (enabled) R.string.about_camera_pill_debug_slow_anim_on
            else R.string.about_camera_pill_debug_slow_anim_summary,
        )
    }

    private fun refreshCrashReportSummary() {
    val ctx = binding.root.context
    val preview = NullaCrashReporter.latestReportPreview(ctx)
    binding.crashReport.summary = preview.ifBlank {
      ctx.getString(R.string.about_crash_report_empty)
    }
  }

    override fun showCrashReport() {
        val act = activity ?: return
        refreshCrashReportSummary()
        val report = NullaCrashReporter.latestReportText(act)
        val message = report ?: act.getString(R.string.about_crash_report_empty)
        val builder = AlertDialog.Builder(act)
            .setTitle(R.string.about_crash_report_title)
            .setMessage(message)
        if (report != null) {
            builder
                .setPositiveButton(R.string.crash_banner_copy) { _, _ ->
                    if (NullaCrashReporter.copyLatestReport(act)) {
                        Toast.makeText(act, R.string.crash_report_copied, Toast.LENGTH_SHORT).show()
                    }
                }
                .setNeutralButton(R.string.crash_banner_share) { _, _ ->
                    val share = NullaCrashReporter.shareLatestReportIntent(act) ?: return@setNeutralButton
                    act.startActivity(Intent.createChooser(share, act.getString(R.string.crash_banner_share)))
                }
                .setNegativeButton(android.R.string.cancel, null)
        } else {
            builder.setPositiveButton(android.R.string.ok, null)
        }
        builder.show()
    }

}