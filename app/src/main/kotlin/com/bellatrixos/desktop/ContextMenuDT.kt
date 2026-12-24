package com.bellatrixos.desktop

import android.content.Context
import android.content.DialogInterface
import android.os.Environment
import android.view.View
import com.bellatrixos.App
import com.bellatrixos.BuildConfig
import com.bellatrixos.R
import com.bellatrixos.app_explorer.files.Files
import com.bellatrixos.context_menu.UIContextMenu
import com.bellatrixos.context_menu.UIMenuItem
import com.bellatrixos.interfaces.MainActivityIn
import com.bellatrixos.variables.Global
import com.bellatrixos.widgets.FilesRecyclerView
import com.bellatrixos.widgets.OwlBars
import com.bellatrixos.widgets.WidgetEngine
import com.bellatrixos.windows.dialogs.UIDialog
import com.bellatrixos.windows.files.operations.New
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/** Menu konteks area kosong desktop, disusun seperti menu Finder macOS. */
object ContextMenuDT {
    private const val ID_NEW_FOLDER = 301
    private const val ID_GET_INFO = 302
    private const val ID_CHANGE_WALLPAPER = 303
    private const val ID_EDIT_WIDGETS = 304
    private const val ID_USE_STACKS = 305
    private const val ID_SORT_BY = 306
    private const val ID_CLEAN_UP = 330
    private const val ID_CLEAN_UP_BY = 331
    private const val ID_VIEW_OPTIONS = 332
    private const val ID_IMPORT = 333

    private const val ID_SORT_NONE = 310
    private const val ID_SORT_SNAP = 311
    private const val ID_SORT_NAME = 312
    private const val ID_SORT_KIND = 313
    private const val ID_SORT_LAST_OPENED = 314
    private const val ID_SORT_DATE_ADDED = 315
    private const val ID_SORT_MODIFIED = 316
    private const val ID_SORT_CREATED = 317
    private const val ID_SORT_SIZE = 318
    private const val ID_SORT_TAGS = 319

    private const val ID_CLEAN_BY_NAME = 341
    private const val ID_CLEAN_BY_KIND = 342
    private const val ID_CLEAN_BY_DATE = 343
    private const val ID_CLEAN_BY_SIZE = 344

    // 查看显示选项 submenu — reuses the old view-option ids
    private const val ID_ICON_LARGE = 123
    private const val ID_ICON_MEDIUM = 122
    private const val ID_ICON_SMALL = 121
    private const val ID_ARRANGE_AUTO = 124
    private const val ID_ICON_SHOW = 120

    private const val PREFS_SORT = "desktop_sort_mode"

