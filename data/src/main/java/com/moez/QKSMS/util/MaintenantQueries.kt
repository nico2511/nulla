/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.Conversation
import io.realm.RealmQuery

object MaintenantQueries {

    fun RealmQuery<Conversation>.filterMaintenant(): RealmQuery<Conversation> =
        equalTo("inMaintenant", true)
}