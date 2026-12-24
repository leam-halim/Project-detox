package com.projectdetox.app.overlay

import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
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
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * Full-screen block shown only over Instagram Reels when the daily limit is
 * reached. Exit requires a math challenge; success dismisses the overlay for
 * the rest of the day (counts remain blocked until the limit is raised or the
 * date rolls over).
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
        val dismissedDate: LocalDate?,
        val lastInstagramActivityAt: Long,
    )

    private val windowManager =
        context.getSystemService(android.content.Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density

    private var rootView: LinearLayout? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var countText: TextView? = null
    private var promptText: TextView? = null
    private var answerInput: EditText? = null
    private var errorText: TextView? = null
    private var collectJob: Job? = null

    private var currentChallenge: BlockPolicy.Challenge? = null
    private var isChallengeVisible = false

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
                        LimitBlockHolder.dismissedDate,
                    ) { status, monitoring, total, limit, dismissed ->
                        BlockData(
                            limitStatus = DailyLimitPolicy.evaluate(total, limit),
                            monitoring = monitoring,
                            status = status,
                            totalToday = total,
                            dailyLimit = limit,
                            dismissedDate = dismissed,
                            lastInstagramActivityAt = 0L,
                        )
                    }.combine(MonitoringStatusHolder.lastInstagramActivityAt) { data, lastIg ->
                        data.copy(lastInstagramActivityAt = lastIg)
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
                dismissedDate = data.dismissedDate,
                today = today,
                lastInstagramActivityAtMs = data.lastInstagramActivityAt,
                nowMs = SystemClock.elapsedRealtime(),
            )
        if (!shouldShow) {
            if (rootView != null) {
                AppLog.i(
                    TAG,
                    "block hidden status=${data.limitStatus} page=${data.status} " +
                        "dismissed=${data.dismissedDate}",
                )
                detachWindow()
            }
            return
        }

        if (rootView == null) {
            attachWindow(today)
            AppLog.i(TAG, "block shown total=${data.totalToday} limit=${data.dailyLimit}")
        }
        countText?.text = context.getString(
            R.string.block_count_format,
            data.totalToday,
            data.dailyLimit,
        )
        if (!isChallengeVisible) {
            currentChallenge = BlockPolicy.challengeFor(today)
            promptText?.text = context.getString(
                R.string.block_challenge_prompt,
                currentChallenge?.prompt.orEmpty(),
            )
        }
    }

    private fun attachWindow(today: LocalDate) {
        val view = buildContent(today)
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
            isChallengeVisible = false
            currentChallenge = BlockPolicy.challengeFor(today)
            promptText?.text = context.getString(
                R.string.block_challenge_prompt,
                currentChallenge?.prompt.orEmpty(),
            )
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
        isChallengeVisible = false
        answerInput?.setText("")
        errorText?.visibility = View.GONE
    }

    private fun buildContent(today: LocalDate): LinearLayout {
        val density = this.density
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

        val body = TextView(context).apply {
            text = context.getString(R.string.block_body)
            setTextColor(0xFFDDDDDD.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(24f))
        }
        root.addView(
            body,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        val exitButton = Button(context).apply {
            text = context.getString(R.string.block_exit_action)
            isAllCaps = false
            setOnClickListener { showChallenge(today) }
        }
        root.addView(
            exitButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(12f) },
        )

        // Hidden challenge panel
        val challengePanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(16f), dp(16f), dp(16f), dp(16f))
            setBackgroundColor(0x33FFFFFF)
        }

        promptText = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(12f))
        }
        challengePanel.addView(promptText)

        answerInput = EditText(context).apply {
            hint = context.getString(R.string.block_challenge_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(Color.WHITE)
            setHintTextColor(0x88FFFFFF.toInt())
            gravity = Gravity.CENTER
            textSize = 18f
        }
        challengePanel.addView(
            answerInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(12f) },
        )

        errorText = TextView(context).apply {
            setTextColor(0xFFFF6B6B.toInt())
            textSize = 13f
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, 0, 0, dp(8f))
        }
        challengePanel.addView(errorText)

        val submit = Button(context).apply {
            text = context.getString(R.string.block_challenge_submit)
            isAllCaps = false
            setOnClickListener { submitChallenge(today) }
        }
        challengePanel.addView(
            submit,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        root.addView(
            challengePanel,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        // Store panel visibility via tag for showChallenge
        root.tag = challengePanel
        return root
    }

    private fun showChallenge(today: LocalDate) {
        val panel = rootView?.tag as? LinearLayout ?: return
        currentChallenge = BlockPolicy.challengeFor(today)
        promptText?.text = context.getString(
            R.string.block_challenge_prompt,
            currentChallenge?.prompt.orEmpty(),
        )
        errorText?.visibility = View.GONE
        answerInput?.setText("")
        panel.visibility = View.VISIBLE
        isChallengeVisible = true
        answerInput?.requestFocus()
    }

    private fun submitChallenge(today: LocalDate) {
        val challenge = currentChallenge ?: BlockPolicy.challengeFor(today)
        val input = answerInput?.text?.toString()
        if (BlockPolicy.isChallengeCorrect(input, challenge.answer)) {
            LimitBlockHolder.dismissFor(today)
            AppLog.i(TAG, "block dismissed for today after challenge")
            detachWindow()
        } else {
            errorText?.text = context.getString(R.string.block_challenge_wrong)
            errorText?.visibility = View.VISIBLE
            answerInput?.setText("")
        }
    }

    companion object {
        private const val TAG = "DetoxBlockOverlay"
    }
}
