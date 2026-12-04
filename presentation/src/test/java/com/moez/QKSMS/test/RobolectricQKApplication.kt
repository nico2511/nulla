/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.test

import dev.octoshrimpy.quik.common.QKApplication
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
/** Dagger minimal pour [ComposeActivity] Robolectric — Realm initialisé dans le test @Before. */
class RobolectricQKApplication : QKApplication() {

    override fun onCreate() {
        NullaCrashReporter.installEarly(this)
        AppComponentManager.init(this)
        appComponent.inject(this)
    }
}