package com.decideit.app.feature.tools

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.core.content.res.ResourcesCompat
import com.decideit.app.R

class GiftBoxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lidPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        color = 0xFF4A2434.toInt()
        typeface = ResourcesCompat.getFont(context, R.font.fredoka_family) ?: Typeface.DEFAULT_BOLD
    }
    private val box = RectF()
    private val lid = RectF()
    private var animator: ValueAnimator? = null

    var closed: Boolean = true
        set(value) {
            field = value
            invalidate()
        }
    var revealedNumber: String = ""
        set(value) {
            field = value
            invalidate()
        }
    var jump: Float = 0f
        set(value) {
            field = value
            invalidate()
        }
    var lidLift: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    fun showClosed() {
        animator?.cancel()
        closed = true
        revealedNumber = ""
        jump = 0f
        lidLift = 0f
        invalidate()
    }

    fun revealWithJump(number: Int, animate: Boolean) {
        revealedNumber = number.toString()
        closed = false
        if (!animate) {
            lidLift = 1f
            jump = 1f
            invalidate()
            return
        }
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 700L
            interpolator = OvershootInterpolator(2.4f)
            addUpdateListener {
                val value = it.animatedValue as Float
                lidLift = value.coerceAtMost(1f)
                jump = value
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        val boxWidth = size * 0.62f
        val boxHeight = size * 0.42f
        val left = (width - boxWidth) / 2f
        val top = height * 0.42f
        box.set(left, top, left + boxWidth, top + boxHeight)
        lid.set(left - 8f, top - boxHeight * 0.28f - lidLift * 36f, left + boxWidth + 8f, top + 10f - lidLift * 36f)

        canvas.drawRoundRect(box.left + 6f, box.top + 10f, box.right + 6f, box.bottom + 10f, 22f, 22f, shadowPaint)
        boxPaint.color = 0xFF7EC8F0.toInt()
        canvas.drawRoundRect(box, 22f, 22f, boxPaint)
        lidPaint.color = 0xFF5BB6E8.toInt()
        canvas.drawRoundRect(lid, 18f, 18f, lidPaint)

        ribbonPaint.color = 0xFFFFD54A.toInt()
        val ribbon = boxWidth * 0.16f
        canvas.drawRect(box.centerX() - ribbon / 2f, box.top, box.centerX() + ribbon / 2f, box.bottom, ribbonPaint)
        canvas.drawRect(box.left, box.centerY() - ribbon / 2f, box.right, box.centerY() + ribbon / 2f, ribbonPaint)
        canvas.drawRect(lid.centerX() - ribbon / 2f, lid.top, lid.centerX() + ribbon / 2f, lid.bottom, ribbonPaint)
        canvas.drawCircle(lid.centerX() - 16f, lid.top + 8f, 14f, ribbonPaint)
        canvas.drawCircle(lid.centerX() + 16f, lid.top + 8f, 14f, ribbonPaint)

        if (revealedNumber.isNotEmpty()) {
            numberPaint.textSize = size * 0.22f
            val y = box.top - 18f - jump * 54f
            canvas.drawText(revealedNumber, width / 2f, y, numberPaint)
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
