/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.graphics.drawable.LayerDrawable
import android.view.LayoutInflater
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class IncomingBubbleStripeRobolectricTest {

  @Before
  fun initDaggerForWidgets() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
  }

  @Test
  fun incomingRamsBubble_hasNoInnerGrayRailLayer() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    activity.setTheme(R.style.AppTheme)
    val row = LayoutInflater.from(activity).inflate(R.layout.message_list_item_in, null, false)
    val bubble = row.findViewById<android.view.View>(R.id.bubble)
    val body = row.findViewById<TextView>(R.id.body)
    bubble.setBackgroundResource(R.drawable.message_in_rams)
    body.text = "Bonjour"
    body.isFocusable = false
    body.setTextIsSelectable(false)

    val bg = AppCompatResources.getDrawable(activity, R.drawable.message_in_rams)!!
    val layers = (bg as LayerDrawable).numberOfLayers
    assertEquals(
      "message_in_rams must not overlay a 2dp ramsBorder rail (caused '|' before text on device)",
      1,
      layers,
    )
  }
}