package com.projectdetox.app.service

import android.util.Log
import com.projectdetox.app.BuildConfig

/**
 * Logging gated to debug builds. Device logcat on some OEMs drops Log.d,
 * so debug uses Log.i; release emits nothing for these call sites.
 */
object AppLog {

    fun i(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.i(tag, message)
        }
    }

    fun w(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, message)
        }
    }
}
