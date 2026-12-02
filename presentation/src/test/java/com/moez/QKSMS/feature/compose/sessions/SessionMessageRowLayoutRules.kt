/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

object SessionMessageRowLayoutRules {

    fun assertBodyReadable(rowRoot: View, expectedSnippet: String) {
        val body = rowRoot.findViewById<TextView>(R.id.body)
        assertTrue("body visible", body.isVisible)
        assertTrue("body text non vide", body.text.isNotBlank())
        assertTrue("body contient «$expectedSnippet»", body.text.contains(expectedSnippet))
        assertTrue("body alpha", body.alpha > 0.9f)
        val color = body.currentTextColor
        assertTrue("body color opaque", Color.alpha(color) > 200)
        assertTrue("body pas transparent", Color.alpha(color) > 0)
        body.measure(
            View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        assertTrue("body min 1 ligne (h=${body.measuredHeight})", body.measuredHeight >= body.textSize.toInt())
    }

    fun assertNodeNotOverTimestamp(rowRoot: View, density: Float) {
        val timestamp = rowRoot.findViewById<TextView>(R.id.timestamp)
        val gutter = rowRoot.findViewById<View>(R.id.sessionAxisGutter)
        val node = rowRoot.findViewById<View>(R.id.sessionAxisNode)
        if (!node.isVisible) return
        val marginEndPx = (56 * density).toInt()
        assertTrue(
            "gutter (${gutter.left}) commence après marge heure (~$marginEndPx)",
            gutter.left >= marginEndPx - 2,
        )
        val nodeLeftInRow = gutter.left + node.left
        assertFalse(
            "nœud chevauche horizontalement le timestamp",
            nodeLeftInRow < timestamp.right && nodeLeftInRow + node.width > timestamp.left,
        )
    }

    fun assertMetersHidden(rowRoot: View) {
        listOf(R.id.meter1, R.id.meter2, R.id.meter3, R.id.status).forEach { id ->
            val v = rowRoot.findViewById<View>(id)
            assertFalse("view $id hidden", v.isVisible)
        }
    }
}