package com.projectdetox.app.overlay

/**
 * Pure positioning math for the Dynamic Island overlay.
 * Keeps camera-gap rules testable without Android window APIs.
 */
object IslandPosition {

    /** Minimal gap (px) below the camera cutout so the capsule hugs the punch-hole. */
    const val GAP_BELOW_CUTOUT_PX = 1

    /** Gap (px) when no cutout is available — sit just under the status bar. */
    const val GAP_BELOW_STATUS_BAR_PX = 2

    /**
     * Top-Y for a TOP-gravity overlay capsule.
     *
     * @param cutoutBottomPx bottom edge of the front-camera cutout in px; 0 if unknown
     * @param statusBarPx status bar height in px; used only when cutout is unknown
     * @param gapBelowCutoutPx spacing applied when a cutout is known
     * @param gapBelowStatusBarPx spacing applied on the status-bar fallback
     */
    fun capsuleTopY(
        cutoutBottomPx: Int,
        statusBarPx: Int,
        gapBelowCutoutPx: Int = GAP_BELOW_CUTOUT_PX,
        gapBelowStatusBarPx: Int = GAP_BELOW_STATUS_BAR_PX,
    ): Int {
        return if (cutoutBottomPx > 0) {
            // Never overlap the camera; always sit just beneath it.
            cutoutBottomPx + gapBelowCutoutPx.coerceAtLeast(0)
        } else {
            statusBarPx.coerceAtLeast(0) + gapBelowStatusBarPx.coerceAtLeast(0)
        }
    }

    /**
     * Bottom edge of the top camera cutout from raw rect bottoms.
     * Returns 0 when no top cutout rects are present.
     */
    fun cutoutBottomFromRects(rectBottoms: List<Int>): Int {
        val bottom = rectBottoms.maxOrNull() ?: 0
        return if (bottom > 0) bottom else 0
    }
}
