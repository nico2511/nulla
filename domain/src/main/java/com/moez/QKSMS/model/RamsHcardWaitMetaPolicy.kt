/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import java.util.concurrent.TimeUnit

object RamsHcardWaitMetaPolicy {

    fun shouldShowWaitMeta(bucket: InboxBucket): Boolean = bucket == InboxBucket.PEOPLE

    fun shouldShowWaitLabel(
        unread: Boolean,
        lastFromMe: Boolean,
        lastMessageDate: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!unread || lastFromMe) {
            return false
        }
        val minutes = TimeUnit.MILLISECONDS.toMinutes(nowMillis - lastMessageDate).coerceAtLeast(0)
        return minutes < 24 * 60
    }
}