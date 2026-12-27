package com.decideit.app.navigation

import android.os.Bundle

object NavArgs {
    const val WHEEL_ID = "wheelId"
    const val TEMPLATE_KEY = "templateKey"

    fun of(wheelId: Long = 0L, templateKey: String = "", autoSpin: Boolean = false): Bundle = Bundle().apply {
        putLong(WHEEL_ID, wheelId)
        putBoolean("autoSpin", autoSpin)
        putString(TEMPLATE_KEY, templateKey)
    }
}
