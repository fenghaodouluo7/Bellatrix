package com.bellatrixos

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.bellatrixos.taskbar.TaskBarDB
import com.bellatrixos.widgets.FloatingLayout
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * macOS-style Genie minimise / restore for the launcher's own windows (the
 * Fragment-backed FloatingLayout windows). The window is drawn into a bitmap
 * and warped toward its Dock icon with the "lamp" vertex mapping from the
 * ZenDesktop mod (macOS Minimize Animation by Abdullah Masood, Direct2D lamp
 * engine by Potassiumuncher); the real window is hidden/shown by the caller
 * when the animation finishes.
 */
object MiDeskGenie {
    private const val TILES = 32
    private const val DURATION_MS = 450L

    private var overlay: GenieOverlay? = null

    fun minimize(fragment: Fragment, key: String?, activity: MainActivity, hide: () -> Unit): Boolean =
        animate(fragment, key, activity, rising = false, hideFirst = true, after = hide)

    fun restore(fragment: Fragment, key: String?, activity: MainActivity, show: () -> Unit): Boolean =
        animate(fragment, key, activity, rising = true, hideFirst = false, after = show)

    /**
     * Captures the window and animates it toward/from the Dock. On minimise the window is
     * actually hidden first ([hideFirst]) so the animation plays over the already-hidden
     * window; on restore the window is shown after the animation. Either way there is no
     * second window transition.
     */
    private fun animate(
        fragment: Fragment,
        key: String?,
        activity: MainActivity,
        rising: Boolean,
        hideFirst: Boolean,
        after: () -> Unit,
    ): Boolean {
        if (overlay != null) {
            android.util.Log.d("midesk_genie", "skip: overlay busy")
            return false
        }
        val view = fragment.view ?: return false
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) {
            android.util.Log.d("midesk_genie", "skip: size ${w}x$h")
            return false
        }
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val wx = loc[0].toFloat()
        val wy = loc[1].toFloat()
        val target = dockIcon(activity, key) ?: return false
        val tloc = IntArray(2)
        target.getLocationOnScreen(tloc)
        val ix = tloc[0].toFloat()
        val iy = tloc[1].toFloat()
        val iw = target.width.toFloat().coerceAtLeast(1f)
        val ih = target.height.toFloat().coerceAtLeast(1f)
        // The lamp curve needs the Dock icon below the window.
        if (iy + ih <= wy) return false
        val outline = windowOutline(view)
        val bitmap =
            runCatching {
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                // View.draw() ignores clipToOutline, so the snapshot would have square corners
                // while the window on screen is round (visible during the Genie warp). Clip the
                // snapshot to the same rounded window outline first.
                if (outline != null) {
                    val path = Path()
                    path.addRoundRect(
                        RectF(outline[0], outline[1], outline[2], outline[3]),
                        outline[4],
                        outline[4],
                        Path.Direction.CW,
                    )
                    canvas.clipPath(path)
                }
                view.draw(canvas)
                bmp
            }.getOrNull() ?: return false
        val host = activity.window?.decorView as? ViewGroup ?: return false
        val cover =
            GenieOverlay(activity, bitmap, wx, wy, w.toFloat(), h.toFloat(), ix, iy, iw, rising).apply {
                translationZ = 30000f
            }
        host.addView(
            cover,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        overlay = cover
        android.util.Log.d("midesk_genie", "start rising=$rising hideFirst=$hideFirst w=$w h=$h wx=$wx wy=$wy ix=$ix iy=$iy iw=$iw")
        // Minimise: hide the real window now (with the stock transition suppressed by the
        // caller) while the snapshot overlay plays the Genie. Restore: show it at the end.
        if (hideFirst) {
            after()
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                val v = fragment.view
                android.util.Log.d(
                    "midesk_genie",
                    "state hidden=${fragment.isHidden} visible=${fragment.isVisible} vvis=${v?.visibility} vShown=${v?.isShown} pvis=${(v?.parent as? View)?.visibility} pShown=${(v?.parent as? View)?.isShown}",
                )
            }, 900)
        }
        val animator = ValueAnimator.ofFloat(0f, 1f).setDuration(DURATION_MS)
        animator.addUpdateListener {
            cover.progress = it.animatedValue as Float
            cover.invalidate()
        }
        animator.addListener(
            object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (hideFirst) {
                        // Minimise: the window is already hidden under the overlay; drop the
                        // snapshot and the desktop is there — nothing to show.
                        dropCover(host, cover, bitmap)
                        return
                    }
                    // Restore: show the real window while the overlay (at progress 1 it is the
                    // full-size window snapshot, opaque) still covers the spot, then drop the
                    // cover on the next frame. Removing it before the window is actually shown
                    // left a short desktop gap, which read as a "refresh" flash.
                    after()
                    var tries = 0
                    val check =
                        object : Runnable {
                            override fun run() {
                                tries++
                                if (!fragment.isVisible && tries < 40) {
                                    cover.postDelayed(this, 8)
                                } else {
                                    cover.postOnAnimation {
                                        dropCover(host, cover, bitmap)
                                        android.util.Log.d("midesk_genie", "restore cover dropped after $tries checks")
                                    }
                                }
                            }
                        }
                    cover.postDelayed(check, 8)
                }
            },
        )
        animator.start()
        return true
    }

    private fun dropCover(host: ViewGroup, cover: View, bitmap: Bitmap) {
        val before = host.indexOfChild(cover)
        runCatching { host.removeView(cover) }
        android.util.Log.d(
            "midesk_genie",
            "cover dropped idxBefore=$before after=${host.indexOfChild(cover)} children=${host.childCount}",
        )
        overlay = null
        runCatching { bitmap.recycle() }
    }

    /** The round window rect inside [view] (left, top, right, bottom, radius) for the snapshot clip. */
    private fun windowOutline(view: View): FloatArray? {
        val floating = findFloating(view) ?: return null
        val a = IntArray(2)
        val b = IntArray(2)
        floating.getLocationInWindow(a)
        view.getLocationInWindow(b)
        val l = (a[0] - b[0]).toFloat()
        val t = (a[1] - b[1]).toFloat()
        val radius = floating.resources.getDimension(R.dimen.app_window_radius)
        return floatArrayOf(l, t, l + floating.width, t + floating.height, radius)
    }

    private fun findFloating(view: View): FloatingLayout? {
        if (view is FloatingLayout) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) findFloating(view.getChildAt(i))?.let { return it }
        }
        return null
    }

    /** The Dock icon view (image) for the taskbar key, or the last pinned icon as a fallback. */
    private fun dockIcon(activity: MainActivity, key: String?): View? {
        val rv = activity.findViewById<RecyclerView>(R.id.taskBarAppList) ?: return null
        val idx = key?.let { TaskBarDB.b[it] } ?: -1
        var row: View? = if (idx >= 0) rv.findViewHolderForAdapterPosition(idx)?.itemView else null
        if (row == null && rv.childCount > 0) row = rv.getChildAt(rv.childCount - 1)
        row ?: return null
        return row.findViewById<View>(R.id.icon) ?: row
    }

    /**
     * One mesh vertex: source (tx, ty in 0..1) at morph [p] → screen coordinates.
     * Ported from the macOS "lamp" curve in the ZenDesktop sources.
     */
    private fun lamp(
        tx: Float,
        ty: Float,
        p: Float,
        wx: Float,
        wy: Float,
        ww: Float,
        wh: Float,
        ix: Float,
        iy: Float,
        iw: Float,
    ): FloatArray {
        val split = 0.3f
        val k = if (p <= split) p / split else 1f
        val j = if (p > split) (p - split) / (1f - split) else 0f
        val expandHeight = iy - wy - wh
        val fullHeight = (iy - wy) - expandHeight * (1f - k)
        val height = fullHeight - j * fullHeight
        val y = ty * height
        val x =
            tx * iw +
                tx * (ww - iw) * (1f - j) * (1f - ty) +
                tx * (ww - iw) * (1f - k) * ty
        val safeFullHeight = if (abs(fullHeight) < 0.001f) 0.001f else fullHeight
        val offsetX = (ix - wx) * (y / (fullHeight + 0.1f)) * k + (ix - wx) * j
        val offsetY = iy - wy - height - expandHeight * (1f - k)
        val effectX =
            sin(((height - y) / safeFullHeight) * 2f * PI.toFloat() + PI.toFloat()) *
                (wx + ww * tx - (ix + iw * tx)) / 7f * k
        return floatArrayOf(wx + x + offsetX + effectX, wy + y + offsetY)
    }

    private class GenieOverlay(
        context: Context,
        private val bitmap: Bitmap,
        private val wx: Float,
        private val wy: Float,
        private val ww: Float,
        private val wh: Float,
        private val ix: Float,
        private val iy: Float,
        private val iw: Float,
        private val rising: Boolean,
    ) : View(context) {
        var progress: Float = 0f
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val verts = FloatArray((TILES + 1) * (TILES + 1) * 2)

        override fun onDraw(canvas: Canvas) {
            val raw = if (rising) 1f - progress else progress
            val t = raw * raw * (3f - 2f * raw)
            var idx = 0
            for (gy in 0..TILES) {
                val v = gy.toFloat() / TILES
                for (gx in 0..TILES) {
                    val u = gx.toFloat() / TILES
                    val pt = lamp(u, v, t, wx, wy, ww, wh, ix, iy, iw)
                    verts[idx++] = pt[0]
                    verts[idx++] = pt[1]
                }
            }
            // Minimise fades the snapshot out as it collapses into the Dock icon; restore keeps
            // it fully opaque at the end (it is then the full-size window image that hands over
            // to the real window under it — no fade-out, no desktop gap).
            paint.alpha =
                if (rising) 255
                else ((1f - ((progress - 0.86f) / 0.14f).coerceIn(0f, 1f)) * 255f).toInt()
            canvas.drawBitmapMesh(bitmap, TILES, TILES, verts, 0, null, 0, paint)
        }
    }
}
