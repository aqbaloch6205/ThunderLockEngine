package com.thunder.lock.host.adapter

import com.thunder.lock.host.clock.ClockHost

interface ClockAdapter {
    val name: String
    fun isSupported(): Boolean
    fun install(host: ClockHost)
    fun probes(): Map<String, Boolean> = emptyMap()
}
