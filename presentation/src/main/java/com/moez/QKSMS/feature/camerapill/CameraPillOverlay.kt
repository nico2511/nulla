/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.TextView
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
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.animation.doOnEnd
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
import kotlin.math.min
import kotlin.math.roundToInt

class CameraPillOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    data class PillLayoutMetrics(
        val widthPx: Int,
        val heightPx: Int,
        val topPx: Int,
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
    var debugPreferences: CameraPillDebugPreferences? = null

    private var morphAnimator: ValueAnimator? = null
    private var contentAlphaAnimator: ValueAnimator? = null
    private var committedHostRect: HostRect? = null
    private var previousPhase: CameraPillController.Phase = CameraPillController.Phase.REST

    private enum class MorphKind {
        OPEN,
        CLOSE,
        PHASE_CHANGE,
        NONE,
    }

    internal data class HostRect(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
    )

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
        binding.cameraPillTouch.alpha = 1f
        binding.cameraPillIslandInk.alpha = 1f
        binding.cameraPillIslandColumn.alpha = 1f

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
        contentAlphaAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    fun onDebugCalibrationChanged() {
        refreshPlacement(forceRelayout = true)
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
        latestPlacement = applyCalibration(placement)
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(latestPlacement!!)
        }
        render(latest, animate = false)
        layoutAfterPlacement()
    }

    fun currentPlacement(): CameraCutoutPlacement? = latestPlacement

    internal fun committedHostRectForTest(): HostRect? = committedHostRect

    internal fun computeHostRectForTest(
        model: CameraPillController.UiModel,
    ): HostRect? = latestPlacement?.let { computeHostRect(it, model) }

    internal fun applyMorphProgressForTest(
        progress: Float,
        from: HostRect,
        to: HostRect,
        phase: CameraPillController.Phase,
    ) {
        morphAnimator?.cancel()
        contentAlphaAnimator?.cancel()
        val placement = latestPlacement ?: return
        val t = progress.coerceIn(0f, 1f)
        val rect = lerpHostRect(from, to, t)
        latest = latest.copy(phase = phase)
        applyPhaseContent(latest)
        committedHostRect = rect
        applyHostLayout(rect, placement, phase, requestLayoutPass = true)
        binding.cameraPillIslandColumn.alpha = if (phase == CameraPillController.Phase.REST) 1f else 1f
        val w = if (width > 0) width else resources.displayMetrics.widthPixels
        val h = if (height > 0) height else resources.displayMetrics.heightPixels
        measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
        layout(0, 0, w, h)
    }

    internal fun renderModelForTest(model: CameraPillController.UiModel, animate: Boolean = false) {
        latest = model
        render(model, animate = animate)
    }

    internal fun resetPhaseAnimationStateForTest() {
        previousPhase = CameraPillController.Phase.REST
        committedHostRect = null
        morphAnimator?.cancel()
        contentAlphaAnimator?.cancel()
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

    internal fun phaseTextViews(): List<TextView> = collectPillTextViews(binding.cameraPillTouch)

    private fun collectPillTextViews(root: View): List<TextView> {
        if (!root.isShown) return emptyList()
        if (root is TextView && root.width > 0 && root.height > 0) return listOf(root)
        if (root !is ViewGroup) return emptyList()
        return (0 until root.childCount).flatMap { collectPillTextViews(root.getChildAt(it)) }
    }

    internal fun islandInkView(): View = binding.cameraPillTouch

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
        val topPx = loc[1] - overlayLoc[1]
        val cx = loc[0] - overlayLoc[0] + host.width / 2f
        val cy = topPx + host.height / 2f
        val textView = primaryTextView()
        val textVisible = textView != null &&
            textView.isVisible &&
            textView.alpha > 0.01f &&
            textView.width > 0
        return PillLayoutMetrics(
            widthPx = host.width,
            heightPx = host.height,
            topPx = topPx,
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
                debugPreferences?.let { prefs ->
                    appendLine("holeCalibrationOffsetPx=(${prefs.offsetX},${prefs.offsetY})")
                    appendLine("cameraPillSlowAnim5x=${prefs.slowAnimations5x}")
                }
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

    private fun applyCalibration(placement: CameraCutoutPlacement): CameraCutoutPlacement {
        val prefs = debugPreferences ?: return placement
        return placement.withCalibrationOffset(prefs.offsetX, prefs.offsetY)
    }

    private fun refreshPlacement(
        overlayInsets: WindowInsetsCompat? = null,
        forceRelayout: Boolean = false,
    ) {
        if (!isAttachedToWindow) return
        if (!forceRelayout && morphAnimator?.isRunning == true) return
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
        latestPlacement = applyCalibration(placement)
        contentGuard?.invoke(placement.contentPaddingHorizontal)
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(latestPlacement!!)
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

    private fun systemAnimatorScale(): Float = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )

    private fun animSpeedMultiplier(): Float {
        val slow = debugPreferences?.slowAnimations5x == true
        return if (slow) 5f else 1f
    }

    private fun morphDurationMs(kind: MorphKind): Long {
        if (kind == MorphKind.NONE || systemAnimatorScale() == 0f) return 0L
        val base = when (kind) {
            MorphKind.OPEN -> OPEN_MORPH_MS
            MorphKind.CLOSE -> CLOSE_MORPH_MS
            MorphKind.PHASE_CHANGE -> PHASE_MORPH_MS
            MorphKind.NONE -> 0L
        }
        return (base * animSpeedMultiplier()).toLong()
    }

    private fun morphKind(
        from: CameraPillController.Phase,
        to: CameraPillController.Phase,
    ): MorphKind = when {
        from == CameraPillController.Phase.REST && to != CameraPillController.Phase.REST -> MorphKind.OPEN
        from != CameraPillController.Phase.REST && to == CameraPillController.Phase.REST -> MorphKind.CLOSE
        from != to -> MorphKind.PHASE_CHANGE
        else -> MorphKind.NONE
    }

    private fun layoutPillForCurrentPhase(
        placement: CameraCutoutPlacement,
        animate: Boolean,
        kind: MorphKind,
    ) {
        val target = computeHostRect(placement, latest)
        val from = committedHostRect ?: target
        val duration = if (animate) morphDurationMs(kind) else 0L
        morphAnimator?.cancel()
        contentAlphaAnimator?.cancel()

        if (duration <= 0L || from == target) {
            applyHostLayout(target, placement, latest.phase)
            committedHostRect = target
            binding.cameraPillIslandColumn.alpha = 1f
            return
        }

        when (kind) {
            MorphKind.CLOSE -> runCloseMorph(from, target, placement, duration)
            MorphKind.OPEN -> runOpenMorph(from, target, placement, duration)
            MorphKind.PHASE_CHANGE -> runPhaseMorph(from, target, placement, duration)
            MorphKind.NONE -> {
                applyHostLayout(target, placement, latest.phase)
                committedHostRect = target
            }
        }
    }

    private fun runOpenMorph(
        from: HostRect,
        target: HostRect,
        placement: CameraCutoutPlacement,
        duration: Long,
    ) {
        binding.cameraPillIslandColumn.alpha = 0f
        morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                val rect = lerpHostRect(from, target, t)
                committedHostRect = rect
                applyHostLayout(rect, placement, latest.phase, requestLayoutPass = false)
            }
            doOnEnd { committedHostRect = target }
            start()
        }
        val fadeDelay = (OPEN_CONTENT_FADE_DELAY_MS * animSpeedMultiplier()).toLong()
        val fadeDuration = (duration - fadeDelay).coerceAtLeast(60L)
        contentAlphaAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = fadeDelay
            this.duration = fadeDuration
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                binding.cameraPillIslandColumn.alpha = anim.animatedValue as Float
            }
            start()
        }
    }

    private fun runCloseMorph(
        from: HostRect,
        target: HostRect,
        placement: CameraCutoutPlacement,
        duration: Long,
    ) {
        val fadeOutMs = (80f * animSpeedMultiplier()).toLong().coerceAtLeast(1L)
        contentAlphaAnimator = ValueAnimator.ofFloat(binding.cameraPillIslandColumn.alpha, 0f).apply {
            this.duration = fadeOutMs
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                binding.cameraPillIslandColumn.alpha = anim.animatedValue as Float
            }
            doOnEnd {
                morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                    this.duration = duration
                    interpolator = AccelerateInterpolator()
                    addUpdateListener { anim ->
                        val t = anim.animatedValue as Float
                        val rect = lerpHostRect(from, target, t)
                        committedHostRect = rect
                        applyHostLayout(rect, placement, CameraPillController.Phase.REST, requestLayoutPass = false)
                    }
                    doOnEnd {
                        committedHostRect = target
                        applyHostLayout(target, placement, CameraPillController.Phase.REST)
                        applyRestVisibility(placement)
                        binding.cameraPillIslandColumn.alpha = 1f
                    }
                    start()
                }
            }
            start()
        }
    }

    private fun runPhaseMorph(
        from: HostRect,
        target: HostRect,
        placement: CameraCutoutPlacement,
        duration: Long,
    ) {
        contentAlphaAnimator = ValueAnimator.ofFloat(1f, 0f, 1f).apply {
            this.duration = duration
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                binding.cameraPillIslandColumn.alpha = anim.animatedValue as Float
            }
            start()
        }
        morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                val rect = lerpHostRect(from, target, t)
                committedHostRect = rect
                applyHostLayout(rect, placement, latest.phase, requestLayoutPass = false)
            }
            doOnEnd { committedHostRect = target }
            start()
        }
    }

    private fun lerpHostRect(from: HostRect, to: HostRect, t: Float): HostRect = HostRect(
        left = (from.left + (to.left - from.left) * t).roundToInt(),
        top = (from.top + (to.top - from.top) * t).roundToInt(),
        width = (from.width + (to.width - from.width) * t).roundToInt().coerceAtLeast(1),
        height = (from.height + (to.height - from.height) * t).roundToInt().coerceAtLeast(1),
    )

    private fun computeHostRect(
        placement: CameraCutoutPlacement,
        model: CameraPillController.UiModel,
    ): HostRect {
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        val minTouch = max(ringPx, CameraCutoutPlacementCalculator.PILL_MIN_TOUCH_PX_FALLBACK)
        val cx = placement.centerXInOverlay
        val cy = placement.centerYInOverlay
        if (model.phase == CameraPillController.Phase.REST) {
            val left = (cx - minTouch / 2f).roundToInt()
            val top = (cy - minTouch / 2f).roundToInt()
            return HostRect(left, top.coerceAtLeast(0), minTouch, minTouch)
        }
        val maxW = maxContentWidth()
        val (contentW, contentH) = measureContentSize(model, maxW)
        val wellH = holeWellHeightPx(placement, model.phase)
        val islandW = max(contentW, minIslandWidthPx(placement)).coerceAtMost(maxW)
        val islandH = wellH + contentH
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        val left = ((overlayW - islandW) / 2f).roundToInt()
            .coerceIn(sideMarginPx(), max(sideMarginPx(), overlayW - islandW - sideMarginPx()))
        val top = islandTopPx(placement, model.phase)
        val full = HostRect(left, top, islandW, islandH)
        if (model.phase == CameraPillController.Phase.INCOMING_EXPAND) {
            val rest = computeHostRect(placement, model.copy(phase = CameraPillController.Phase.REST))
            return lerpHostRect(rest, full, model.expandProgress.coerceIn(0f, 1f))
        }
        return full
    }

    private fun applyHostLayout(
        rect: HostRect,
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
        requestLayoutPass: Boolean = true,
    ) {
        hostWidthPx = rect.width
        hostHeightPx = rect.height
        binding.cameraPillTouch.updateLayoutParams<LayoutParams> {
            width = rect.width
            height = rect.height
            gravity = Gravity.TOP or Gravity.START
            leftMargin = rect.left.coerceAtLeast(0)
            topMargin = rect.top.coerceAtLeast(0)
        }
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        binding.cameraPillRing.updateLayoutParams<LayoutParams> {
            width = ringPx
            height = ringPx
            if (phase == CameraPillController.Phase.REST) {
                gravity = Gravity.CENTER
                topMargin = 0
            } else {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = (placement.centerYInOverlay - rect.top - ringPx / 2f).roundToInt()
                    .coerceAtLeast(0)
            }
        }
        val wellH = if (phase == CameraPillController.Phase.REST) 0 else holeWellHeightPx(placement, phase)
        binding.cameraPillHoleWell.updateLayoutParams<LinearLayout.LayoutParams> {
            height = wellH
        }
        applyContentSlotLayout(phase)
        updateIslandChrome(phase, placement)
        if (requestLayoutPass) {
            binding.cameraPillTouch.requestLayout()
        } else {
            binding.cameraPillTouch.layout(
                binding.cameraPillTouch.left,
                binding.cameraPillTouch.top,
                binding.cameraPillTouch.right,
                binding.cameraPillTouch.bottom,
            )
        }
    }

    private fun updateIslandChrome(phase: CameraPillController.Phase, placement: CameraCutoutPlacement) {
        val expanded = phase != CameraPillController.Phase.REST
        binding.cameraPillIslandInk.isVisible = false
        binding.cameraPillIslandColumn.isVisible = expanded
        binding.cameraPillRing.isVisible = !expanded && (latestPlacement?.showRing == true)
        if (expanded) {
            binding.cameraPillTouch.alpha = 1f
            binding.cameraPillTouch.foreground = null
            binding.cameraPillTouch.background = islandInkDrawable(phase)
            binding.cameraPillTouch.clipToOutline = true
            binding.cameraPillTouch.clipChildren = true
            binding.cameraPillRing.isVisible = false
        } else {
            binding.cameraPillTouch.background = null
            binding.cameraPillTouch.clipToOutline = false
            binding.cameraPillTouch.clipChildren = true
        }
    }

    private fun islandInkDrawable(phase: CameraPillController.Phase): GradientDrawable {
        val r = ISLAND_CORNER_RADIUS_DP.dp.toFloat()
        return GradientDrawable().apply {
            setColor(INK_COLOR_LIGHT)
            cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
            if (phase == CameraPillController.Phase.SEND_FAILED) {
                setStroke(ERROR_STROKE_DP.dp, ERROR_STROKE_COLOR)
            }
        }
    }

    private fun islandTopPx(
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
    ): Int {
        if (phase != CameraPillController.Phase.REST) return 0
        val hole = placement.holeRectInOverlay
        return if (hole != null) {
            (hole.top - HOLE_CLEARANCE_DP.dp).coerceAtLeast(0)
        } else {
            (placement.centerYInOverlay - placement.ringDiameterPx / 2f).roundToInt().coerceAtLeast(0)
        }
    }

    private fun holeWellHeightPx(
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
    ): Int {
        val shelf = placement.contentShelfTopPx(HOLE_CLEARANCE_DP.dp).roundToInt()
        return (shelf - islandTopPx(placement, phase)).coerceAtLeast(0)
    }

    private fun minIslandWidthPx(placement: CameraCutoutPlacement): Int {
        val holeW = placement.holeRectInOverlay?.width ?: placement.ringDiameterPx
        return max(holeW + 24.dp, placement.ringDiameterPx)
    }

    private fun applyContentSlotLayout(phase: CameraPillController.Phase) {
        val wideCard = phase == CameraPillController.Phase.EXPANDED_CARD
        val expandRowW = min(maxContentWidth(), INCOMING_EXPAND_MAX_WIDTH_DP.dp)
        binding.cameraPillContentSlot.updateLayoutParams<LinearLayout.LayoutParams> {
            width = if (wideCard) LayoutParams.MATCH_PARENT else LayoutParams.WRAP_CONTENT
            gravity = if (wideCard) Gravity.FILL_HORIZONTAL else Gravity.CENTER_HORIZONTAL
        }
        binding.cameraPillCard.updateLayoutParams<FrameLayout.LayoutParams> {
            width = if (wideCard) LayoutParams.MATCH_PARENT else LayoutParams.WRAP_CONTENT
            gravity = if (wideCard) Gravity.FILL_HORIZONTAL else Gravity.START
        }
        binding.cameraPillIncomingExpand.updateLayoutParams<FrameLayout.LayoutParams> {
            width = if (phase == CameraPillController.Phase.INCOMING_EXPAND) expandRowW else LayoutParams.WRAP_CONTENT
        }
    }

    private fun measureContentSize(
        model: CameraPillController.UiModel,
        maxWidth: Int,
    ): Pair<Int, Int> {
        applyPhaseContent(model)
        applyPhaseIconVisibility(model)
        applyContentSlotLayout(model.phase)
        if (model.phase == CameraPillController.Phase.EXPANDED_CARD) {
            binding.cameraPillContentSlot.measure(
                MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            binding.cameraPillCard.measure(
                MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            return maxWidth to binding.cameraPillContentSlot.measuredHeight
        }
        if (model.phase == CameraPillController.Phase.INCOMING_EXPAND) {
            val rowW = min(maxWidth, INCOMING_EXPAND_MAX_WIDTH_DP.dp)
            binding.cameraPillIncomingExpand.measure(
                MeasureSpec.makeMeasureSpec(rowW, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            return rowW to binding.cameraPillIncomingExpand.measuredHeight
        }
        val widthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST)
        val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        binding.cameraPillSurface.measure(widthSpec, heightSpec)
        return binding.cameraPillSurface.measuredWidth to binding.cameraPillSurface.measuredHeight
    }

    private fun maxContentWidth(): Int {
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        return max(ringFallback(), overlayW - sideMarginPx() * 2)
    }

    private fun ringFallback(): Int = latestPlacement?.ringDiameterPx?.coerceAtLeast(1) ?: 48

    private fun showSurfaceContent() {
        binding.cameraPillSurface.isVisible = true
        binding.cameraPillSurface.setBackgroundColor(Color.TRANSPARENT)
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
        val kind = if (animate) morphKind(previousPhase, model.phase) else MorphKind.NONE
        applyPhaseContent(model)
        latestPlacement?.let { layoutPillForCurrentPhase(it, animate, kind) }
        previousPhase = model.phase
    }

    private fun applyPhaseContent(model: CameraPillController.UiModel) {
        hideAllSurfaceChildren()
        binding.cameraPillSurface.isVisible = false
        binding.cameraPillSurface.setBackgroundColor(Color.TRANSPARENT)
        binding.cameraPillCard.isVisible = false
        binding.cameraPillRing.isVisible = false
        binding.cameraPillIslandInk.isVisible = false
        binding.cameraPillIslandColumn.isVisible = false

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
                showSurfaceContent()
                binding.cameraPillIncomingCompact.isVisible = true
                binding.cameraPillInitials.text = model.initials
                binding.cameraPillFirstName.text = model.firstName
                binding.cameraPillDot.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
            }
            CameraPillController.Phase.INCOMING_EXPAND -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillIncomingExpand.isVisible = true
                binding.cameraPillExpandName.text = model.firstName
                binding.cameraPillExpandPreview.text = model.preview
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
            }
            CameraPillController.Phase.OTP -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillOtpRow.isVisible = true
                binding.cameraPillOtpCode.text = model.otpCode
                binding.cameraPillCopyIcon.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_otp_cd, model.otpCode)
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillOtpCopiedRow.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_copied_cd)
            }
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sending_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_sending_cd)
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sent_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_sent_cd)
            }
            CameraPillController.Phase.SEND_FAILED -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_send_failed_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_send_failed_cd)
            }
            CameraPillController.Phase.EXPANDED_CARD -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillCard.isVisible = true
                binding.cameraPillSurface.isVisible = false
                val showName = model.firstName.isNotBlank()
                binding.cameraPillCardName.isVisible = showName
                binding.cameraPillCardName.text = model.firstName
                binding.cameraPillPreview.text = model.preview
                binding.cameraPillReply.text = model.replyLabel
                applyContentSlotLayout(model.phase)
            }
        }
        if (model.phase != CameraPillController.Phase.REST) {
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
        private const val OPEN_MORPH_MS = 350L
        private const val CLOSE_MORPH_MS = 280L
        private const val PHASE_MORPH_MS = 300L
        private const val OPEN_CONTENT_FADE_DELAY_MS = 120L
        private const val SIDE_MARGIN_DP = 12
        private const val INCOMING_EXPAND_MAX_WIDTH_DP = 320
        private const val ISLAND_CORNER_RADIUS_DP = 20
        private const val ERROR_STROKE_DP = 2
        val INK_COLOR_LIGHT: Int = Color.parseColor("#FF1A1A18")
        val ERROR_STROKE_COLOR: Int = Color.parseColor("#FFC41E24")
        val PAPER_COLOR_LIGHT: Int = Color.parseColor("#FFF7F6F2")
        /** Marge sous le trou physique : contenu (îlot) commence en dessous. */
        const val HOLE_CLEARANCE_DP = 6
    }
}