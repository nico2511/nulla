/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

object EdgeToEdgeScrollPolicy {

    /** Lists above [NullaDockView] already clear the nav bar — no extra bottom inset on the list. */
    fun appliesRecyclerBottomInset(hasNullaDock: Boolean): Boolean = !hasNullaDock
}