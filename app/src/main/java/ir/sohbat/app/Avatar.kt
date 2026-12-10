package ir.sohbat.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

/**
 * Profile photo pipeline. The picked image is decoded with sampling,
 * EXIF-rotated, centre-cropped square, resized to at most 512x512 and
 * JPEG-compressed on the phone until it is under about 150 KB. The raw
 * gallery photo is never uploaded.
 */
object AvatarCompressor {
    const val MAX_SIZE = 512
    const val MAX_BYTES = 150 * 1024

    suspend fun compress(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalArgumentException("عکس خوانده نشد.")
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_SIZE && bounds.outHeight / (sample * 2) >= MAX_SIZE) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IllegalArgumentException("عکس خوانده نشد.")

        // Honour EXIF rotation so portrait photos do not upload sideways.
        runCatching {
            val rotation = resolver.openInputStream(uri)?.use { input ->
                when (ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (rotated !== bitmap) bitmap.recycle()
                bitmap = rotated
            }
        }

        val side = minOf(bitmap.width, bitmap.height)
        val cropped = Bitmap.createBitmap(
            bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
        if (cropped !== bitmap) bitmap.recycle()
        val scaled = if (side > MAX_SIZE)
            Bitmap.createScaledBitmap(cropped, MAX_SIZE, MAX_SIZE, true) else cropped
        if (scaled !== cropped) cropped.recycle()

        var quality = 82
        var bytes: ByteArray
        do {
            bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
            quality -= 12
        } while (bytes.size > MAX_BYTES && quality >= 34)
        scaled.recycle()
        SohBatLog.log("avatar_compressed", "bytes=${bytes.size}")
        bytes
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
