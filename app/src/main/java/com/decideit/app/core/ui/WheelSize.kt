package com.decideit.app.core.ui

import android.view.View
import android.view.ViewGroup
import com.decideit.app.R
import kotlin.math.min

fun View.applySquareWheelSize(maxDimen: Int = R.dimen.wheel_hero_size) {
    val parentView = parent as? View ?: return
    val applySize = {
        val maxSize = resources.getDimensionPixelSize(maxDimen)
        val available = (parentView.width - parentView.paddingStart - parentView.paddingEnd)
            .takeIf { it > 0 }
            ?: resources.displayMetrics.widthPixels
        val size = min(available, maxSize).coerceAtLeast(resources.getDimensionPixelSize(R.dimen.wheel_preview_size))
        val params = layoutParams
        if (params.width != size || params.height != size) {
            params.width = size
            params.height = size
            layoutParams = params
        }
    }
    parentView.post(applySize)
    parentView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applySize() }
}

fun ViewGroup.templateSpanCount(): Int =
    if (resources.configuration.screenWidthDp >= 600) 2 else 1
