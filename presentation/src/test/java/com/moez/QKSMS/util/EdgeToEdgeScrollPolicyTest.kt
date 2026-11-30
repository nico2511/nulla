package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.EdgeToEdgeScrollPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeToEdgeScrollPolicyTest {

    @Test
    fun recyclerInset_whenNoDock() {
        assertTrue(EdgeToEdgeScrollPolicy.appliesRecyclerBottomInset(hasNullaDock = false))
    }

    @Test
    fun noRecyclerInset_onMainWithDock() {
        assertFalse(EdgeToEdgeScrollPolicy.appliesRecyclerBottomInset(hasNullaDock = true))
    }
}