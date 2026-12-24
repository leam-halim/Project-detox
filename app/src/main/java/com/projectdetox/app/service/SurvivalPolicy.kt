package com.projectdetox.app.service

/** Pure decision logic for post-boot / post-update survival checks. */
object SurvivalPolicy {

    private val handledActions = setOf(
        android.content.Intent.ACTION_BOOT_COMPLETED,
        android.content.Intent.ACTION_MY_PACKAGE_REPLACED,
    )

    fun shouldNotify(action: String?): Boolean =
        action != null && action in handledActions

    /** Notify only when the accessibility toggle is actually off. */
    fun shouldNotifyServiceOff(serviceEnabled: Boolean): Boolean = !serviceEnabled
}
