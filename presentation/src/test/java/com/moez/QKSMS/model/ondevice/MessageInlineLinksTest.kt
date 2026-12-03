/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageInlineLinksTest {

    @Test
    fun bareDomain_bnbDinan() {
        val text = "Voir bnb-dinan.fr/annonce pour le détail."
        val links = MessageInlineLinks.findAll(text)
        assertEquals(1, links.size)
        assertEquals("https://bnb-dinan.fr/annonce", links[0].openUri)
        assertTrue(text.substring(links[0].start, links[0].end).contains("bnb-dinan.fr"))
    }

    @Test
    fun httpsExplicit() {
        val text = "Lien https://bnb-dinan.fr ici"
        val links = MessageInlineLinks.findAll(text)
        assertEquals(1, links.size)
        assertEquals("https://bnb-dinan.fr", links[0].openUri)
    }

    @Test
    fun noLink_plainText() {
        val text = "Parfait, je note le code pour demain matin."
        assertTrue(MessageInlineLinks.findAll(text).isEmpty())
    }
}