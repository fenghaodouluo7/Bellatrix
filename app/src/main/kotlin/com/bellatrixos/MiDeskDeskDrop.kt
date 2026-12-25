package com.bellatrixos

import android.content.ClipData
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.view.DragEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import java.io.File

/**
 * Files dropped onto the desktop. A system drag (WeChat and other apps drag files with Android's
 * drag-and-drop framework, including Android's cross-window drag on tablets) that ends over the
 * desktop copies the file into Bellatrix/Desktop and gives it a desktop icon — the same folder a
 * "New Folder" lands in. Drops over a floating app window are left alone.
 */
object MiDeskDeskDrop {
    private const val DESKTOP_DIR = "Bellatrix/Desktop"

    /** Installs the drop listener on the desktop layer; safe to call on every resume. */
    fun attach(activity: MainActivity) {
        val host = activity.findViewById<ViewGroup>(R.id.window_main) ?: return
        host.setOnDragListener { view, event -> onDrag(activity, view, event) }
    }

    private fun onDrag(activity: MainActivity, host: View, event: DragEvent): Boolean =
        when (event.action) {
            DragEvent.ACTION_DRAG_STARTED -> accepts(event)
            DragEvent.ACTION_DRAG_ENTERED, DragEvent.ACTION_DRAG_LOCATION, DragEvent.ACTION_DRAG_EXITED -> true
            DragEvent.ACTION_DROP -> {
                if (!accepts(event) || overWindow(activity, host, event.x, event.y)) {
                    false
                } else {
                    handleDrop(activity, event)
                    true
                }
            }
            DragEvent.ACTION_DRAG_ENDED -> true
            else -> false
        }

    /** True when the dragged clip carries a file (content URI, file URI or absolute path). */
    private fun accepts(event: DragEvent): Boolean {
        val clip = event.clipData ?: return false
        for (i in 0 until clip.itemCount) {
            if (uriOf(clip.getItemAt(i)) != null) return true
        }
        return false
    }

    private fun uriOf(item: ClipData.Item): Uri? {
        item.uri?.let { return it }
        val intent = item.intent
        if (intent != null) {
            @Suppress("DEPRECATION")
            val stream: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
            if (stream != null) return stream
        }
        val text = item.text?.toString()?.trim() ?: return null
        if (text.startsWith("content://") || text.startsWith("file://")) {
            return runCatching { Uri.parse(text) }.getOrNull()
        }
        if (text.startsWith("/")) return Uri.fromFile(File(text))
        return null
    }

    /** True when the pointer is over one of the launcher's own floating windows. */
    private fun overWindow(activity: MainActivity, host: View, x: Float, y: Float): Boolean {
        val layer = activity.findViewById<ViewGroup>(R.id.apps_window) ?: return false
        val hostLoc = IntArray(2)
        host.getLocationInWindow(hostLoc)
        for (i in 0 until layer.childCount) {
            val child = layer.getChildAt(i)
            if (child.visibility != View.VISIBLE) continue
            val loc = IntArray(2)
            child.getLocationInWindow(loc)
            val left = (loc[0] - hostLoc[0]).toFloat()
            val top = (loc[1] - hostLoc[1]).toFloat()
            if (x >= left && x < left + child.width && y >= top && y < top + child.height) return true
        }
        return false
    }

    private fun handleDrop(activity: MainActivity, event: DragEvent) {
        val clip = event.clipData ?: return
        val permissions = runCatching { activity.requestDragAndDropPermissions(event) }.getOrNull()
        val resolver = activity.contentResolver
        val dir = File(Environment.getExternalStorageDirectory(), DESKTOP_DIR)
        Thread {
            val added = ArrayList<Pair<String, String>>()
            try {
                if (dir.exists() || dir.mkdirs()) {
                    for (i in 0 until clip.itemCount) {
                        val uri = uriOf(clip.getItemAt(i)) ?: continue
                        val saved = save(resolver, dir, uri) ?: continue
                        added.add(saved.absolutePath to saved.name)
                    }
                }
            } finally {
                runCatching { permissions?.release() }
            }
            if (added.isNotEmpty()) {
                activity.runOnUiThread {
                    val adapter = activity.p0 ?: return@runOnUiThread
                    for ((path, name) in added) adapter.A(3, path, name)
                }
            }
        }.start()
    }

    private fun save(resolver: ContentResolver, dir: File, uri: Uri): File? {
        if (uri.scheme == "file") {
            val src = uri.path?.let { File(it) } ?: return null
            if (!src.exists() || src.isDirectory) return null
            val target = uniqueFile(dir, src.name)
            return runCatching {
                src.inputStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
                target
            }.getOrNull()
        }
        val name = displayName(resolver, uri) ?: return null
        val target = uniqueFile(dir, name)
        return runCatching {
            val input = resolver.openInputStream(uri) ?: return null
            input.use { src -> target.outputStream().use { out -> src.copyTo(out) } }
            target
        }.getOrNull()
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String? {
        var name: String? = null
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) name = cursor.getString(index)
                }
            }
        }
        if (name.isNullOrBlank()) name = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        var label = (name ?: "file").replace('/', '_')
        if (!label.contains('.')) {
            val ext = runCatching { MimeTypeMap.getSingleton().getExtensionFromMimeType(resolver.getType(uri)) }.getOrNull()
            if (!ext.isNullOrEmpty()) label = "$label.$ext"
        }
        return label
    }

    private fun uniqueFile(dir: File, name: String): File {
        var target = File(dir, name)
        if (!target.exists()) return target
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 2
        while (true) {
            target = File(dir, "$base ($i)$ext")
            if (!target.exists()) return target
            i++
        }
    }

    /**
     * Keeps the desktop icons in step with Bellatrix/Desktop: every file or folder in that folder
     * gets an icon (so a file copied there by any means is on the desktop), and an icon whose
     * file was removed elsewhere disappears.
     */
    fun sync(activity: MainActivity) {
        val adapter = activity.p0 ?: return
        val dir = File(Environment.getExternalStorageDirectory(), DESKTOP_DIR)
        if (!dir.exists()) return
        val files = dir.listFiles() ?: return
        val known = HashSet<String>()
        for (item in adapter.E) {
            if (item.c() != -1) item.a()?.let { known.add(it) }
        }
        for (file in files) {
            if (file.name.startsWith(".")) continue
            val path = file.absolutePath
            if (path !in known) adapter.A(3, path, file.name)
        }
        for (item in adapter.E.toList()) {
            if (item.c() != 3) continue
            val path = item.a() ?: continue
            if (path.contains(DESKTOP_DIR) && !File(path).exists()) adapter.C(path)
        }
    }
}
