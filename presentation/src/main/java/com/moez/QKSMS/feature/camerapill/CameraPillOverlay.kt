/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.animation.ValueAnimator
import android.graphics.RectF
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.snackbar.Snackbar
import com.uber.autodispose.ScopeProvider
import com.uber.autodispose.autoDisposable
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacement
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacementCalculator
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CameraPillEvent
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.databinding.CameraPillOverlayBinding
import io.reactivex.Observable
import io.reactivex.android.schedulers.AndroidSchedulers
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

class CameraPillOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    data class PillLayoutMetrics(
        val widthPx: Int,
        val heightPx: Int,
        val centerXInOverlay: Float,
        val centerYInOverlay: Float,
        val ringDiameterPx: Int,
        val primaryTextVisible: Boolean,
    )

    private val binding = CameraPillOverlayBinding.inflate(LayoutInflater.from(context), this, true)
    private var bridge: CameraPillBridge? = null
    private var latestPlacement: CameraCutoutPlacement? = null
    private var openThread: ((Long) -> Unit)? = null
    private var replyThread: ((Long) -> Unit)? = null
    private var contentGuard: ((Int) -> Unit)? = null
    private var onOtpCopied: ((Long) -> Unit)? = null
    private var latest: CameraPillController.UiModel = CameraPillController.UiModel()
    private var snackbarAnchor: View? = null
    private var hostWidthPx = 0
    private var hostHeightPx = 0
    private var morphAnimator: ValueAnimator? = null

    private val layoutChangeListener =
        View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> refreshPlacement() }

    private val placementListener =
        androidx.core.view.OnApplyWindowInsetsListener { _, insets ->
            refreshPlacement(insets)
            insets
        }

    init {
        binding.root.layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        clipChildren = false
        clipToPadding = false
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setOnTouchListener { _, _ -> false }

        binding.cameraPillTouch.clipChildren = false
        binding.cameraPillTouch.clipToPadding = false

        binding.cameraPillDismissScrim.setOnClickListener {
            bridge?.dispatch(CameraPillEvent.OutsideTap)
        }

        val swipe = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float,
                ): Boolean {
                    if (e2.y - (e1?.y ?: 0f) < -120 && velocityY < -500) {
                        bridge?.dispatch(CameraPillEvent.OutsideTap)
                        return true
                    }
                    return false
                }
            },
        )
        binding.cameraPillCard.setOnTouchListener { _, event ->
            swipe.onTouchEvent(event)
            false
        }

        binding.cameraPillReply.setOnClickListener {
            val threadId = latest.threadId
            if (threadId != 0L) {
                replyThread?.invoke(threadId)
                bridge?.dispatch(CameraPillEvent.Dismiss)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(this, placementListener)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        snackbarAnchor = (parent as? View)?.rootView?.findViewById(android.R.id.content)
        rootView.addOnLayoutChangeListener(layoutChangeListener)
        ViewCompat.requestApplyInsets(rootView)
    }

    override fun onDetachedFromWindow() {
        rootView.removeOnLayoutChangeListener(layoutChangeListener)
        ViewCompat.setOnApplyWindowInsetsListener(this, null)
        morphAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    fun requestPlacementUpdate() {
        refreshPlacement(ViewCompat.getRootWindowInsets(this))
        ViewCompat.requestApplyInsets(rootView)
    }

    internal fun applyWindowInsetsForPlacement(insets: WindowInsetsCompat) {
        refreshPlacement(insets)
    }

    internal fun applyPlacementForTest(
        cutoutRects: List<CutoutRect>,
        cutoutPathBounds: CutoutPathBounds?,
        statusBarInsetTop: Int,
        cutoutSource: String = "test",
    ) {
        val decor = rootView
        val location = IntArray(2)
        getLocationOnScreen(location)
        val decorWidth = when {
            decor.width > 0 -> decor.width
            width > 0 -> width
            else -> resources.displayMetrics.widthPixels
        }
        val density = resources.displayMetrics.density
        val margin6Px = (6f * density).roundToInt()
        val margin4Px = (4f * density).roundToInt()
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = cutoutRects,
            overlayOriginScreenX = location[0],
            overlayOriginScreenY = location[1],
            overlayWidthPx = decorWidth,
            cutoutPathBounds = cutoutPathBounds,
            statusBarInsetTop = statusBarInsetTop,
            ringMarginPerSidePx = margin6Px,
            ringMarginMinPerSidePx = margin4Px,
            cutoutSource = cutoutSource,
        )
        latestPlacement = placement
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(placement)
        }
        render(latest, animate = false)
        layoutAfterPlacement()
    }

    fun currentPlacement(): CameraCutoutPlacement? = latestPlacement

    internal fun renderModelForTest(model: CameraPillController.UiModel) {
        latest = model
        render(model, animate = false)
    }

    internal fun holeSafeZoneInOverlay(): RectF {
        val placement = latestPlacement ?: return RectF()
        val hole = placement.holeRectInOverlay ?: return RectF()
        val margin = HOLE_CLEARANCE_DP.dp.toFloat()
        return RectF(
            hole.left - margin,
            hole.top - margin,
            hole.right + margin,
            hole.bottom + margin,
        )
    }

    internal fun phaseIconView(): View? = when (latest.phase) {
        CameraPillController.Phase.SENDING -> binding.cameraPillSendingIcon
        CameraPillController.Phase.SENT -> binding.cameraPillSentCheck
        CameraPillController.Phase.SEND_FAILED -> binding.cameraPillSendFailedIcon
        CameraPillController.Phase.OTP_COPIED -> binding.cameraPillOtpCopiedIcon
        CameraPillController.Phase.OTP -> binding.cameraPillCopyIcon
        else -> null
    }

    internal fun pillLayoutMetrics(): PillLayoutMetrics? {
        val placement = latestPlacement ?: return null
        val host = binding.cameraPillTouch
        if (host.width <= 0 || host.height <= 0) return null
        val loc = IntArray(2)
        host.getLocationInWindow(loc)
        val overlayLoc = IntArray(2)
        getLocationInWindow(overlayLoc)
        val cx = loc[0] - overlayLoc[0] + host.width / 2f
        val cy = loc[1] - overlayLoc[1] + host.height / 2f
        val textView = primaryTextView()
        val textVisible = textView != null &&
            textView.isVisible &&
            textView.alpha > 0.01f &&
            textView.width > 0
        return PillLayoutMetrics(
            widthPx = host.width,
            heightPx = host.height,
            centerXInOverlay = cx,
            centerYInOverlay = cy,
            ringDiameterPx = placement.ringDiameterPx,
            primaryTextVisible = textVisible,
        )
    }

    internal fun diagnosticText(): String {
        val decor = rootView
        val decorInsets = ViewCompat.getRootWindowInsets(decor)
        val overlayInsets = ViewCompat.getRootWindowInsets(this)
        val snap = DisplayCutoutSource.snapshot(decor, decorInsets, overlayInsets)
        val placement = latestPlacement
        val touch = binding.cameraPillTouch
        val onScreen = IntArray(2)
        val inWindow = IntArray(2)
        touch.getLocationOnScreen(onScreen)
        touch.getLocationInWindow(inWindow)
        val ringCx = onScreen[0] + touch.width / 2f
        val ringCy = onScreen[1] + touch.height / 2f
        val overlayLoc = IntArray(2)
        getLocationOnScreen(overlayLoc)
        val overlayWin = IntArray(2)
        getLocationInWindow(overlayWin)
        return CameraCutoutDiagnostics.diagnosticHeader(decor, snap) +
            buildString {
                appendLine("overlayOnScreen=(${overlayLoc[0]},${overlayLoc[1]}) size=${width}x${height}")
                appendLine("overlayInWindow=(${overlayWin[0]},${overlayWin[1]})")
                appendLine("touchOnScreen=(${onScreen[0]},${onScreen[1]}) size=${touch.width}x${touch.height}")
                appendLine("touchInWindow=(${inWindow[0]},${inWindow[1]})")
                appendLine("pillCenterOnScreen=($ringCx,$ringCy)")
                val ring = binding.cameraPillRing
                val ringOnScreen = IntArray(2)
                val ringInWindow = IntArray(2)
                ring.getLocationOnScreen(ringOnScreen)
                ring.getLocationInWindow(ringInWindow)
                appendLine(
                    "ringViewOnScreen=(" +
                        "${ringOnScreen[0]},${ringOnScreen[1]}.." +
                        "${ringOnScreen[0] + ring.width},${ringOnScreen[1] + ring.height})",
                )
                appendLine(
                    "ringViewInWindow=(" +
                        "${ringInWindow[0]},${ringInWindow[1]}.." +
                        "${ringInWindow[0] + ring.width},${ringInWindow[1] + ring.height})",
                )
                if (placement != null) {
                    appendLine("computedOverlayCenter=(${placement.centerXInOverlay},${placement.centerYInOverlay})")
                    appendLine(
                        "holeCenterWindow=(${placement.holeCenterWindowX},${placement.holeCenterWindowY})",
                    )
                    appendLine("ringDiameterPx=${placement.ringDiameterPx} showRing=${placement.showRing}")
                    appendLine("pillHost=${hostWidthPx}x${hostHeightPx} phase=${latest.phase}")
                    appendLine("cutoutUsed=${placement.cutout}")
                    appendLine("placementSource=${placement.cutoutSource}")
                } else {
                    appendLine("computedPlacement=null")
                }
            }
    }

    private fun refreshPlacement(overlayInsets: WindowInsetsCompat? = null) {
        if (!isAttachedToWindow) return
        val decor = rootView
        val decorInsets = ViewCompat.getRootWindowInsets(decor)
        val ownInsets = ViewCompat.getRootWindowInsets(this)
        val snapshot = DisplayCutoutSource.snapshot(
            decor,
            decorInsets,
            overlayInsets ?: ownInsets,
        )
        val location = IntArray(2)
        getLocationOnScreen(location)
        val overlayWidth = when {
            decor.width > 0 -> decor.width
            width > 0 -> width
            else -> resources.displayMetrics.widthPixels
        }
        val density = resources.displayMetrics.density
        val margin6Px = (6f * density).roundToInt()
        val margin4Px = (4f * density).roundToInt()
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = snapshot.rectsUsed,
            overlayOriginScreenX = location[0],
            overlayOriginScreenY = location[1],
            overlayWidthPx = overlayWidth,
            cutoutPathBounds = snapshot.cutoutPathBoundsDomain,
            statusBarInsetTop = snapshot.statusBarInsetTop,
            ringMarginPerSidePx = margin6Px,
            ringMarginMinPerSidePx = margin4Px,
            cutoutSource = snapshot.source,
        )
        DisplayCutoutSource.logCutoutAndPlacement(
            snapshot,
            location[0],
            location[1],
            overlayWidth,
            placement,
        )
        latestPlacement = placement
        contentGuard?.invoke(placement.contentPaddingHorizontal)
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(placement)
        }
        render(latest, animate = false)
        layoutAfterPlacement()
    }

    private fun applyRestVisibility(placement: CameraCutoutPlacement) {
        val visible = placement.showRing
        binding.cameraPillTouch.isVisible = visible
        binding.cameraPillRing.isVisible = visible
    }

    fun bind(
        bridge: CameraPillBridge,
        scopeProvider: ScopeProvider,
        onOpenThread: (Long) -> Unit,
        onReply: (Long) -> Unit,
        onOtpCopied: (Long) -> Unit,
        onContentPadding: (Int) -> Unit,
    ) {
        this.bridge = bridge
        openThread = onOpenThread
        replyThread = onReply
        this.onOtpCopied = onOtpCopied
        contentGuard = onContentPadding

        bridge.setHostActive(true)

        bridge.state
            .observeOn(AndroidSchedulers.mainThread())
            .autoDisposable(scopeProvider)
            .subscribe { model ->
                latest = model
                render(model, animate = true)
            }

        Observable.interval(250, TimeUnit.MILLISECONDS)
            .observeOn(AndroidSchedulers.mainThread())
            .autoDisposable(scopeProvider)
            .subscribe { bridge.tick() }

        binding.cameraPillTouch.setOnClickListener {
            when (latest.phase) {
                CameraPillController.Phase.OTP,
                CameraPillController.Phase.OTP_COPIED,
                -> if (latest.otpCode.isNotBlank()) copyOtp(latest.otpCode)
                CameraPillController.Phase.INCOMING_HOLD,
                CameraPillController.Phase.INCOMING_EXPAND,
                -> if (latest.threadId != 0L) openThread?.invoke(latest.threadId)
                else -> Unit
            }
        }

        binding.cameraPillTouch.setOnLongClickListener {
            if (latest.phase == CameraPillController.Phase.REST) {
                CameraCutoutDiagnostics.copyFromOverlay(context, this@CameraPillOverlay)
                return@setOnLongClickListener true
            }
            if (latest.threadId == 0L || latest.preview.isBlank()) return@setOnLongClickListener false
            bridge.dispatch(
                CameraPillEvent.LongPress(
                    threadId = latest.threadId,
                    preview = latest.preview,
                    replyLabel = context.getString(R.string.camera_pill_reply),
                ),
            )
            true
        }

        requestPlacementUpdate()
    }

    fun unbind() {
        bridge?.setHostActive(false)
        bridge = null
    }

    private fun copyOtp(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("otp", code))
        val anchor = snackbarAnchor?.takeIf { it.isAttachedToWindow } ?: this
        Snackbar.make(anchor, R.string.camera_pill_copied_cd, Snackbar.LENGTH_SHORT).show()
        bridge?.dispatch(CameraPillEvent.OtpCopied)
        latest.threadId.takeIf { it != 0L }?.let { onOtpCopied?.invoke(it) }
    }

    private fun layoutAfterPlacement() {
        val w = if (width > 0) width else resources.displayMetrics.widthPixels
        val h = if (height > 0) height else resources.displayMetrics.heightPixels
        measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
        layout(0, 0, w, h)
    }

    private fun sideMarginPx(): Int = SIDE_MARGIN_DP.dp

    private fun morphDurationMs(): Long {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        return if (scale == 0f) 0L else MORPH_MS
    }

    private fun layoutPillForCurrentPhase(placement: CameraCutoutPlacement, animate: Boolean) {
        val (targetW, targetH) = targetHostSize(placement, latest)
        val cx = placement.centerXInOverlay
        val cy = placement.centerYInOverlay
        if (animate && morphDurationMs() > 0L && hostWidthPx > 0 && hostHeightPx > 0) {
            morphAnimator?.cancel()
            val fromW = hostWidthPx
            val fromH = hostHeightPx
            morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = morphDurationMs()
                addUpdateListener { anim ->
                    val t = anim.animatedValue as Float
                    val w = (fromW + (targetW - fromW) * t).roundToInt()
                    val h = (fromH + (targetH - fromH) * t).roundToInt()
                    applyHostLayout(cx, cy, w, h, placement, latest.phase)
                }
                start()
            }
        } else {
            morphAnimator?.cancel()
            applyHostLayout(cx, cy, targetW, targetH, placement, latest.phase)
        }
    }

    private fun applyHostLayout(
        cx: Float,
        cy: Float,
        hostW: Int,
        hostH: Int,
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
    ) {
        hostWidthPx = hostW
        hostHeightPx = hostH
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        val left = if (phase == CameraPillController.Phase.REST) {
            (cx - hostW / 2f).roundToInt().coerceIn(0, max(0, overlayW - hostW))
        } else {
            ((overlayW - hostW) / 2f).roundToInt()
                .coerceIn(sideMarginPx(), max(sideMarginPx(), overlayW - hostW - sideMarginPx()))
        }
        val top = if (phase == CameraPillController.Phase.REST) {
            (cy - hostH / 2f).roundToInt().coerceAtLeast(0)
        } else {
            placement.contentShelfTopPx(HOLE_CLEARANCE_DP.dp).roundToInt().coerceAtLeast(0)
        }
        binding.cameraPillTouch.updateLayoutParams<LayoutParams> {
            width = hostW
            height = hostH
            gravity = Gravity.TOP or Gravity.START
            leftMargin = left
            topMargin = top
        }
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        binding.cameraPillRing.updateLayoutParams<LayoutParams> {
            width = ringPx
            height = ringPx
            gravity = if (phase == CameraPillController.Phase.REST) {
                Gravity.CENTER
            } else {
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
        }
        val contentGravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        binding.cameraPillSurface.updateLayoutParams<LayoutParams> {
            gravity = contentGravity
        }
        binding.cameraPillCard.updateLayoutParams<LayoutParams> {
            gravity = contentGravity
        }
        binding.cameraPillTouch.requestLayout()
    }

    private fun targetHostSize(
        placement: CameraCutoutPlacement,
        model: CameraPillController.UiModel,
    ): Pair<Int, Int> {
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        val minTouch = max(ringPx, CameraCutoutPlacementCalculator.PILL_MIN_TOUCH_PX_FALLBACK)
        if (model.phase == CameraPillController.Phase.REST) {
            return minTouch to minTouch
        }
        val maxW = maxContentWidth()
        if (model.phase == CameraPillController.Phase.EXPANDED_CARD) {
            val card = binding.cameraPillCard
            card.measure(
                MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            val h = max(card.measuredHeight, minTouch)
            return maxW to h
        }
        val measured = measureSurfaceContent(model.phase, maxW)
        var w = measured.first
        var h = measured.second
        if (model.phase == CameraPillController.Phase.INCOMING_EXPAND) {
            val fullW = w
            val fullH = h
            val p = model.expandProgress.coerceIn(0f, 1f)
            w = (ringPx + (fullW - ringPx) * p).roundToInt().coerceAtLeast(ringPx)
            h = (ringPx + (fullH - ringPx) * p).roundToInt().coerceAtLeast(ringPx)
        }
        w = w.coerceIn(ringPx, maxW)
        h = max(h, ringPx)
        return w to h
    }

    private fun maxContentWidth(): Int {
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        return max(ringFallback(), overlayW - sideMarginPx() * 2)
    }

    private fun ringFallback(): Int = latestPlacement?.ringDiameterPx?.coerceAtLeast(1) ?: 48

    private fun measureSurfaceContent(
        phase: CameraPillController.Phase,
        maxWidth: Int,
    ): Pair<Int, Int> {
        val surface = binding.cameraPillSurface
        val content = contentViewForPhase(phase) ?: return ringFallback() to ringFallback()
        hideAllSurfaceChildren()
        content.isVisible = true
        surface.isVisible = true
        surface.setBackgroundResource(surfaceBackground(phase))
        val widthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST)
        val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        surface.measure(widthSpec, heightSpec)
        return surface.measuredWidth.coerceAtLeast(ringFallback()) to
            surface.measuredHeight.coerceAtLeast(ringFallback())
    }

    private fun surfaceBackground(phase: CameraPillController.Phase): Int = when (phase) {
        CameraPillController.Phase.SEND_FAILED -> R.drawable.camera_pill_capsule_error
        else -> R.drawable.camera_pill_capsule
    }

    private fun hideAllSurfaceChildren() {
        binding.cameraPillIncomingCompact.isVisible = false
        binding.cameraPillIncomingExpand.isVisible = false
        binding.cameraPillOtpRow.isVisible = false
        binding.cameraPillStatusRow.isVisible = false
        binding.cameraPillOtpCopiedRow.isVisible = false
        binding.cameraPillSendingIcon.isVisible = false
        binding.cameraPillSentCheck.isVisible = false
        binding.cameraPillSendFailedIcon.isVisible = false
    }

    private fun contentViewForPhase(phase: CameraPillController.Phase): View? = when (phase) {
        CameraPillController.Phase.INCOMING_HOLD -> binding.cameraPillIncomingCompact
        CameraPillController.Phase.INCOMING_EXPAND -> binding.cameraPillIncomingExpand
        CameraPillController.Phase.OTP -> binding.cameraPillOtpRow
        CameraPillController.Phase.OTP_COPIED -> binding.cameraPillOtpCopiedRow
        CameraPillController.Phase.SENDING,
        CameraPillController.Phase.SENT,
        CameraPillController.Phase.SEND_FAILED,
        -> binding.cameraPillStatusRow
        else -> null
    }

    private fun primaryTextView(): View? = when (latest.phase) {
        CameraPillController.Phase.INCOMING_HOLD -> binding.cameraPillFirstName
        CameraPillController.Phase.INCOMING_EXPAND -> binding.cameraPillExpandPreview
        CameraPillController.Phase.OTP -> binding.cameraPillOtpCode
        CameraPillController.Phase.OTP_COPIED -> binding.cameraPillOtpCopiedLabel
        CameraPillController.Phase.SENDING,
        CameraPillController.Phase.SENT,
        CameraPillController.Phase.SEND_FAILED,
        -> binding.cameraPillStatusLabel
        CameraPillController.Phase.EXPANDED_CARD -> binding.cameraPillPreview
        else -> null
    }

    private fun render(model: CameraPillController.UiModel, animate: Boolean) {
        binding.cameraPillDismissScrim.isVisible =
            model.phase == CameraPillController.Phase.EXPANDED_CARD
        hideAllSurfaceChildren()
        binding.cameraPillSurface.isVisible = false
        binding.cameraPillCard.isVisible = false
        binding.cameraPillRing.isVisible = false

        when (model.phase) {
            CameraPillController.Phase.REST -> {
                val visible = latestPlacement?.showRing == true
                binding.cameraPillTouch.isVisible = visible
                binding.cameraPillRing.isVisible = visible
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_rest_cd)
            }
            CameraPillController.Phase.INCOMING_HOLD -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillIncomingCompact.isVisible = true
                binding.cameraPillInitials.text = model.initials
                binding.cameraPillFirstName.text = model.firstName
                binding.cameraPillDot.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
            }
            CameraPillController.Phase.INCOMING_EXPAND -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillIncomingExpand.isVisible = true
                binding.cameraPillExpandName.text = model.firstName
                binding.cameraPillExpandPreview.text = model.preview
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
            }
            CameraPillController.Phase.OTP -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillOtpRow.isVisible = true
                binding.cameraPillOtpCode.text = model.otpCode
                binding.cameraPillCopyIcon.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_otp_cd, model.otpCode)
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillOtpCopiedRow.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_copied_cd)
            }
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sending_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_sending_cd)
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillSurface.setBackgroundResource(R.drawable.camera_pill_capsule)
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sent_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_sent_cd)
            }
            CameraPillController.Phase.SEND_FAILED -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillSurface.isVisible = true
                binding.cameraPillSurface.setBackgroundResource(R.drawable.camera_pill_capsule_error)
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_send_failed_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_send_failed_cd)
            }
            CameraPillController.Phase.EXPANDED_CARD -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillCard.isVisible = true
                binding.cameraPillPreview.text = model.preview
                binding.cameraPillReply.text = model.replyLabel
            }
        }
        latestPlacement?.let {
            layoutPillForCurrentPhase(it, animate)
            applyPhaseIconVisibility(model)
        }
    }

    private fun applyPhaseIconVisibility(model: CameraPillController.UiModel) {
        binding.cameraPillSendingIcon.isVisible = false
        binding.cameraPillSentCheck.isVisible = false
        binding.cameraPillSendFailedIcon.isVisible = false
        when (model.phase) {
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillSendingIcon.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.camera_pill_icon_sending),
                )
                binding.cameraPillSendingIcon.isVisible = true
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillSentCheck.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.camera_pill_icon_check),
                )
                binding.cameraPillSentCheck.isVisible = true
            }
            CameraPillController.Phase.SEND_FAILED -> {
                binding.cameraPillSendFailedIcon.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.camera_pill_icon_failed),
                )
                binding.cameraPillSendFailedIcon.isVisible = true
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillOtpCopiedIcon.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.camera_pill_icon_check),
                )
            }
            else -> Unit
        }
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val MORPH_MS = 300L
        private const val SIDE_MARGIN_DP = 12
        /** Marge sous le trou physique : contenu (îlot) commence en dessous. */
        const val HOLE_CLEARANCE_DP = 6
    }
}