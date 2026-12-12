package com.nh.lmarenapro.data

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.LruCache
import androidx.core.content.FileProvider
import com.nh.lmarenapro.model.CapturedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ImageVaultRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val imagesDir: File = File(context.filesDir, "captured_images").apply {
        if (!exists()) mkdirs()
    }

    private val lock = Any()

    private val thumbnailCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024L / 10L).toInt().coerceIn(4096, 32768)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    fun loadImages(): List<CapturedImage> {
        synchronized(lock) {
            val raw = prefs.getString(KEY_VAULT_ITEMS, null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                val list = mutableListOf<CapturedImage>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val path = obj.optString(KEY_FILE_PATH, "")
                    if (path.isBlank() || !File(path).exists()) continue
                    list.add(
                        CapturedImage(
                            id = obj.optString(KEY_ID, UUID.randomUUID().toString()),
                            fileName = obj.optString(KEY_FILE_NAME, "image.png"),
                            filePath = path,
                            sourceUrl = obj.optString(KEY_SOURCE_URL, ""),
                            originHost = obj.optString(KEY_ORIGIN_HOST, "lmarena.ai"),
                            captureSource = obj.optString(KEY_CAPTURE_SOURCE, "fetch"),
                            mimeType = obj.optString(KEY_MIME_TYPE, "image/png"),
                            sizeBytes = obj.optLong(KEY_SIZE_BYTES, 0L),
                            width = obj.optInt(KEY_WIDTH, 0),
                            height = obj.optInt(KEY_HEIGHT, 0),
                            timestampMs = obj.optLong(KEY_TIMESTAMP_MS, System.currentTimeMillis()),
                            contentHash = obj.optString(KEY_CONTENT_HASH, "")
                        )
                    )
                }
                list.sortedByDescending { it.timestampMs }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    private fun persistImages(items: List<CapturedImage>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put(KEY_ID, item.id)
                put(KEY_FILE_NAME, item.fileName)
                put(KEY_FILE_PATH, item.filePath)
                put(KEY_SOURCE_URL, item.sourceUrl)
                put(KEY_ORIGIN_HOST, item.originHost)
                put(KEY_CAPTURE_SOURCE, item.captureSource)
                put(KEY_MIME_TYPE, item.mimeType)
                put(KEY_SIZE_BYTES, item.sizeBytes)
                put(KEY_WIDTH, item.width)
                put(KEY_HEIGHT, item.height)
                put(KEY_TIMESTAMP_MS, item.timestampMs)
                put(KEY_CONTENT_HASH, item.contentHash)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_VAULT_ITEMS, arr.toString()).apply()
    }

    suspend fun saveFromDataUrl(
        dataUrl: String,
        sourceUrl: String,
        originHost: String,
        captureSource: String,
        mimeTypeHint: String,
        timestampMs: Long
    ): CapturedImage? = withContext(Dispatchers.IO) {
        try {
            val commaIdx = dataUrl.indexOf(',')
            if (commaIdx <= 0) return@withContext null
            val header = dataUrl.substring(0, commaIdx)
            val payload = dataUrl.substring(commaIdx + 1)

            val extractedMime = header.substringAfter("data:", "").substringBefore(";").trim()
            val mimeType = resolveMimeType(extractedMime, mimeTypeHint)
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            saveImageBytes(
                bytes = bytes,
                sourceUrl = sourceUrl,
                originHost = originHost,
                captureSource = captureSource,
                mimeType = mimeType,
                timestampMs = timestampMs
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveFromRemoteUrl(
        imageUrl: String,
        originHost: String,
        captureSource: String,
        userAgent: String,
        cookies: String?
    ): CapturedImage? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            if (!imageUrl.startsWith("https://", ignoreCase = true) &&
                !imageUrl.startsWith("http://", ignoreCase = true)
            ) {
                return@withContext null
            }
            conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                if (userAgent.isNotBlank()) setRequestProperty("User-Agent", userAgent)
                if (!cookies.isNullOrBlank()) setRequestProperty("Cookie", cookies)
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val contentType = conn.contentType?.substringBefore(';')?.trim().orEmpty()
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size < 64) return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val validImage = contentType.startsWith("image/", ignoreCase = true) ||
                (bounds.outWidth > 0 && bounds.outHeight > 0)
            if (!validImage) return@withContext null

            val mimeType = resolveMimeType(contentType, bounds.outMimeType ?: "image/png")
            saveImageBytes(
                bytes = bytes,
                sourceUrl = imageUrl,
                originHost = originHost,
                captureSource = captureSource,
                mimeType = mimeType,
                timestampMs = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun resolveMimeType(primary: String, fallback: String): String {
        return when {
            primary.startsWith("image/", ignoreCase = true) -> primary.lowercase(Locale.US)
            fallback.startsWith("image/", ignoreCase = true) -> fallback.lowercase(Locale.US)
            else -> "image/png"
        }
    }

    private fun sanitizeSourceUrl(sourceUrl: String): String {
        if (sourceUrl.startsWith("data:", ignoreCase = true)) {
            return "data:image/* (inline)"
        }
        return if (sourceUrl.length > 512) sourceUrl.take(512) else sourceUrl
    }

    private fun saveImageBytes(
        bytes: ByteArray,
        sourceUrl: String,
        originHost: String,
        captureSource: String,
        mimeType: String,
        timestampMs: Long
    ): CapturedImage? {
        if (bytes.size < 64) return null
        val hash = sha256Hex(bytes)
        synchronized(lock) {
            val existing = loadImages()
            if (existing.any { it.contentHash == hash }) {
                return null
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            val ext = extensionForMime(mimeType)
            val id = UUID.randomUUID().toString()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMs))
            val fileName = "LMArena_${stamp}_${id.take(6)}.$ext"
            val outFile = File(imagesDir, fileName)
            FileOutputStream(outFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }

            val captured = CapturedImage(
                id = id,
                fileName = fileName,
                filePath = outFile.absolutePath,
                sourceUrl = sanitizeSourceUrl(sourceUrl),
                originHost = normalizeOriginHost(originHost, sourceUrl),
                captureSource = captureSource,
                mimeType = mimeType,
                sizeBytes = bytes.size.toLong(),
                width = bounds.outWidth.coerceAtLeast(0),
                height = bounds.outHeight.coerceAtLeast(0),
                timestampMs = timestampMs,
                contentHash = hash
            )
            persistImages(listOf(captured) + existing)
            return captured
        }
    }

    suspend fun deleteImage(imageId: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val existing = loadImages()
            val target = existing.firstOrNull { it.id == imageId } ?: return@withContext false
            File(target.filePath).delete()
            thumbnailCache.remove(target.filePath)
            persistImages(existing.filterNot { it.id == imageId })
            true
        }
    }

    suspend fun clearAll(): Int = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val existing = loadImages()
            existing.forEach { File(it.filePath).delete() }
            thumbnailCache.evictAll()
            persistImages(emptyList())
            existing.size
        }
    }

    suspend fun loadThumbnail(filePath: String, maxSizePx: Int = 480): Bitmap? = withContext(Dispatchers.IO) {
        thumbnailCache.get(filePath)?.let { return@withContext it }
        val bmp = decodeSampledBitmap(filePath, maxSizePx)
        if (bmp != null) {
            thumbnailCache.put(filePath, bmp)
        }
        bmp
    }

    suspend fun loadFullBitmap(filePath: String, maxSizePx: Int = 2048): Bitmap? = withContext(Dispatchers.IO) {
        decodeSampledBitmap(filePath, maxSizePx)
    }

    private fun decodeSampledBitmap(filePath: String, maxSizePx: Int): Bitmap? {
        return try {
            val file = File(filePath)
            if (!file.exists()) return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, opts)
            var sampleSize = 1
            val maxDim = maxOf(opts.outWidth, opts.outHeight)
            while (maxDim / sampleSize > maxSizePx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
            BitmapFactory.decodeFile(filePath, decodeOpts)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun exportToGallery(image: CapturedImage): Result<String> = withContext(Dispatchers.IO) {
        try {
            val sourceFile = File(image.filePath)
            if (!sourceFile.exists()) {
                return@withContext Result.failure(IllegalStateException("Archivo no encontrado"))
            }

            val resolver = context.contentResolver
            val nowMs = System.currentTimeMillis()
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, image.fileName)
                put(MediaStore.Images.Media.MIME_TYPE, image.mimeType)
                put(MediaStore.Images.Media.DATE_ADDED, nowMs / 1000L)
                put(MediaStore.Images.Media.DATE_TAKEN, nowMs)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + File.separator + "LMArenaPro"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext Result.failure(IllegalStateException("No se pudo crear entrada en galería"))

            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Error abriendo stream de salida"))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            Result.success("Guardada en Pictures/LMArenaPro/${image.fileName}")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getShareUri(image: CapturedImage): Uri? {
        val file = File(image.filePath)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun extensionForMime(mimeType: String): String {
        return when {
            mimeType.contains("jpeg", ignoreCase = true) || mimeType.contains("jpg", ignoreCase = true) -> "jpg"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            mimeType.contains("gif", ignoreCase = true) -> "gif"
            else -> "png"
        }
    }

    private fun normalizeOriginHost(originHost: String, sourceUrl: String): String {
        val candidate = if (originHost.isNotBlank()) originHost else sourceUrl
        val lower = candidate.lowercase(Locale.US)
        return when {
            lower.contains("lmarena.ai") -> "lmarena.ai"
            lower.contains("arena.ai") -> "arena.ai"
            originHost.isNotBlank() -> originHost
            else -> "externo"
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val PREFS_NAME = "lmarena_pro_vault"
        const val KEY_VAULT_ITEMS = "vault_images_json"

        const val KEY_ID = "id"
        const val KEY_FILE_NAME = "fileName"
        const val KEY_FILE_PATH = "filePath"
        const val KEY_SOURCE_URL = "sourceUrl"
        const val KEY_ORIGIN_HOST = "originHost"
        const val KEY_CAPTURE_SOURCE = "captureSource"
        const val KEY_MIME_TYPE = "mimeType"
        const val KEY_SIZE_BYTES = "sizeBytes"
        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_TIMESTAMP_MS = "timestampMs"
        const val KEY_CONTENT_HASH = "contentHash"
    }
}
