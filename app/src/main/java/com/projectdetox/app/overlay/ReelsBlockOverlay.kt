package com.projectdetox.app.overlay

import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.projectdetox.app.MainActivity
import com.projectdetox.app.R
import com.projectdetox.app.domain.BlockPolicy
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.LimitStatus
import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.repository.DailyUsageRepository
import com.projectdetox.app.domain.todayFlow
import com.projectdetox.app.service.AppLog
import com.projectdetox.app.service.LimitBlockHolder
import com.projectdetox.app.service.MonitoringStateHolder
import com.projectdetox.app.service.MonitoringStatusHolder
import com.projectdetox.app.ui.OverrideFormContract
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * Full-screen confirmation shown only over a short-video surface when the
 * daily limit is reached. There is no quick exit: the only way to keep
 * counting today is to open Detox and submit the override reason form.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReelsBlockOverlay(
    private val context: android.content.Context,
    private val scope: CoroutineScope,
    private val repository: DailyUsageRepository,
    private val dailyLimitFlow: kotlinx.coroutines.flow.Flow<Int>,
    private val nowDate: () -> LocalDate = { LocalDate.now() },
) {

    private data class BlockData(
        val limitStatus: LimitStatus,
        val monitoring: MonitoringState,
        val status: MonitoringStatus,
        val totalToday: Int,
        val dailyLimit: Int,
        val overrideDate: LocalDate?,
        val lastTargetActivityAt: Long,
    )

    private val windowManager =
        context.getSystemService(android.content.Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density

    private var rootView: LinearLayout? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var countText: TextView? = null
    private var bodyText: TextView? = null
    private var collectJob: Job? = null

    fun start() {
        collectJob?.cancel()
        collectJob = scope.launch(Dispatchers.Main) {
            todayFlow()
                .flatMapLatest { today ->
                    combine(
                        MonitoringStatusHolder.status,
                        MonitoringStateHolder.state,
                        repository.observeTotalForDate(today),
                        dailyLimitFlow,
                        LimitBlockHolder.overrideDate,
                    ) { status, monitoring, total, limit, override ->
                        BlockData(
                            limitStatus = DailyLimitPolicy.evaluate(total, limit),
                            monitoring = monitoring,
                            status = status,
                            totalToday = total,
                            dailyLimit = limit,
                            overrideDate = override,
                            lastTargetActivityAt = 0L,
                        )
                    }.combine(MonitoringStatusHolder.lastTargetActivityAt) { data, lastTarget ->
                        data.copy(lastTargetActivityAt = lastTarget)
                    }
                }.collect { render(it) }
        }
    }

    fun stop() {
        collectJob?.cancel()
        collectJob = null
        detachWindow()
    }

    private fun render(data: BlockData) {
        val today = nowDate()
        val shouldShow = Settings.canDrawOverlays(context) &&
            BlockPolicy.shouldShowOverlay(
                limitStatus = data.limitStatus,
                monitoringActive = data.monitoring == MonitoringState.ACTIVE,
                reelsDetected = data.status == MonitoringStatus.REELS_DETECTED,
                overrideDate = data.overrideDate,
                today = today,
                lastTargetActivityAtMs = data.lastTargetActivityAt,
                nowMs = SystemClock.elapsedRealtime(),
            )
        if (!shouldShow) {
            if (rootView != null) {
                AppLog.i(
                    TAG,
                    "block hidden status=${data.limitStatus} page=${data.status} " +
                        "override=${data.overrideDate}",
                )
                detachWindow()
            }
            return
        }

        if (rootView == null) {
            attachWindow()
            AppLog.i(TAG, "block shown total=${data.totalToday} limit=${data.dailyLimit}")
        }
        countText?.text = context.getString(
            R.string.block_count_format,
            data.totalToday,
            data.dailyLimit,
        )
        bodyText?.text = context.getString(
            R.string.block_body,
            data.totalToday,
            data.dailyLimit,
        )
    }

    private fun attachWindow() {
        val view = buildContent()
        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }

        try {
            windowManager.addView(view, params)
            rootView = view
            windowParams = params
        } catch (error: RuntimeException) {
            AppLog.i(TAG, "addView failed: ${error.message}")
            rootView = null
        }
    }

    private fun detachWindow() {
        val view = rootView ?: return
        try {
            windowManager.removeView(view)
        } catch (error: RuntimeException) {
            AppLog.i(TAG, "removeView failed: ${error.message}")
        }
        rootView = null
        windowParams = null
    }

    private fun buildContent(): LinearLayout {
        fun dp(value: Float): Int = (value * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xF2000000.toInt())
            setPadding(dp(32f), dp(32f), dp(32f), dp(32f))
        }

        val title = TextView(context).apply {
            text = context.getString(R.string.block_title)
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        countText = TextView(context).apply {
            setTextColor(0xFFB0B0B0.toInt())
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, dp(12f), 0, dp(8f))
        }
        root.addView(
            countText,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        bodyText = TextView(context).apply {
            setTextColor(0xFFDDDDDD.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(24f))
        }
        root.addView(
            bodyText,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        val openAppButton = Button(context).apply {
            text = context.getString(R.string.block_open_app_action)
            isAllCaps = false
            setOnClickListener { openOverrideForm() }
        }
        root.addView(
            openAppButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(12f) },
        )

        val note = TextView(context).apply {
            text = context.getString(R.string.block_note)
            setTextColor(0x88FFFFFF.toInt())
            textSize = 12f
            gravity = Gravity.CENTER
        }
        root.addView(
            note,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        return root
    }

    private fun openOverrideForm() {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(OverrideFormContract.EXTRA_OPEN_OVERRIDE_FORM, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            AppLog.i(TAG, "override form requested")
        } catch (error: RuntimeException) {
            AppLog.i(TAG, "open override form failed: ${error.message}")
        }
    }

    companion object {
        private const val TAG = "DetoxBlockOverlay"
    }
}
