package com.bellatrixos.context_menu

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bellatrixos.R
import com.bellatrixos.windows.drivers.Display

/** Popup menu konteks dengan gaya macOS: panel kaca, baris biru saat dipilih, dan submenu samping. */
class UIContextMenu(context: Context) : PopupWindow(context) {
    fun interface OnMenuItemClickListener {
        fun f(view: View, i2: Int)
    }

    private class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val u: ImageView = view.findViewById(R.id.menu_icon)
        val v: TextView = view.findViewById(R.id.menu_title)
        val w: TextView = view.findViewById(R.id.menu_subtitle)
    }

    private class DividerViewHolder(view: View) : RecyclerView.ViewHolder(view)

    private inner class MenuAdapter(
        private val items: MutableList<UIMenuItem>,
        private val sub: Boolean,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount(): Int = items.size

        override fun getItemViewType(position: Int): Int = items[position].f4747a

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(f4744a)
            return if (viewType == 0) {
                ItemViewHolder(inflater.inflate(R.layout.widget_context_menu_item, parent, false))
            } else {
                DividerViewHolder(inflater.inflate(R.layout.widget_context_menu_divider, parent, false))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = items[position]
            if (holder !is ItemViewHolder) return
            holder.v.text = item.c
            holder.v.setTypeface(null, if (item.f4750f) Typeface.BOLD else Typeface.NORMAL)
            if (item.f4749e == 0) {
                holder.u.visibility = View.GONE
            } else {
                holder.u.visibility = View.VISIBLE
                holder.u.setImageResource(item.f4749e)
                holder.u.imageTintList =
                    if (item.tinted) ContextCompat.getColorStateList(holder.itemView.context, R.color.midesk_menu_icon)
                    else null
                holder.u.imageTintMode = PorterDuff.Mode.SRC_IN
            }
            val chevron: Drawable? =
                if (item.g || item.f4752i || item.submenu != null) {
                    ContextCompat.getDrawable(holder.itemView.context, R.drawable.menu_ic_chevron_right_14)
                } else {
                    null
                }
            holder.w.setCompoundDrawablesWithIntrinsicBounds(null, null, chevron, null)
            holder.w.compoundDrawableTintList =
                ContextCompat.getColorStateList(holder.itemView.context, R.color.midesk_menu_text)
            holder.w.text = item.f4748d ?: ""
            holder.itemView.isEnabled = item.f4751h
            holder.v.isEnabled = item.f4751h
            holder.w.isEnabled = item.f4751h
            holder.u.isEnabled = item.f4751h
            holder.itemView.setOnClickListener { view ->
                if (sub) {
                    onSubItemClick(item, view)
                } else {
                    onMainItemClick(item, view)
                }
            }
        }
    }

    companion object {
        @JvmField var f4743f: UIContextMenu? = null
    }

    @JvmField val f4744a: Context = context
    @JvmField val b: View
    @JvmField var c: OnMenuItemClickListener? = null
    @JvmField val f4745d: ArrayList<UIMenuItem> = ArrayList()
    @JvmField val f4746e: RecyclerView.Adapter<*>

    /** The submenu panel opened from one of this menu's rows, if any. */
    private var subWindow: PopupWindow? = null
    private var subRow: View? = null

    init {
        val view = LayoutInflater.from(context).inflate(R.layout.widget_context_menu_dialog, null)
        b = view
        val adapter = MenuAdapter(f4745d, false)
        f4746e = adapter
        view.findViewById<RecyclerView>(R.id.recycler_view).apply {
            layoutManager = LinearLayoutManager(f4744a, 1, false)
            this.adapter = adapter
        }
        contentView = view
        windowLayoutType = 1002
        elevation = 12.0f
        isFocusable = true
        isOutsideTouchable = true
        setBackgroundDrawable(ContextCompat.getDrawable(context, R.drawable.midesk_menu_panel))
    }

    fun a(i2: Int) {
        animationStyle = i2
        f4746e.notifyDataSetChanged()
    }

    fun b(view: View?): Boolean {
        f4743f = this
        return view == null || view.windowToken == null || !view.isAttachedToWindow
    }

    fun c() {
        val spec = View.MeasureSpec.makeMeasureSpec(0, 0)
        b.measure(spec, spec)
        width = b.measuredWidth
        height = b.measuredHeight
    }

    fun d(listener: Any?) {
        c = listener as? OnMenuItemClickListener
    }

    private fun onMainItemClick(item: UIMenuItem, row: View) {
        android.util.Log.d("midesk_menu", "main click id=${item.b} text=${item.c}")
        val sub = item.submenu
        if (sub != null && sub.isNotEmpty()) {
            showSubmenu(row, sub)
            return
        }
        c?.f(row, item.b)
        if (!item.g) dismiss()
    }

    private fun onSubItemClick(item: UIMenuItem, row: View) {
        android.util.Log.d("midesk_menu", "sub click id=${item.b} text=${item.c}")
        c?.f(row, item.b)
        dismiss()
    }

    /** Opens [subItems] beside the main panel, aligned with the row that opened it. */
    private fun showSubmenu(row: View, subItems: ArrayList<UIMenuItem>) {
        dismissSubmenu()
        val ctx = f4744a
        val view = LayoutInflater.from(ctx).inflate(R.layout.widget_context_menu_dialog, null)
        val rv = view.findViewById<RecyclerView>(R.id.recycler_view)
        rv.layoutManager = LinearLayoutManager(ctx, 1, false)
        rv.adapter = MenuAdapter(subItems, true)
        val win = PopupWindow(view, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false)
        // Same window type as the main popup, so the submenu is stacked ABOVE it: a plain
        // APPLICATION_PANEL submenu ended up below the main SUB_PANEL window and never
        // received touches (the main popup consumed them as outside touches and dismissed).
        win.windowLayoutType = 1002
        win.isOutsideTouchable = false
        win.isFocusable = false
        win.elevation = 14.0f
        win.setBackgroundDrawable(ContextCompat.getDrawable(ctx, R.drawable.midesk_menu_panel))
        try {
            val spec = View.MeasureSpec.makeMeasureSpec(0, 0)
            view.measure(spec, spec)
            val sw = view.measuredWidth
            val sh = view.measuredHeight
            val density = ctx.resources.displayMetrics.density
            val loc = IntArray(2)
            row.getLocationOnScreen(loc)
            val mloc = IntArray(2)
            b.getLocationOnScreen(mloc)
            val gap = (density * 2f).toInt()
            val dm = ctx.resources.displayMetrics
            var x = mloc[0] - sw - gap
            if (x < 0) x = mloc[0] + b.width + gap
            if (x + sw > dm.widthPixels) x = (dm.widthPixels - sw).coerceAtLeast(0)
            var y = loc[1] - (density * 6f).toInt()
            if (y + sh > dm.heightPixels) y = (dm.heightPixels - sh).coerceAtLeast(0)
            if (y < 0) y = 0
            // The main popup's own token (contentView / row) is not valid for another window
            // (BadTokenException), so anchor the submenu on the activity's decor view.
            val host = (f4744a as? android.app.Activity)?.window?.decorView ?: b
            win.showAtLocation(host, Gravity.TOP or Gravity.START, x, y)
            subWindow = win
            row.isActivated = true
            subRow = row
            android.util.Log.d("midesk_menu", "submenu shown at $x,$y size ${sw}x$sh")
        } catch (t: Throwable) {
            android.util.Log.d("midesk_menu", "submenu failed: " + t)
            subWindow = null
            subRow = null
        }
    }

    private fun dismissSubmenu() {
        val win = subWindow
        subWindow = null
        subRow?.isActivated = false
        subRow = null
        if (win != null) runCatching { win.dismiss() }
    }

    override fun dismiss() {
        dismissSubmenu()
        super.dismiss()
        if (f4743f === this) f4743f = null
    }

    fun e(view: View, i2: Int, i3: Int) {
        if (b(view)) return
        c()
        showAsDropDown(view, i2, i3)
    }

    fun f(view: View) {
        if (b(view)) return
        c()
        showAsDropDown(view)
    }

    fun g(view: View, i2: Int) {
        if (b(view)) return
        c()
        showAsDropDown(view, view.width / 2 - width / 2, i2)
    }

    fun h(view: View) {
        if (b(view)) return
        c()
        val x = if (Display.f4898a) width / 2 - view.width / 2 else view.width / 2 - width / 2
        showAsDropDown(view, x, -height - view.height)
    }

    /** Shows this native menu at pixel coordinates inside [view], for anchors that aren't a single View. */
    fun showAt(view: View, x: Int, y: Int) {
        if (b(view)) return
        c()
        showAtLocation(view, Gravity.TOP or Gravity.START, x, y)
    }
}
