/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.test

import android.content.Context
import android.os.Build
import io.realm.Realm
import org.robolectric.util.ReflectionHelpers

/** Prépare l'ABI hôte x86_64 puis [Realm.init] (ReLinker + nativeruntime Robolectric). */
object RealmRobolectricNative {

    fun initRealm(context: Context) {
        prepareHostAbi()
        Realm.init(context)
    }

    private fun prepareHostAbi() {
        ReflectionHelpers.setStaticField(Build::class.java, "SUPPORTED_ABIS", arrayOf("x86_64"))
        ReflectionHelpers.setStaticField(Build::class.java, "CPU_ABI", "x86_64")
    }
}