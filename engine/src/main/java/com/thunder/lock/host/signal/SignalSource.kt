package com.thunder.lock.host.signal

interface SignalSource {
    val name: String
    val type: SignalType
    fun isSupported(): Boolean
    fun install()
}
