package com.thunder.lock

import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Crash-proof file log for the first boot after the engine is installed. It can never throw, never blocks for long
 * and works in every process that calls the engine (system_server, SystemUI, any app that runs a framework hook).
 *
 * Where to read it (from recovery too):
 *   /data/system/thunder_lock/engine.log                         system_server
 *   /data/user/0/com.android.systemui/files/thunder_lock/engine.log   SystemUI
 *   /data/misc/thunder_lock/engine.log                           other processes that may write there
 * Each line starts with the process name, so one file can hold several processes.
 *
 * Kill switch (create an empty file with this name from recovery and the engine does nothing in that process):
 *   /data/system/thunder_lock/disable        or        /data/misc/thunder_lock/disable
 *   /data/user/0/com.android.systemui/files/thunder_lock/disable
 */
object ThunderLog {

    private const val TAG = "ThunderLock"
    private const val MAX_BYTES = 400_000L
    private const val MAX_PER_KEY = 3

    private val BASE_DIRS = listOf("/data/system/thunder_lock", "/data/misc/thunder_lock")
    private const val SYSTEMUI_DIR = "/data/user/0/com.android.systemui/files/thunder_lock"

    @Volatile
    private var file: File? = null

    @Volatile
    private var resolved = false

    private val counts = ConcurrentHashMap<String, Int>()
    private val clock = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    private val process: String by lazy {
        try {
            File("/proc/self/cmdline").readText().substringBefore('\u0000').ifBlank { "?" }
        } catch (_: Throwable) {
            "?"
        }
    }

    private val pid: Int by lazy { try { android.os.Process.myPid() } catch (_: Throwable) { -1 } }

    /** True when a disable file exists in any known folder (checked by [ThunderLock] once per process). */
    fun killSwitch(): Boolean {
        for (dir in BASE_DIRS + SYSTEMUI_DIR) {
            try {
                if (File(dir, "disable").exists()) return true
            } catch (_: Throwable) {
            }
        }
        return false
    }

    fun d(message: String, throwable: Throwable? = null) = write(message, throwable)

    /** Logs only the first few times for [key], so hot hooks cannot fill the log. */
    fun once(key: String, message: String) {
        val n = counts.merge(key, 1, Int::plus) ?: 1
        if (n <= MAX_PER_KEY) write(if (n == MAX_PER_KEY) "$message (last time logged)" else message, null)
    }

    private fun write(message: String, throwable: Throwable?) {
        try {
            if (throwable == null) Log.i(TAG, message) else Log.e(TAG, message, throwable)
        } catch (_: Throwable) {
        }
        try {
            val target = target() ?: return
            if (target.length() > MAX_BYTES) target.writeText("")
            val text = StringBuilder()
                .append(synchronized(clock) { clock.format(Date()) })
                .append(" [").append(pid).append('/').append(process).append("] ")
                .append(message).append('\n')
            if (throwable != null) {
                val trace = StringWriter()
                throwable.printStackTrace(PrintWriter(trace))
                text.append(trace).append('\n')
            }
            FileOutputStream(target, true).use { it.write(text.toString().toByteArray()) }
        } catch (_: Throwable) {
        }
    }

    private fun target(): File? {
        file?.let { return it }
        if (resolved && file == null) return null
        synchronized(this) {
            file?.let { return it }
            val dirs = ArrayList<String>()
            dirs += BASE_DIRS
            dirs += SYSTEMUI_DIR
            try {
                com.thunder.lock.host.hook.HostApplication.get()?.filesDir?.let { dirs += File(it, "thunder_lock").path }
            } catch (_: Throwable) {
            }
            for (dir in dirs) {
                try {
                    val folder = File(dir)
                    folder.mkdirs()
                    val candidate = File(folder, "engine.log")
                    FileOutputStream(candidate, true).close()
                    file = candidate
                    resolved = true
                    return candidate
                } catch (_: Throwable) {
                }
            }
            // Not writable here (yet): try again later, a different folder may open up once the app exists.
            return null
        }
    }
}
