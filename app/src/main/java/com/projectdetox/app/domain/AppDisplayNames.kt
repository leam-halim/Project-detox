package com.projectdetox.app.domain

object AppDisplayNames {

    private val knownNames = mapOf(
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.facebook.katana" to "Facebook",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
    )

    fun of(packageName: String): String = knownNames[packageName] ?: packageName
}
