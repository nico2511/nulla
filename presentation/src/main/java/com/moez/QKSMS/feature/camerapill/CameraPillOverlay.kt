/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.view.View.MeasureSpec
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
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import kotlin.math.max
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CameraPillEvent
import dev.octoshrimpy.quik.databinding.CameraPillOverlayBinding
import io.reactivex.Observable
import io.reactivex.android.schedulers.AndroidSchedulers
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class CameraPillOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    private val binding = CameraPillOverlayBinding.inflate(LayoutInflater.from(context), this, true)
    private var bridge: CameraPillBridge? = null
    private var latestPlacement: CameraCutoutPlacement? = null
    private var openThread: ((Long) -> Unit)? = null
    private var replyThread: ((Long) -> Unit)? = null
    private var contentGuard: ((Int) -> Unit)? = null
    private var onOtpCopied: ((Long) -> Unit)? = null
    private var latest: CameraPillController.UiModel = CameraPillController.UiModel()
    private var snackbarAnchor: View? = null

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
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setOnTouchListener { _, _ -> false }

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
        super.onDetachedFromWindow()
    }

    fun requestPlacementUpdate() {
        refreshPlacement(ViewCompat.getRootWindowInsets(this))
        ViewCompat.requestApplyInsets(rootView)
    }

    /** Robolectric n'expose pas toujours [ViewCompat.getRootWindowInsets] après dispatch. */
    internal fun applyWindowInsetsForPlacement(insets: WindowInsetsCompat) {
        refreshPlacement(insets)
    }

    /** Robolectric : pas de cutoutPath dans les insets synthétiques. */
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
        positionPill(placement)
        applyRestVisibility(placement)
        layoutAfterPlacement()
    }

    fun currentPlacement(): CameraCutoutPlacement? = latestPlacement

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
                appendLine("ringCenterOnScreen=($ringCx,$ringCy)")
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
        val width = when {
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
            overlayWidthPx = width,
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
            width,
            placement,
        )
        latestPlacement = placement
        positionPill(placement)
        layoutAfterPlacement()
        contentGuard?.invoke(placement.contentPaddingHorizontal)
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(placement)
        }
    }

    private fun applyRestVisibility(placement: CameraCutoutPlacement) {
        val visible = placement.showRing
        binding.cameraPillTouch.isVisible = visible
        binding.cameraPillRing.isVisible = visible
        binding.cameraPillDot.isVisible = visible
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
                render(model)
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

    private fun positionPill(placement: CameraCutoutPlacement) {
        val ringPx = restRingDiameterPx(placement)
        val touchSize = restTouchDiameterPx(placement)
        val cx = placement.centerXInOverlay
        val cy = placement.centerYInOverlay
        val left = (cx - touchSize / 2f).roundToInt()
        val top = (cy - touchSize / 2f).roundToInt()

        binding.cameraPillTouch.layoutParams = FrameLayout.LayoutParams(touchSize, touchSize).apply {
            gravity = Gravity.TOP or Gravity.START
            leftMargin = left.coerceAtLeast(0)
            topMargin = top.coerceAtLeast(0)
        }
        if (latest.phase == CameraPillController.Phase.SENDING) {
            val sendRingPx = resources.getDimensionPixelSize(R.dimen.camera_pill_send_ring)
            binding.cameraPillRing.layoutParams = FrameLayout.LayoutParams(sendRingPx, sendRingPx, Gravity.CENTER)
        } else {
            binding.cameraPillRing.layoutParams = FrameLayout.LayoutParams(ringPx, ringPx, Gravity.CENTER)
        }
        binding.cameraPillTouch.requestLayout()
        binding.root.requestLayout()
        requestLayout()

        binding.cameraPillTouch.post {
            val cardTop = top + touchSize + 8.dp
            binding.cameraPillCard.updateLayoutParams<LayoutParams> {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = cardTop.coerceAtLeast(0)
            }
        }
    }

    private fun restRingDiameterPx(placement: CameraCutoutPlacement): Int {
        if (latest.phase == CameraPillController.Phase.SENDING) {
            return resources.getDimensionPixelSize(R.dimen.camera_pill_send_ring)
        }
        return placement.ringDiameterPx.coerceAtLeast(1)
    }

    /** Zone tactile ≥ anneau, centré sur le même point. */
    private fun restTouchDiameterPx(placement: CameraCutoutPlacement): Int {
        if (latest.phase == CameraPillController.Phase.SENDING) {
            return resources.getDimensionPixelSize(R.dimen.camera_pill_send_ring)
        }
        return max(
            placement.ringDiameterPx,
            CameraCutoutPlacementCalculator.PILL_MIN_TOUCH_PX_FALLBACK,
        )
    }

    private fun render(model: CameraPillController.UiModel) {
        binding.cameraPillDismissScrim.isVisible =
            model.phase == CameraPillController.Phase.EXPANDED_CARD
        binding.cameraPillBanner.isVisible = false
        binding.cameraPillOtpRow.isVisible = false
        binding.cameraPillSentCheck.isVisible = false
        binding.cameraPillSendProgress.isVisible = false
        binding.cameraPillCard.isVisible = false
        binding.cameraPillDot.isVisible = true

        when (model.phase) {
            CameraPillController.Phase.REST -> {
                val visible = latestPlacement?.showRing == true
                binding.cameraPillRing.isVisible = visible
                binding.cameraPillTouch.isVisible = visible
                binding.cameraPillDot.isVisible = visible
                binding.cameraPillTouch.contentDescription = context.getString(R.string.camera_pill_rest_cd)
                binding.cameraPillTouch.scaleX = 1f
                binding.cameraPillTouch.scaleY = 1f
            }
            CameraPillController.Phase.INCOMING_EXPAND,
            CameraPillController.Phase.INCOMING_HOLD,
            -> {
                binding.cameraPillRing.isVisible = false
                binding.cameraPillBanner.isVisible = true
                binding.cameraPillInitials.text = model.initials
                binding.cameraPillFirstName.text = model.firstName
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
                val scale = 0.6f + model.expandProgress * 0.4f
                binding.cameraPillTouch.scaleX = scale
                binding.cameraPillTouch.scaleY = scale
            }
            CameraPillController.Phase.OTP -> {
                binding.cameraPillRing.isVisible = false
                binding.cameraPillOtpRow.isVisible = true
                binding.cameraPillOtpCode.text = model.otpCode
                binding.cameraPillCopyIcon.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_otp_cd, model.otpCode)
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillRing.isVisible = false
                binding.cameraPillOtpRow.isVisible = true
                binding.cameraPillOtpCode.text = model.otpCode
                binding.cameraPillCopyIcon.isVisible = false
                binding.cameraPillSentCheck.isVisible = true
                binding.cameraPillTouch.contentDescription = context.getString(R.string.camera_pill_copied_cd)
            }
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillRing.isVisible = true
                binding.cameraPillSendProgress.isVisible = true
                binding.cameraPillTouch.contentDescription = context.getString(R.string.camera_pill_sending_cd)
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillRing.isVisible = false
                binding.cameraPillBanner.isVisible = true
                binding.cameraPillSentCheck.isVisible = true
                binding.cameraPillTouch.contentDescription = context.getString(R.string.camera_pill_sent_cd)
            }
            CameraPillController.Phase.EXPANDED_CARD -> {
                binding.cameraPillRing.isVisible = false
                binding.cameraPillBanner.isVisible = true
                binding.cameraPillDot.isVisible = false
                binding.cameraPillCard.isVisible = true
                binding.cameraPillPreview.text = model.preview
                binding.cameraPillReply.text = model.replyLabel
            }
        }
        latestPlacement?.let { positionPill(it) }
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).roundToInt()
}