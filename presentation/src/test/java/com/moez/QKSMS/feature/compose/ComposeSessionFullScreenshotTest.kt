/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import android.graphics.Color
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.ComposeMemoryStripChrome
import dev.octoshrimpy.quik.feature.compose.ConversationMemoryBinder
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.widget.AvatarView
import dev.octoshrimpy.quik.feature.compose.sessions.CamilleRouxSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.HellobankSessionFixture
import dev.octoshrimpy.quik.feature.compose.sessions.SessionAuthorLabelAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionReadabilityAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowFixtureAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowCaptureAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowListLayout
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowStackingAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowLayoutMetrics
import dev.octoshrimpy.quik.feature.compose.sessions.SessionThreadScreenshotAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAxisLineDecoration
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionMessageStyle
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionToolbar
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class ComposeSessionFullScreenshotTest {

  companion object {
    private const val SCREEN_W = 1080
    private const val SCREEN_H = 2400
    private const val SCREEN_H_TALL = (1830f / 412f * SCREEN_W).toInt()
    val artifactDir: File = File("/opt/cursor/artifacts/0.2.71").apply { mkdirs() }
  }

  @Before
  fun initDagger() {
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
    wireComposeToolbar(activity, root)
    return activity to root
  }

  private fun wireComposeToolbar(activity: AppCompatActivity, root: ConstraintLayout) {
    val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
    activity.setSupportActionBar(toolbar)
    activity.supportActionBar?.setDisplayHomeAsUpEnabled(true)
    activity.supportActionBar?.setDisplayShowHomeEnabled(true)
    toolbar.inflateMenu(R.menu.compose)
    toolbar.menu.findItem(R.id.search)?.apply {
      isVisible = true
      setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
    }
    toolbar.menu.findItem(R.id.call)?.isVisible = false
    toolbar.menu.findItem(R.id.info)?.apply {
      isVisible = true
      setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
    }
  }

  private fun wireSessionsToolbar(
    root: ConstraintLayout,
    sessionsSubtitle: String,
    displayName: String,
    initials: String,
  ) {
    ThreadSessionToolbar.applySessionsChrome(
      avatar = root.findViewById(R.id.toolbarAvatar),
      title = root.findViewById(R.id.toolbarTitle),
      subtitle = root.findViewById(R.id.toolbarSubtitle),
      displayName = displayName,
      sessionsSubtitle = sessionsSubtitle,
      initials = initials,
    )
  }

  private fun assertAvatarDensityPx(root: ConstraintLayout) {
    val avatar = root.findViewById<View>(R.id.toolbarAvatar)
    assertTrue(
      "avatar width px=${avatar.measuredWidth} (attendu ~105)",
      avatar.width in 100..110,
    )
  }

  private fun applyRamsEmptyDock(root: ConstraintLayout) {
    val message = root.findViewById<EditText>(R.id.message)
    message.setText("")
    root.findViewById<TextView>(R.id.counter).text = "0/160"
    root.findViewById<View>(R.id.scheduledSend)?.setVisible(false)
    root.findViewById<View>(R.id.recordAudioMsg).setVisible(false)
    val send = root.findViewById<ImageView>(R.id.send)
    send.setVisible(true)
    send.isEnabled = true
    send.scaleType = ImageView.ScaleType.CENTER_INSIDE
    send.setPadding(12, 12, 12, 12)
    send.foreground = null
    send.setBackgroundResource(R.drawable.rams_compose_send)
    send.setImageDrawable(null)
    send.setImageResource(R.drawable.rams_ic_mic_stroke)
    send.setTint(Color.WHITE)
  }

  private fun syncMessageListDockPadding(root: ConstraintLayout) {
    layoutFull(root)
    ComposeMemoryStripChrome.applyMessageListDockPadding(
      root.findViewById(R.id.messageList),
      root,
    )
  }

  private fun layoutFull(root: ConstraintLayout) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, SCREEN_W, SCREEN_H)
    ShadowLooper.idleMainLooper()
  }

  private fun layoutCaptureFrame(activity: AppCompatActivity, heightPx: Int = SCREEN_H) {
    val root = activity.findViewById<View>(R.id.contentView)
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, SCREEN_W, heightPx)
    val decor = activity.window.decorView
    decor.measure(wSpec, hSpec)
    decor.layout(0, 0, SCREEN_W, heightPx)
    ShadowLooper.idleMainLooper()
  }

  private fun renderFull(activity: AppCompatActivity, heightPx: Int = SCREEN_H): Bitmap {
    layoutCaptureFrame(activity, heightPx)
    val decorContent = activity.window.decorView.findViewById<View>(android.R.id.content)
      ?: activity.findViewById(R.id.contentView)
    val bmp = Bitmap.createBitmap(SCREEN_W, heightPx, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(activity.getColor(R.color.backgroundLight))
    decorContent.draw(Canvas(bmp))
    return bmp
  }

  private fun layoutRootAtContentHeight(root: ConstraintLayout, heightPx: Int) {
    val dm = root.resources.displayMetrics
    dm.heightPixels = heightPx.coerceAtLeast(SCREEN_H / 4)
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    ShadowLooper.idleMainLooper()
  }

  private fun enableTallMessageListLayout(root: ConstraintLayout) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val lm = messageList.layoutManager as LinearLayoutManager
    lm.stackFromEnd = false
    lm.scrollToPositionWithOffset(0, 0)
    ShadowLooper.idleMainLooper()
    val lp = messageList.layoutParams as ConstraintLayout.LayoutParams
    lp.height = ConstraintLayout.LayoutParams.WRAP_CONTENT
    lp.bottomToTop = ConstraintLayout.LayoutParams.UNSET
    lp.matchConstraintMaxHeight = 0
    messageList.layoutParams = lp
  }

  private fun measureFullThreadCaptureHeight(root: ConstraintLayout): Int {
    enableTallMessageListLayout(root)
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    root.measure(wSpec, hSpec)
    return root.measuredHeight.coerceIn(800, SCREEN_H_TALL)
  }

  private fun scrollConversationToBottom(root: ConstraintLayout, adapter: SessionThreadScreenshotAdapter) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val lm = messageList.layoutManager as LinearLayoutManager
    val last = adapter.itemCount - 1
    if (last < 0) return
    lm.stackFromEnd = true
    messageList.scrollToPosition(last)
    lm.scrollToPositionWithOffset(last, 0)
    ShadowLooper.idleMainLooper()
  }

  private fun capture(activity: AppCompatActivity, root: ConstraintLayout, name: String, heightPx: Int = SCREEN_H) {
    layoutFull(root)
    renderFull(activity, heightPx).let { bmp ->
      FileOutputStream(File(artifactDir, name)).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      bmp.recycle()
    }
  }

  private fun captureZoom2x(
    activity: AppCompatActivity,
    root: ConstraintLayout,
    target: View,
    name: String,
    padPx: Int = 24,
    renderHeightPx: Int = root.height.coerceAtLeast(SCREEN_H),
  ) {
    captureZoom2xBounds(
      activity,
      root,
      target.left,
      target.top,
      target.right,
      target.bottom,
      name,
      padPx,
      renderHeightPx,
    )
  }

  private fun captureZoom2xBounds(
    activity: AppCompatActivity,
    root: ConstraintLayout,
    leftInRoot: Int,
    topInRoot: Int,
    rightInRoot: Int,
    bottomInRoot: Int,
    name: String,
    padPx: Int = 24,
    renderHeightPx: Int = root.height.coerceAtLeast(SCREEN_H),
  ) {
    layoutFull(root)
    val full = renderFull(activity, renderHeightPx)
    val left = (leftInRoot - padPx).coerceIn(0, full.width - 1)
    val top = (topInRoot - padPx).coerceIn(0, full.height - 1)
    val right = (rightInRoot + padPx).coerceIn(left + 1, full.width)
    val bottom = (bottomInRoot + padPx).coerceIn(top + 1, full.height)
    val w = (right - left).coerceAtLeast(1)
    val h = (bottom - top).coerceAtLeast(1)
    val crop = Bitmap.createBitmap(full, left, top, w, h)
    val zoomed = Bitmap.createScaledBitmap(crop, w * 2, h * 2, true)
    FileOutputStream(File(artifactDir, name)).use { out ->
      zoomed.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    full.recycle()
    crop.recycle()
    zoomed.recycle()
  }

  private fun findMessageListChild(
    messageList: RecyclerView,
    predicate: (View) -> Boolean,
  ): View? {
    for (i in 0 until messageList.childCount) {
      val child = messageList.getChildAt(i)
      if (predicate(child)) return child
    }
    return null
  }

  private fun scrollToRow(root: ConstraintLayout, messageList: RecyclerView, position: Int) {
    val lm = messageList.layoutManager as LinearLayoutManager
    lm.scrollToPositionWithOffset(position, root.height / 4)
    ShadowLooper.idleMainLooper()
    layoutFull(root)
  }

  private fun captureSessionDetailZooms(
    activity: AppCompatActivity,
    root: ConstraintLayout,
    messageList: RecyclerView,
    adapter: SessionThreadScreenshotAdapter,
  ) {
    val lm = messageList.layoutManager as LinearLayoutManager
    val last = adapter.itemCount - 1
    val audioIds = HellobankSessionFixture.messages().filter { it.showAudioPart }.map { it.id }.toSet()
    val vocalIndex = adapter.sessionRows.indexOfFirst { row ->
      val id = (row as? dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.Message)?.slice?.id
      id != null && id in audioIds
    }
    val silence7 = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.Silence &&
        it.label.contains("7 j")
    }
    val sansRep = adapter.sessionRows.indexOfLast {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SansReponse
    }
    val outgoing = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.Message && it.slice.isMe
    }
    val headerToday = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader && it.isToday
    }
    mapOf(
      "zoom_row_outgoing.png" to outgoing,
      "zoom_row_vocal.png" to vocalIndex,
      "zoom_silence_7j.png" to silence7,
      "zoom_sans_reponse.png" to sansRep,
      "zoom_session_header.png" to headerToday,
    ).forEach { (file, position) ->
      if (position < 0) return@forEach
      scrollToRow(root, messageList, position)
      val target = findMessageListChild(messageList) { v ->
        when (file) {
          "zoom_row_outgoing.png" -> v.findViewById<TextView>(R.id.body)?.text?.contains("Merci") == true
          "zoom_row_vocal.png" -> v.findViewById<View>(R.id.sessionAudioRoot) != null
          "zoom_silence_7j.png" -> v.findViewById<TextView>(R.id.silenceLabel)?.text?.contains("7 j") == true
          "zoom_session_header.png" -> v.findViewById<TextView>(R.id.sessionTitle) != null
          else -> v.findViewById<TextView>(R.id.sansReponseWait) != null
        }
      } ?: return@forEach
      captureZoom2x(activity, root, target, file)
    }
    root.findViewById<View>(R.id.toolbar)?.let {
      captureZoom2x(activity, root, it, "zoom_toolbar.png", padPx = 8)
    }
    lm.scrollToPositionWithOffset(last, 0)
    layoutFull(root)
  }

  private fun bindCamilleMemoryStrip(activity: AppCompatActivity, root: ConstraintLayout) {
    val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
    val items = listOf(
      dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
        1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
        "photo", System.currentTimeMillis(), null,
      ),
      dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
        2L, 11L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
        "photo", System.currentTimeMillis() - 60_000, null,
      ),
      dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
        3L, 12L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.VCARD,
        "carte", System.currentTimeMillis() - 120_000, null,
      ),
    )
    ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
    ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
  }

  private fun wireSessions(
    root: ConstraintLayout,
    messages: List<SessionThreadScreenshotAdapter.SessionFakeMessage>,
    now: Long,
    displayName: String,
    initials: String,
    toolbarSubtitle: String? = null,
  ): SessionThreadScreenshotAdapter {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val adapter = SessionThreadScreenshotAdapter(
      root.context,
      DateFormatter(root.context),
      messages,
      nowMillis = now,
      toolbarSubtitleOverride = toolbarSubtitle,
    )
    wireSessionsToolbar(
      root,
      toolbarSubtitle ?: adapter.toolbarSubtitle ?: "",
      displayName,
      initials,
    )
    messageList.addItemDecoration(ThreadSessionAxisLineDecoration(root.resources))
    messageList.layoutManager = LinearLayoutManager(root.context).apply { stackFromEnd = true }
    messageList.adapter = adapter
    val last = adapter.itemCount - 1
  val lm = messageList.layoutManager as LinearLayoutManager
    if (last >= 0) {
      messageList.scrollToPosition(last)
      lm.scrollToPositionWithOffset(last, 0)
    }
    ShadowLooper.idleMainLooper()
    return adapter
  }

  private fun captureOutgoingInkZooms(activity: AppCompatActivity, root: ConstraintLayout, messageList: RecyclerView) {
    val lm = messageList.layoutManager as LinearLayoutManager
  val outgoingIndex = (0 until messageList.childCount).firstOrNull { i ->
      messageList.getChildAt(i).findViewById<TextView>(R.id.body)?.let { body ->
        body.text?.contains("Merci") == true && body.visibility == View.VISIBLE
      } == true
    } ?: return
    val child = messageList.getChildAt(outgoingIndex)
    captureZoom2x(activity, root, child, "zoom_outgoing_ink_paper.png")
    root.context.setTheme(R.style.AppTheme_Graphite)
    val body = child.findViewById<TextView>(R.id.body)
    body?.setTextColor(ThreadSessionMessageStyle.resolveBodyInk(root.context))
    captureZoom2x(activity, root, child, "zoom_outgoing_ink_graphite.png")
    root.context.setTheme(R.style.AppTheme)
    lm.scrollToPositionWithOffset(messageList.adapter!!.itemCount - 1, 0)
    layoutFull(root)
  }

  private fun scrollCamilleForMaquetteCapture(root: ConstraintLayout, adapter: SessionThreadScreenshotAdapter) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val lm = messageList.layoutManager as LinearLayoutManager
    val marHeader = adapter.sessionRows.indexOfFirst { row ->
      row is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader &&
        row.sessionIndex == 1
    }
    if (marHeader >= 0) {
      lm.scrollToPositionWithOffset(marHeader, (120 * root.resources.displayMetrics.density).toInt())
      ShadowLooper.idleMainLooper()
    }
  }

  private fun findMosaicRowChild(messageList: RecyclerView): View? {
    for (i in 0 until messageList.childCount) {
      val child = messageList.getChildAt(i)
      val host = child.findViewById<View>(R.id.sessionMosaicHost)
      if (host?.visibility == View.VISIBLE) return child
    }
    return null
  }

  private fun scrollCamilleFullThread(root: ConstraintLayout) {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val lm = messageList.layoutManager as LinearLayoutManager
    lm.scrollToPositionWithOffset(0, 0)
    ShadowLooper.idleMainLooper()
  }

  private fun buildRowMeasureReport(messageList: RecyclerView): String {
    val res = messageList.resources
    val axisX = SessionRowLayoutMetrics.axisCenterX(messageList, res)
    val gapPx = (12f * res.displayMetrics.density).toInt()
    return buildString {
      appendLine("axis_center_x=$axisX density=${res.displayMetrics.density}")
      for (i in 0 until messageList.childCount) {
        val child = messageList.getChildAt(i)
        val m = SessionRowLayoutMetrics.measureRow(messageList, child, res) ?: continue
        val col = child.findViewById<View>(R.id.sessionContentColumn)
        appendLine(
          "row$i w=${child.width} colL=${col?.left} dx=${m.nodeCenterXInParent - m.axisCenterXInParent} " +
            "dy=${m.nodeCenterYInParent - m.firstLineCenterYInParent} " +
            "textLeft=${m.incomingTextLeftInParent} minLeft=${axisX + gapPx} " +
            "showNode=${m.showNode} out=${m.isOutgoing}",
        )
      }
    }
  }

  @Test
  fun sessions_multi_fullScreen_light() {
    assertTrue(ThreadChrome.SESSIONS_LAYOUT)
    val (activity, root) = prepare()
    applyRamsEmptyDock(root)
    val adapter = wireSessions(
      root,
      HellobankSessionFixture.messages(),
      HellobankSessionFixture.captureNowMillis(),
      displayName = "Hellobank",
      initials = "HB",
    )
    assertNotNull(adapter.toolbarSubtitle)
    layoutFull(root)
    assertAvatarDensityPx(root)
    capture(activity, root, "sessions_multi.png")
    captureSessionDetailZooms(activity, root, root.findViewById(R.id.messageList), adapter)
    captureOutgoingInkZooms(activity, root, root.findViewById(R.id.messageList))
    assertTrue(adapter.itemCount > 15)
  }

  @Test
  fun sessions_multi_fullScreen_graphite() {
    val (activity, root) = prepare(R.style.AppTheme_Graphite)
    applyRamsEmptyDock(root)
    wireSessions(
      root,
      HellobankSessionFixture.messages(),
      HellobankSessionFixture.captureNowMillis(),
      displayName = "Hellobank",
      initials = "HB",
    )
    layoutFull(root)
    capture(activity, root, "sessions_multi_graphite.png")
  }

  @Test
  fun camille_vs_maquette() {
    val (activity, root) = prepare()
    applyRamsEmptyDock(root)
    bindCamilleMemoryStrip(activity, root)
    val now = CamilleRouxSessionFixture.captureNowMillis()
    val adapter = wireSessions(
      root,
      CamilleRouxSessionFixture.messages(),
      now,
      displayName = "Camille Roux",
      initials = "CR",
      toolbarSubtitle = CamilleRouxSessionFixture.TOOLBAR_SUBTITLE,
    )
    scrollConversationToBottom(root, adapter)
    ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)
    layoutFull(root)
    syncMessageListDockPadding(root)
    scrollConversationToBottom(root, adapter)
    layoutFull(root)
    syncMessageListDockPadding(root)
    renderFull(activity).recycle()
    assertAvatarDensityPx(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    adapter.notifyDataSetChanged()
    scrollConversationToBottom(root, adapter)
    layoutFull(root)
    syncMessageListDockPadding(root)
    val send = root.findViewById<View>(R.id.send)
    assertTrue("liste recouvre le dock", messageList.bottom <= send.top)
    SessionRowStackingAcceptance.assertNoOverlappingRows(messageList)
    SessionRowCaptureAcceptance.assertVisibleSessionContentWithinScreen(messageList, SCREEN_W)
    SessionRowCaptureAcceptance.assertComposeDockVisibleInCapture(root, SCREEN_H)
    SessionRowCaptureAcceptance.assertSansReponseFullyAboveDock(messageList, send.top)
    SessionAuthorLabelAcceptance.assertAuthorLabelVisibleInCapture(messageList, "Toi")
    val maxRight = SessionRowCaptureAcceptance.maxContentRightInScreenPx(SCREEN_W, root.resources)
    val dockMeasures = SessionRowCaptureAcceptance.formatDockAndLastLineMeasures(root, messageList)
    File(artifactDir, "camille_dock_measures.txt").writeText(dockMeasures)
    val maquetteEdges = SessionRowCaptureAcceptance.measureMosaicAndVcardAddGlobalRight(messageList, root)
    capture(activity, root, "camille_vs_maquette.png")
    layoutFull(root)
    syncMessageListDockPadding(root)
    scrollConversationToBottom(root, adapter)
    layoutFull(root)
    root.findViewById<View>(R.id.composeInputTray)?.let {
      captureZoom2x(activity, root, it, "zoom_dock_send.png", padPx = 8, renderHeightPx = SCREEN_H)
    }
    SessionRowFixtureAcceptance.assertCamilleRowsAtWidth(root.context, SCREEN_W)
    SessionReadabilityAcceptance.assertContrastMinimums(root.context, "papier")
    File(artifactDir, "readability_contrast.txt").writeText(
      SessionReadabilityAcceptance.formatContrastReport(root.context, "papier"),
    )
    val violations = SessionRowAcceptance.checkMessageList(messageList)
    File(artifactDir, "camille_axis_measures.txt").writeText(
      buildRowMeasureReport(messageList) + violations.joinToString("\n") { "\nVIOLATION pos${it.position}: ${it.message}" },
    )
    messageList.setPadding(messageList.paddingLeft, messageList.paddingTop, messageList.paddingRight, 0)
    scrollCamilleFullThread(root)
    enableTallMessageListLayout(root)
    val tallH = measureFullThreadCaptureHeight(root)
    layoutRootAtContentHeight(root, tallH)
    SessionRowStackingAcceptance.assertNoOverlappingRows(messageList)
    SessionRowCaptureAcceptance.assertMosaicVisible(messageList)
    SessionRowCaptureAcceptance.assertVisibleSessionContentWithinScreen(messageList, SCREEN_W)
    val attachmentEdges = SessionRowCaptureAcceptance.measureMosaicAndVcardAddGlobalRight(messageList, root)
    assertTrue("mosaïque hors mesure", attachmentEdges["mosaic_right_px"] != null && attachmentEdges["mosaic_right_px"]!! <= maxRight)
    findMosaicRowChild(messageList)?.let { row ->
      captureZoom2xBounds(
        activity,
        root,
        messageList.left + row.left,
        messageList.top + row.top,
        messageList.left + row.right,
        messageList.top + row.bottom,
        "zoom_mosaic_row.png",
        padPx = 8,
        renderHeightPx = tallH,
      )
    }
    capture(activity, root, "camille_vs_maquette_tall.png", tallH)
    val tallViolations = SessionRowAcceptance.checkMessageList(messageList)
    File(artifactDir, "camille_axis_measures_tall.txt").writeText(
      buildRowMeasureReport(messageList) + "\ntall_height_px=$tallH" +
        tallViolations.joinToString("\n") { "\nVIOLATION pos${it.position}: ${it.message}" },
    )
    File(artifactDir, "camille_attachment_edges.txt").writeText(
      buildString {
        appendLine("screen_max_right_px=$maxRight")
        appendLine("[maquette]")
        maquetteEdges.forEach { (k, v) -> appendLine("$k=$v") }
        appendLine("[tall]")
        attachmentEdges.forEach { (k, v) -> appendLine("$k=$v") }
      },
    )
    assertTrue(adapter.itemCount > 12)
  }

  @Test
  fun camille_vs_maquette_graphite() {
    val (activity, root) = prepare(R.style.AppTheme_Graphite)
    applyRamsEmptyDock(root)
    bindCamilleMemoryStrip(activity, root)
    val now = CamilleRouxSessionFixture.captureNowMillis()
    val adapter = wireSessions(
      root,
      CamilleRouxSessionFixture.messages(),
      now,
      displayName = "Camille Roux",
      initials = "CR",
      toolbarSubtitle = CamilleRouxSessionFixture.TOOLBAR_SUBTITLE,
    )
    scrollConversationToBottom(root, adapter)
    ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)
    layoutFull(root)
    syncMessageListDockPadding(root)
    scrollConversationToBottom(root, adapter)
    layoutFull(root)
    capture(activity, root, "camille_vs_maquette_graphite.png")
  }

  @Test
  fun no_memory_strip_plain_thread() {
    val (activity, root) = prepare()
    applyRamsEmptyDock(root)
    val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
    ConversationMemoryBinder(activity).bind(strip, emptyList())
    ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
    val adapter = wireSessions(
      root,
      CamilleRouxSessionFixture.messagesNoMemoryStrip(),
      CamilleRouxSessionFixture.captureNowMillisNoMemoryStrip(),
      displayName = "Camille Roux",
      initials = "CR",
      toolbarSubtitle = "1 séance",
    )
    ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val lm = messageList.layoutManager as LinearLayoutManager
    val headerIdx = adapter.sessionRows.indexOfFirst {
      it is dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine.Row.SessionHeader
    }
    assertTrue(headerIdx >= 0)
    lm.scrollToPositionWithOffset(headerIdx, (8 * root.resources.displayMetrics.density).toInt())
    layoutFull(root)
    syncMessageListDockPadding(root)
    assertEquals(android.view.View.GONE, strip.root.visibility)
    val toolbar = root.findViewById<View>(R.id.toolbar)
    val gapPx = (16 * root.resources.displayMetrics.density).toInt()
    assertTrue(
      "messageList.top=${messageList.top} toolbar.bottom=${toolbar.bottom}",
      messageList.top <= toolbar.bottom + gapPx,
    )
    SessionAuthorLabelAcceptance.assertAuthorLabelVisibleInCapture(messageList, "Toi")
    val outgoingBody = findMessageListChild(messageList) { row ->
      row.findViewById<TextView>(R.id.sessionRowBody)?.text?.contains("gîte demain matin") == true
    }?.findViewById<TextView>(R.id.sessionRowBody)
    assertNotNull(outgoingBody)
    assertEquals(
      android.view.Gravity.START or android.view.Gravity.TOP,
      outgoingBody!!.gravity,
    )
    scrollConversationToBottom(root, adapter)
    layoutFull(root)
    syncMessageListDockPadding(root)
    capture(activity, root, "no_memory.png")
    assertTrue(adapter.itemCount > 3)
  }

  @Test
  fun long_messages_left_aligned() {
    val (activity, root) = prepare()
    applyRamsEmptyDock(root)
    val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
    ConversationMemoryBinder(activity).bind(strip, emptyList())
    ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
    val adapter = wireSessions(
      root,
      CamilleRouxSessionFixture.messagesLongAlignment(),
      CamilleRouxSessionFixture.captureNowMillisLongAlignment(),
      displayName = "Camille Roux",
      initials = "CR",
      toolbarSubtitle = "1 séance",
    )
    scrollConversationToBottom(root, adapter)
    ComposeMemoryStripChrome.reconnectMessageListAboveDock(root)
    layoutFull(root)
    syncMessageListDockPadding(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val outgoing = findMessageListChild(messageList) { row ->
      val body = row.findViewById<TextView>(R.id.sessionRowBody)
      body != null &&
        body.text.length > 80 &&
        SessionRowLayoutMetrics.chromeFromRow(row.findViewById(R.id.sessionRowRoot))?.second == true
    }
    assertNotNull(outgoing)
    val body = outgoing!!.findViewById<TextView>(R.id.sessionRowBody)
    assertEquals(android.view.Gravity.START or android.view.Gravity.TOP, body.gravity)
    SessionAuthorLabelAcceptance.assertAuthorLabelVisibleInCapture(messageList, "Toi")
    SessionAuthorLabelAcceptance.assertAuthorLabelVisibleInCapture(messageList, "Camille")
    capture(activity, root, "long_messages.png")
    assertTrue(adapter.itemCount >= 4)
  }
}