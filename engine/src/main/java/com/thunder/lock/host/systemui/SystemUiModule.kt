package com.thunder.lock.host.systemui

import com.thunder.lock.engine.FaceFont
import com.thunder.lock.engine.FaceImages
import com.thunder.lock.host.adapter.ClockAdapters
import com.thunder.lock.host.clock.ClockController
import com.thunder.lock.host.clock.ClockHost
import com.thunder.lock.host.clock.RemoteFonts
import com.thunder.lock.host.clock.RemoteImages
import com.thunder.lock.host.clock.ScrimTracker
import com.thunder.lock.host.clock.WallpaperCapture
import com.thunder.lock.host.data.NotificationCounter
import com.thunder.lock.host.hook.HookEnv
import com.thunder.lock.host.prefs.ModulePrefs
import com.thunder.lock.host.report.HookReporter
import com.thunder.lock.host.signal.SignalSources

object SystemUiModule {

    const val PACKAGE = "com.android.systemui"

    private var started = false

    @Synchronized
    fun start() {
        if (started) return
        started = true
        step("framework") { HookReporter.framework("Thunder lock engine (static hooks)") }
        step("ModulePrefs.init") { ModulePrefs.init() }
        step("FaceImages.init") { FaceImages.init(RemoteImages::load) }
        step("FaceFont.setUserFonts") { FaceFont.setUserFonts(RemoteFonts::open) }
        step("WallpaperCapture") { WallpaperCapture.install() }
        step("ScrimTracker") { ScrimTracker.install() }
        step("SignalSources") { SignalSources.installSupported() }
        step("StockSmartspace") { StockSmartspace.install() }
        step("RomClockGuard") { RomClockGuard.install() }
        step("NotificationCounter") { NotificationCounter.install() }
        step("ClockController.init") { ClockController.init() }
        step("ClockAdapters") { ClockAdapters.installSupported(ClockHost()) }
        step("HookReporter.start") { HookReporter.start() }
    }

    /** One failing installer must not stop the others, and every step leaves a line in the engine log. */
    private fun step(name: String, block: () -> Unit) {
        try {
            block()
            com.thunder.lock.ThunderLog.d("step ok: $name")
        } catch (throwable: Throwable) {
            com.thunder.lock.ThunderLog.d("step FAILED: $name", throwable)
        }
    }
}
