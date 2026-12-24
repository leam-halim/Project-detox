package com.projectdetox.app.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcludedPackagesTest {

    @Test
    fun excludedPackagesContainsMajorIndonesianBanks() {
        val packages = DetoxAccessibilityService.EXCLUDED_PACKAGES

        assertTrue("com.bca" in packages)
        assertTrue("com.bri.brimo" in packages)
        assertTrue("com.dana" in packages)
        assertTrue("com.shopee.id" in packages)
    }

    @Test
    fun excludedPackagesDoesNotContainInstagram() {
        val packages = DetoxAccessibilityService.EXCLUDED_PACKAGES

        assertFalse(InstagramReelsDetector.INSTAGRAM_PACKAGE in packages)
        assertFalse(packages.any { it.startsWith("com.instagram") })
    }

    @Test
    fun excludedPackagesDoesNotContainOwnApp() {
        val packages = DetoxAccessibilityService.EXCLUDED_PACKAGES

        assertFalse(packages.any { it.startsWith("com.projectdetox") })
    }
}
