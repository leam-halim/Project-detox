package com.projectdetox.app.service

import android.view.accessibility.AccessibilityEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccessibilityServiceConfigTest {

    private data class ConfigAttrs(
        val packageNames: String?,
        val eventTypesRaw: String?,
        val canRetrieve: String?,
    )

    private fun readConfig(): ConfigAttrs {
        val context = RuntimeEnvironment.getApplication()
        val parser = context.resources.getXml(com.projectdetox.app.R.xml.accessibility_service_config)
        var packageNames: String? = null
        var eventTypes: String? = null
        var canRetrieve: String? = null
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "accessibility-service") {
                packageNames = readAttr(parser, "packageNames")
                eventTypes = readAttr(parser, "accessibilityEventTypes")
                canRetrieve = readAttr(parser, "canRetrieveWindowContent")
            }
            eventType = parser.next()
        }
        return ConfigAttrs(packageNames, eventTypes, canRetrieve)
    }

    private fun readAttr(parser: XmlPullParser, name: String): String? {
        val androidNs = "http://schemas.android.com/apk/res/android"
        parser.getAttributeValue(androidNs, name)?.let { return it }
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i) == name || parser.getAttributeName(i).endsWith(":$name")) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun eventTypesMask(raw: String?): Int {
        assertNotNull("accessibilityEventTypes missing", raw)
        val value = raw!!.trim()
        return if (value.startsWith("0x") || value.startsWith("0X")) {
            value.substring(2).toLong(16).toInt()
        } else {
            value.toLong().toInt()
        }
    }

    @Test
    fun packageNamesRestrictedToTargetAppsOnly() {
        val config = readConfig()

        assertEquals(
            "com.instagram.android,com.google.android.youtube,com.facebook.katana,com.zhiliaoapp.musically,com.ss.android.ugc.trill",
            config.packageNames,
        )
        assertEquals("true", config.canRetrieve)
    }

    @Test
    fun eventTypesIncludeScrollAndWindowState() {
        val mask = eventTypesMask(readConfig().eventTypesRaw)

        // AAPT compiles the pipe-separated names into a flag bitmask.
        assertTrue(
            "missing TYPE_VIEW_SCROLLED in mask=$mask",
            mask and AccessibilityEvent.TYPE_VIEW_SCROLLED != 0,
        )
        assertTrue(
            "missing TYPE_WINDOW_STATE_CHANGED in mask=$mask",
            mask and AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED != 0,
        )
        assertTrue(
            "missing TYPE_WINDOW_CONTENT_CHANGED in mask=$mask",
            mask and AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED != 0,
        )
        assertTrue(
            "missing TYPE_WINDOWS_CHANGED in mask=$mask",
            mask and AccessibilityEvent.TYPE_WINDOWS_CHANGED != 0,
        )
    }

    @Test
    fun packageNamesDoesNotIncludeBankOrLauncherPackages() {
        val packages = readConfig().packageNames.orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        assertEquals(
            listOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "com.facebook.katana",
                "com.zhiliaoapp.musically",
                "com.ss.android.ugc.trill",
            ),
            packages,
        )
        assertFalse(packages.any { it.contains("bank") || it.contains("launcher") })
    }
}
