package com.bellatrixos.adb

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import rikka.shizuku.Shizuku
import com.bellatrixos.MiDeskTopBar
import com.bellatrixos.MiDeskRecents
import java.util.concurrent.atomic.AtomicBoolean

/** How much shell privilege Shizuku/Sui has given this app. */
enum class ShellStatus {
    CHECKING,
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    READY_ROOT,
    READY_ADB,
}

/**
 * The app-side half of shell access. It lives in the existing [com.bellatrixos.Runtime];
 * Shizuku/Sui only supplies a binder, and the actual work runs in [AdbShellService].
 */
class AdbBridge {
    var status by mutableStateOf(ShellStatus.CHECKING)
        private set

    val ready: Boolean
        get() = status == ShellStatus.READY_ROOT || status == ShellStatus.READY_ADB

    private val onBinderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val onBinderDead = Shizuku.OnBinderDeadListener { status = ShellStatus.UNAVAILABLE }
    private val onPermissionResult =
        Shizuku.OnRequestPermissionResultListener { _, result ->
            refresh()
            // The launch that asked for the permission continues as the shell when it was
            // granted, and in-process when it was denied — never a second dialog.
            val launch = waiting
            waiting = null
            if (result == PackageManager.PERMISSION_GRANTED) {
                if (launch != null) startApp(launch.context, launch.component, launch.user, launch.fallback)
            } else {
                status = ShellStatus.PERMISSION_REQUIRED
                launch?.fallback?.invoke()
            }
        }

    /** A launch parked behind the one-time Shizuku permission dialog. */
    private class Waiting(
        val context: Context,
        val component: ComponentName,
        val user: android.os.UserHandle,
        val fallback: () -> Unit,
    )

