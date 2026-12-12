package com.thunder.lock.host.clock

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.thunder.lock.data.source.ImageContract
import com.thunder.lock.host.prefs.ModuleFiles

internal object RemoteImages {
    fun load(id: String): Bitmap? =
        ModuleFiles.open(ImageContract.fileName(id), preferApp = false)?.use { BitmapFactory.decodeFileDescriptor(it.fileDescriptor) }
}
