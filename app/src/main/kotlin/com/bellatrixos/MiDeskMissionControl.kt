package com.bellatrixos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.bellatrixos.windows.Windows

/**
 * MiDesk Mission Control: every open window is shown as a thumbnail on a dimmed
 * desktop. Click one to bring that window back to the front (and un-minimise it
 * when it was hidden); click the background to leave without changing anything.
 */
object MiDeskMissionControl {
    private var overlay: View? = null
    private val bitmaps = ArrayList<Bitmap>()

    fun isOpen(): Boolean = overlay != null

    fun toggle(activity: AppCompatActivity) {
        if (overlay != null) close() else open(activity)
    }

    fun close() {
        val view = overlay ?: return
        overlay = null
        (view.parent as? ViewGroup)?.removeView(view)
        for (b in bitmaps) runCatching { b.recycle() }
        bitmaps.clear()
    }

    fun open(activity: AppCompatActivity) {
        if (overlay != null) return
        val manager = Windows.f4881d ?: return
        val windows = manager.fragments.filterIsInstance<UIFragment>()
            .filter { it.isAdded && !it.isRemoving && it.contentView != null }
        if (windows.isEmpty()) return
        val root = activity.findViewById<ViewGroup>(R.id.window_main) ?: return

        val density = activity.resources.displayMetrics.density
        val px = { dp: Int -> (dp * density).toInt() }
        val screenW = activity.resources.displayMetrics.widthPixels

        val sheet = FrameLayout(activity).apply {
            setBackgroundColor(0xB3000000.toInt())
            isClickable = true
            setOnClickListener { close() }
        }

        val cols = minOf(3, windows.size)
        val gap = px(22)
        val margin = px(40)
        // One window must not stretch to the full screen: macOS keeps every tile a
        // sensible size and centres it, leaving the dimmed desktop visible around it.
        val cell = ((screenW - margin * 2 - gap * (cols - 1)) / cols).coerceAtLeast(px(160))
        val tileW = minOf(cell, px(360))
        val thumbH = (tileW * 0.62f).toInt()

        val grid = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        for (chunk in windows.chunked(cols)) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for ((j, fragment) in chunk.withIndex()) {
                val tile = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setOnClickListener {
                        close()
                        select(activity, fragment)
                    }
                }
                val image = ImageView(activity).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    background = rounded(0x33FFFFFF, px(10))
                    clipToOutline = true
                    val bmp = snapshot(fragment.contentView)
                    if (bmp != null) setImageBitmap(bmp)
                }
                tile.addView(image, LinearLayout.LayoutParams(tileW, thumbH))
                tile.addView(
                    TextView(activity).apply {
                        text = titleOf(fragment)
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        gravity = Gravity.CENTER
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    },
                    LinearLayout.LayoutParams(tileW, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(8) },
                )
                row.addView(tile, LinearLayout.LayoutParams(tileW, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = if (j == 0) 0 else gap
                })
            }
            grid.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = if (grid.childCount == 0) 0 else gap
            })
        }
        sheet.addView(grid, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER))

        val lp: ViewGroup.LayoutParams =
            if (root is ConstraintLayout) {
                ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                    topToTop = ConstraintLayout.LayoutParams.PARENT_ID
                    startToStart = ConstraintLayout.LayoutParams.PARENT_ID
                    endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                    bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                }
            } else {
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        sheet.translationZ = 30000f
        root.addView(sheet, lp)
        overlay = sheet
    }

    /** Brings [fragment] to the front, un-hiding it if it was minimised, and focuses it. */
    private fun select(activity: AppCompatActivity, fragment: UIFragment) {
        val manager = Windows.f4881d
        if (manager != null && fragment.isHidden) {
            Windows.genieNoAnim = true
            try {
                Windows.e(manager, fragment)
            } finally {
                Windows.genieNoAnim = false
            }
        }
        fragment.contentView?.bringToFront()
        val prev = Windows.f4882e
        if (prev != null && prev !== fragment) prev.setWindowFocused(false)
        fragment.setWindowFocused(true)
        Windows.f4882e = fragment
    }

    private fun snapshot(view: View?): Bitmap? {
        val v = view ?: return null
        val w = v.width
        val h = v.height
        if (w <= 0 || h <= 0) return null
        return runCatching {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bmp))
            bitmaps.add(bmp)
            bmp
        }.getOrNull()
    }

    private fun titleOf(fragment: UIFragment): String {
        val title = fragment.contentView?.findViewById<TextView>(R.id.title)?.text?.toString()
        if (!title.isNullOrBlank()) return title
        val tag = fragment.tag ?: return "Window"
        return tag.substringBefore("::::")
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
}
