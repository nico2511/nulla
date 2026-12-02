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
import dev.octoshrimpy.quik.feature.compose.sessions.SessionReadabilityAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowAcceptance
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowFixtureAcceptance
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
    val artifactDir: File = File("/opt/cursor/artifacts/0.2.65").apply { mkdirs() }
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
    val send = root.findViewById<ImageView>(R.id.send)
    send.setVisible(true)
    send.isEnabled = true
    send.scaleType = ImageView.ScaleType.CENTER_INSIDE
    send.setPadding(12, 12, 12, 12)
    send.setImageDrawable(null)
    send.background = null
    send.setBackgroundResource(R.drawable.rams_compose_send)
    val mic = androidx.core.content.ContextCompat.getDrawable(root.context, R.drawable.rams_ic_mic_stroke)?.mutate()
    mic?.setTint(Color.WHITE)
    send.setImageDrawable(mic)
  }

  private fun layoutFull(root: ConstraintLayout) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
    val hSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_H, View.MeasureSpec.EXACTLY)
    root.measure(wSpec, hSpec)
    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
    ShadowLooper.idleMainLooper()
  }

  private fun renderFull(root: View, heightPx: Int = SCREEN_H): Bitmap {
    val bmp = Bitmap.createBitmap(SCREEN_W, heightPx, Bitmap.Config.ARGB_8888)
    root.draw(Canvas(bmp))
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

  private fun measureFullThreadCaptureHeight(
    root: ConstraintLayout,
    adapter: SessionThreadScreenshotAdapter,
  ): Int {
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    val lm = messageList.layoutManager as LinearLayoutManager
    lm.stackFromEnd = false
    lm.scrollToPositionWithOffset(0, 0)
    ShadowLooper.idleMainLooper()
    val lp = messageList.layoutParams as ConstraintLayout.LayoutParams
    val savedHeight = lp.height
    val savedBottom = lp.bottomToTop
    lp.height = SCREEN_H_TALL
    lp.bottomToTop = ConstraintLayout.LayoutParams.UNSET
    messageList.layoutParams = lp
    layoutRootAtContentHeight(root, SCREEN_H_TALL)
    for (p in 0 until adapter.itemCount) {
      lm.scrollToPositionWithOffset(p, 0)
      ShadowLooper.idleMainLooper()
    }
    lm.scrollToPositionWithOffset(0, 0)
    ShadowLooper.idleMainLooper()
    layoutRootAtContentHeight(root, SCREEN_H_TALL)
    var listBottom = messageList.top
    for (p in 0 until adapter.itemCount) {
      val child = lm.findViewByPosition(p)
      if (child != null) listBottom = maxOf(listBottom, child.bottom)
    }
    for (i in 0 until messageList.childCount) {
      listBottom = maxOf(listBottom, messageList.getChildAt(i).bottom)
    }
    val dockTop = root.findViewById<View>(R.id.messageBackground)?.top ?: 0
    val captureBottom = if (dockTop > listBottom) dockTop else (listBottom + messageList.top)
    lp.height = savedHeight
    lp.bottomToTop = savedBottom
    messageList.layoutParams = lp
  return captureBottom.coerceIn(600, SCREEN_H_TALL)
  }

  private fun capture(root: View, name: String, heightPx: Int = SCREEN_H) {
    renderFull(root, heightPx).let { bmp ->
      FileOutputStream(File(artifactDir, name)).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      bmp.recycle()
    }
  }

  private fun captureZoom2x(root: ConstraintLayout, target: View, name: String, padPx: Int = 24) {
    val full = renderFull(root)
    val left = (target.left - padPx).coerceAtLeast(0)
    val top = (target.top - padPx).coerceAtLeast(0)
    val right = (target.right + padPx).coerceAtMost(root.width)
    val bottom = (target.bottom + padPx).coerceAtMost(root.height)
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
      captureZoom2x(root, target, file)
    }
    root.findViewById<View>(R.id.toolbar)?.let { captureZoom2x(root, it, "zoom_toolbar.png", padPx = 8) }
    lm.scrollToPositionWithOffset(last, 0)
    layoutFull(root)
  }

  private fun bindCamilleMemoryStrip(activity: AppCompatActivity, root: ConstraintLayout) {
    val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
    val capsules = ConversationMemoryExtractor.fromMessageTexts(
      CamilleRouxSessionFixture.memoryCapsulesText(),
    ).take(3)
    ConversationMemoryBinder(activity).bind(strip, capsules)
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

  private fun captureOutgoingInkZooms(root: ConstraintLayout, messageList: RecyclerView) {
    val lm = messageList.layoutManager as LinearLayoutManager
  val outgoingIndex = (0 until messageList.childCount).firstOrNull { i ->
      messageList.getChildAt(i).findViewById<TextView>(R.id.body)?.let { body ->
        body.text?.contains("Merci") == true && body.visibility == View.VISIBLE
      } == true
    } ?: return
    val child = messageList.getChildAt(outgoingIndex)
    captureZoom2x(root, child, "zoom_outgoing_ink_paper.png")
    root.context.setTheme(R.style.AppTheme_Graphite)
    val body = child.findViewById<TextView>(R.id.body)
    body?.setTextColor(ThreadSessionMessageStyle.resolveBodyInk(root.context))
    captureZoom2x(root, child, "zoom_outgoing_ink_graphite.png")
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
    val (_, root) = prepare()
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
    capture(root, "sessions_multi.png")
    captureSessionDetailZooms(root, root.findViewById(R.id.messageList), adapter)
    captureOutgoingInkZooms(root, root.findViewById(R.id.messageList))
    assertTrue(adapter.itemCount > 15)
  }

  @Test
  fun sessions_multi_fullScreen_graphite() {
    val (_, root) = prepare(R.style.AppTheme_Graphite)
    applyRamsEmptyDock(root)
    wireSessions(
      root,
      HellobankSessionFixture.messages(),
      HellobankSessionFixture.captureNowMillis(),
      displayName = "Hellobank",
      initials = "HB",
    )
    layoutFull(root)
    capture(root, "sessions_multi_graphite.png")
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
    scrollCamilleForMaquetteCapture(root, adapter)
    layoutFull(root)
    ShadowLooper.idleMainLooper()
    layoutFull(root)
    renderFull(root).recycle()
    assertAvatarDensityPx(root)
    val messageList = root.findViewById<RecyclerView>(R.id.messageList)
    SessionRowStackingAcceptance.assertNoOverlappingRows(messageList)
    capture(root, "camille_vs_maquette.png")
    SessionRowFixtureAcceptance.assertCamilleRowsAtWidth(root.context, SCREEN_W)
    SessionReadabilityAcceptance.assertContrastMinimums(root.context, "papier")
    File(artifactDir, "readability_contrast.txt").writeText(
      SessionReadabilityAcceptance.formatContrastReport(root.context, "papier"),
    )
    val violations = SessionRowAcceptance.checkMessageList(messageList)
    File(artifactDir, "camille_axis_measures.txt").writeText(
      buildRowMeasureReport(messageList) + violations.joinToString("\n") { "\nVIOLATION pos${it.position}: ${it.message}" },
    )
    scrollCamilleFullThread(root)
    ShadowLooper.idleMainLooper()
    val tallH = measureFullThreadCaptureHeight(root, adapter)
    layoutRootAtContentHeight(root, tallH)
    SessionRowStackingAcceptance.assertNoOverlappingRows(messageList)
    capture(root, "camille_vs_maquette_tall.png", tallH)
    val tallViolations = SessionRowAcceptance.checkMessageList(messageList)
    File(artifactDir, "camille_axis_measures_tall.txt").writeText(
      buildRowMeasureReport(messageList) + "\ntall_height_px=$tallH" +
        tallViolations.joinToString("\n") { "\nVIOLATION pos${it.position}: ${it.message}" },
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
    scrollCamilleForMaquetteCapture(root, adapter)
    layoutFull(root)
    capture(root, "camille_vs_maquette_graphite.png")
  }
}