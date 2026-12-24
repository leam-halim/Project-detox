package com.projectdetox.app.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.projectdetox.app.R
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.repository.DailyUsageRepository
import com.projectdetox.app.domain.todayFlow
import com.projectdetox.app.service.AppLog
import com.projectdetox.app.service.MonitoringStateHolder
import com.projectdetox.app.service.MonitoringStatusHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DynamicIslandOverlay(
    private val context: Context,
    private val scope: CoroutineScope,
    private val repository: DailyUsageRepository,
    private val dailyLimitFlow: Flow<Int> = flowOf(DailyLimitPolicy.DEFAULT_DAILY_LIMIT),
) {

    private data class IslandData(
        val status: MonitoringStatus,
        val monitoring: MonitoringState,
        val totalToday: Int,
        val lastInstagramActivityAt: Long,
        val dailyLimit: Int,
    )

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density

    private var capsule: FrameLayout? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var capsuleBackground: GradientDrawable? = null
    private var compactContent: LinearLayout? = null
    private var expandedContent: LinearLayout? = null
    private var countCompact: TextView? = null
    private var countExpanded: TextView? = null
    private var statusExpanded: TextView? = null

    private var compactWidth = 0
    private var compactHeight = 0
    private var expandedWidth = 0
    private var expandedHeight = 0

    private var isExpanded = false
    private var sizeAnimator: ValueAnimator? = null
    private var countAnimator: ValueAnimator? = null
    private var shownCount = 0
    private var targetCount = 0
    private var collectJob: Job? = null

    /** Idempotent: cancels any previous collector before starting a new one. */
    fun start() {
        collectJob?.cancel()
        collectJob = scope.launch(Dispatchers.Main) {
            todayFlow()
                .flatMapLatest { today ->
                    combine(
                        MonitoringStatusHolder.status,
                        MonitoringStateHolder.state,
                        repository.observeTotalForDate(today),
                        MonitoringStatusHolder.lastInstagramActivityAt,
                        dailyLimitFlow,
                    ) { status, monitoring, total, lastIg, limit ->
                        IslandData(
                            status = status,
                            monitoring = monitoring,
                            totalToday = total,
                            lastInstagramActivityAt = lastIg,
                            dailyLimit = limit,
                        )
                    }
                }.collect { render(it) }
        }
    }

    fun stop() {
        collectJob?.cancel()
        collectJob = null
        sizeAnimator?.cancel()
        countAnimator?.cancel()
        detachWindow()
    }

    private fun render(data: IslandData) {
        val shouldShow = IslandPolicy.shouldShow(
            monitoringState = data.monitoring,
            status = data.status,
            lastInstagramActivityAtMs = data.lastInstagramActivityAt,
            nowMs = SystemClock.elapsedRealtime(),
        ) && Settings.canDrawOverlays(context)
        if (!shouldShow) {
            if (capsule != null) {
                AppLog.i(TAG, "island hidden monitoring=${data.monitoring} status=${data.status}")
                stopAnimators()
                detachWindow()
            }
            return
        }

        if (capsule == null) {
            attachWindow()
            AppLog.i(TAG, "island shown total=${data.totalToday}")
        }
        updateMonitoringStatus(data.monitoring, data.totalToday, data.dailyLimit)
        applyCount(data.totalToday)
    }

    private fun attachWindow() {
        val capsuleView = buildCapsule()
        countCompact?.text = "999"
        countExpanded?.text = "999"
        measureContents()

        compactWidth = compactContent?.measuredWidth ?: 0
        compactHeight = compactContent?.measuredHeight ?: 0
        expandedWidth = expandedContent?.measuredWidth ?: 0
        expandedHeight = expandedContent?.measuredHeight ?: 0
        countCompact?.text = "0"
        countExpanded?.text = "0"

        if (compactWidth <= 0 || compactHeight <= 0) {
            compactWidth = dp(72f)
            compactHeight = dp(32f)
        }
        if (expandedHeight <= 0) {
            expandedHeight = dp(72f)
        }

        windowParams = WindowManager.LayoutParams(
            compactWidth,
            compactHeight,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = safeTop()
            // Allow the overlay to report DisplayCutout insets (camera hole).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        shownCount = targetCount
        setCountTexts(targetCount)
        compactContent?.visibility = View.VISIBLE
        compactContent?.alpha = 1f
        expandedContent?.visibility = View.INVISIBLE
        expandedContent?.alpha = 0f
        isExpanded = false
        capsuleBackground?.cornerRadius = compactHeight / 2f

        try {
            windowManager.addView(capsuleView, windowParams)
            capsule = capsuleView
            capsuleView.post {
                correctYToCamera(capsuleView)
                relayoutAfterAttach()
            }
        } catch (error: RuntimeException) {
            AppLog.i(TAG, "addView failed: ${error.message}")
            capsule = null
        }
    }

    private fun relayoutAfterAttach() {
        val params = windowParams ?: return
        val view = capsule ?: return
        measureContents()
        val measuredW = compactContent?.measuredWidth ?: 0
        val measuredH = compactContent?.measuredHeight ?: 0
        if (measuredW > 0 && measuredH > 0 &&
            (measuredW != params.width || measuredH != params.height)
        ) {
            compactWidth = measuredW
            compactHeight = measuredH
            params.width = measuredW
            params.height = measuredH
            capsuleBackground?.cornerRadius = measuredH / 2f
            try {
                windowManager.updateViewLayout(view, params)
            } catch (error: RuntimeException) {
                AppLog.i(TAG, "relayout updateViewLayout failed: ${error.message}")
            }
        }
    }

    private fun detachWindow() {
        val view = capsule ?: return
        try {
            windowManager.removeView(view)
        } catch (error: RuntimeException) {
            AppLog.i(TAG, "removeView failed: ${error.message}")
        }
        capsule = null
        windowParams = null
    }

    private fun stopAnimators() {
        sizeAnimator?.cancel()
        sizeAnimator = null
        countAnimator?.cancel()
        countAnimator = null
    }

    private fun buildCapsule(): FrameLayout {
        val capsuleView = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
        }
        capsuleBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.BLACK)
            setStroke(dp(1f), 0x1FFFFFFF)
            cornerRadius = dp(18f).toFloat()
        }
        capsuleView.background = capsuleBackground

        val compact = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10f), dp(6f), dp(12f), dp(6f))
            addView(
                ImageView(context).apply {
                    setImageResource(R.mipmap.ic_launcher)
                    layoutParams = LinearLayout.LayoutParams(dp(20f), dp(20f))
                    scaleType = ImageView.ScaleType.CENTER_CROP
                },
            )
            addView(
                TextView(context).apply {
                    countCompact = this
                    setTextColor(Color.WHITE)
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(7f), 0, 0, 0)
                    includeFontPadding = false
                    isSingleLine = true
                    text = "0"
                },
            )
        }

        val expanded = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            minimumWidth = dp(220f)
            addView(
                ImageView(context).apply {
                    setImageResource(R.mipmap.ic_launcher)
                    layoutParams = LinearLayout.LayoutParams(dp(48f), dp(48f))
                    scaleType = ImageView.ScaleType.CENTER_CROP
                },
            )
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12f), 0, dp(8f), 0)
                    addView(
                        TextView(context).apply {
                            countExpanded = this
                            setTextColor(Color.WHITE)
                            textSize = 22f
                            typeface = Typeface.DEFAULT_BOLD
                            includeFontPadding = false
                            isSingleLine = true
                            text = "0"
                        },
                    )
                    addView(
                        TextView(context).apply {
                            setTextColor(0xCCFFFFFF.toInt())
                            textSize = 11f
                            includeFontPadding = false
                            isSingleLine = true
                            setPadding(0, dp(2f), 0, 0)
                            text = context.getString(R.string.island_video_today_label)
                        },
                    )
                },
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f,
                ),
            )
            addView(
                TextView(context).apply {
                    statusExpanded = this
                    setTextColor(0xFF66B2FF.toInt())
                    textSize = 11f
                    gravity = Gravity.CENTER_VERTICAL or Gravity.END
                    includeFontPadding = false
                    isSingleLine = true
                    text = ""
                },
            )
            visibility = View.INVISIBLE
        }

        compactContent = compact
        expandedContent = expanded

        capsuleView.addView(
            compact,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )
        capsuleView.addView(
            expanded,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )

        capsuleView.setOnClickListener { toggleExpanded() }
        return capsuleView
    }

    private fun measureContents() {
        val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        compactContent?.measure(unspecified, unspecified)
        expandedContent?.measure(unspecified, unspecified)
    }

    private fun toggleExpanded() {
        val params = windowParams ?: return
        val view = capsule ?: return
        measureContents()
        compactWidth = compactContent?.measuredWidth ?: compactWidth
        compactHeight = compactContent?.measuredHeight ?: compactHeight
        expandedWidth = expandedContent?.measuredWidth ?: expandedWidth
        expandedHeight = expandedContent?.measuredHeight ?: expandedHeight

        val expand = !isExpanded
        isExpanded = expand

        if (expand) {
            expandedContent?.visibility = View.VISIBLE
        }

        val fromWidth = params.width
        val fromHeight = params.height
        val toWidth = if (expand) expandedWidth else compactWidth
        val toHeight = if (expand) expandedHeight else compactHeight
        val fromRadius = capsuleBackground?.cornerRadius ?: (fromHeight / 2f)
        val toRadius = if (expand) dp(24f).toFloat() else toHeight / 2f

        sizeAnimator?.cancel()
        sizeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ANIMATION_DURATION_MS
            interpolator = OvershootInterpolator(0.9f)
            addUpdateListener { animator ->
                val t = (animator.animatedValue as Float).coerceIn(0f, 1f)
                params.width = (fromWidth + (toWidth - fromWidth) * t).toInt()
                params.height = (fromHeight + (toHeight - fromHeight) * t).toInt()
                capsuleBackground?.cornerRadius = lerp(fromRadius, toRadius, t)
                compactContent?.alpha = 1f - t
                expandedContent?.alpha = t
                try {
                    windowManager.updateViewLayout(view, params)
                } catch (error: RuntimeException) {
                    AppLog.i(TAG, "updateViewLayout failed: ${error.message}")
                    cancel()
                }
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (!isExpanded) {
                        expandedContent?.visibility = View.INVISIBLE
                        expandedContent?.alpha = 0f
                        compactContent?.alpha = 1f
                        params.width = compactWidth
                        params.height = compactHeight
                        capsuleBackground?.cornerRadius = compactHeight / 2f
                    } else {
                        compactContent?.alpha = 0f
                        expandedContent?.alpha = 1f
                        params.width = expandedWidth
                        params.height = expandedHeight
                        capsuleBackground?.cornerRadius = dp(24f).toFloat()
                    }
                    try {
                        windowManager.updateViewLayout(view, params)
                    } catch (error: RuntimeException) {
                        AppLog.i(TAG, "final updateViewLayout failed: ${error.message}")
                    }
                }
            })
            start()
        }
    }

    private fun applyCount(total: Int) {
        if (total == targetCount) return
        targetCount = total
        ensureCapacityFor(total)

        countAnimator?.cancel()
        val from = shownCount
        if (from == total) {
            setCountTexts(total)
            return
        }
        countAnimator = ValueAnimator.ofInt(from, total).apply {
            duration = COUNT_ANIMATION_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val value = animator.animatedValue as Int
                shownCount = value
                setCountTexts(value)
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    shownCount = targetCount
                    setCountTexts(targetCount)
                }
            })
            start()
        }
    }

    private fun ensureCapacityFor(value: Int) {
        if (isExpanded) return
        val params = windowParams ?: return
        val view = capsule ?: return
        val previous = countCompact?.text
        countCompact?.text = value.toString()
        measureContents()
        val measuredW = compactContent?.measuredWidth ?: 0
        val measuredH = compactContent?.measuredHeight ?: 0
        countCompact?.text = previous
        if (measuredW > params.width || measuredH > params.height) {
            compactWidth = maxOf(measuredW, compactWidth)
            compactHeight = maxOf(measuredH, compactHeight)
            params.width = compactWidth
            params.height = compactHeight
            capsuleBackground?.cornerRadius = compactHeight / 2f
            try {
                windowManager.updateViewLayout(view, params)
            } catch (error: RuntimeException) {
                AppLog.i(TAG, "resize failed: ${error.message}")
            }
        }
    }

    private fun setCountTexts(value: Int) {
        val text = value.toString()
        countCompact?.text = text
        countExpanded?.text = text
    }

    private fun updateMonitoringStatus(monitoring: MonitoringState, totalToday: Int, dailyLimit: Int) {
        val limitStatus = DailyLimitPolicy.evaluate(totalToday, dailyLimit)
        when (limitStatus) {
            LimitStatus.LIMIT_REACHED -> {
                statusExpanded?.text = context.getString(R.string.limit_status_reached)
                statusExpanded?.setTextColor(0xFFFF6B6B.toInt())
                return
            }
            LimitStatus.NEAR_LIMIT -> {
                statusExpanded?.text = context.getString(R.string.limit_status_near)
                statusExpanded?.setTextColor(0xFFFFB347.toInt())
                return
            }
            LimitStatus.OK -> Unit
        }
        val labelRes = when (monitoring) {
            MonitoringState.ACTIVE -> R.string.monitoring_state_active
            MonitoringState.PAUSED -> R.string.monitoring_state_paused
            MonitoringState.DISABLED -> R.string.monitoring_state_disabled
        }
        statusExpanded?.text = context.getString(labelRes)
        statusExpanded?.setTextColor(0xFF66B2FF.toInt())
    }

    private fun safeTop(): Int {
        // Best-effort initial Y (absolute). Corrected after attach via correctYToCamera.
        val cutoutBottom = resolveCutoutBottomPx()
        val statusBar = statusBarHeightPx()
        val y = IslandPosition.capsuleTopY(
            cutoutBottomPx = cutoutBottom,
            statusBarPx = statusBar,
            gapBelowCutoutPx = IslandPosition.GAP_BELOW_CUTOUT_PX,
            gapBelowStatusBarPx = IslandPosition.GAP_BELOW_STATUS_BAR_PX,
        )
        AppLog.i(TAG, "safeTop initial y=$y cutoutBottom=$cutoutBottom statusBar=$statusBar")
        return y
    }

    /**
     * Align the capsule so its absolute screen top sits just under the camera cutout.
     * Overlay [WindowManager.LayoutParams.y] is relative to the window parent frame
     * (which may already start below the cutout/status bar), so we measure the real
     * on-screen position and shift by the delta.
     */
    private fun correctYToCamera(view: View) {
        val params = windowParams ?: return
        val cutoutBottom = resolveCutoutBottomPx()
        val statusBar = statusBarHeightPx()
        val desiredAbsY = IslandPosition.capsuleTopY(
            cutoutBottomPx = cutoutBottom,
            statusBarPx = statusBar,
            gapBelowCutoutPx = IslandPosition.GAP_BELOW_CUTOUT_PX,
            gapBelowStatusBarPx = IslandPosition.GAP_BELOW_STATUS_BAR_PX,
        )
        val location = IntArray(2)
        view.getLocationOnScreen(location)
        val currentAbsY = location[1]
        val delta = desiredAbsY - currentAbsY
        if (delta == 0) {
            AppLog.i(TAG, "safeTop ok absY=$currentAbsY cutoutBottom=$cutoutBottom")
            return
        }
        params.y += delta
        try {
            windowManager.updateViewLayout(view, params)
            AppLog.i(
                TAG,
                "safeTop corrected absY=$desiredAbsY was=$currentAbsY " +
                    "y=${params.y} cutoutBottom=$cutoutBottom statusBar=$statusBar",
            )
        } catch (error: RuntimeException) {
            AppLog.i(TAG, "safeTop correct failed: ${error.message}")
        }
    }

    private fun statusBarHeightPx(): Int {
        val statusBarId =
            context.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (statusBarId > 0) {
            val height = context.resources.getDimensionPixelSize(statusBarId)
            if (height > 0) return height
        }
        return dp(24f)
    }

    private fun resolveCutoutBottomPx(): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return 0
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val cutout = wm.currentWindowMetrics.windowInsets.displayCutout
                if (cutout != null) {
                    val rectBottoms = cutout.boundingRects.map { it.bottom }
                    val fromRects = IslandPosition.cutoutBottomFromRects(rectBottoms)
                    if (fromRects > 0) return fromRects
                    if (cutout.safeInsetTop > 0) return cutout.safeInsetTop
                }
            }
            val cutoutId = context.resources.getIdentifier(
                "display_cutout_height",
                "dimen",
                "android",
            )
            if (cutoutId > 0) {
                val height = context.resources.getDimensionPixelSize(cutoutId)
                if (height > 0) height else 0
            } else {
                0
            }
        } catch (error: RuntimeException) {
            0
        }
    }

    private fun dp(value: Float): Int = (value * density).toInt()

    private fun lerp(from: Float, to: Float, fraction: Float): Float =
        from + (to - from) * fraction

    companion object {
        private const val TAG = "DetoxIsland"
        private const val ANIMATION_DURATION_MS = 320L
        private const val COUNT_ANIMATION_DURATION_MS = 300L
    }
}
