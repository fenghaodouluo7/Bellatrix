package com.bellatrixos.windows.installed_apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.net.Uri
import android.util.Log
import com.bellatrixos.R
import com.bellatrixos.App
import com.bellatrixos.adb.AdbBridge
import com.bellatrixos.interfaces.MainActivityIn
import com.bellatrixos.startmenu.StartMenuItem
import com.bellatrixos.widgets.UINotification

/** Membuka aplikasi, web app, atau URL dari entri installed apps. */
object IntentApps {
    private const val TAG = "IntentApps"

    /**
     * The shell's freeform start for our own user when Shizuku is ready (a real floating window,
     * no confirmation prompt), else [fallback] in-process. Start menu, taskbar and pinned apps
     * all arrive here.
     */
    private fun start(
        context: Context,
        component: ComponentName,
        user: UserHandle,
        fallback: () -> Unit,
    ) {
        val bridge = (context.applicationContext as? App)?.runtime?.adb
        if (bridge != null) {
            bridge.startApp(context, component, user, fallback)
        } else {
            fallback()
        }
    }

    @JvmStatic
    fun a(str: String?): String? {
        if (str == null) return null
        val trimmed = str.trim()
        if (trimmed.isEmpty()) return null
        val scheme = Uri.parse(trimmed).scheme
        if (scheme.equals("javascript", ignoreCase = true)) return null
        return scheme?.let { trimmed } ?: "https://$trimmed"
    }

    @JvmStatic
    fun b(
        context: Context,
        str: String,
        startMenuItem: StartMenuItem?,
        mainActivityIn: MainActivityIn
    ) {
        if (AppsDatabase.b.containsKey(str)) {
            mainActivityIn.c0(str, null)
            return
        }
        var url: String? = null
        if (InstalledAppsDB.b.containsKey(str)) {
            InstalledAppsDB.c(str)?.let { app ->
                url = a(if (app.f() == str) str else app.f())
            }
        }
        if (url != null) {
            mainActivityIn.c0(str, url)
            return
        }
        val packageManager = context.packageManager
        try {
            var webapkUrl: String? = null
            if (str.startsWith("org.chromium.webapk.")) {
                try {
                    webapkUrl = packageManager.getApplicationInfo(str, 128).metaData
                        ?.getString("org.chromium.webapk.shell_apk.startUrl")
                } catch (ignored: Exception) {
                }
            }
            if (webapkUrl != null) {
                mainActivityIn.c0(str, webapkUrl)
                return
            }
            val handle: UserHandle? = startMenuItem?.b
            val component: ComponentName? = startMenuItem?.f4786a
            val launcher = context.getSystemService("launcherapps") as? LauncherApps
            if (handle != null) {
                val resolved = component ?: launcher?.getActivityList(str, handle)?.firstOrNull()?.componentName
                if (resolved != null) {
                    start(context, resolved, handle) {
                        launcher?.startMainActivity(resolved, handle, null, null)
                    }
                    return
                }
            }
            val intent = packageManager.getLaunchIntentForPackage(str)
            if (intent != null) {
                // Context may be a bridge/activity wrapper; NEW_TASK keeps the launch
                // alive even when the Start Menu sheet is being dismissed.
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val explicit = intent.component
                if (explicit != null) {
                    start(context, explicit, Process.myUserHandle()) { context.startActivity(intent) }
                } else {
                    context.startActivity(intent)
                }
                return
            }
            // Package visibility can hide getLaunchIntentForPackage on API 30+ even
            // when the launcher activity was visible to queryIntentActivities.
            val fallback = launcher?.getActivityList(str, Process.myUserHandle())?.firstOrNull()
            if (fallback != null) {
                start(context, fallback.componentName, Process.myUserHandle()) {
                    launcher.startMainActivity(fallback.componentName, Process.myUserHandle(), null, null)
                }
                return
            }
            UINotification.a(
                context,
                context.getString(R.string.not_found_app),
                context.getString(R.string.st_menu_apps_title)
            )
        } catch (e: Exception) {
            Log.w(TAG, "cannot launch $str", e)
            UINotification.a(
                context,
                context.getString(R.string.not_found_app),
                context.getString(R.string.st_menu_apps_title),
            )
        }
    }
}
