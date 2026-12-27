package com.decideit.app.feature.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.decideit.app.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

class CoinView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    var heads: Boolean = true
        set(value) {
            field = value
            contentDescription = context.getString(if (value) R.string.coin_heads else R.string.coin_tails)
            invalidate()
        }

    var flipAngle: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = context.getString(R.string.coin_heads)
        cameraDistance = 12000f * resources.displayMetrics.density
    }

    fun showingHeads(): Boolean {
        val turn = ((flipAngle % 360f) + 360f) % 360f
        val back = turn > 90f && turn < 270f
        return if (back) !heads else heads
    }

    private val headsGradient = FaceGradient()
    private val tailsGradient = FaceGradient()

    override fun onDraw(canvas: Canvas) {
        val radius = min(width, height) / 2f - resources.getDimension(R.dimen.spacing_sm)
        val cx = width / 2f
        val cy = height / 2f
        val turn = ((flipAngle % 360f) + 360f) % 360f
        val squeeze = abs(cos(Math.toRadians(turn.toDouble()))).toFloat().coerceAtLeast(0.08f)
        val faceHeads = showingHeads()
        canvas.save()
        canvas.scale(squeeze, 1f, cx, cy)
        val top = if (faceHeads) 0xFFFFE08A.toInt() else 0xFFD7EEFF.toInt()
        val bottom = if (faceHeads) context.getColor(R.color.coin_heads) else context.getColor(R.color.coin_tails)
        facePaint.shader = (if (faceHeads) headsGradient else tailsGradient).get(cx, cy - radius, cx, cy + radius, top, bottom)
        rimPaint.color = if (faceHeads) 0xFFC48A12.toInt() else 0xFF2F6F9A.toInt()
        innerPaint.color = 0xCCFFFFFF.toInt()
        rimPaint.strokeWidth = resources.getDimension(R.dimen.spacing_sm)
        innerPaint.strokeWidth = resources.getDimension(R.dimen.spacing_xs)
        canvas.drawCircle(cx, cy + 8f, radius, shinePaint.apply { color = 0x33000000 })
        canvas.drawCircle(cx, cy, radius, facePaint)
        canvas.drawCircle(cx, cy, radius, rimPaint)
        canvas.drawCircle(cx, cy, radius * 0.78f, innerPaint)
        shinePaint.color = 0x66FFFFFF
        canvas.drawCircle(cx - radius * 0.28f, cy - radius * 0.32f, radius * 0.16f, shinePaint)
        markPaint.color = if (faceHeads) 0xFF6A3E00.toInt() else 0xFF12324A.toInt()
        markPaint.textSize = radius * 0.42f
        textPaint.color = markPaint.color
        textPaint.textSize = radius * 0.18f
        canvas.drawText(if (faceHeads) "H" else "T", cx, cy + markPaint.textSize * 0.18f, markPaint)
        val label = context.getString(if (faceHeads) R.string.coin_heads else R.string.coin_tails)
        canvas.drawText(label, cx, cy + radius * 0.52f, textPaint)
        canvas.restore()
        facePaint.shader = null
    }
}
