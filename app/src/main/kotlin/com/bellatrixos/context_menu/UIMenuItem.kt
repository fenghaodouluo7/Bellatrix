package com.bellatrixos.context_menu

/** Satu entri menu konteks. */
class UIMenuItem(
    @JvmField val f4747a: Int,
    @JvmField val b: Int,
    @JvmField val f4749e: Int,
    @JvmField val c: String
) {
    @JvmField var f4748d: String? = null
    @JvmField var f4750f: Boolean = false
    @JvmField var g: Boolean = false
    @JvmField var f4751h: Boolean = true
    @JvmField var f4752i: Boolean = false

    /** A real submenu panel shown beside the menu when this item is clicked. */
    @JvmField var submenu: ArrayList<UIMenuItem>? = null

    /** Tint the icon to the menu text colour (so it turns white on the blue highlight). */
    @JvmField var tinted: Boolean = false
}
