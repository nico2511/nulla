/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Color
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionMessageStyle
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeOutgoingSessionInkTest {

    @Before
    fun initDagger() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    @Test
    fun sessionsLayout_outgoingInk_darkOnPaper_notBubbleCream() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        ctx.setTheme(R.style.AppTheme)
        val view = View.inflate(ctx, R.layout.message_list_item_out, null)
        val binding = MessageListItemOutBinding.bind(view)
        binding.body.text = "Parfait, je note le code."
        ThreadSessionMessageStyle.applyOutgoing(
            binding,
            ThreadSessionEngine.MessageChrome(
                marginLabel = "18:19",
                showAxisNode = true,
                axisIsMe = true,
                showOutgoingRule = true,
                showOutgoingShortDash = false,
                showIncomingGroupRule = false,
                showAuthorLabel = false,
                isFirstInSession = false,
                isLastInSession = false,
            ),
        )
        val bubbleCream = ctx.resolveThemeColor(R.attr.nullaBubbleOutgoingText)
        val ink = binding.body.currentTextColor
        assertTrue("couleur bulle (#${Integer.toHexString(bubbleCream)})", Color.red(bubbleCream) > 200)
        assertTrue("encre trop claire #${Integer.toHexString(ink)}", Color.red(ink) < 60)
        assertTrue(ink != bubbleCream)
    }

    @Test
    @Config(qualifiers = "night")
    fun sessionsLayout_outgoingInk_graphiteNight() {
        val ctx = RuntimeEnvironment.getApplication()
        ctx.setTheme(R.style.AppTheme_Graphite)
        val view = View.inflate(ctx, R.layout.message_list_item_out, null)
        val binding = MessageListItemOutBinding.bind(view)
        binding.body.text = "OK pour jeudi."
        val chrome = ThreadSessionEngine.MessageChrome(
            marginLabel = "18:21",
            showAxisNode = true,
            axisIsMe = true,
            showOutgoingRule = false,
            showOutgoingShortDash = true,
            showIncomingGroupRule = false,
            showAuthorLabel = false,
            isFirstInSession = false,
            isLastInSession = false,
        )
        ThreadSessionMessageStyle.applyOutgoing(binding, chrome)
        val ink = binding.body.currentTextColor
        assertTrue("graphite clair #${Integer.toHexString(ink)}", Color.red(ink) > 200)
    }
}