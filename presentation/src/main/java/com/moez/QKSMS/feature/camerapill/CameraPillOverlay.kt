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
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.snackbar.Snackbar
import com.uber.autodispose.ScopeProvider
import com.uber.autodispose.autoDisposable
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacementCalculator
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CameraPillEvent
import dev.octoshrimpy.quik.camerapill.CutoutRect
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
    private var placementCenterX: Int = 0
    private var openThread: ((Long) -> Unit)? = null
    private var replyThread: ((Long) -> Unit)? = null
    private var contentGuard: ((Int) -> Unit)? = null
    private var onOtpCopied: ((Long) -> Unit)? = null
    private var latest: CameraPillController.UiModel = CameraPillController.UiModel()

    init {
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

        ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
            val cutout = insets.displayCutout
            val rects = cutout?.boundingRects.orEmpty().map {
                CutoutRect(it.left, it.top, it.right, it.bottom)
            }
            val statusTop = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout(),
            ).top
            val width = if (v.width > 0) v.width else resources.displayMetrics.widthPixels
            val placement = CameraCutoutPlacementCalculator.compute(width, statusTop, rects)
            placementCenterX = placement.pillCenterX
            positionPill(placement.pillTop)
            contentGuard?.invoke(placement.contentPaddingHorizontal)
            insets
        }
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
    }

    fun unbind() {
        bridge?.setHostActive(false)
        bridge = null
    }

    private fun copyOtp(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("otp", code))
        Snackbar.make(this, R.string.camera_pill_copied_cd, Snackbar.LENGTH_SHORT).show()
        bridge?.dispatch(CameraPillEvent.OtpCopied)
        latest.threadId.takeIf { it != 0L }?.let { onOtpCopied?.invoke(it) }
    }

    private fun positionPill(top: Int) {
        binding.cameraPillTouch.updateLayoutParams<LayoutParams> {
            gravity = Gravity.TOP or Gravity.START
            width = ViewGroup.LayoutParams.WRAP_CONTENT
            height = resources.getDimensionPixelSize(R.dimen.camera_pill_touch_height)
            topMargin = top
            leftMargin = 0
        }
        binding.cameraPillTouch.post {
            val half = binding.cameraPillTouch.width / 2
            binding.cameraPillTouch.updateLayoutParams<LayoutParams> {
                leftMargin = (placementCenterX - half).coerceAtLeast(0)
            }
            binding.cameraPillCard.updateLayoutParams<LayoutParams> {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = top + binding.cameraPillTouch.height + 8.dp
            }
        }
    }

    private fun render(model: CameraPillController.UiModel) {
        updateOverlayFootprint(model.phase == CameraPillController.Phase.EXPANDED_CARD)
        binding.cameraPillBanner.isVisible = false
        binding.cameraPillOtpRow.isVisible = false
        binding.cameraPillSentCheck.isVisible = false
        binding.cameraPillSendProgress.isVisible = false
        binding.cameraPillCard.isVisible = false
        binding.cameraPillDismissScrim.isVisible = false
        binding.cameraPillDot.isVisible = true

        when (model.phase) {
            CameraPillController.Phase.REST -> {
                binding.cameraPillRing.isVisible = true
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
                binding.cameraPillRing.isVisible = true
                binding.cameraPillSendProgress.isVisible = false
                binding.cameraPillSentCheck.isVisible = true
                binding.cameraPillTouch.contentDescription = context.getString(R.string.camera_pill_sent_cd)
            }
            CameraPillController.Phase.EXPANDED_CARD -> {
                binding.cameraPillRing.isVisible = false
                binding.cameraPillBanner.isVisible = true
                binding.cameraPillDot.isVisible = false
                binding.cameraPillDismissScrim.isVisible = true
                binding.cameraPillCard.isVisible = true
                binding.cameraPillPreview.text = model.preview
                binding.cameraPillReply.text = model.replyLabel
            }
        }
    }

  private fun updateOverlayFootprint(fullScreenScrim: Boolean) {
        val parentParams = layoutParams as? MarginLayoutParams ?: return
        if (fullScreenScrim) {
            parentParams.width = LayoutParams.MATCH_PARENT
            parentParams.height = LayoutParams.MATCH_PARENT
        } else {
            parentParams.width = LayoutParams.WRAP_CONTENT
            parentParams.height = LayoutParams.WRAP_CONTENT
        }
        layoutParams = parentParams
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).roundToInt()
}