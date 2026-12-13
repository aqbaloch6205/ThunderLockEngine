package com.thunder.lock

import com.thunder.lock.host.hook.HookBus
import com.thunder.lock.host.hook.HookEnv
import com.thunder.lock.host.hook.HostApplication
import com.thunder.lock.host.systemui.SystemUiModule

/**
 * Public API that the SystemUI smali calls. Names and signatures must stay.
 *
 * `key` is always `<declaring class>#<method>` (`<init>` for constructors), exactly as listed in README.md.
 * The first call starts the engine (installs all adapters/signals); every call is safe to make without the engine
 * dex present only if wrapped in the catch-all the README shows.
 */
object ThunderLock {

    @Volatile
    private var started = false

    @Volatile
    private var firstInt = false

    init {
        ThunderLog.d("ThunderLock loaded")
    }

    @Volatile
    private var rejected = false

    @JvmStatic
    fun after(key: String, self: Any?) = fire(key, self, emptyList(), null)

    @JvmStatic
    fun after(key: String, self: Any?, a: Any?) = fire(key, self, listOf(a), null)

    @JvmStatic
    fun after(key: String, self: Any?, a: Any?, b: Any?) = fire(key, self, listOf(a, b), null)

    @JvmStatic
    fun after(key: String, self: Any?, a: Any?, b: Any?, c: Any?) = fire(key, self, listOf(a, b, c), null)

    /** For hooks on methods that return a view/object: call right before `return-object`. */
    @JvmStatic
    fun afterResult(key: String, self: Any?, result: Any?) = fire(key, self, emptyList(), result)

    /** true = engine took over, the smali must `return-void` without running the original body. */
    @JvmStatic
    fun around(key: String, self: Any?, args: Array<Any?>): Boolean {
        ThunderLog.once("hit:$key", "around $key")
        if (!ensureStarted(self)) return false
        return HookBus.fireAround(key, self, args.toList())
    }

    /**
     * Lets the engine change an int argument (View.setVisibility). Hot path in every process: never starts the engine,
     * a single volatile read when it is not running.
     */
    @JvmStatic
    fun aroundInt(key: String, self: Any?, value: Int): Int {
        if (!firstInt) {
            firstInt = true
            ThunderLog.d("first aroundInt $key (started=$started)")
        }
        if (!started) return value
        return HookBus.fireInt(key, self, value)
    }

    private fun fire(key: String, self: Any?, args: List<Any?>, result: Any?) {
        ThunderLog.once("hit:$key", "hook $key (started=$started)")
        if (!ensureStarted(self)) return
        HookBus.fireAfter(key, self, args, result)
    }

    private fun ensureStarted(sample: Any?): Boolean {
        if (started) return true
        if (rejected) return false
        return startLocked(sample)
    }

    @Synchronized
    private fun startLocked(sample: Any?): Boolean {
        if (started) return true
        if (rejected) return false
        val application = HostApplication.get() ?: return false // process not ready yet, try again on the next call
        val name = application.packageName
        if (name != SystemUiModule.PACKAGE) {
            rejected = true // framework hooks also run inside every other app: do nothing there
            ThunderLog.d("engine not started here (package $name)")
            return false
        }
        if (ThunderLog.killSwitch()) {
            rejected = true
            ThunderLog.d("kill switch file found: engine disabled in this process")
            return false
        }
        HookEnv.capture(sample)
        ThunderLog.d("starting engine in $name")
        val began = System.currentTimeMillis()
        return try {
            SystemUiModule.start()
            started = true
            ThunderLog.d("engine started in ${System.currentTimeMillis() - began} ms")
            true
        } catch (throwable: Throwable) {
            ThunderLog.d("engine start FAILED", throwable)
            HookEnv.log("Engine start failed", throwable)
            false
        }
    }
}
