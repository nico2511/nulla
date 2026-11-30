/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

/**
 * Bandeau **Calme** : visible seulement quand Maintenant n'a ni personne en attente (non lue)
 * ni carte OTP récente.
 */
object MaintenantCalmStripPolicy {

    fun shouldShowCalmStrip(peopleWaiting: Int, otpCardCount: Int): Boolean =
        peopleWaiting == 0 && otpCardCount == 0
}