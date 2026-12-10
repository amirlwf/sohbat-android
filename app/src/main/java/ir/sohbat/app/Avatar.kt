package ir.sohbat.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.util.LruCache
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Pure crop geometry for the square profile frame. Offsets are the image
 *  top-left relative to the frame top-left, in frame pixels, so both are
 *  always <= 0 and the frame is never left empty. */
object AvatarCropMath {
    const val MAX_ZOOM = 4f

    data class CropRect(val left: Float, val top: Float, val side: Float)
    data class Transform(val zoom: Float, val offsetX: Float, val offsetY: Float)

    fun coverScale(frame: Float, imageWidth: Int, imageHeight: Int): Float {
        if (frame <= 0f || imageWidth <= 0 || imageHeight <= 0) return 1f
        return max(frame / imageWidth, frame / imageHeight)
    }

    fun clampZoom(zoom: Float): Float =
        if (zoom.isNaN() || zoom.isInfinite()) 1f else zoom.coerceIn(1f, MAX_ZOOM)

    fun clampOffset(
        frame: Float, imageWidth: Int, imageHeight: Int,
        zoom: Float, offsetX: Float, offsetY: Float,
    ): Transform {
        val z = clampZoom(zoom)
        val scale = coverScale(frame, imageWidth, imageHeight) * z
        val minX = min(0f, frame - imageWidth * scale)
        val minY = min(0f, frame - imageHeight * scale)
        return Transform(
            z,
            if (offsetX.isNaN()) minX / 2 else offsetX.coerceIn(minX, 0f),
            if (offsetY.isNaN()) minY / 2 else offsetY.coerceIn(minY, 0f),
        )
    }

    fun centered(frame: Float, imageWidth: Int, imageHeight: Int, zoom: Float = 1f): Transform {
        val z = clampZoom(zoom)
        val scale = coverScale(frame, imageWidth, imageHeight) * z
        return clampOffset(
            frame, imageWidth, imageHeight, z,
            (frame - imageWidth * scale) / 2f,
            (frame - imageHeight * scale) / 2f,
        )
    }

    /** Pan and pinch around a focal point, then clamp so no empty edge shows. */
    fun transform(
        frame: Float, imageWidth: Int, imageHeight: Int,
        current: Transform, panX: Float, panY: Float,
        zoomFactor: Float, focalX: Float, focalY: Float,
    ): Transform {
        val newZoom = clampZoom(current.zoom * if (zoomFactor.isNaN() || zoomFactor <= 0f) 1f else zoomFactor)
        val ratio = newZoom / current.zoom
        return clampOffset(
            frame, imageWidth, imageHeight, newZoom,
            focalX - (focalX - current.offsetX) * ratio + panX,
            focalY - (focalY - current.offsetY) * ratio + panY,
        )
    }

    fun cropRect(
        frame: Float, imageWidth: Int, imageHeight: Int, transform: Transform,
    ): CropRect {
        val t = clampOffset(frame, imageWidth, imageHeight, transform.zoom, transform.offsetX, transform.offsetY)
        val scale = coverScale(frame, imageWidth, imageHeight) * t.zoom
        val side = min(frame / scale, min(imageWidth, imageHeight).toFloat())
        val left = (-t.offsetX / scale).coerceIn(0f, max(0f, imageWidth - side))
        val top = (-t.offsetY / scale).coerceIn(0f, max(0f, imageHeight - side))
        return CropRect(left, top, side)
    }
}

/**
 * Profile photo pipeline. The picked image is decoded sampled to at most
 * about 2048 px on the long side for editing, EXIF orientation is applied,
 * the user-chosen square is cropped, resized to at most 512x512 and
 * JPEG-compressed on the phone until under about 150 KB. The raw gallery
 * photo is never uploaded.
 */
object AvatarCompressor {
    const val MAX_SIZE = 512
    const val MAX_BYTES = 150 * 1024
    const val MAX_EDIT_SIZE = 2048

    suspend fun decodeForEditing(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalArgumentException("عکس خوانده نشد.")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("این عکس پشتیبانی نمی‌شود.")
        }
        var sample = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / (sample * 2) > MAX_EDIT_SIZE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IllegalArgumentException("عکس خوانده نشد.")

