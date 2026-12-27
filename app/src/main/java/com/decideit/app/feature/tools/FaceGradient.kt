package com.decideit.app.feature.tools

import android.graphics.LinearGradient
import android.graphics.Shader

/** Retain the shader while a die, coin or orb is animated at the same size. */
internal class FaceGradient {
    private var shader: LinearGradient? = null
    private var left = 0f
    private var top = 0f
    private var right = 0f
    private var bottom = 0f
    private var start = 0
    private var end = 0

    fun get(x0: Float, y0: Float, x1: Float, y1: Float, first: Int, last: Int): LinearGradient {
        val cached = shader
        if (cached != null && left == x0 && top == y0 && right == x1 && bottom == y1 &&
            start == first && end == last
        ) return cached
        left = x0
        top = y0
        right = x1
        bottom = y1
        start = first
        end = last
        return LinearGradient(x0, y0, x1, y1, first, last, Shader.TileMode.CLAMP).also { shader = it }
    }
}
