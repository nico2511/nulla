/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import java.util.Locale
import java.util.regex.Pattern

/**
 * Avis de livraison passés : l'heure indique quand c'est arrivé, pas un RDV futur.
 */
object OnDeviceDeliveryGuards {

    private val FR = Locale.FRANCE

    private val DELIVERY_CONTEXT = Pattern.compile(
        "(?i)\\b(colis|livraison|amazon|relais|expédition|délivré|délivrance|chronopost|mondial\\s+relay)\\b",
    )

    private val PAST_DELIVERY = Pattern.compile(
        "(?i)\\b(" +
            "a été livré|a été livrée|été livré|été livrée|" +
            "a été laissé|a été laissée|été laissé|été laissée|" +
            "a été déposé|a été déposée|livré aujourd|livrée aujourd|" +
            "livré ce|livrée ce|vous a été livré|votre colis a été" +
            ")\\b",
    )

    private val RDV_HINT = Pattern.compile("(?i)\\b(rdv|rendez-vous|retrouv|consultation|doctolib)\\b")

    fun suppressesFutureAppointment(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase(FR)
        val delivery = DELIVERY_CONTEXT.matcher(text).find() ||
            lower.contains("colis") ||
            lower.contains("livré") ||
            lower.contains("laissé")
        if (!delivery) return false
        if (!RDV_HINT.matcher(text).find()) return true
        return PAST_DELIVERY.matcher(text).find() ||
            (lower.contains("aujourd'hui") && (lower.contains("livré") || lower.contains("laissé")))
    }
}