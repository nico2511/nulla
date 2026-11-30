/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.util

import android.provider.Telephony.Mms
import android.provider.Telephony.Sms
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.Message
import io.realm.RealmQuery

/**
 * Conversations non lues ou dont le dernier message est entrant (en attente de réponse).
 */
object MaintenantQueries {

    fun RealmQuery<Conversation>.filterMaintenant(): RealmQuery<Conversation> =
        beginGroup()
            .equalTo("lastMessage.read", false)
            .or()
            .beginGroup()
            .beginGroup()
            .equalTo("lastMessage.type", Message.TYPE_MMS)
            .beginGroup()
            .equalTo("lastMessage.boxId", Mms.MESSAGE_BOX_INBOX)
            .or()
            .equalTo("lastMessage.boxId", Mms.MESSAGE_BOX_ALL)
            .endGroup()
            .endGroup()
            .or()
            .beginGroup()
            .equalTo("lastMessage.type", Message.TYPE_SMS)
            .beginGroup()
            .equalTo("lastMessage.boxId", Sms.MESSAGE_TYPE_INBOX)
            .or()
            .equalTo("lastMessage.boxId", Sms.MESSAGE_TYPE_ALL)
            .endGroup()
            .endGroup()
            .endGroup()
            .endGroup()
}