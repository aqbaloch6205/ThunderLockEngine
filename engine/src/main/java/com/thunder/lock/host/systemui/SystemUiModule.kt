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
        HookReporter.framework("Thunder lock engine (static hooks)")
        ModulePrefs.init()
        FaceImages.init(RemoteImages::load)
        FaceFont.setUserFonts(RemoteFonts::open)
        WallpaperCapture.install()
        ScrimTracker.install()
        SignalSources.installSupported()
        StockSmartspace.install()
        RomClockGuard.install()
        NotificationCounter.install()
        ClockController.init()
        ClockAdapters.installSupported(ClockHost())
        HookReporter.start()
    }
}
