package com.projectdetox.app.service

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SurvivalPolicyTest {

    @Test
    fun `boot completed triggers check`() {
        assertTrue(SurvivalPolicy.shouldNotify(Intent.ACTION_BOOT_COMPLETED))
    }

    @Test
    fun `package replaced triggers check`() {
        assertTrue(SurvivalPolicy.shouldNotify(Intent.ACTION_MY_PACKAGE_REPLACED))
    }

    @Test
    fun `other actions ignored`() {
        assertFalse(SurvivalPolicy.shouldNotify(Intent.ACTION_POWER_CONNECTED))
        assertFalse(SurvivalPolicy.shouldNotify(null))
        assertFalse(SurvivalPolicy.shouldNotify(""))
    }

    @Test
    fun `notify only when service disabled`() {
        assertTrue(SurvivalPolicy.shouldNotifyServiceOff(serviceEnabled = false))
        assertFalse(SurvivalPolicy.shouldNotifyServiceOff(serviceEnabled = true))
    }
}
