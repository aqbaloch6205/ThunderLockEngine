package com.thunder.lock.host.hook

import java.lang.reflect.Executable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Replaces the Xposed hook layer. Nothing is hooked at runtime: the ROM's smali calls the static entry points in
 * [com.thunder.lock.ThunderLock], which fire the handlers registered here under the same key
 * (`<declaring class>#<method>`). The engine code that used `hookAfter { chain, result -> ... }` is unchanged.
 */
object HookBus {

    /** Returned by [Chain.proceed]: the handler did not take over, the original method runs. */
    val PROCEED = Any()

    class Chain(val thisObject: Any?, val args: List<Any?>, val result: Any? = null) {
        @Volatile
        var replacedArgs: Array<Any?>? = null
            private set

        fun proceed(): Any? = PROCEED

        fun proceed(newArgs: Array<Any?>): Any? {
            replacedArgs = newArgs
            return PROCEED
        }
    }

    private val after = ConcurrentHashMap<String, CopyOnWriteArrayList<(Chain, Any?) -> Unit>>()
    private val around = ConcurrentHashMap<String, CopyOnWriteArrayList<(Chain) -> Any?>>()
    private val seen = ConcurrentHashMap.newKeySet<String>()

    fun keyOf(executable: Executable): String =
        executable.declaringClass.name + "#" + if (executable is java.lang.reflect.Constructor<*>) "<init>" else executable.name

    fun registerAfter(key: String, block: (Chain, Any?) -> Unit) {
        after.getOrPut(key) { CopyOnWriteArrayList() } += block
    }

    fun registerAround(key: String, block: (Chain) -> Any?) {
        around.getOrPut(key) { CopyOnWriteArrayList() } += block
    }

    fun isHooked(key: String): Boolean = after.containsKey(key) || around.containsKey(key)

    /** Keys the smali side has actually called at least once (for the status report). */
    fun fired(): Set<String> = seen

    fun fireAfter(key: String, thisObject: Any?, args: List<Any?>, result: Any?) {
        seen += key
        val handlers = after[key] ?: return
        val chain = Chain(thisObject, args, result)
        for (handler in handlers) {
            try {
                handler(chain, result)
            } catch (throwable: Throwable) {
                HookEnv.log("Hook failed: $key", throwable)
            }
        }
    }

    /** true = a handler took over (skip the original method). */
    fun fireAround(key: String, thisObject: Any?, args: List<Any?>): Boolean {
        seen += key
        val handlers = around[key] ?: return false
        for (handler in handlers) {
            val chain = Chain(thisObject, args)
            try {
                if (handler(chain) !== PROCEED) return true
            } catch (throwable: Throwable) {
                HookEnv.log("Hook failed: $key", throwable)
            }
        }
        return false
    }

    /** For "before, may change the int argument" hooks (View.setVisibility). Returns the value to use. */
    fun fireInt(key: String, thisObject: Any?, value: Int): Int {
        val handlers = around[key] ?: return value
        val chain = Chain(thisObject, listOf(value))
        for (handler in handlers) {
            try {
                handler(chain)
            } catch (throwable: Throwable) {
                HookEnv.log("Hook failed: $key", throwable)
            }
        }
        return (chain.replacedArgs?.firstOrNull() as? Int) ?: value
    }
}
