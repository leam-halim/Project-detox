package com.projectdetox.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandPositionTest {

    @Test
    fun posisiKapsulTepatDiBawahCutoutDenganGapMinimal() {
        val y = IslandPosition.capsuleTopY(
            cutoutBottomPx = 99,
            statusBarPx = 99,
            gapBelowCutoutPx = IslandPosition.GAP_BELOW_CUTOUT_PX,
            gapBelowStatusBarPx = IslandPosition.GAP_BELOW_STATUS_BAR_PX,
        )
        assertEquals(99 + IslandPosition.GAP_BELOW_CUTOUT_PX, y)
    }

    @Test
    fun gapCutoutLebihKecilDariFallbackStatusBar() {
        // Visual: capsule hugs the camera; fallback keeps clear of status bar.
        assertEquals(1, IslandPosition.GAP_BELOW_CUTOUT_PX)
        assertEquals(2, IslandPosition.GAP_BELOW_STATUS_BAR_PX)
        org.junit.Assert.assertTrue(
            IslandPosition.GAP_BELOW_CUTOUT_PX < IslandPosition.GAP_BELOW_STATUS_BAR_PX,
        )
    }

    @Test
    fun fallbackKeStatusBarJikaCutoutTidakTersedia() {
        val y = IslandPosition.capsuleTopY(
            cutoutBottomPx = 0,
            statusBarPx = 99,
        )
        assertEquals(99 + IslandPosition.GAP_BELOW_STATUS_BAR_PX, y)
    }

    @Test
    fun tidakPernahMenutupiKamera() {
        val cutout = 120
        val y = IslandPosition.capsuleTopY(cutoutBottomPx = cutout, statusBarPx = 99)
        org.junit.Assert.assertTrue("y must be >= cutout bottom", y >= cutout)
    }

    @Test
    fun gapNegatifDipaksaNol() {
        val y = IslandPosition.capsuleTopY(
            cutoutBottomPx = 50,
            statusBarPx = 40,
            gapBelowCutoutPx = -10,
        )
        assertEquals(50, y)
    }

    @Test
    fun cutoutBottomDariRectsAmbilNilaiTerbesar() {
        assertEquals(
            99,
            IslandPosition.cutoutBottomFromRects(listOf(0, 99, 0, 0)),
        )
        assertEquals(
            0,
            IslandPosition.cutoutBottomFromRects(listOf(0, 0, 0)),
        )
        assertEquals(
            0,
            IslandPosition.cutoutBottomFromRects(emptyList()),
        )
    }

    @Test
    fun cutoutTengahPunchHoleMemakaiBottomRectBukanLebar() {
        // TECNO CAMON 40: Rect(474, 0 - 606, 99) — only bottom matters for Y.
        assertEquals(99, IslandPosition.cutoutBottomFromRects(listOf(99)))
    }
}
