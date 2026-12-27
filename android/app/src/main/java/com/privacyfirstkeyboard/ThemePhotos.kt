package com.privacyfirstkeyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.File
import kotlin.math.max
import kotlin.math.min

/** The background photo of the user's own theme, kept as a private copy inside the app. */
internal object ThemePhotos {
  private const val PREFIX = "theme_photo_"

  /** Saves a smaller copy. Making a new file also drops the location and other photo details. */
  fun save(context: Context, uri: Uri): Pair<File, Float> {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val scale = scaleFor(info.size.width, info.size.height)
        decoder.setTargetSize(
          max(1, (info.size.width * scale).toInt()),
          max(1, (info.size.height * scale).toInt()),
        )
      }
    } else {
      decodeOld(context, uri)
    }
    val file = File(context.filesDir, "$PREFIX${System.currentTimeMillis()}.jpg")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
    return file to bitmap.width.toFloat() / bitmap.height
  }

  fun load(context: Context, name: String): Bitmap? = try {
    BitmapFactory.decodeFile(File(context.filesDir, name).path)
  } catch (_: OutOfMemoryError) {
    null
  }

  fun deleteAllExcept(context: Context, name: String?) {
    context.filesDir.listFiles { file -> file.name.startsWith(PREFIX) && file.name != name }
      ?.forEach { it.delete() }
  }

  private fun scaleFor(width: Int, height: Int): Float =
    min(1f, min(1080f / min(width, height), 2400f / max(width, height)))

  private fun decodeOld(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, size) }
    val options = BitmapFactory.Options().apply {
      inSampleSize = max(1, (1 / scaleFor(size.outWidth, size.outHeight)).toInt())
    }
    val bitmap = resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
    requireNotNull(bitmap)
    val turn = resolver.openInputStream(uri)?.use {
      when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
    } ?: 0f
    if (turn == 0f) return bitmap
    return Bitmap.createBitmap(
      bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(turn) }, true,
    )
  }
}

/** Fills the keyboard with the photo. The position says which part stays when it is cropped. */
internal class PhotoBackground(
  private val bitmap: Bitmap,
  private val position: Float,
  private val shade: Int,
) : Drawable() {
  private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
  private val matrix = Matrix()

  override fun draw(canvas: Canvas) {
    val width = bounds.width().toFloat()
    val height = bounds.height().toFloat()
    val scale = max(width / bitmap.width, height / bitmap.height)
    matrix.setScale(scale, scale)
    matrix.postTranslate(
      bounds.left - (bitmap.width * scale - width) * position,
      bounds.top - (bitmap.height * scale - height) * position,
    )
    canvas.save()
    canvas.clipRect(bounds)
    canvas.drawBitmap(bitmap, matrix, paint)
    canvas.drawColor(shade)
    canvas.restore()
  }

  override fun setAlpha(alpha: Int) {
    paint.alpha = alpha
  }

  override fun setColorFilter(filter: ColorFilter?) {
    paint.colorFilter = filter
  }

  @Deprecated("Deprecated in Java")
  override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
