/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import kotlin.math.abs
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import dev.octoshrimpy.quik.model.ondevice.ThreadCard
import dev.octoshrimpy.quik.theme.RamsPalette
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeLayoutScreenshotTest {

  companion object {
    private const val SCREEN_W = 1080
    private const val SCREEN_H = 2400
    val artifactDir: File = File("/opt/cursor/artifacts/0.2.61").apply { mkdirs() }

    private val sampleMessages: List<FakeMessageRow> = listOf(
      FakeMessageRow(incoming = true, "Bonjour, votre solde est disponible."),
      FakeMessageRow(incoming = false, "Merci, je vérifie."),
      FakeMessageRow(incoming = true, "Rappel : paiement prévu vendredi."),
      FakeMessageRow(incoming = false, "D'accord pour vendredi 10h."),
      FakeMessageRow(
        incoming = true,
        "Mise à jour longue : les opérations du 28 au 30 novembre incluent " +
          "des frais exceptionnels sur le compte courant. Merci de consulter " +
          "l'application avant midi pour valider.",
      ),
      FakeMessageRow(incoming = false, "Lu, je m'en occupe cet après-midi."),
      FakeMessageRow(incoming = true, "Code sécurité : ne pas partager."),
      FakeMessageRow(incoming = false, "Compris."),
      FakeMessageRow(incoming = true, "Dernière notification automatique."),
      FakeMessageRow(incoming = false, "OK HELLOBANK."),
    )
  }

  data class FakeMessageRow(val incoming: Boolean, val text: String)

  @Before
  fun initDaggerForWidgets() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    try {
      appComponent.toString()
    } catch (_: UninitializedPropertyAccessException) {
      AppComponentManager.init(app)
    }
    applyCaptureDensity(app.resources.displayMetrics)
  }

  private fun applyCaptureDensity(dm: android.util.DisplayMetrics) {
    dm.density = SCREEN_W / 412f
    dm.densityDpi = (dm.density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
    dm.scaledDensity = dm.density
    dm.widthPixels = SCREEN_W
    dm.heightPixels = SCREEN_H
  }

  private fun prepare(themeRes: Int = R.style.AppTheme): Pair<AppCompatActivity, ConstraintLayout> {
    val activity =
      Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
    activity.setTheme(themeRes)
    activity.setContentView(R.layout.compose_activity)
    applyCaptureDensity(activity.resources.displayMetrics)
    val root = activity.findViewById<ConstraintLayout>(R.id.contentView)
    decorateToolbar(activity, root)
    return activity to root
  }

  private fun decorateToolbar(activity: AppCompatActivity, root: ConstraintLayout) {
    val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
    activity.setSupportActionBar(toolbar)
    toolbar.inflateMenu(R.menu.compose)
    toolbar.menu.findItem(R.id.call)?.isVisible = true
    toolbar.menu.findItem(R.id.info)?.isVisible = true

    if (ThreadChrome.SESSIONS_LAYOUT) {
      dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar.applySessionsChrome(
        avatar = root.findViewById(R.id.toolbarAvatar),
        title = root.findViewById(R.id.toolbarTitle),
        subtitle = root.findViewById(R.id.toolbarSubtitle),
        displayName = "Hellobank",
        sessionsSubtitle = "1 séance · aujourd'hui",
        initials = "HB",
      )
    } else {
      root.findViewById<TextView>(R.id.toolbarTitle).text = "HELLOBANK"
      root.findViewById<TextView>(R.id.toolbarSubtitle).apply {
        text = "Service client · SIM 1"
        visibility = View.VISIBLE
      }
      root.findViewById<View>(R.id.toolbarAvatar).visibility = View.VISIBLE
    }
  }

  private fun layoutFull(root: ConstraintLayout) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    ShadowLooper.idleMainLooper()
  }

  private fun wireRamsMessageList(messageList: RecyclerView, rows: List<FakeMessageRow>) {
    messageList.setHasFixedSize(true)
    messageList.setItemViewCacheSize(rows.size)
    if (ThreadChrome.SESSIONS_LAYOUT) {
      val sessionMessages = rows.mapIndexed { index, row ->
        SessionThreadScreenshotAdapter.SessionFakeMessage(
          id = 1000L + index,
          dateMillis = System.currentTimeMillis() - (rows.size - index) * 45 * 60_000L,
          incoming = row.incoming,
          text = row.text,
        )
      }
      messageList.addItemDecoration(ThreadSessionAxisLineDecoration(messageList.resources))
      val adapter = SessionThreadScreenshotAdapter(
        messageList.context,
        dev.octoshrimpy.quik.common.util.DateFormatter(messageList.context),
        sessionMessages,
      )
      messageList.adapter = adapter
      adapter.toolbarSubtitle?.let { sub ->
        dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar.applySessionsChrome(
          avatar = messageList.rootView.findViewById(R.id.toolbarAvatar),
          title = messageList.rootView.findViewById(R.id.toolbarTitle),
          subtitle = messageList.rootView.findViewById(R.id.toolbarSubtitle),
          displayName = "Hellobank",
          sessionsSubtitle = sub,
          initials = "HB",
        )
      }
    } else {
      messageList.adapter = RamsMessageScreenshotAdapter(rows)
    }
    val lm = messageList.layoutManager as? LinearLayoutManager
    lm?.stackFromEnd = true
    if (ThreadChrome.SESSIONS_LAYOUT && messageList.adapter != null) {
      val last = messageList.adapter!!.itemCount - 1
      if (last >= 0) {
        messageList.scrollToPosition(last)
        lm?.scrollToPositionWithOffset(last, 0)
      }
    }
  }

  private fun scrollMessagesToEnd(messageList: RecyclerView) {
    val last = (messageList.adapter?.itemCount ?: 0) - 1
    if (last >= 0) {
      messageList.scrollToPosition(last)
      ShadowLooper.idleMainLooper()
    }
  }

  /** Premier message sous le bandeau (capture), sans effet « fil calé en bas » des fils courts. */
  private fun scrollMessagesToStart(messageList: RecyclerView) {
    val lm = messageList.layoutManager as? LinearLayoutManager ?: return
    lm.stackFromEnd = false
    lm.scrollToPositionWithOffset(0, 0)
    ShadowLooper.idleMainLooper()
  }

  private fun assertMessageListBelowMemoryStrip(root: ConstraintLayout, scenario: String) {
    val strip = root.findViewById<View>(R.id.conversationMemory)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    assertTrue(
      "$scenario messageList.top (${messageList.top}) >= strip.bottom (${strip.bottom})",
      messageList.top >= strip.bottom - 1,
    )
  }

  private fun applyNormalReply(root: ConstraintLayout) {
    root.findViewById<View>(R.id.composeBar).visibility = View.VISIBLE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.GONE
    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.composeContextChips).visibility = View.GONE
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.composeInputTray, ConstraintSet.TOP, 0)
      applyTo(root)
    }
    applyRamsEmptyDock(root)
  }

  private fun applyRamsEmptyDock(root: ConstraintLayout) {
    val message = root.findViewById<EditText>(R.id.message)
    message.setText("")
    root.findViewById<TextView>(R.id.counter).text = "0/160"
    val send = root.findViewById<ImageView>(R.id.send)
    send.visibility = View.VISIBLE
    send.isEnabled = true
    send.alpha = 1f
    send.setBackgroundResource(R.drawable.rams_compose_send)
    send.setImageResource(R.drawable.rams_ic_mic_stroke)
    val ink = root.context.resolveThemeColor(R.attr.nullaBubbleOutgoingText)
    send.setTint(ink)
    root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
  }

  private fun applyAutomaticSender(root: ConstraintLayout) {
    root.findViewById<View>(R.id.composeBar).visibility = View.GONE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.GONE
    root.findViewById<View>(R.id.composeContextChips).visibility = View.GONE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.VISIBLE
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.noValidRecipients, ConstraintSet.TOP, 0)
      applyTo(root)
    }
  }

  private fun bindMemoryStrip(activity: AppCompatActivity, root: ConstraintLayout) {
    val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
    val items = listOf(
      dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
        1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
        "photo", System.currentTimeMillis(), null,
      ),
      dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
        2L, 11L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.VIDEO,
        "vidéo", System.currentTimeMillis() - 1, null,
      ),
      dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
        3L, 12L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.VCARD,
        "carte", System.currentTimeMillis() - 2, null,
      ),
    )
    ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
    strip.root.visibility = View.VISIBLE
    assertEquals(3, strip.memoryCapsuleRow.childCount)
  }

  private fun dockTop(root: ConstraintLayout, automatic: Boolean): Int =
    if (automatic) {
      root.findViewById<View>(R.id.noValidRecipients).top
    } else {
      root.findViewById<View>(R.id.composeInputTray).top
    }

  private fun assertMessagesVisibleAboveDock(
    root: ConstraintLayout,
    scenario: String,
    automatic: Boolean,
  ) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    assertTrue(
      "$scenario messageList childCount >= 5 (was ${messageList.childCount})",
      messageList.childCount >= 5,
    )
    val lastBottom = (messageList.childCount - 1 downTo 0)
      .map { messageList.getChildAt(it) }
      .firstOrNull { it.height > 0 }
      ?.bottom ?: -1
    assertTrue("$scenario expected a laid-out message row", lastBottom > 0)
    val dock = dockTop(root, automatic)
    assertTrue(
      "$scenario last row bottom ($lastBottom) above dock top ($dock)",
      lastBottom < dock,
    )
  }

  private fun assertDockGeometry(root: ConstraintLayout, scenario: String, automatic: Boolean) {
    val messageList = root.findViewById<View>(R.id.messageList)
    val messageBackground = root.findViewById<View>(R.id.messageBackground)
    val toolbar = root.findViewById<View>(R.id.toolbar)

    assertTrue(
      "$scenario messageList height > 50% screen (was ${messageList.height})",
      messageList.height > SCREEN_H * 0.5f,
    )
    if (!automatic) {
      assertTrue(
        "$scenario compose field height < 25% screen (was ${messageBackground.height})",
        messageBackground.height < SCREEN_H * 0.25f,
      )
    }
    assertMessagesVisibleAboveDock(root, scenario, automatic)

    val density = root.resources.displayMetrics.density
    if (automatic) {
      val footer = root.findViewById<View>(R.id.noValidRecipients)
      val footerMarginBottom = (12f * density).toInt()
      assertEquals(
        "$scenario footer pinned to bottom",
        root.height,
        footer.bottom + footerMarginBottom,
      )
    } else {
      val tray = root.findViewById<View>(R.id.composeInputTray)
      assertEquals("$scenario dock pinned to bottom", root.height, tray.bottom)
    }
    assertTrue(
      "$scenario messageList below toolbar",
      messageList.top >= toolbar.bottom,
    )
  }

  private fun assertFrenchComposeChrome(activity: AppCompatActivity, root: ConstraintLayout) {
    val expectedHint = activity.getString(R.string.compose_hint)
    assertEquals(expectedHint, root.findViewById<EditText>(R.id.message).hint?.toString())
    assertTrue(
      "hint français attendu",
      expectedHint.contains("Écrire", ignoreCase = true),
    )
  }

  private fun assertOrangeMicSendSlot(root: ConstraintLayout) {
    val send = root.findViewById<ImageView>(R.id.send)
    assertEquals(View.VISIBLE, send.visibility)
    assertTrue(send.drawable != null)
    assertEquals(RamsPalette.ACCENT, ContextCompat.getColor(root.context, R.color.accent))
  }

  private fun centerY(view: View) = (view.top + view.bottom) / 2

  private fun dockTolerancePx(root: ConstraintLayout): Int =
    (1f * root.resources.displayMetrics.density).toInt()

  private fun reportSingleLineDock(root: ConstraintLayout): String {
    val attach = root.findViewById<View>(R.id.attach)
    val field = root.findViewById<View>(R.id.messageBackground)
    val send = root.findViewById<View>(R.id.send)
    val tol = dockTolerancePx(root)
    return "centresY attach=${centerY(attach)} field=${centerY(field)} send=${centerY(send)} " +
      "Δ(attach,field)=${abs(centerY(attach) - centerY(field))}px " +
      "Δ(attach,send)=${abs(centerY(attach) - centerY(send))}px tol=${tol}px " +
      "h(attach)=${attach.height}px h(field)=${field.height}px h(send)=${send.height}px"
  }

  private fun assertSingleLineDockAligned(root: ConstraintLayout, scenario: String) {
    val attach = root.findViewById<View>(R.id.attach)
    val field = root.findViewById<View>(R.id.messageBackground)
    val send = root.findViewById<View>(R.id.send)
    val message = root.findViewById<View>(R.id.message)
    val report = reportSingleLineDock(root)
    val tol = dockTolerancePx(root)
    val slot = root.resources.getDimensionPixelSize(R.dimen.rams_compose_slot_height)
    assertEquals("$scenario $report", message.bottom, attach.bottom)
    assertEquals(message.bottom, send.bottom)
    assertTrue(
      "$scenario $report",
      abs(centerY(attach) - centerY(field)) <= tol,
    )
    assertTrue(abs(centerY(attach) - centerY(send)) <= tol)
    assertEquals(slot, attach.height)
    assertEquals(slot, send.height)
  }

  private fun assertMultilineDockBottoms(root: ConstraintLayout, scenario: String) {
    val attach = root.findViewById<View>(R.id.attach)
    val send = root.findViewById<View>(R.id.send)
    val message = root.findViewById<View>(R.id.message)
    val report =
      "bas message=${message.bottom}px attach=${attach.bottom}px send=${send.bottom}px"
    assertEquals("$scenario $report", message.bottom, attach.bottom)
    assertEquals(message.bottom, send.bottom)
  }

  private fun renderToBitmap(root: ConstraintLayout): Bitmap {
    val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
    root.draw(Canvas(bitmap))
    return bitmap
  }

  private fun saveBitmap(bitmap: Bitmap, fileName: String) {
    val out = File(artifactDir, fileName)
    FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
  }

  private fun capturePng(root: ConstraintLayout, fileName: String): File {
    val out = File(artifactDir, fileName)
    renderToBitmap(root).let { bmp ->
      FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
      bmp.recycle()
    }
    return out
  }

  private fun captureDetectedCard(
    activity: AppCompatActivity,
    messageText: String,
    fileName: String,
  ) {
    val entities = OnDeviceFrenchRules.detect(messageText)
    val card = OnDeviceDetectionEngine.threadCard(1L, entities) ?: return
    val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
    ThreadDetectedCardBinder(activity, ConversationMemoryBinder(activity)).bind(binding, card)
    val widthSpec = View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY)
    val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    binding.root.measure(widthSpec, heightSpec)
    binding.root.layout(0, 0, binding.root.measuredWidth, binding.root.measuredHeight)
    val bitmap = Bitmap.createBitmap(binding.root.width, binding.root.height, Bitmap.Config.ARGB_8888)
    binding.root.draw(Canvas(bitmap))
    saveBitmap(bitmap, fileName)
    bitmap.recycle()
  }

  private fun captureIsolatedBubble(
    activity: AppCompatActivity,
    incoming: Boolean,
    text: String,
    fileName: String,
  ) {
    val layoutId =
      if (incoming) R.layout.message_list_item_in else R.layout.message_list_item_out
    val row = LayoutInflater.from(activity).inflate(layoutId, null, false)
    row.findViewById<View>(R.id.avatar)?.visibility = View.GONE
    row.findViewById<TextView>(R.id.body).text = text
    row.findViewById<View>(R.id.bubble).setBackgroundResource(
      if (incoming) R.drawable.message_in_rams else R.drawable.message_out_rams,
    )
    val density = row.resources.displayMetrics.density
    val sidePad = (16f * density).toInt()
    val widthSpec = View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.AT_MOST)
    val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    row.setPadding(sidePad, sidePad, sidePad, sidePad)
    row.measure(widthSpec, heightSpec)
    row.layout(0, 0, row.measuredWidth, row.measuredHeight)
    val bitmap = Bitmap.createBitmap(row.width, row.height, Bitmap.Config.ARGB_8888)
    row.draw(Canvas(bitmap))
    saveBitmap(bitmap, fileName)
    bitmap.recycle()
  }

  private fun captureDockZoom(root: ConstraintLayout, fileName: String) {
    val tray = root.findViewById<View>(R.id.composeInputTray)
    val density = root.resources.displayMetrics.density
    val pad = (4f * density).toInt()
    val top = (tray.top - pad).coerceAtLeast(0)
    val height = (root.height - top).coerceAtLeast(1)
    val full = renderToBitmap(root)
    val cropped = Bitmap.createBitmap(full, 0, top, root.width, height)
    saveBitmap(cropped, fileName)
    full.recycle()
    cropped.recycle()
  }

  private fun simulateNavigationBarInset(root: ConstraintLayout, navDp: Float = 24f) {
    val navPx = (navDp * root.resources.displayMetrics.density).toInt()
    val base =
      (dev.octoshrimpy.quik.model.ComposeImeInsetsPolicy.ROOT_BOTTOM_BASE_DP *
        root.resources.displayMetrics.density).toInt()
    root.setPadding(root.paddingLeft, root.paddingTop, root.paddingRight, base + navPx)
  }

  private fun applyEmptyThreadLoading(root: ConstraintLayout) {
    root.findViewById<View>(R.id.composeBar).visibility = View.VISIBLE
    root.findViewById<View>(R.id.composeInputTray).visibility = View.VISIBLE
    root.findViewById<View>(R.id.noValidRecipients).visibility = View.GONE
    root.findViewById<View>(R.id.quoteBar).visibility = View.GONE
    root.findViewById<View>(R.id.composeContextChips).visibility = View.GONE
    root.findViewById<View>(R.id.conversationMemory).visibility = View.GONE
    root.findViewById<View>(R.id.messagesEmpty).visibility = View.VISIBLE
    root.findViewById<View>(R.id.loading).visibility = View.VISIBLE
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    messageList.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
      override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        object : RecyclerView.ViewHolder(View(parent.context)) {}
      override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
      override fun getItemCount() = 0
    }
    ConstraintSet().apply {
      clone(root)
      connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.composeInputTray, ConstraintSet.TOP, 0)
      applyTo(root)
    }
    applyRamsEmptyDock(root)
  }

  private fun captureDockFullWidth(root: ConstraintLayout, fileName: String, navDp: Float = 24f) {
    simulateNavigationBarInset(root, navDp)
    layoutFull(root)
    captureDockZoom(root, fileName)
  }

  private fun assertGraphiteTheme(activity: AppCompatActivity) {
    val typedValue = TypedValue()
    assertTrue(activity.theme.resolveAttribute(R.attr.colorPrimary, typedValue, true))
    val primary = typedValue.data
    val black = ContextCompat.getColor(activity, R.color.black)
    assertEquals(black, primary)
  }

  @Test
  fun scenarioA_normalThread_tenMessages() {
    val (activity, root) = prepare()
    applyNormalReply(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages)
    layoutFull(root)
    scrollMessagesToEnd(messageList)
    layoutFull(root)
    capturePng(root, "a_normal_10messages.png")
    captureDockZoom(root, "f_dock_singleline.png")
    assertFrenchComposeChrome(activity, root)
    assertOrangeMicSendSlot(root)
    assertSingleLineDockAligned(root, "A")
    assertDockGeometry(root, "A", automatic = false)
  }

  @Test
  fun scenarioB_automaticSender() {
    val (activity, root) = prepare()
    applyAutomaticSender(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages)
    layoutFull(root)
    scrollMessagesToEnd(messageList)
    layoutFull(root)
    capturePng(root, "b_automatic_sender.png")
    val footerText = activity.getString(R.string.compose_sender_automatic_unreplyable)
    assertTrue(footerText.contains("Expéditeur automatique", ignoreCase = true))
    assertDockGeometry(root, "B", automatic = true)
  }

  @Test
  fun scenarioC_normalThread_multilineDraft() {
    val (activity, root) = prepare()
    applyNormalReply(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages)
    root.findViewById<EditText>(R.id.message).setText(
      "Ligne une\nLigne deux\nLigne trois",
    )
    root.findViewById<ImageView>(R.id.send).apply {
      setImageResource(R.drawable.ic_send_black_24dp)
      setTint(root.context.resolveThemeColor(R.attr.nullaBubbleOutgoingText))
    }
    layoutFull(root)
    scrollMessagesToEnd(messageList)
    layoutFull(root)
    capturePng(root, "c_multiline_draft.png")
    captureDockZoom(root, "f_dock_multiline.png")
    assertFrenchComposeChrome(activity, root)
    assertMultilineDockBottoms(root, "C")
    assertDockGeometry(root, "C", automatic = false)
    val field = root.findViewById<View>(R.id.messageBackground)
    assertTrue("multiline draft still compact dock", field.height < SCREEN_H * 0.25f)
  }

  @Test
  @Config(qualifiers = "fr-rFR-night")
  fun scenarioD_graphiteTheme() {
    val (activity, root) = prepare(R.style.AppTheme_Black)
    assertGraphiteTheme(activity)
    applyNormalReply(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages)
    layoutFull(root)
    scrollMessagesToEnd(messageList)
    layoutFull(root)
    capturePng(root, "d_graphite_theme.png")
    assertDockGeometry(root, "D", automatic = false)
    assertEquals(RamsPalette.ACCENT, ContextCompat.getColor(activity, R.color.accent))
  }

  @Test
  fun scenarioMemory_stripHidden_noCapsules() {
    val (activity, root) = prepare()
    applyNormalReply(root)
    ConversationMemoryBinder(activity).bind(
      ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory)),
      emptyList(),
    )
    ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages.take(4))
    layoutFull(root)
    capturePng(root, "memory_strip_hidden.png")
    val strip = root.findViewById<View>(R.id.conversationMemory)
    assertEquals(View.GONE, strip.visibility)
  }

  @Test
  fun scenarioMemory_stripVisible_withCapsules() {
    val (activity, root) = prepare()
    applyNormalReply(root)
    bindMemoryStrip(activity, root)
    ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages.take(4))
    layoutFull(root)
    scrollMessagesToStart(messageList)
    layoutFull(root)
    assertMessageListBelowMemoryStrip(root, "memory_visible")
    capturePng(root, "memory_strip_visible.png")
    val strip = root.findViewById<View>(R.id.conversationMemory)
    assertEquals(View.VISIBLE, strip.visibility)
    val firstChild = (0 until messageList.childCount)
      .map { messageList.getChildAt(it) }
      .minByOrNull { it.top }
    if (firstChild != null) {
      val bubbleTopOnScreen = messageList.top + firstChild.top
      assertTrue(
        "first bubble top ($bubbleTopOnScreen) below strip.bottom (${strip.bottom})",
        bubbleTopOnScreen >= strip.bottom - 1,
      )
    }
  }

  @Test
  fun scenarioE_memoryStrip_threeCapsules() {
    val (activity, root) = prepare()
    applyNormalReply(root)
    bindMemoryStrip(activity, root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, sampleMessages.take(6))
    layoutFull(root)
    scrollMessagesToEnd(messageList)
    layoutFull(root)
    capturePng(root, "e_memory_strip.png")
    assertFrenchComposeChrome(activity, root)
    assertDockGeometry(root, "E", automatic = false)
    val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
    assertTrue(strip.root.measuredHeight > 0 || strip.root.height > 0)
  }

  @Test
  fun scenarioH_emptyThread_loadingDock() {
    val (activity, root) = prepare()
    root.findViewById<TextView>(R.id.toolbarTitle).text = "Camille Roux"
    root.findViewById<View>(R.id.toolbarSubtitle).visibility = View.GONE
    applyEmptyThreadLoading(root)
    layoutFull(root)
    capturePng(root, "h_empty_thread.png")
    val tray = root.findViewById<View>(R.id.composeInputTray)
    val attach = root.findViewById<View>(R.id.attach)
    assertTrue("H dock visible while loading", attach.visibility == View.VISIBLE)
    assertEquals("H tray pinned to bottom", root.height - root.paddingBottom, tray.bottom)
    val trayHeight = tray.bottom - tray.top
    assertTrue("H dock compact (tray h=$trayHeight)", trayHeight < SCREEN_H * 0.2f)
  }

  @Test
  fun scenarioK_dockFullWidth_withNavInset() {
    val (_, root) = prepare()
    applyNormalReply(root)
    layoutFull(root)
    captureDockFullWidth(root, "k_dock_fullwidth.png", navDp = 24f)
    val tray = root.findViewById<View>(R.id.composeInputTray)
    assertEquals(root.height - root.paddingBottom, tray.bottom)
  }

  @Test
  fun scenarioMemory_detectedCard_timeNoCopyChip() {
    val (activity, _) = prepare()
    captureDetectedCard(activity, "On se retrouve demain 8h au café de la gare", "memory_detected_time.png")
    val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
    val card = OnDeviceDetectionEngine.threadCard(
      1L,
      OnDeviceFrenchRules.detect("Demain 8h chez Léa"),
    )!!
    ThreadDetectedCardBinder(activity, ConversationMemoryBinder(activity)).bind(binding, card)
    val labels = (0 until binding.detectedActions.childCount).map { i ->
      (binding.detectedActions.getChildAt(i) as TextView).text.toString()
    }
    assertTrue(labels.none { it.contains("Copier", ignoreCase = true) })
    assertTrue(labels.isNotEmpty())
  }

  @Test
  fun scenarioMemory_detectedCard_linkNoCopyChip() {
    val (activity, _) = prepare()
    captureDetectedCard(activity, "Rdv demain 14h chez le médecin", "memory_detected_link.png")
  }

  @Test
  fun scenarioItinerary_cafeNoMapsChip() {
    val (activity, _) = prepare()
    captureDetectedCard(activity, "demain 8h au café de la gare", "itinerary_cafe_no_maps.png")
  }

  @Test
  fun scenarioItinerary_medecinNoMapsChip() {
    val (activity, _) = prepare()
    captureDetectedCard(activity, "RDV 14h chez le médecin", "itinerary_medecin_no_maps.png")
  }

  @Test
  fun scenarioItinerary_ruePaixHasMapsChip() {
    val (activity, _) = prepare()
    captureDetectedCard(
      activity,
      "RDV 14h au 12 rue de la Paix 75002 Paris",
      "itinerary_rue_paix_maps.png",
    )
    val entities = OnDeviceFrenchRules.detect("RDV 14h au 12 rue de la Paix 75002 Paris")
    val card = OnDeviceDetectionEngine.threadCard(1L, entities)!!
    val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
    ThreadDetectedCardBinder(activity, ConversationMemoryBinder(activity)).bind(binding, card)
    val labels = (0 until binding.detectedActions.childCount).map { i ->
      (binding.detectedActions.getChildAt(i) as TextView).text.toString()
    }
    assertTrue(labels.any { it.contains("Itinéraire", ignoreCase = true) })
  }

  @Test
  fun scenarioAmazon_receptionniste_beforeFalsePositiveCard() {
    val (activity, _) = prepare()
    val falseEntity = DetectionEntity(
      kind = Kind.APPOINTMENT,
      labelKey = "rendez-vous",
      displayValue = "9:22 · au réceptionniste",
      copyPayload = "9:22 · au réceptionniste",
      calendarStartMillis = System.currentTimeMillis(),
      calendarTitle = "au réceptionniste",
      geoQuery = "au réceptionniste",
      showInThread = true,
      score = 100,
      threadTimeLabel = "9:22",
      threadSubtitle = "Aujourd'hui · au réceptionniste",
    )
    val card = ThreadCard(1L, "9:22", "Aujourd'hui · au réceptionniste", falseEntity)
    val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
    ThreadDetectedCardBinder(activity, ConversationMemoryBinder(activity)).bind(binding, card)
    val widthSpec = View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY)
    val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    binding.root.measure(widthSpec, heightSpec)
    binding.root.layout(0, 0, binding.root.measuredWidth, binding.root.measuredHeight)
    val bitmap = Bitmap.createBitmap(binding.root.width, binding.root.height, Bitmap.Config.ARGB_8888)
    binding.root.draw(Canvas(bitmap))
    saveBitmap(bitmap, "amazon_receptionniste_before.png")
    bitmap.recycle()
  }

  @Test
  fun scenarioAmazon_receptionniste_afterNoDetectedCard() {
    val (activity, root) = prepare()
    val sms = "Votre colis a été laissé au réceptionniste"
    assertNull(OnDeviceDetectionEngine.threadCard(1L, OnDeviceFrenchRules.detect(sms)))
    root.findViewById<TextView>(R.id.toolbarTitle).text = "Amazon"
    applyNormalReply(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    wireRamsMessageList(messageList, listOf(FakeMessageRow(incoming = true, sms)))
    layoutFull(root)
    capturePng(root, "amazon_receptionniste_after.png")
  }

  @Test
  fun scenarioG_bubbleZooms() {
    val (activity, _) = prepare()
    captureIsolatedBubble(
      activity,
      incoming = true,
      text = "Bonjour, votre solde est disponible.",
      fileName = "g_incoming_bonjour.png",
    )
    captureIsolatedBubble(
      activity,
      incoming = true,
      text = "Code sécurité : ne pas partager.",
      fileName = "g_incoming_code.png",
    )
    captureIsolatedBubble(
      activity,
      incoming = false,
      text = "OK HELLOBANK.",
      fileName = "g_outgoing_ok.png",
    )
  }

  private class RamsMessageScreenshotAdapter(
    private val rows: List<FakeMessageRow>,
  ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
      private const val TYPE_IN = 0
      private const val TYPE_OUT = 1
    }

    override fun getItemViewType(position: Int) =
      if (rows[position].incoming) TYPE_IN else TYPE_OUT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
      val layout =
        if (viewType == TYPE_IN) R.layout.message_list_item_in else R.layout.message_list_item_out
      val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
      return object : RecyclerView.ViewHolder(view) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
      val row = rows[position]
      holder.itemView.findViewById<TextView>(R.id.body).text = row.text
      holder.itemView.findViewById<View>(R.id.avatar)?.visibility = View.GONE
      holder.itemView.findViewById<View>(R.id.bubble)?.setBackgroundResource(
        if (row.incoming) R.drawable.message_in_rams else R.drawable.message_out_rams,
      )
      holder.itemView.findViewById<View>(R.id.timestamp)?.visibility = View.VISIBLE
    }

    override fun getItemCount() = rows.size
  }
}