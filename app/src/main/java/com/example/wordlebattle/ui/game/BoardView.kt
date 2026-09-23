package com.example.wordlebattle.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.animation.AnimationUtils
import android.widget.LinearLayout
import android.widget.TextView
import com.example.wordlebattle.R
import com.example.wordlebattle.data.model.GuessResult
import com.example.wordlebattle.data.model.TileStatus

class BoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val rows = 6
    private val cols = 5
    private val tileViews = Array(rows) { Array<TextView?>(cols) { null } }

    var isCompact: Boolean = false
    var hideLetters: Boolean = false

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        buildGrid()
    }

    private fun buildGrid() {
        removeAllViews()
        val inflater = LayoutInflater.from(context)

        for (r in 0 until rows) {
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(
                    LayoutParams.WRAP_CONTENT,
                    LayoutParams.WRAP_CONTENT
                )
            }

            for (c in 0 until cols) {
                val tileView = inflater.inflate(R.layout.item_tile, rowLayout, false) as TextView
                if (isCompact) {
                    val sizePx = (30 * context.resources.displayMetrics.density).toInt()
                    tileView.layoutParams = LayoutParams(sizePx, sizePx).apply {
                        setMargins(4, 4, 4, 4)
                    }
                    tileView.textSize = 12f
                }
                tileViews[r][c] = tileView
                rowLayout.addView(tileView)
            }
            addView(rowLayout)
        }
    }

    fun setCompactMode(compact: Boolean, hide: Boolean) {
        if (this.isCompact != compact || this.hideLetters != hide) {
            this.isCompact = compact
            this.hideLetters = hide
            buildGrid()
        }
    }

    fun updateBoard(guesses: List<GuessResult>, currentInput: String, currentRow: Int) {
        for (r in 0 until rows) {
            val guess = guesses.getOrNull(r)
            val isCurrentRow = (r == currentRow && guess == null)

            for (c in 0 until cols) {
                val tv = tileViews[r][c] ?: continue
                var letter = ""
                var status = TileStatus.EMPTY

                if (guess != null) {
                    letter = if (hideLetters) "" else (guess.word.getOrNull(c)?.toString() ?: "")
                    status = guess.tiles.getOrNull(c) ?: TileStatus.EMPTY
                } else if (isCurrentRow) {
                    letter = currentInput.getOrNull(c)?.toString() ?: ""
                    status = if (letter.isNotEmpty()) TileStatus.ACTIVE else TileStatus.EMPTY
                }

                tv.text = letter
                when (status) {
                    TileStatus.CORRECT -> tv.setBackgroundResource(R.drawable.bg_tile_correct)
                    TileStatus.PRESENT -> tv.setBackgroundResource(R.drawable.bg_tile_present)
                    TileStatus.ABSENT -> tv.setBackgroundResource(R.drawable.bg_tile_absent)
                    TileStatus.ACTIVE -> tv.setBackgroundResource(R.drawable.bg_tile_active)
                    TileStatus.EMPTY -> tv.setBackgroundResource(R.drawable.bg_tile_empty)
                }
            }
        }
    }

    fun shakeCurrentRow(currentRow: Int) {
        if (currentRow in 0 until rows) {
            val rowView = getChildAt(currentRow)
            val shakeAnim = AnimationUtils.loadAnimation(context, R.anim.shake)
            rowView?.startAnimation(shakeAnim)
        }
    }
}
