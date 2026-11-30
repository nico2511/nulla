/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.interactor

import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.repository.ConversationRepository
import io.reactivex.Flowable
import javax.inject.Inject

class SetConversationInboxBucket @Inject constructor(
    private val conversationRepo: ConversationRepository,
) : Interactor<SetConversationInboxBucket.Params>() {

    data class Params(val conversationIds: List<Long>, val bucket: InboxBucket)

    override fun buildObservable(params: Params): Flowable<*> =
        conversationRepo.setInboxBucketOverride(params.conversationIds, params.bucket)
            .andThen(Flowable.just(Unit))
}