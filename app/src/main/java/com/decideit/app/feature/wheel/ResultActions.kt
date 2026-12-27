package com.decideit.app.feature.wheel

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup
import android.widget.TextView
import com.decideit.app.R
import kotlin.math.max

/** Keep both result actions on one baseline when they fit, otherwise give each a full row. */
class ResultActions(context: Context, attrs: AttributeSet) : ViewGroup(context, attrs) {
    private val gap = resources.getDimensionPixelSize(R.dimen.spacing_sm)
    private var stacked = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val accept = getChildAt(0) as TextView
        val remove = getChildAt(1) as TextView
        val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        fun exact(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
        val both = accept.visibility != GONE && remove.visibility != GONE
        val half = ((width - gap) / 2).coerceAtLeast(0)
        stacked = false
        if (both) {
            accept.measure(free, free)
            remove.measure(free, free)
            stacked = max(accept.measuredWidth, remove.measuredWidth) > half
        }
        val slot = exact(if (both && !stacked) half else width)
        var height = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            child.measure(slot, free)
            height = max(height, child.measuredHeight)
        }
        if (both) {
            accept.measure(slot, exact(height))
            remove.measure(slot, exact(height))
        }
        setMeasuredDimension(width, resolveSize(if (stacked) height * 2 + gap else height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            val x = if ((i == 1) != (layoutDirection == LAYOUT_DIRECTION_RTL)) width - child.measuredWidth else 0
            val y = if (stacked && i == 1) child.measuredHeight + gap else 0
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
    }
}
