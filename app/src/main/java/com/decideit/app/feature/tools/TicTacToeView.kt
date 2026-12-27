package com.decideit.app.feature.tools

import android.content.Context
import android.util.AttributeSet
import android.widget.GridLayout
import com.decideit.app.R
import com.decideit.app.domain.random.TicTacToeGame
import com.google.android.material.button.MaterialButton

/** Use real buttons so every cell is navigable by keyboard, Switch Access and TalkBack. */
class TicTacToeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : GridLayout(context, attrs) {
    val game = TicTacToeGame()
    var onMove: (() -> Unit)? = null
    private val moves = mutableListOf<Int>()

    init {
        columnCount = 3
        rowCount = 3
        repeat(9) { index ->
            val button = MaterialButton(context).apply {
                textSize = 22f
                setPadding(0, 0, 0, 0)
                setOnClickListener {
                    if (game.play(index)) {
                        moves.add(index)
                        render()
                        onMove?.invoke()
                    }
                }
            }
            val params = LayoutParams(spec(index / 3, 1f), spec(index % 3, 1f)).apply {
                width = 0
                height = 0
                setGravity(android.view.Gravity.FILL)
                val margin = (resources.displayMetrics.density * 2).toInt()
                setMargins(margin, margin, margin, margin)
            }
            addView(button, params)
        }
        render()
    }

    private fun render() {
        game.cells.forEachIndexed { index, value ->
            val button = getChildAt(index) as MaterialButton
            val mark = when (value) {
                1 -> "X"
                2 -> "O"
                else -> ""
            }
            button.text = mark
            button.contentDescription = context.getString(R.string.cell_description, index / 3 + 1,
                index % 3 + 1, mark.ifEmpty { context.getString(R.string.cell_empty) })
            button.isEnabled = value == 0 && game.winner == 0 && !game.draw
        }
    }

    fun snapshot(): IntArray = moves.toIntArray()

    fun restore(saved: IntArray) {
        game.reset()
        moves.clear()
        saved.forEach { if (game.play(it)) moves.add(it) }
        render()
    }

    fun reset() = restore(intArrayOf())
}
