package com.decideit.app.navigation

import android.os.Bundle

object NavArgs {
    const val WHEEL_ID = "wheelId"
    const val TEMPLATE_KEY = "templateKey"

    fun of(wheelId: Long = 0L, templateKey: String = ""): Bundle = Bundle().apply {
        putLong(WHEEL_ID, wheelId)
        putString(TEMPLATE_KEY, templateKey)
    }
}