    @JvmStatic
    fun a(
        context: Context,
        view: View,
        iArr: IntArray,
        desktopAdapter: DesktopAdapter,
        filesRecyclerView: FilesRecyclerView,
        mainActivityIn: MainActivityIn
    ) {
        view.x = iArr[0].toFloat()
        view.y = iArr[1].toFloat()
        val menu = mainActivityIn.l0() as? UIContextMenu ?: return
        val items = menu.f4745d
        items.clear()

        val sortMode = DesktopDB.f4759a?.getInt(PREFS_SORT, 0) ?: 0

        val sortSub = ArrayList<UIMenuItem>()
        sortSub.add(check(context, ID_SORT_NONE, R.string.midesk_menu_sort_none, sortMode == 0))
        sortSub.add(check(context, ID_SORT_SNAP, R.string.midesk_menu_snap_to_grid, sortMode == ID_SORT_SNAP))
        sortSub.add(check(context, ID_SORT_NAME, R.string.midesk_menu_sort_name, sortMode == ID_SORT_NAME))
        sortSub.add(check(context, ID_SORT_KIND, R.string.midesk_menu_sort_kind, sortMode == ID_SORT_KIND))
        sortSub.add(check(context, ID_SORT_LAST_OPENED, R.string.midesk_menu_sort_last_opened, sortMode == ID_SORT_LAST_OPENED))
        sortSub.add(check(context, ID_SORT_DATE_ADDED, R.string.midesk_menu_sort_date_added, sortMode == ID_SORT_DATE_ADDED))
        sortSub.add(check(context, ID_SORT_MODIFIED, R.string.midesk_menu_sort_date_modified, sortMode == ID_SORT_MODIFIED))
        sortSub.add(check(context, ID_SORT_CREATED, R.string.midesk_menu_sort_date_created, sortMode == ID_SORT_CREATED))
        sortSub.add(check(context, ID_SORT_SIZE, R.string.midesk_menu_sort_size, sortMode == ID_SORT_SIZE))
        sortSub.add(check(context, ID_SORT_TAGS, R.string.midesk_menu_sort_tags, sortMode == ID_SORT_TAGS))

        val cleanSub = ArrayList<UIMenuItem>()
        cleanSub.add(UIMenuItem(0, ID_CLEAN_BY_NAME, 0, context.getString(R.string.midesk_menu_sort_name)).apply { tinted = true })
        cleanSub.add(UIMenuItem(0, ID_CLEAN_BY_KIND, 0, context.getString(R.string.midesk_menu_sort_kind)).apply { tinted = true })
        cleanSub.add(UIMenuItem(0, ID_CLEAN_BY_DATE, 0, context.getString(R.string.midesk_menu_sort_date_modified)).apply { tinted = true })
        cleanSub.add(UIMenuItem(0, ID_CLEAN_BY_SIZE, 0, context.getString(R.string.midesk_menu_sort_size)).apply { tinted = true })

        val viewSub = ArrayList<UIMenuItem>()
        viewSub.add(check(context, ID_ICON_LARGE, R.string.context_menu_ic_lg, Global.q == 2))
        viewSub.add(check(context, ID_ICON_MEDIUM, R.string.context_menu_ic_md, Global.q == 1))
        viewSub.add(check(context, ID_ICON_SMALL, R.string.context_menu_ic_sm, Global.q == 0))
        viewSub.add(UIMenuItem(1, 0, 0, ""))
        viewSub.add(check(context, ID_ARRANGE_AUTO, R.string.context_menu_desktop_ic_auto_arrange, DesktopAdapter.H))
        viewSub.add(check(context, ID_ICON_SHOW, R.string.context_menu_desktop_ic_show, Global.r))

        val importSub = ArrayList<UIMenuItem>()
        val noDevice = UIMenuItem(0, 0, 0, context.getString(R.string.midesk_menu_import_none))
        noDevice.f4751h = false
        importSub.add(noDevice)

        items.add(
            UIMenuItem(0, ID_NEW_FOLDER, R.drawable.menu_ic_folder_open_20_regular, context.getString(R.string.midesk_menu_new_folder))
                .apply { tinted = true }
        )
        items.add(UIMenuItem(1, 0, 0, ""))
        items.add(
            UIMenuItem(0, ID_GET_INFO, R.drawable.ic_info_24_regular, context.getString(R.string.midesk_menu_get_info))
                .apply { tinted = true }
        )
        items.add(UIMenuItem(0, ID_CHANGE_WALLPAPER, 0, context.getString(R.string.midesk_menu_change_wallpaper)))
        items.add(UIMenuItem(0, ID_EDIT_WIDGETS, 0, context.getString(R.string.midesk_menu_edit_widgets)))
        items.add(UIMenuItem(1, 0, 0, ""))
        items.add(
            UIMenuItem(0, ID_USE_STACKS, R.drawable.ff_tray_ic_grid, context.getString(R.string.midesk_menu_use_stacks))
                .apply { tinted = true }
        )
        items.add(
            UIMenuItem(0, ID_SORT_BY, R.drawable.ic_arrow_sort_24_regular, context.getString(R.string.midesk_menu_sort_by))
                .apply {
                    tinted = true
                    submenu = sortSub
                }
        )
        items.add(
            UIMenuItem(0, ID_CLEAN_UP, R.drawable.ic_fluent_grid_24_filled, context.getString(R.string.midesk_menu_clean_up))
                .apply { tinted = true }
        )
        items.add(
            UIMenuItem(0, ID_CLEAN_UP_BY, 0, context.getString(R.string.midesk_menu_clean_up_by))
                .apply { submenu = cleanSub }
        )
        items.add(
            UIMenuItem(0, ID_VIEW_OPTIONS, R.drawable.menu_ic_settings_20_regular, context.getString(R.string.midesk_menu_show_view_options))
                .apply {
                    tinted = true
                    submenu = viewSub
                }
        )
        items.add(UIMenuItem(1, 0, 0, ""))
        items.add(
            UIMenuItem(0, ID_IMPORT, R.drawable.ff_tray_ic_devices, context.getString(R.string.midesk_menu_import_device))
                .apply {
                    tinted = true
                    submenu = importSub
                }
        )

        menu.c =
            UIContextMenu.OnMenuItemClickListener { _, id ->
                handle(context, view, id, desktopAdapter, mainActivityIn)
            }
        menu.a(0)
        menu.f(view)
    }

