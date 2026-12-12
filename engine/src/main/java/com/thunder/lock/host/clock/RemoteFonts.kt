package com.thunder.lock.host.clock

import android.os.ParcelFileDescriptor
import com.thunder.lock.data.source.FontContract
import com.thunder.lock.host.prefs.ModuleFiles

internal object RemoteFonts {
    fun open(id: String): ParcelFileDescriptor? = ModuleFiles.open(FontContract.fileName(id), preferApp = false)
}
