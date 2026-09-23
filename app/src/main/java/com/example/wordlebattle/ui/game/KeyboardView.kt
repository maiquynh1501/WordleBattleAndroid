package com.example.wordlebattle.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import com.example.wordlebattle.R
import com.example.wordlebattle.data.model.TileStatus

class KeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val keyboardRows = listOf(
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
        listOf("ENTER", "Z", "X", "C", "V", "B", "N", "M", "⌫")
    )

    private val keyButtons = mutableMapOf<String, Button>()
    var onKeyClickListener: ((String) -> Unit)? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        buildKeyboard()
    }

    private fun buildKeyboard() {
        removeAllViews()
        keyButtons.clear()

        for (row in keyboardRows) {
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(
                    LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 4, 0, 4)
                }
            }

            for (key in row) {
                val isSpecial = key == "ENTER" || key == "⌫"
                val button = Button(context).apply {
                    text = key
                    textSize = if (isSpecial) 11f else 14f
                    setTextColor(context.getColor(R.color.text_white))
                    setBackgroundResource(R.drawable.bg_key_default)
                    isAllCaps = false
                    setPadding(0, 0, 0, 0)
                    
                    val weight = if (isSpecial) 1.5f else 1.0f
                    layoutParams = LayoutParams(0, (44 * context.resources.displayMetrics.density).toInt(), weight).apply {
                        setMargins(2, 0, 2, 0)
                    }

                    setOnClickListener {
                        onKeyClickListener?.invoke(key)
                    }
                }
                keyButtons[key] = button
                rowLayout.addView(button)
            }
            addView(rowLayout)
        }
    }

    fun updateLetterStatuses(statuses: Map<String, TileStatus>) {
        for ((key, btn) in keyButtons) {
            if (key == "ENTER" || key == "⌫") continue
            val status = statuses[key]
            when (status) {
                TileStatus.CORRECT -> btn.setBackgroundResource(R.drawable.bg_key_correct)
                TileStatus.PRESENT -> btn.setBackgroundResource(R.drawable.bg_key_present)
                TileStatus.ABSENT -> btn.setBackgroundResource(R.drawable.bg_key_absent)
                else -> btn.setBackgroundResource(R.drawable.bg_key_default)
            }
        }
    }

    fun setDisabled(disabled: Boolean) {
        alpha = if (disabled) 0.4f else 1.0f
        for (btn in keyButtons.values) {
            btn.isEnabled = !disabled
        }
    }
}
