package com.decideit.app.feature.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.decideit.app.R
import kotlin.math.hypot

class FingerChooserView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    init {
        isClickable = true
    }

    data class Finger(val id: Int, var x: Float, var y: Float, val color: Int, val label: Int)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        color = 0xFFFFFFFF.toInt()
        textSize = 28f
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = 0xFF8A5A6C.toInt()
        textSize = 36f
    }
    private val fingers = linkedMapOf<Int, Finger>()
    private val palette = intArrayOf(
        0xFFE85A8C.toInt(),
        0xFF7EB6E8.toInt(),
        0xFFF4B942.toInt(),
        0xFF7BC67E.toInt(),
        0xFFB388FF.toInt(),
        0xFFFF8A65.toInt(),
    )
    private var nextTapId = 1_000
    var tapMode: Boolean = false
        set(value) {
            field = value
            locked = false
            fingers.clear()
            winnerId = null
            onFingersChanged?.invoke(0)
            invalidate()
        }
    var locked: Boolean = false
        private set
    var winnerId: Int? = null
        set(value) {
            field = value
            invalidate()
        }
    var onFingersChanged: ((Int) -> Unit)? = null
    var onIndicatedTapped: (() -> Unit)? = null

    fun fingerCount(): Int = fingers.size

    fun fingerIds(): List<Int> = fingers.keys.toList()

    fun freeze() {
        locked = true
    }

    fun unlock() {
        locked = false
        fingers.clear()
        winnerId = null
        onFingersChanged?.invoke(0)
        invalidate()
    }

    fun clearWinner() {
        winnerId = null
    }

    fun removeFinger(id: Int) {
        fingers.remove(id)
        if (winnerId == id) winnerId = null
        onFingersChanged?.invoke(fingers.size)
        invalidate()
    }

    override fun performClick(): Boolean {
        super.performClick()
        if (!locked || winnerId == null) return false
        onIndicatedTapped?.invoke()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (locked) {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                parent?.requestDisallowInterceptTouchEvent(true)
                tapIndicated(event.getX(0), event.getY(0))
            }
            return true
        }
        if (tapMode) {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                toggleTap(event.x, event.y)
            }
            return true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val index = event.actionIndex
                val id = event.getPointerId(index)
                fingers[id] = Finger(
                    id,
                    event.getX(index),
                    event.getY(index),
                    palette[fingers.size % palette.size],
                    fingers.size + 1,
                )
                winnerId = null
                onFingersChanged?.invoke(fingers.size)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                for (index in 0 until event.pointerCount) {
                    fingers[event.getPointerId(index)]?.let { finger ->
                        finger.x = event.getX(index)
                        finger.y = event.getY(index)
                    }
                }
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> unlock()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val id = event.getPointerId(event.actionIndex)
                fingers.remove(id)
                if (winnerId == id) winnerId = null
                onFingersChanged?.invoke(fingers.size)
                invalidate()
            }
        }
        return true
    }

    private fun tapIndicated(x: Float, y: Float) {
        val indicated = winnerId ?: return
        val hit = fingers[indicated] ?: fingers.values.firstOrNull { it.id == indicated } ?: return
        val nearest = fingers.values.minByOrNull { hypot(it.x - x, it.y - y) } ?: return
        val distance = hypot(hit.x - x, hit.y - y)
        if (nearest.id == indicated && distance <= 96f) {
            performClick()
        }
    }

    private fun toggleTap(x: Float, y: Float) {
        val hit = fingers.values.firstOrNull { hypot(it.x - x, it.y - y) <= 56f }
        if (hit != null) {
            fingers.remove(hit.id)
        } else if (fingers.size < 8) {
            val id = nextTapId++
            fingers[id] = Finger(id, x, y, palette[fingers.size % palette.size], fingers.size + 1)
        }
        winnerId = null
        onFingersChanged?.invoke(fingers.size)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(context.getColor(R.color.md_theme_surfaceContainer))
        if (fingers.isEmpty()) {
            canvas.drawText(context.getString(R.string.finger_hint_draw), width / 2f, height / 2f, hintPaint)
        }
        fingers.values.forEach { finger ->
            val selected = winnerId == finger.id
            fill.color = finger.color
            ring.color = if (selected) 0xFFFFFFFF.toInt() else finger.color
            val radius = if (selected) 62f else 46f
            canvas.drawCircle(finger.x + 3f, finger.y + 6f, radius, fill.apply { alpha = 60 })
            fill.alpha = 255
            canvas.drawCircle(finger.x, finger.y, radius, fill)
            canvas.drawCircle(finger.x, finger.y, radius + 10f, ring)
            canvas.drawText(finger.label.toString(), finger.x, finger.y + 10f, textPaint)
        }
    }
}
