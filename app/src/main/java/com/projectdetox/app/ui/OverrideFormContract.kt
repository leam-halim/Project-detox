package com.projectdetox.app.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One-shot request from the block overlay to open the override reason form. */
object OverrideFormContract {

    const val EXTRA_OPEN_OVERRIDE_FORM = "com.projectdetox.app.EXTRA_OPEN_OVERRIDE_FORM"

    private val _pending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = _pending.asStateFlow()

    fun request() {
        _pending.value = true
    }

    fun consume() {
        _pending.value = false
    }
}
