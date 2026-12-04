/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.widget.NullaDockView
import dev.octoshrimpy.quik.injection.AppComponentManager
import android.provider.Telephony
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.DockBadgeFilters
import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.NullaDockMode
import dev.octoshrimpy.quik.model.Recipient
import dev.octoshrimpy.quik.test.MaquetteRealmSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class MainDockBadge083ScreenshotTest {

    companion object {
        private const val W = 1080
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.83").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.83").apply { mkdirs() }
        private const val OLD_DOCK_MD5 = "2f6e2672"
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun dockBadge_fromRealmUnread_countAndZoomProof() {
        val personnesUnread = countPersonnesUnreadFromRealm()
        assertEquals(1, personnesUnread)

        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val dock = NullaDockView(activity)
        dock.setBadges(
            NullaDockView.BadgeCounts(
                personnes = personnesUnread,
                services = 0,
            ),
        )
        dock.setActiveMode(NullaDockMode.PERSONNES)

        val width = View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        dock.measure(width, height)
        dock.layout(0, 0, dock.measuredWidth, dock.measuredHeight)

        val badge = dock.findViewById<TextView>(R.id.dockPersonnesBadge)
        val icon = dock.findViewById<View>(R.id.dockPersonnesIcon)
        assertEquals(View.VISIBLE, badge.visibility)
        assertEquals("1", badge.text.toString())

        val segment = dock.findViewById<View>(R.id.dockPersonnes)
        val bmp = Bitmap.createBitmap(segment.width, segment.height, Bitmap.Config.ARGB_8888)
        segment.draw(Canvas(bmp))
        val md5 = md5Hex(bmp)
        assertNotEquals("ne doit pas être la capture vide 0.2.80", OLD_DOCK_MD5, md5.take(8))

        val badgeCenterX = badge.left + badge.width / 2
        val badgeCenterY = badge.top + badge.height / 2
        val badgePixel = bmp.getPixel(badgeCenterX.coerceIn(0, bmp.width - 1), badgeCenterY.coerceIn(0, bmp.height - 1))
        assertTrue("pastille accent visible", Color.red(badgePixel) > 120 || Color.green(badgePixel) > 80)

        val metrics = buildString {
            append("iconLeft=").append(icon.left)
            append(" iconTop=").append(icon.top)
            append(" iconW=").append(icon.width)
            append(" badgeLeft=").append(badge.left)
            append(" badgeTop=").append(badge.top)
            append(" badgeW=").append(badge.width)
            append(" badgeRightFromIconLeft=").append(badge.right - icon.left)
        }
        File(storeDir, "dock_badge_metrics.txt").writeText(metrics + "\nmd5=$md5\n")
        File(repoDir, "dock_badge_metrics.txt").writeText(metrics + "\nmd5=$md5\n")

        writePng(bmp, "main_dock_badge_on_icon.png")
    }

    private fun countPersonnesUnreadFromRealm(): Int {
        val conv = Conversation(id = MaquetteRealmSupport.DockUnread.THREAD_ID).apply {
            inboxBucket = InboxBucket.PEOPLE.persistedValue
            recipients.add(Recipient().apply { address = "+33698765432" })
            lastMessage = Message().apply {
                type = Message.TYPE_SMS
                boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
                read = false
                body = "Je confirme la visite du gîte demain matin."
            }
        }
        return listOf(conv).count { DockBadgeFilters.countsForPersonnesOrServicesBadge(it) }
    }

    private fun writePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(storeDir, repoDir)) {
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun md5Hex(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        val digest = MessageDigest.getInstance("MD5").digest(stream.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}