    @Volatile private var waiting: Waiting? = null

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(onBinderReceived)
            Shizuku.addBinderDeadListener(onBinderDead)
            Shizuku.addRequestPermissionResultListener(onPermissionResult)
        }.onFailure { Log.w(TAG, "could not register shell listeners", it) }
        refresh()
    }

    /** Re-reads the binder and permission; safe to call from the update page. */
    fun refresh() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            status = ShellStatus.UNAVAILABLE
            return
        }
        val granted =
            runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }
                .getOrDefault(false)
        if (!granted) {
            status = ShellStatus.PERMISSION_REQUIRED
            return
        }
        val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
        status = if (uid == 0) ShellStatus.READY_ROOT else ShellStatus.READY_ADB
    }

    /** Shows Shizuku's own permission dialog; the result arrives through [onPermissionResult]. */
    fun requestPermission() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            status = ShellStatus.UNAVAILABLE
            return
        }
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
            .onFailure { Log.w(TAG, "could not request shell permission", it) }
    }

    /** With no Shizuku binder yet, send the user to a manager that can start one. */
    fun openManager(context: Context) {
        for (packageName in MANAGERS) {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: continue
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
    }

    /** Calls the privileged service off the main thread, then returns 0 on success. */
    fun installApk(
        context: Context,
        apkPath: String,
        onResult: (Int) -> Unit,
    ) {
        if (!ready) {
            onResult(-1)
            return
        }
        val args =
            Shizuku.UserServiceArgs(ComponentName(context.packageName, AdbShellService::class.java.name))
                .daemon(false)
                .processNameSuffix("adb")
                .version(1)
        val done = AtomicBoolean(false)
        val main = Handler(Looper.getMainLooper())
        lateinit var connection: ServiceConnection

        fun finish(code: Int, unbind: Boolean) {
            if (!done.compareAndSet(false, true)) return
            main.post {
                onResult(code)
                if (unbind) runCatching { Shizuku.unbindUserService(args, connection, true) }
            }
        }

        connection =
            object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    if (binder == null) {
                        finish(-1, true)
                        return
                    }
                    Thread {
                        val code =
                            runCatching { IAdbShellService.Stub.asInterface(binder).installApk(apkPath) }
                                .getOrDefault(-1)
                        finish(code, true)
                    }.start()
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    finish(-1, false)
                }
            }
        try {
            Shizuku.bindUserService(args, connection)
        } catch (t: Throwable) {
            Log.w(TAG, "could not start the shell service", t)
            finish(-1, false)
        }
    }

    /**
     * Starts [component] in a freeform window as the shell: MIUI ignores an app's own freeform
     * request but honours one issued as the shell, and a shell start carries no confirmation.
     * The result is the `am` exit code, delivered on the main thread.
     */
    fun startFreeform(
        context: Context,
        component: ComponentName,
        onResult: (Int) -> Unit,
    ) {
        if (!ready) {
            onResult(-1)
            return
        }
        val args =
            Shizuku.UserServiceArgs(ComponentName(context.packageName, AdbShellService::class.java.name))
                .daemon(false)
                .processNameSuffix("adb")
                .version(1)
        val done = AtomicBoolean(false)
        val main = Handler(Looper.getMainLooper())
        lateinit var connection: ServiceConnection

        fun finish(code: Int, unbind: Boolean) {
            if (!done.compareAndSet(false, true)) return
            main.post {
                onResult(code)
                if (unbind) runCatching { Shizuku.unbindUserService(args, connection, true) }
            }
        }

        connection =
            object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    if (binder == null) {
                        finish(-1, true)
                        return
                    }
                    Thread {
                        val code =
                            runCatching {
                                IAdbShellService.Stub.asInterface(binder)
                                    .startFreeform(component.flattenToString())
                            }.getOrDefault(-1)
                        finish(code, true)
                    }.start()
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    finish(-1, false)
                }
            }
        try {
            Shizuku.bindUserService(args, connection)
        } catch (t: Throwable) {
            Log.w(TAG, "could not start the shell service", t)
            finish(-1, false)
        }
    }

    /**
     * Starts [component] for [user] as the shell in a freeform window when Shizuku is ready —
     * MIUI honours a shell's freeform request where it ignores an app's own, and a shell start
     * carries no "allow this app to open another" prompt. Otherwise runs [fallback] in-process,
     * asking for the Shizuku permission once when it is not granted yet.
     */
    fun startApp(
        context: Context,
        component: ComponentName,
        user: android.os.UserHandle,
        fallback: () -> Unit,
    ) {
        MiDeskTopBar.recordRecent(component)
        MiDeskRecents.record(context, component.packageName)
        if (user != android.os.Process.myUserHandle()) {
            fallback()
            return
        }
        if (ready) {
            startFreeform(context, component) { code -> if (code != 0) fallback() }
            return
        }
        if (status == ShellStatus.PERMISSION_REQUIRED && runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            // Park this launch behind the one-time dialog: the dialog must not race the app
            // it is about, or it opens underneath and dies unseen.
            waiting = Waiting(context, component, user, fallback)
            requestPermission()
            return
        }
        fallback()
    }

    /**
     * Runs one shell command (menu-bar sleep/shutdown, control-centre toggles, screenshots)
     * and hands its combined output to [onResult] on the main thread; empty when unavailable.
     */
    fun runShell(
        context: Context,
        cmd: String,
        onResult: (String) -> Unit,
    ) {
        if (!ready) {
            onResult("")
            return
        }
        val args =
            Shizuku.UserServiceArgs(ComponentName(context.packageName, AdbShellService::class.java.name))
                .daemon(false)
                .processNameSuffix("adb")
                .version(1)
        val done = AtomicBoolean(false)
        val main = Handler(Looper.getMainLooper())
        lateinit var connection: ServiceConnection

        fun finish(output: String, unbind: Boolean) {
            if (!done.compareAndSet(false, true)) return
            main.post {
                onResult(output)
                if (unbind) runCatching { Shizuku.unbindUserService(args, connection, true) }
            }
        }

        connection =
            object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    if (binder == null) {
                        finish("", true)
                        return
                    }
                    Thread {
                        val output =
                            runCatching { IAdbShellService.Stub.asInterface(binder).run(cmd) }
                                .getOrDefault("")
                        finish(output, true)
                    }.start()
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    finish("", false)
                }
            }
        try {
            Shizuku.bindUserService(args, connection)
        } catch (t: Throwable) {
            Log.w(TAG, "could not start the shell service", t)
            finish("", false)
        }
    }

    private companion object {
        const val TAG = "AdbBridge"
        const val REQUEST_CODE = 41773
        val MANAGERS =
            listOf(
                "moe.shizuku.privileged.api",
                "moe.shizuku.manager",
                "com.rikka.sui",
            )
    }
}