        // Full EXIF orientation, including flips, so no photo edits sideways.
        runCatching {
            val orientation = resolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }
            if (!matrix.isIdentity) {
                val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (oriented !== bitmap) bitmap.recycle()
                bitmap = oriented
            }
        }

        val longSide = max(bitmap.width, bitmap.height)
        if (longSide > MAX_EDIT_SIZE) {
            val ratio = MAX_EDIT_SIZE.toFloat() / longSide
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                max(1, (bitmap.width * ratio).roundToInt()),
                max(1, (bitmap.height * ratio).roundToInt()),
                true,
            )
            if (scaled !== bitmap) bitmap.recycle()
            bitmap = scaled
        }
        bitmap
    }

    /** Crop the user-chosen square and compress. Does not recycle [source];
     *  the editor owns it. */
    suspend fun compressCropped(source: Bitmap, rect: AvatarCropMath.CropRect): ByteArray =
        withContext(Dispatchers.IO) {
            val side = rect.side.roundToInt().coerceIn(1, min(source.width, source.height))
            val left = rect.left.roundToInt().coerceIn(0, source.width - side)
            val top = rect.top.roundToInt().coerceIn(0, source.height - side)
            var size = min(side, MAX_SIZE)
            var bytes: ByteArray
            while (true) {
                val outBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(outBitmap)
                // Transparent PNG/WebP gets a clean light ground in JPEG.
                canvas.drawColor(AndroidColor.WHITE)
                canvas.drawBitmap(
                    source,
                    Rect(left, top, left + side, top + side),
                    RectF(0f, 0f, size.toFloat(), size.toFloat()),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                )
                var quality = 82
                do {
                    bytes = ByteArrayOutputStream().use { out ->
                        outBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                        out.toByteArray()
                    }
                    quality -= 12
                } while (bytes.size > MAX_BYTES && quality >= 34)
                outBitmap.recycle()
                if (bytes.size <= MAX_BYTES || size <= 192) break
                size = (size * 0.85f).roundToInt().coerceAtLeast(192)
            }
            SohBatLog.log("avatar_compressed", "bytes=${bytes.size}")
            bytes
        }

    suspend fun compress(context: Context, uri: Uri): ByteArray {
        val bitmap = decodeForEditing(context, uri)
        try {
            val side = min(bitmap.width, bitmap.height).toFloat()
            return compressCropped(
                bitmap,
                AvatarCropMath.CropRect((bitmap.width - side) / 2f, (bitmap.height - side) / 2f, side),
            )
        } finally {
            bitmap.recycle()
        }
    }
}

/** Light two-level avatar cache: small memory LRU plus disk files keyed by
 *  server and user, refreshed after six hours. Loads never block the UI. */
object AvatarStore {
    private val memory = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    @Volatile private var api: Api? = null
    @Volatile private var cacheDir: File? = null
    @Volatile private var serverKey: String = ""

    fun init(context: Context, api: Api, server: String) {
        this.api = api
        cacheDir = File(context.cacheDir, "avatars").apply { mkdirs() }
        serverKey = MessageDigest.getInstance("SHA-256")
            .digest(server.toByteArray()).take(6).joinToString("") { "%02x".format(it) }
    }

    private fun key(userId: String, version: Int) = "$serverKey-$userId-v$version"

    fun cached(userId: String, version: Int = 0): Bitmap? = memory.get(key(userId, version))

    suspend fun load(userId: String, version: Int = 0, force: Boolean = false): Bitmap? = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext null
        if (!force) memory.get(key(userId, version))?.let { return@withContext it }
        val dir = cacheDir ?: return@withContext null
        val file = File(dir, key(userId, version) + ".jpg")
        val fresh = file.exists() && System.currentTimeMillis() - file.lastModified() < 6 * 60 * 60 * 1000L
        if (!force && fresh) {
            BitmapFactory.decodeFile(file.path)?.also { memory.put(key(userId, version), it) }
                ?.let { return@withContext it }
        }
        val bytes = runCatching { api?.avatarBytes(userId) }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            // Keep a stale disk copy rather than flickering to initials.
            if (file.exists()) BitmapFactory.decodeFile(file.path)
                ?.also { memory.put(key(userId, version), it) }?.let { return@withContext it }
            return@withContext null
        }
        runCatching { file.writeBytes(bytes) }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?.also { memory.put(key(userId, version), it) }
    }

    fun putOwn(userId: String, version: Int, bytes: ByteArray) {
        memory.remove(key(userId, version))
        val dir = cacheDir ?: return
        runCatching { File(dir, key(userId, version) + ".jpg").writeBytes(bytes) }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?.also { memory.put(key(userId, version), it) }
    }

    fun evict(userId: String, version: Int = 0) {
        memory.remove(key(userId, version))
        cacheDir?.let { runCatching { File(it, key(userId, version) + ".jpg").delete() } }
    }
}
