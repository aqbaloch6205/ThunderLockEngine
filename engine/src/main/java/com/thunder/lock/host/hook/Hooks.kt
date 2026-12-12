package com.thunder.lock.host.hook

import com.thunder.lock.host.hook.HookBus.Chain
import java.lang.reflect.Executable
import java.lang.reflect.Method

fun Class<*>.findMethod(name: String, predicate: (Method) -> Boolean = { true }): Method? {
    var current: Class<*>? = this
    while (current != null) {
        current.declaredMethods
            .firstOrNull { it.name == name && predicate(it) }
            ?.let { method ->
                method.isAccessible = true
                return method
            }
        current = current.superclass
    }
    return null
}

/** Registers [block] to run when the ROM's smali calls the matching [com.thunder.lock.ThunderLock] entry point. */
fun Executable.intercept(hooker: (Chain) -> Any?): Any? {
    HookBus.registerAround(HookBus.keyOf(this), hooker)
    return this
}

fun Executable.hookAfter(block: (Chain, Any?) -> Unit): Any? {
    HookBus.registerAfter(HookBus.keyOf(this), block)
    return this
}