    private fun check(context: Context, id: Int, textRes: Int, checked: Boolean): UIMenuItem {
        val icon = if (checked) R.drawable.menu_ic_checkmark_20_filled else R.drawable.menu_ic_blank_20_regular
        return UIMenuItem(0, id, icon, context.getString(textRes)).apply { tinted = true }
    }

    private fun handle(
        context: Context,
        view: View,
        id: Int,
        adapter: DesktopAdapter,
        mainActivityIn: MainActivityIn
    ) {
        when (id) {
            ID_NEW_FOLDER -> newFolder(context, mainActivityIn)
            ID_GET_INFO -> info(context, adapter)
            ID_CHANGE_WALLPAPER -> mainActivityIn.c0("UISettings", "3")
            ID_EDIT_WIDGETS -> editOwlSurface(context, WidgetEngine.HOME_BAR)
            ID_USE_STACKS -> setArrange(adapter, !DesktopAdapter.H)
            ID_CLEAN_UP -> setArrange(adapter, true)
            ID_SORT_NONE -> saveSort(context, 0)
            ID_SORT_SNAP -> {
                setArrange(adapter, true)
                saveSort(context, ID_SORT_SNAP)
            }
            ID_SORT_NAME,
            ID_SORT_KIND,
            ID_SORT_LAST_OPENED,
            ID_SORT_DATE_ADDED,
            ID_SORT_MODIFIED,
            ID_SORT_CREATED,
            ID_SORT_SIZE,
            ID_SORT_TAGS -> {
                sortBy(adapter, id)
                saveSort(context, id)
            }
            ID_CLEAN_BY_NAME -> cleanBy(adapter, ID_SORT_NAME)
            ID_CLEAN_BY_KIND -> cleanBy(adapter, ID_SORT_KIND)
            ID_CLEAN_BY_DATE -> cleanBy(adapter, ID_SORT_MODIFIED)
            ID_CLEAN_BY_SIZE -> cleanBy(adapter, ID_SORT_SIZE)
            ID_ICON_LARGE -> adapter.D(2)
            ID_ICON_MEDIUM -> adapter.D(1)
            ID_ICON_SMALL -> adapter.D(0)
            ID_ARRANGE_AUTO -> setArrange(adapter, !DesktopAdapter.H)
            ID_ICON_SHOW -> {
                Global.r = !Global.r
                adapter.notifyDataSetChanged()
                DesktopDB.f4759a?.edit()?.putBoolean("desktop_icon_show", Global.r)?.apply()
            }
        }
    }

    private fun newFolder(context: Context, mainActivityIn: MainActivityIn) {
        val dir = File(Environment.getExternalStorageDirectory(), "Bellatrix/Desktop")
        val created = if (dir.exists() || dir.mkdirs()) New.a(context, dir) else null
        if (created != null) {
            mainActivityIn.j(3, created.absolutePath, created.name)
        } else {
            Files.a(context, context.getString(R.string.toast_folder_failed_created))
        }
    }

