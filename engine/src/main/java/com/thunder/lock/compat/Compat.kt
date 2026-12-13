@file:Suppress("NOTHING_TO_INLINE", "unused")

package com.thunder.lock.compat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.view.View
import android.view.ViewGroup

/*
 * Small stand-ins for the androidx.core helpers the engine used.
 * The dex goes into framework.jar, so it must not bundle androidx (a second copy would shadow
 * SystemUI's own: NoSuchMethodError checkCompatWrapper -> crash loop). Same names as androidx so
 * call sites only needed their import changed.
 */

object ContextCompat {
    const val RECEIVER_EXPORTED = Context.RECEIVER_EXPORTED
    const val RECEIVER_NOT_EXPORTED = Context.RECEIVER_NOT_EXPORTED

    fun registerReceiver(context: Context, receiver: BroadcastReceiver?, filter: IntentFilter, flags: Int): Intent? =
        context.registerReceiver(receiver, filter, flags)

    fun registerReceiver(
        context: Context,
        receiver: BroadcastReceiver?,
        filter: IntentFilter,
        broadcastPermission: String?,
        scheduler: Handler?,
        flags: Int,
    ): Intent? = context.registerReceiver(receiver, filter, broadcastPermission, scheduler, flags)
}

object IntentCompat {
    fun <T> getParcelableExtra(intent: Intent, name: String, clazz: Class<T>): T? =
        intent.getParcelableExtra(name, clazz)
}

object ColorUtils {
    fun setAlphaComponent(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    fun blendARGB(color1: Int, color2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val a = Color.alpha(color1) * inv + Color.alpha(color2) * r
        val red = Color.red(color1) * inv + Color.red(color2) * r
        val g = Color.green(color1) * inv + Color.green(color2) * r
        val b = Color.blue(color1) * inv + Color.blue(color2) * r
        return Color.argb(a.toInt(), red.toInt(), g.toInt(), b.toInt())
    }
}

/** Source-only marker, never reaches the dex. */
@Retention(AnnotationRetention.SOURCE)
annotation class RequiresApi(val value: Int = 1, val api: Int = 0)

fun String.toUri(): Uri = Uri.parse(this)

fun String.toColorInt(): Int = Color.parseColor(this)

fun Bitmap.scale(width: Int, height: Int, filter: Boolean = true): Bitmap =
    Bitmap.createScaledBitmap(this, width, height, filter)

fun createBitmap(
    width: Int,
    height: Int,
    config: Bitmap.Config = Bitmap.Config.ARGB_8888,
): Bitmap = Bitmap.createBitmap(width, height, config)

operator fun Bitmap.get(x: Int, y: Int): Int = getPixel(x, y)

fun Drawable.toBitmap(
    width: Int = intrinsicWidth,
    height: Int = intrinsicHeight,
    config: Bitmap.Config? = null,
): Bitmap {
    val w = width.coerceAtLeast(1)
    val h = height.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, config ?: Bitmap.Config.ARGB_8888)
    val oldBounds = Rect(bounds)
    setBounds(0, 0, w, h)
    draw(Canvas(bitmap))
    bounds = oldBounds
    return bitmap
}

inline fun SharedPreferences.edit(commit: Boolean = false, action: SharedPreferences.Editor.() -> Unit) {
    val editor = edit()
    action(editor)
    if (commit) editor.commit() else editor.apply()
}

var View.isVisible: Boolean
    get() = visibility == View.VISIBLE
    set(value) {
        visibility = if (value) View.VISIBLE else View.GONE
    }

var View.isInvisible: Boolean
    get() = visibility == View.INVISIBLE
    set(value) {
        visibility = if (value) View.INVISIBLE else View.VISIBLE
    }

var View.isGone: Boolean
    get() = visibility == View.GONE
    set(value) {
        visibility = if (value) View.GONE else View.VISIBLE
    }

fun ViewGroup.isEmpty(): Boolean = childCount == 0

fun ViewGroup.isNotEmpty(): Boolean = childCount != 0

inline fun Canvas.withTranslation(x: Float = 0f, y: Float = 0f, block: Canvas.() -> Unit) {
    val checkpoint = save()
    translate(x, y)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withScale(x: Float = 1f, y: Float = 1f, block: Canvas.() -> Unit) {
    val checkpoint = save()
    scale(x, y)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withScale(x: Float = 1f, y: Float = 1f, pivotX: Float = 0f, pivotY: Float = 0f, block: Canvas.() -> Unit) {
    val checkpoint = save()
    scale(x, y, pivotX, pivotY)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withRotation(degrees: Float = 0f, pivotX: Float = 0f, pivotY: Float = 0f, block: Canvas.() -> Unit) {
    val checkpoint = save()
    rotate(degrees, pivotX, pivotY)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withClip(left: Int, top: Int, right: Int, bottom: Int, block: Canvas.() -> Unit) {
    val checkpoint = save()
    clipRect(left, top, right, bottom)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withClip(left: Float, top: Float, right: Float, bottom: Float, block: Canvas.() -> Unit) {
    val checkpoint = save()
    clipRect(left, top, right, bottom)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withClip(clipRect: Rect, block: Canvas.() -> Unit) {
    val checkpoint = save()
    clipRect(clipRect)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withClip(clipRect: RectF, block: Canvas.() -> Unit) {
    val checkpoint = save()
    clipRect(clipRect)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

inline fun Canvas.withClip(clipPath: Path, block: Canvas.() -> Unit) {
    val checkpoint = save()
    clipPath(clipPath)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}
