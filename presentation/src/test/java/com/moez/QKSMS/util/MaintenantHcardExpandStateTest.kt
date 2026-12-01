/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.MaintenantHcardExpandState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenantHcardExpandStateTest {

    @Test fun toggleExpandsAndCollapses() {
        val expanded = mutableSetOf<Long>()
        assertTrue(MaintenantHcardExpandState.toggle(expanded, 42L))
        assertTrue(MaintenantHcardExpandState.isExpanded(expanded, 42L))
        assertFalse(MaintenantHcardExpandState.toggle(expanded, 42L))
        assertFalse(MaintenantHcardExpandState.isExpanded(expanded, 42L))
    }

    @Test fun renderPolicyWhenExpanded() {
        val expanded = mutableSetOf(1L)
        assertTrue(MaintenantHcardExpandState.isExpanded(expanded, 1L))
        assertFalse(MaintenantHcardExpandState.isExpanded(expanded, 2L))
    }
}