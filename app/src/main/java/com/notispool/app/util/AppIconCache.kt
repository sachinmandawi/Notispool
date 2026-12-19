package com.notispool.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppIconCache {
    private const val ICON_PX = 96
    private val cache = LruCache<String, ImageBitmap>(80)
    private val missing = mutableSetOf<String>()

    fun getCached(packageName: String): ImageBitmap? = synchronized(cache) {
        cache.get(packageName)
    }

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        getCached(packageName)?.let { return it }
        synchronized(missing) {
            if (packageName in missing) return null
        }

        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                val drawable = context.applicationContext.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable, ICON_PX).asImageBitmap()
            }.getOrNull()

            if (loaded != null) {
                synchronized(cache) { cache.put(packageName, loaded) }
            } else {
                synchronized(missing) { missing.add(packageName) }
            }
            loaded
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
