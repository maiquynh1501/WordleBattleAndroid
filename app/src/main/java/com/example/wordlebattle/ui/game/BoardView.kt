package com.example.wordlebattle.ui.game

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import com.example.wordlebattle.R
import com.example.wordlebattle.data.dictionary.GuessResult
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
    var isPractice: Boolean = false

    // Theo dõi animator shake đang chạy để cancel trước khi bắt đầu lần mới,
    // tránh cộng dồn offset khi submit sai nhiều lần liên tiếp.
    private var activeShakeAnimator: AnimatorSet? = null

    // Tập các row index đang chạy flip animation.
    // updateBoard() sẽ bỏ qua render cho các row này để không ghi đè animation.
    private val revealingRows = mutableSetOf<Int>()

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        buildGrid()
    }

    private fun buildGrid() {
        removeAllViews()
        val inflater = LayoutInflater.from(context)
        val density = context.resources.displayMetrics.density

        val (sizeDp, marginDp, fontSizeSp) = when {
            isCompact -> Triple(24, 1.5f, 9f)
            isPractice -> Triple(48, 2.5f, 20f)
            else -> Triple(44, 2.5f, 18f)
        }
        val sizePx = (sizeDp * density).toInt()
        val marginPx = (marginDp * density).toInt().coerceAtLeast(1)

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
                tileView.layoutParams = LayoutParams(sizePx, sizePx).apply {
                    setMargins(marginPx, marginPx, marginPx, marginPx)
                }
                tileView.textSize = fontSizeSp
                applyTileBackground(tileView, TileStatus.EMPTY)
                tileViews[r][c] = tileView
                rowLayout.addView(tileView)
            }
            addView(rowLayout)
        }
    }

    fun setCompactMode(compact: Boolean, hide: Boolean, practice: Boolean = false) {
        if (this.isCompact != compact || this.hideLetters != hide || this.isPractice != practice) {
            this.isCompact = compact
            this.hideLetters = hide
            this.isPractice = practice
            // Xóa tracking khi rebuild grid
            revealingRows.clear()
            buildGrid()
        }
    }

    /**
     * Cập nhật toàn bộ board.
     * Các row đang trong flip animation (revealingRows) sẽ bị bỏ qua để
     * không ghi đè giữa chừng, ngoại trừ các row đã hoàn thành guess (guess != null)
     * của các hàng KHÁC hàng đang reveal.
     */
    fun updateBoard(guesses: List<GuessResult>, currentInput: String, currentRow: Int) {
        for (r in 0 until rows) {
            // Bỏ qua row đang được flip để tránh ghi đè animation
            if (r in revealingRows) continue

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
                applyTileBackground(tv, status)
            }
        }
    }

    /**
     * Flip reveal từng tile trong [rowIndex] tuần tự từ trái sang phải.
     *
     * Cơ chế mỗi tile:
     *   Phase 1: scaleY 1f → 0f  (tile "gập" vào, 150ms)
     *   [Giữa]: cập nhật text + background theo GuessResult
     *   Phase 2: scaleY 0f → 1f  (tile "mở ra" với màu mới, 150ms)
     *
     * Delay giữa các tile: 100ms (tile 0 bắt đầu ngay, tile 4 bắt đầu sau 400ms).
     * Tổng thời gian: 400ms delay + 300ms animation tile cuối = ~700ms.
     *
     * @param rowIndex  Hàng cần reveal (0-based).
     * @param guess     GuessResult chứa word và tiles (TileStatus).
     * @param onDone    Callback sau khi tile cuối hoàn thành animation.
     */
    fun revealRow(rowIndex: Int, guess: GuessResult, onDone: () -> Unit) {
        if (rowIndex !in 0 until rows) {
            onDone()
            return
        }

        // Đánh dấu row đang reveal để updateBoard() bỏ qua
        revealingRows.add(rowIndex)

        val tileDurationMs = 150L   // mỗi phase (gập / mở)
        val tileDelayMs    = 100L   // khoảng cách khởi động giữa các tile

        var completedCount = 0

        for (c in 0 until cols) {
            val tv = tileViews[rowIndex][c]
            if (tv == null) {
                completedCount++
                if (completedCount == cols) {
                    revealingRows.remove(rowIndex)
                    onDone()
                }
                continue
            }

            val letter = if (hideLetters) "" else (guess.word.getOrNull(c)?.toString() ?: "")
            val status = guess.tiles.getOrNull(c) ?: TileStatus.EMPTY
            val startDelay = c * tileDelayMs

            // Phase 1: gập tile vào (scaleY 1 → 0)
            val foldAnim = ObjectAnimator.ofFloat(tv, "scaleY", 1f, 0f).apply {
                duration = tileDurationMs
                this.startDelay = startDelay
            }

            // Phase 2: mở tile ra với màu mới (scaleY 0 → 1)
            val unfoldAnim = ObjectAnimator.ofFloat(tv, "scaleY", 0f, 1f).apply {
                duration = tileDurationMs
                // Bắt đầu ngay sau phase 1 (delay tính theo cột + phase 1)
                this.startDelay = startDelay + tileDurationMs
            }

            // Tại điểm giao (scaleY = 0): swap text + background trước phase 2
            foldAnim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    tv.text = letter
                    applyTileBackground(tv, status)
                    // Đảm bảo scaleY = 0 trước phase 2
                    tv.scaleY = 0f
                }
            })

            unfoldAnim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // Đảm bảo tile về trạng thái hoàn toàn bình thường
                    tv.scaleY = 1f
                    completedCount++
                    if (completedCount == cols) {
                        // Tất cả tile đã xong → dọn dẹp và thông báo
                        revealingRows.remove(rowIndex)
                        onDone()
                    }
                }
            })

            foldAnim.start()
            unfoldAnim.start()
        }
    }

    fun shakeCurrentRow(currentRow: Int) {
        if (currentRow !in 0 until rows) return
        val rowView = getChildAt(currentRow) ?: return

        // Cancel animator cũ và reset offset về 0 ngay lập tức
        // để tránh cộng dồn khi submit sai nhiều lần liên tiếp.
        activeShakeAnimator?.cancel()
        rowView.translationX = 0f

        // Biên độ nhẹ: ±5dp, đủ nhìn thấy nhưng không tràn màn hình.
        val amp = 5f * context.resources.displayMetrics.density

        // Chuỗi keyframe: 0 → +amp → −amp → +amp → −amp → 0
        // Kết thúc BẮT BUỘC về 0f để không bao giờ bị lệch vị trí.
        val animator = ObjectAnimator.ofFloat(
            rowView,
            "translationX",
            0f, amp, -amp, amp, -amp, 0f
        ).apply {
            duration = 350L     // tổng 350ms, nhanh và gọn
            interpolator = null // linear để giữ biên độ đều
        }

        activeShakeAnimator = AnimatorSet().apply {
            play(animator)
            start()
        }
    }

    /** Áp dụng background drawable theo TileStatus. */
    private fun applyTileBackground(tv: TextView, status: TileStatus) {
        if (isCompact) {
            when (status) {
                TileStatus.CORRECT -> tv.setBackgroundResource(R.drawable.bg_tile_compact_correct)
                TileStatus.PRESENT -> tv.setBackgroundResource(R.drawable.bg_tile_compact_present)
                TileStatus.ABSENT  -> tv.setBackgroundResource(R.drawable.bg_tile_compact_absent)
                TileStatus.ACTIVE  -> tv.setBackgroundResource(R.drawable.bg_tile_compact_active)
                TileStatus.EMPTY   -> tv.setBackgroundResource(R.drawable.bg_tile_compact_empty)
            }
        } else {
            when (status) {
                TileStatus.CORRECT -> tv.setBackgroundResource(R.drawable.bg_tile_correct)
                TileStatus.PRESENT -> tv.setBackgroundResource(R.drawable.bg_tile_present)
                TileStatus.ABSENT  -> tv.setBackgroundResource(R.drawable.bg_tile_absent)
                TileStatus.ACTIVE  -> tv.setBackgroundResource(R.drawable.bg_tile_active)
                TileStatus.EMPTY   -> tv.setBackgroundResource(R.drawable.bg_tile_empty)
            }
        }
    }
}
