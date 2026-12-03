/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.model.Message
import io.realm.RealmChangeListener
import io.realm.RealmResults

/**
 * Rafraîchit la galerie sur les mêmes [RealmResults] que le fil ([MessagesAdapter.data]),
 * y compris quand les parts MMS arrivent après le premier chargement async.
 */
class ConversationGalleryStripCoordinator {

    private var attached: RealmResults<Message>? = null
    private val listener = RealmChangeListener<RealmResults<Message>> { results ->
        if (results.isValid) {
            onResultsChanged?.invoke(results)
        }
    }

    var onResultsChanged: ((RealmResults<Message>) -> Unit)? = null

    fun attach(results: RealmResults<Message>?) {
        if (attached === results) return
        detach()
        attached = results
        results?.addChangeListener(listener)
        if (results != null && results.isValid) {
            onResultsChanged?.invoke(results)
        }
    }

    fun detach() {
        attached?.removeChangeListener(listener)
        attached = null
    }
}