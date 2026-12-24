package com.projectdetox.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.projectdetox.app.data.DataContainer
import com.projectdetox.app.domain.CounterEngine
import com.projectdetox.app.domain.DailyLimitPolicy
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.VideoDetectionState
import com.projectdetox.app.overlay.DynamicIslandOverlay
import com.projectdetox.app.overlay.ReelsBlockOverlay
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class DetoxAccessibilityService : AccessibilityService() {

    private data class WindowStructure(
        val viewIds: Set<String>,
        val classNames: Set<String>,
        val tabStates: List<String>,
        val selectedTabIds: Set<String>,
        val contentDescs: List<String>,
        val visitedNodes: Int,
        val truncated: Boolean,
    )

    private val detector = MultiAppSurfaceDetector()
    private val videoEngine = VideoDetectionEngine(
        isLimitBlocked = LimitBlockHolder::shouldBlockCount,
        supportedPackages = detector.targetPackages,
    )
    private val counterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val counterEngine: CounterEngine by lazy {
        DataContainer.counterEngine(applicationContext)
    }
    private val islandOverlay: DynamicIslandOverlay by lazy {
        DynamicIslandOverlay(
            context = applicationContext,
            scope = counterScope,
            repository = DataContainer.repository(applicationContext),
            dailyLimitFlow = DataContainer.dailyLimitStore(applicationContext).dailyLimit,
        )
    }
    private val blockOverlay: ReelsBlockOverlay by lazy {
        ReelsBlockOverlay(
            context = applicationContext,
            scope = counterScope,
            repository = DataContainer.repository(applicationContext),
            dailyLimitFlow = DataContainer.dailyLimitStore(applicationContext).dailyLimit,
        )
    }
    private val limitNotifier: LimitNotifier by lazy {
        LimitNotifier(
            context = applicationContext,
            repository = DataContainer.repository(applicationContext),
            limitStore = DataContainer.dailyLimitStore(applicationContext),
            scope = counterScope,
        )
    }
    private var lastContentEvaluationAt = 0L
    private var lastLoggedStructure: WindowStructure? = null
    private var lastPublishedPackage: String? = null

    init {
        videoEngine.onVideoCounted = { event ->
            counterScope.launch {
                try {
                    val counted = counterEngine.onVideoCounted(event)
                    AppLog.i(TAG, "counter counted=$counted id=${event.id} package=${event.packageName}")
                } catch (error: Exception) {
                    // Never crash the service if Room write fails. CounterEngine already
                    // removed the id from its dedupe set; this event is not auto-retried.
                    AppLog.i(TAG, "counter persist failed id=${event.id} error=${error.message}")
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        MonitoringStateHolder.initialize(applicationContext)
        MonitoringStateHolder.setServiceConnected(connected = true)
        LimitBlockHolder.initialize(applicationContext)
        primeLimitStatus()
        islandOverlay.start()
        blockOverlay.start()
        limitNotifier.start()
        AppLog.i(TAG, "service connected state=${MonitoringStateHolder.state.value}")
        syncEngine(
            videoEngine.onMonitoringStateChanged(
                MonitoringStateHolder.state.value,
                SystemClock.elapsedRealtime(),
            ),
        )
        evaluateCurrentWindow(source = "service_connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val now = SystemClock.elapsedRealtime()
        if (!MonitoringStateHolder.isProcessingEnabled()) {
            syncEngine(videoEngine.onMonitoringStateChanged(MonitoringStateHolder.state.value, now))
            if (lastLoggedStructure != null) {
                lastLoggedStructure = null
                AppLog.i(TAG, "monitoring not active (${MonitoringStateHolder.state.value}), structure cache cleared")
            }
            return
        }
        syncEngine(videoEngine.onMonitoringStateChanged(MonitoringStateHolder.state.value, now))

        val eventPackage = event.packageName?.toString()
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                AppLog.i(
                    TAG,
                    "state_changed cdesc=${event.contentDescription} text=${event.text.take(3)}",
                )
                evaluateCurrentWindow(foregroundPackage = eventPackage, source = "window_state_changed")
            }

            AccessibilityEvent.TYPE_WINDOWS_CHANGED ->
                evaluateCurrentWindow(foregroundPackage = eventPackage, source = "windows_changed")

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ->
                if (detector.isTargetPackage(eventPackage)) {
                    evaluateCurrentWindow(
                        foregroundPackage = eventPackage,
                        source = "window_content_changed",
                        throttleMs = CONTENT_EVALUATION_THROTTLE_MS,
                        eventSource = event.source,
                    )
                }

            AccessibilityEvent.TYPE_VIEW_SCROLLED ->
                if (detector.isTargetPackage(eventPackage)) {
                    MonitoringStatusHolder.markTargetActivity(now)
                    val signal = VideoDetectionEngine.ScrollSignal(
                        fromIndex = event.fromIndex,
                        toIndex = event.toIndex,
                        itemCount = event.itemCount,
                        sourceClass = event.source?.className?.toString(),
                        scrollY = event.scrollY,
                    )
                    AppLog.i(
                        TAG,
                        "scroll from=${signal.fromIndex} to=${signal.toIndex} " +
                            "scrollY=${event.scrollY} itemCount=${signal.itemCount} " +
                            "sourceClass=${signal.sourceClass} package=$eventPackage",
                    )
                    syncEngine(videoEngine.onScrollEvent(signal, eventPackage))
                    if (LimitBlockHolder.shouldBlockCount()) {
                        AppLog.i(TAG, "count gate active limitStatus=${LimitBlockHolder.limitStatus.value}")
                    }
                }
        }
    }

    /**
     * Synchronously seed LimitBlockHolder from Room + DataStore before any
     * accessibility event can count. Without this, the holder stays OK until
     * LimitNotifier's first async emission and counts slip through at startup.
     */
    private fun primeLimitStatus() {
        try {
            runBlocking {
                val today = LocalDate.now()
                val total = DataContainer.repository(applicationContext)
                    .getUsageForDate(today)
                    .sumOf { it.videoCount }
                val limit = DataContainer.dailyLimitStore(applicationContext)
                    .dailyLimit
                    .first()
                val status = DailyLimitPolicy.evaluate(total, limit)
                LimitBlockHolder.updateLimitStatus(status)
                AppLog.i(
                    TAG,
                    "limit primed status=$status total=$total limit=$limit " +
                        "blocked=${LimitBlockHolder.shouldBlockCount()}",
                )
            }
        } catch (error: Exception) {
            AppLog.w(TAG, "limit prime failed: ${error.message}")
        }
    }

    override fun onInterrupt() {
        AppLog.w(TAG, "service interrupted")
    }

    override fun onDestroy() {
        islandOverlay.stop()
        blockOverlay.stop()
        limitNotifier.stop()
        counterScope.cancel()
        super.onDestroy()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        MonitoringStateHolder.setServiceConnected(connected = false)
        islandOverlay.stop()
        blockOverlay.stop()
        limitNotifier.stop()
        lastLoggedStructure = null
        lastPublishedPackage = null
        AppLog.i(TAG, "service unbound state=${MonitoringStateHolder.state.value}")
        syncEngine(
            videoEngine.onMonitoringStateChanged(
                MonitoringStateHolder.state.value,
                SystemClock.elapsedRealtime(),
            ),
        )
        publish(MonitoringStatus.APP_NOT_ACTIVE, source = "unbound")
        return super.onUnbind(intent)
    }

    private fun evaluateCurrentWindow(
        foregroundPackage: String? = null,
        source: String,
        throttleMs: Long = 0L,
        eventSource: AccessibilityNodeInfo? = null,
    ) {
        val now = SystemClock.elapsedRealtime()
        if (throttleMs > 0 && now - lastContentEvaluationAt < throttleMs) return
        lastContentEvaluationAt = now

        val root = rootInActiveWindow
        val resolvedPackage = foregroundPackage ?: root?.packageName?.toString()
        if (resolvedPackage == packageName) {
            // Own app foreground: leave Reels watching so re-entry can debounce correctly
            // and the island does not overlay our own dashboard with a stale status.
            publish(MonitoringStatus.APP_NOT_ACTIVE, source = source, foregroundPackage = resolvedPackage)
            return
        }

        if (!detector.isTargetPackage(resolvedPackage)) {
            publish(detector.detect(resolvedPackage, false, emptySet()), source = source, foregroundPackage = resolvedPackage)
            return
        }

        MonitoringStatusHolder.markTargetActivity(now)

        if (root == null && eventSource == null) {
            publish(MonitoringStatus.PAGE_UNKNOWN, source = source, foregroundPackage = resolvedPackage)
            return
        }

        if (root != null && root.packageName?.toString() != resolvedPackage) {
            AppLog.i(TAG, "root window is not the target package, keep last status source=$source")
            return
        }

        if (isExcludedPackage(resolvedPackage)) {
            publish(MonitoringStatus.PAGE_UNKNOWN, source = source, foregroundPackage = resolvedPackage)
            return
        }

        val roots = collectTargetRoots(resolvedPackage, root) +
            listOfNotNull(eventSource?.also { it.refresh() })
        if (roots.isEmpty()) {
            publish(MonitoringStatus.PAGE_UNKNOWN, source = source, foregroundPackage = resolvedPackage)
            return
        }
        val structure = collectStructureFromRoots(roots)
        logStructureIfChanged(structure)
        val matches = detector.matchSurfaceIndicators(resolvedPackage, structure.viewIds)
        AppLog.i(
            TAG,
            "target window source=$source package=$resolvedPackage viewIds=${structure.viewIds.size} " +
                "selectedTabs=${structure.selectedTabIds} surfaceMatches=$matches",
        )

        val status = detector.detect(
            foregroundPackage = resolvedPackage,
            hasWindowContent = true,
            observedViewIds = structure.viewIds,
            selectedTabIds = structure.selectedTabIds,
        )
        publish(status, source = source, foregroundPackage = resolvedPackage)
    }

    /**
     * Defense-in-depth beyond config packageNames: never walk trees for known
     * sensitive packages if an event ever slips through (e.g. config ignored by OEM).
     * Public Accessibility API has no FLAG_SECURE / isSecure — packageNames is primary.
     */
    private fun isExcludedPackage(pkg: String?): Boolean {
        if (pkg == null) return false
        return pkg in EXCLUDED_PACKAGES
    }

    private fun logStructureIfChanged(structure: WindowStructure) {
        if (structure == lastLoggedStructure) return
        lastLoggedStructure = structure
        AppLog.i(
            TAG,
            "structure ids=${structure.viewIds.sorted()} " +
                "classes=${structure.classNames.sorted()} " +
                "tabs=${structure.tabStates} " +
                "contentDescs=${structure.contentDescs.take(30)} " +
                "visited=${structure.visitedNodes} truncated=${structure.truncated}",
        )
    }

    private fun publish(status: MonitoringStatus, source: String, foregroundPackage: String? = null) {
        val packageLabel = if (detector.isTargetPackage(foregroundPackage)) {
            foregroundPackage
        } else {
            "non_target"
        }
        val packageChanged = foregroundPackage != lastPublishedPackage
        // Compare against the shared holder (not a private cache) so external updates
        // (e.g. MainActivity.onResume clearing status) do not get stuck.
        if (status != MonitoringStatusHolder.status.value || packageChanged) {
            MonitoringStatusHolder.update(status)
            syncEngine(
                videoEngine.onPageStatusChanged(
                    status = status,
                    now = SystemClock.elapsedRealtime(),
                    packageName = foregroundPackage,
                ),
            )
            lastPublishedPackage = foregroundPackage
            AppLog.i(TAG, "status=$status source=$source foreground=$packageLabel packageChanged=$packageChanged")
        } else {
            AppLog.i(TAG, "status=$status unchanged source=$source")
        }
    }

    private fun syncEngine(newState: VideoDetectionState) {
        if (newState != VideoDetectionStateHolder.state.value) {
            VideoDetectionStateHolder.update(newState)
            AppLog.i(
                TAG,
                "engine status=${newState.status} count=${newState.sessionCount} " +
                    "reason=${newState.reason}",
            )
        }
    }

    private fun collectTargetRoots(resolvedPackage: String?, activeRoot: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        activeRoot?.let {
            it.refresh()
            roots.add(it)
        }
        try {
            for (window in windows) {
                val windowRoot = window.root ?: continue
                if (windowRoot.packageName?.toString() != resolvedPackage) continue
                windowRoot.refresh()
                if (roots.none { it == windowRoot }) roots.add(windowRoot)
            }
        } catch (_: Exception) {
            // Some OEM builds throw when reading window roots; active root still works.
        }
        return roots
    }

    private fun collectStructure(root: AccessibilityNodeInfo): WindowStructure {
        return collectStructureFromRoots(listOf(root))
    }

    private fun collectStructureFromRoots(roots: List<AccessibilityNodeInfo>): WindowStructure {
        val viewIds = linkedSetOf<String>()
        val classNames = linkedSetOf<String>()
        val tabStates = mutableListOf<String>()
        val selectedTabIds = linkedSetOf<String>()
        val contentDescs = mutableListOf<String>()
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        roots.forEach { queue.add(it to 0) }

        var visited = 0
        var truncated = false
        while (queue.isNotEmpty()) {
            if (visited >= MAX_NODES) {
                truncated = true
                break
            }
            val (node, depth) = queue.removeFirst()
            visited++
            val viewId = node.viewIdResourceName
            viewId?.let { viewIds.add(it) }
            node.className?.toString()?.let { classNames.add(it) }
            val contentDesc = node.contentDescription?.toString()
            if (!contentDesc.isNullOrEmpty() && contentDescs.size < 50) {
                contentDescs.add(contentDesc)
            }
            val hasUsableViewId = viewId != null &&
                !viewId.contains("(name removed)") &&
                !viewId.endsWith("/")
            if (!hasUsableViewId && !contentDesc.isNullOrEmpty() && contentDesc.length <= 80) {
                viewIds.add("$CONTENT_DESC_PREFIX$contentDesc")
            }
            val isNamedTab = viewId != null && viewId.endsWith("_tab")
            val isDescTab = node.isSelected &&
                node.className?.toString()?.contains("Tab") == true &&
                !contentDesc.isNullOrEmpty()
            if (isNamedTab || isDescTab) {
                val tabIdentity = if (isNamedTab) viewId else contentDesc
                if (tabIdentity != null && node.isSelected) selectedTabIds.add(tabIdentity)
                val bounds = android.graphics.Rect()
                node.getBoundsInScreen(bounds)
                tabStates.add("$tabIdentity selected=${node.isSelected} bounds=$bounds")
            }
            if (depth >= MAX_DEPTH) continue
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let { queue.add(it to depth + 1) }
            }
        }
        return WindowStructure(
            viewIds = viewIds,
            classNames = classNames,
            tabStates = tabStates,
            selectedTabIds = selectedTabIds,
            contentDescs = contentDescs,
            visitedNodes = visited,
            truncated = truncated,
        )
    }

    companion object {
        private const val TAG = "DetoxAccessibility"
        private const val CONTENT_EVALUATION_THROTTLE_MS = 500L
        private const val MAX_NODES = 800
        private const val MAX_DEPTH = 12
        private const val CONTENT_DESC_PREFIX = "content_desc:"

        /** Never read window trees for these packages even if packageNames filter fails. */
        internal val EXCLUDED_PACKAGES = setOf(
            "com.bca",
            "com.bri.brimo",
            "com.bni.mobile",
            "com.mandiri.debit",
            "id.co.bni.nyimak",
            "com.telkom.mobile.wondr",
            "com.bankcentralasia.cbcbanking",
            "com.danamon.online.android",
            "com.ocbc.mobile",
            "com.bankmandiri.mobile.android",
            "com.permata.mobile.android",
            "com.alfamidi",
            "com.gojek.app",
            "com.grab.passenger",
            "com.dana",
            "com.shopee.id",
            "com.tokopedia.tkpd",
        )
    }
}
