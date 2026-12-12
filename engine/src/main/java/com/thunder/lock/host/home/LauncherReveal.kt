package com.thunder.lock.host.home

import com.thunder.lock.host.hook.HookEnv
import com.thunder.lock.host.hook.findField
import com.thunder.lock.host.hook.findMethod
import com.thunder.lock.host.hook.hookAfter

internal object LauncherReveal {

    private const val CONTROLLER = "com.android.systemui.keyguard.KeyguardUnlockAnimationController"
    private const val APPEAR_AMOUNT = "setSurfaceBehindAppearAmount"
    private const val APPLIER = "com.android.systemui.keyguard.ui.binder.KeyguardSurfaceBehindParamsApplier"
    private const val APPLY = "applyToSurfaceBehind"
    private const val ANIMATED_ALPHA = "animatedAlpha"

    private var installed = false

    fun install(onAmount: (Float) -> Unit) {
        if (installed) return
        installed = true
        HookEnv.findClass(CONTROLLER)?.declaredMethods?.filter { it.name == APPEAR_AMOUNT }?.forEach { method ->
            method.hookAfter { chain, _ -> (chain.args.firstOrNull { it is Float } as? Float)?.let(onAmount) }
        }
        val applier = HookEnv.findClass(APPLIER) ?: return
        val alpha = applier.findField(ANIMATED_ALPHA) ?: return
        applier.findMethod(APPLY) { it.parameterCount == 0 }?.hookAfter { chain, _ ->
            (chain.thisObject?.let { alpha.get(it) } as? Float)?.let(onAmount)
        }
    }
}