    private fun info(context: Context, adapter: DesktopAdapter) {
        val count = adapter.E.count { it.c() != -1 }
        val arrange =
            context.getString(
                if (DesktopAdapter.H) R.string.context_menu_desktop_ic_auto_arrange
                else R.string.midesk_menu_sort_none
            )
        val size =
            context.getString(
                when (Global.q) {
                    2 -> R.string.context_menu_ic_lg
                    1 -> R.string.context_menu_ic_md
                    else -> R.string.context_menu_ic_sm
                }
            )
        val body = context.getString(R.string.midesk_info_body, count, arrange, size, BuildConfig.VERSION_NAME)
        val dialog = UIDialog(context, context.getString(R.string.midesk_info_title), body)
        dialog.z = context.getString(R.string.midesk_info_ok)
        dialog.C = DialogInterface.OnClickListener { d, _ -> d.dismiss() }
        dialog.setCanceledOnTouchOutside(true)
        dialog.show()
    }

    /** Turns the auto-arrange (snap to grid) mode on or off, fixing the free cells to match. */
    private fun setArrange(adapter: DesktopAdapter, on: Boolean) {
        DesktopAdapter.H = on
        val list = adapter.E
        if (on) {
            list.removeAll { it.c() == -1 }
        } else {
            adapter.refit()
        }
        adapter.notifyDataSetChanged()
        DesktopDB.c(list)
        adapter.B()
        DesktopDB.f4759a?.edit()?.putBoolean("desktop_icons_arrange_auto", DesktopAdapter.H)?.apply()
    }

    private fun cleanBy(adapter: DesktopAdapter, sortId: Int) {
        sortBy(adapter, sortId)
        setArrange(adapter, true)
    }

    private fun sortBy(adapter: DesktopAdapter, id: Int) {
        val list = adapter.E
        val comparator: Comparator<DesktopItem>? =
            when (id) {
                ID_SORT_NAME -> compareBy<DesktopItem> { (it.b() ?: "").lowercase() }
                ID_SORT_KIND -> compareBy<DesktopItem>({ kindOf(it) }, { (it.b() ?: "").lowercase() })
                ID_SORT_LAST_OPENED, ID_SORT_DATE_ADDED, ID_SORT_MODIFIED, ID_SORT_CREATED ->
                    compareByDescending { dateOf(it) }
                ID_SORT_SIZE -> compareByDescending { sizeOf(it) }
                else -> null
            }
        if (comparator == null) return
        val slots = list.indices.filter { list[it].c() != -1 }
        if (slots.size < 2) return
        val real = slots.map { list[it] }.sortedWith(comparator)
        for (i in slots.indices) list[slots[i]] = real[i]
        adapter.notifyDataSetChanged()
        DesktopDB.c(list)
        adapter.B()
    }

    private fun fileOf(item: DesktopItem): File? {
        val path = item.a() ?: return null
        if (!path.startsWith("/")) return null
        val f = File(path)
        return if (f.exists()) f else null
    }

    private fun dateOf(item: DesktopItem): Long = fileOf(item)?.lastModified() ?: 0L

    private fun sizeOf(item: DesktopItem): Long {
        val f = fileOf(item) ?: return 0L
        return if (f.isDirectory) 0L else f.length()
    }

    private fun kindOf(item: DesktopItem): String {
        val name = item.b().orEmpty()
        val dot = name.lastIndexOf('.')
        val ext = if (dot >= 0) name.substring(dot + 1).lowercase() else ""
        return when (item.c()) {
            1 -> "app\u0001"
            3 -> "folder\u0001"
            else -> "$ext\u0001"
        }
    }

    private fun saveSort(context: Context, mode: Int) {
        DesktopDB.f4759a?.edit()?.putInt(PREFS_SORT, mode)?.apply()
    }

    /** Opens one of the OWL surface files in Bellatrix's editor through the one app runtime. */
    private fun editOwlSurface(context: Context, name: String) {
        val runtime = (context.applicationContext as App).runtime
        CoroutineScope(Dispatchers.Main).launch { OwlBars.edit(context, runtime, name) }
    }
}
