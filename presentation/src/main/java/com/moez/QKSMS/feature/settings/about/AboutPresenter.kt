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

import com.uber.autodispose.android.lifecycle.scope
import com.uber.autodispose.autoDisposable
import androidx.appcompat.app.AppCompatActivity
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.ExternalNavigator
import dev.octoshrimpy.quik.common.base.QkPresenter
import dev.octoshrimpy.quik.feature.camerapill.CameraCutoutDiagnostics
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugHarness
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugScenario
import javax.inject.Inject

class AboutPresenter @Inject constructor(
    private val externalNavigator: ExternalNavigator,
    private val cameraPillDebugHarness: CameraPillDebugHarness,
) : QkPresenter<AboutView, Unit>(Unit) {

    override fun bindIntents(view: AboutView) {
        super.bindIntents(view)

        view.preferenceClicks()
                .autoDisposable(view.scope())
                .subscribe { preference ->
                    when (preference.id) {
                        R.id.developer -> externalNavigator.showDeveloper()

                        R.id.source -> externalNavigator.showSourceCode()

                        R.id.changelog -> externalNavigator.showChangelog()

                        R.id.contact -> externalNavigator.showSupport()

                        R.id.license -> externalNavigator.showLicense()

                        R.id.crashReport -> view.showCrashReport()

                        R.id.memoryDiagnostic -> view.showMemoryDiagnostic()

                        R.id.cameraPillDebugRest ->
                            runCameraPillDebug(view, CameraPillDebugScenario.REST_RING)

                        R.id.cameraPillDebugSending ->
                            runCameraPillDebug(view, CameraPillDebugScenario.SENDING)

                        R.id.cameraPillDebugSent ->
                            runCameraPillDebug(view, CameraPillDebugScenario.SENT)

                        R.id.cameraPillDebugSendFailed ->
                            runCameraPillDebug(view, CameraPillDebugScenario.SEND_FAILED)

                        R.id.cameraPillDebugIncomingHold ->
                            runCameraPillDebug(view, CameraPillDebugScenario.INCOMING_HOLD)

                        R.id.cameraPillDebugIncomingExpand ->
                            runCameraPillDebug(view, CameraPillDebugScenario.INCOMING_EXPAND)

                        R.id.cameraPillDebugOtp ->
                            runCameraPillDebug(view, CameraPillDebugScenario.OTP_RECEIVED)

                        R.id.cameraPillDebugOtpCopied ->
                            runCameraPillDebug(view, CameraPillDebugScenario.OTP_COPIED)

                        R.id.cameraPillDebugQuickReply ->
                            runCameraPillDebug(view, CameraPillDebugScenario.QUICK_REPLY_CARD)

                        R.id.cameraPillDebugHide ->
                            runCameraPillDebug(view, CameraPillDebugScenario.HIDE)

                        R.id.cameraPillDebugSlowAnim -> view.onCameraPillSlowAnimToggled()

                        R.id.cameraPillDebugCopyDiag -> {
                            val act = view.hostActivity() ?: return@subscribe
                            cameraPillDebugHarness.ensureHost(act)
                            CameraCutoutDiagnostics.copyFromAbout(act)
                        }

                        R.id.cameraPillDebugPlayAll -> {
                            val act = view.hostActivity() ?: return@subscribe
                            cameraPillDebugHarness.playFullSequence(act)
                        }
                    }
                }
    }

    private fun runCameraPillDebug(view: AboutView, scenario: CameraPillDebugScenario) {
        val act = view.hostActivity() ?: return
        cameraPillDebugHarness.runScenario(act, scenario)
    }

}