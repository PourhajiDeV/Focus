package com.focus.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memory-bounded icon cache for loading real installed app icons smoothly off the main thread.
 */
object AppIconCache {

    private val cache = object : LruCache<String, ImageBitmap>(120) {}

    fun getCached(packageName: String): ImageBitmap? = synchronized(cache) {
        cache.get(packageName)
    }

    suspend fun loadIcon(context: Context, packageName: String, sizePx: Int = 96): ImageBitmap? {
        getCached(packageName)?.let { return it }

        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable, sizePx).asImageBitmap()
            }.getOrNull()

            if (loaded != null) {
                synchronized(cache) {
                    cache.put(packageName, loaded)
                }
            }
            loaded
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= targetSize * 2 && bmp.height <= targetSize * 2) {
                return bmp
            }
            return Bitmap.createScaledBitmap(bmp, targetSize, targetSize, true)
        }

        val width = if (drawable.intrinsicWidth > 0) targetSize else targetSize
        val height = if (drawable.intrinsicHeight > 0) targetSize else targetSize
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}

@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    var icon by remember(packageName) { mutableStateOf(AppIconCache.getCached(packageName)) }

    LaunchedEffect(packageName) {
        if (icon == null && packageName.isNotBlank()) {
            icon = AppIconCache.loadIcon(context.applicationContext, packageName)
        }
    }

    return icon
}
