/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.test

import android.app.Application
import android.provider.Telephony
import dev.octoshrimpy.quik.migration.QkRealmMigration
import dev.octoshrimpy.quik.model.Contact
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import dev.octoshrimpy.quik.model.Recipient
import io.realm.Realm
import io.realm.RealmConfiguration

object MaquetteRealmSupport {

    fun initInMemory(app: Application) {
        Realm.init(app)
        Realm.setDefaultConfiguration(
            RealmConfiguration.Builder()
                .inMemory()
                .name("maquette_${System.nanoTime()}")
                .schemaVersion(QkRealmMigration.SCHEMA_VERSION)
                .build(),
        )
    }

    object Camille {
        const val THREAD_ID = 83_100L
        const val DISPLAY_NAME = "Camille Roux"
    }

  object DockUnread {
        const val THREAD_ID = 83_200L
    }

    fun seedCamilleThreadWithMmsImage() {
        Realm.getDefaultInstance().use { realm ->
            realm.executeTransaction { tx ->
                tx.deleteAll()
                val contact = tx.createObject(Contact::class.java, 83_001L).apply {
                    name = Camille.DISPLAY_NAME
                }
                val recipient = tx.createObject(Recipient::class.java, 83_002L).apply {
                    address = "+33612345678"
                    this.contact = contact
                }
                val conv = tx.createObject(Conversation::class.java, Camille.THREAD_ID).apply {
                    recipients.add(recipient)
                    inboxBucket = InboxBucket.PEOPLE.persistedValue
                }
                val text = tx.createObject(Message::class.java, 83_110L).apply {
                    threadId = Camille.THREAD_ID
                    type = Message.TYPE_SMS
                    boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
                    date = 1_700_000_000_000L
                    body = "On se retrouve demain au café de la gare ?"
                    read = true
                }
                val mms = tx.createObject(Message::class.java, 83_120L).apply {
                    threadId = Camille.THREAD_ID
                    type = Message.TYPE_MMS
                    boxId = Telephony.Mms.MESSAGE_BOX_INBOX
                    date = 1_700_000_100_000L
                    body = "Photo du salon — bnb-dinan."
                    read = true
                }
                mms.parts.add(
                    tx.createObject(MmsPart::class.java, 83_121L).apply {
                        messageId = 83_120L
                        type = "image/jpeg"
                        name = "bnb-dinan-salon.jpg"
                    },
                )
                conv.lastMessage = mms
                text.threadId = Camille.THREAD_ID
            }
        }
    }

    fun seedPersonnesUnreadForDockBadge() {
        Realm.getDefaultInstance().use { realm ->
            realm.executeTransaction { tx ->
                val contact = tx.createObject(Contact::class.java, 83_201L).apply {
                    name = "Julien Moreau"
                }
                val recipient = tx.createObject(Recipient::class.java, 83_202L).apply {
                    address = "+33698765432"
                    this.contact = contact
                }
                val conv = tx.createObject(Conversation::class.java, DockUnread.THREAD_ID).apply {
                    recipients.add(recipient)
                    inboxBucket = InboxBucket.PEOPLE.persistedValue
                }
                val unread = tx.createObject(Message::class.java, 83_210L).apply {
                    threadId = DockUnread.THREAD_ID
                    type = Message.TYPE_SMS
                    boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
                    date = System.currentTimeMillis()
                    body = "Je confirme la visite du gîte demain matin."
                    read = false
                }
                conv.lastMessage = unread
            }
        }
    }
}