package com.thunder.lock.host.clock

import android.content.Context
import android.view.View

/**
 * Smartspacer card slot. The original builds it from layouts/dimens that live in the Smartspacer SDK resources of the
 * app; a SystemUI dex cannot inflate those, so the slot stays empty in this build (the layer simply shows nothing).
 */
internal object LockSmartspace {

    @Suppress("UNUSED_PARAMETER")
    fun createView(context: Context, module: Context): View? = null
}
