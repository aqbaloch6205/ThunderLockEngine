package com.thunder.lock.host.hook

import android.util.Log
import com.thunder.lock.host.report.HookReporter
import java.util.concurrent.ConcurrentHashMap

object HookEnv {

    private const val TAG = "ThunderLock"

    @Volatile
    private var captured: ClassLoader? = null

    /** SystemUI's class loader. The engine dex lives in framework.jar, which cannot see SystemUI's classes by name. */
    val classLoader: ClassLoader
        get() = captured ?: HostApplication.get()?.classLoader ?: Thread.currentThread().contextClassLoader
        ?: ClassLoader.getSystemClassLoader()

    private val classes = ConcurrentHashMap<String, Any>()
    private val missing = Any()

    /** Called by the entry points with `this` of the hooked SystemUI class: its loader is the one we need. */
    fun capture(sample: Any?) {
        if (captured != null || sample == null) return
        val loader = sample.javaClass.classLoader ?: return
        if (loader === Any::class.java.classLoader) return
        captured = loader
        classes.entries.removeIf { it.value === missing }
    }

    fun findClass(name: String): Class<*>? {
        val cached = classes.getOrPut(name) {
            try {
                Class.forName(name, false, classLoader)
            } catch (_: Throwable) {
                missing
            }
        }
        return cached as? Class<*>
    }

    fun log(message: String, throwable: Throwable? = null) {
        if (throwable == null) Log.i(TAG, message) else Log.e(TAG, message, throwable)
        HookReporter.log(message, throwable)
    }
}
