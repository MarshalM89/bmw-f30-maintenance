package com.carnet.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Photos live in the app's private storage as JPEG files under files/photos.
 * Entries reference them by file name only.
 */
object Photos {
    private const val MAX_EDGE = 2048
    private const val QUALITY = 85
    private val NAME = Regex("[A-Za-z0-9._-]{1,80}")

    fun dir(ctx: Context): File = File(ctx.filesDir, "photos").apply { mkdirs() }
    fun file(ctx: Context, name: String): File = File(dir(ctx), name)
    fun isValidName(name: String) = NAME.matches(name) && name != "." && name != ".."

    /** Copies an image (camera or gallery) into storage: upright, long edge ≤ 2048 px. Returns the new file name. */
    fun importImage(ctx: Context, uri: Uri): String? = runCatching {
        val cr = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Bounds-only decode returns no bitmap by design; only the measured size matters here.
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
        val decoded = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val orientation = cr.openInputStream(uri)?.use { exifOrientation(it) } ?: ExifInterface.ORIENTATION_NORMAL
        val out = upright(scaleDown(decoded), orientation)
        val name = "${UUID.randomUUID()}.jpg"
        file(ctx, name).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        name
    }.getOrNull()

    private fun exifOrientation(input: InputStream): Int =
        runCatching { ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            .getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun scaleDown(b: Bitmap): Bitmap {
        val edge = max(b.width, b.height)
        if (edge <= MAX_EDGE) return b
        val f = MAX_EDGE.toFloat() / edge
        return Bitmap.createScaledBitmap(b, (b.width * f).roundToInt(), (b.height * f).roundToInt(), true)
    }

    private fun upright(b: Bitmap, orientation: Int): Bitmap {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
            else -> return b
        }
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
    }

    fun delete(ctx: Context, names: Collection<String>) {
        names.filter(::isValidName).forEach { file(ctx, it).delete() }
        names.forEach { n -> cache.snapshot().keys.filter { it.startsWith("$n@") }.forEach { cache.remove(it) } }
    }

    /** Removes stored photos no entry refers to (e.g. added to a form that was then discarded). */
    fun sweep(ctx: Context, d: AppData) {
        val used = d.entries.flatMap { it.photos }.toSet()
        dir(ctx).listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
    }

    // ---------- Decoding for display ----------

    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    /** Decodes a stored photo so its long edge is about [px]; cached. */
    fun load(ctx: Context, name: String, px: Int): ImageBitmap? {
        val key = "$name@$px"
        cache.get(key)?.let { return it }
        val f = file(ctx, name)
        if (!isValidName(name) || !f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= px) sample *= 2
        val bmp = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return bmp.asImageBitmap().also { cache.put(key, it) }
    }
}

/** What a backup or entries file contained, with any photos unpacked into a staging folder. */
class Incoming(val text: String, val photoDir: File?) {
    fun photoNames(): Set<String> = photoDir?.listFiles()?.map { it.name }?.toSet() ?: emptySet()
}

object Backup {
    private const val DATA = "data.json"
    private const val PHOTOS = "photos/"
    private const val MAX_PHOTO_BYTES = 40L * 1024 * 1024

    /** Writes data.json plus every referenced photo into a zip. */
    fun writeZip(ctx: Context, d: AppData, out: OutputStream) {
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(DATA))
            zip.write(Repo.json.encodeToString(AppData.serializer(), d).toByteArray())
            zip.closeEntry()
            d.entries.flatMap { it.photos }.distinct().filter(Photos::isValidName).forEach { name ->
                val f = Photos.file(ctx, name)
                if (f.exists()) {
                    zip.putNextEntry(ZipEntry(PHOTOS + name))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    /** Reads a .zip backup or a plain JSON file. Photos from a zip are unpacked into [stagingRoot]. */
    fun read(input: InputStream, stagingRoot: File): Incoming? {
        val buf = BufferedInputStream(input)
        buf.mark(4)
        val magic = ByteArray(2).also { buf.read(it) }
        buf.reset()
        if (magic[0] != 'P'.code.toByte() || magic[1] != 'K'.code.toByte()) {
            return Incoming(buf.readBytes().decodeToString(), null)
        }
        stagingRoot.deleteRecursively()
        val photoDir = File(stagingRoot, "photos").apply { mkdirs() }
        var text: String? = null
        ZipInputStream(buf).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                when {
                    e.isDirectory -> {}
                    e.name == DATA -> text = zip.readBytes().decodeToString()
                    e.name.startsWith(PHOTOS) -> {
                        val name = e.name.removePrefix(PHOTOS)
                        if (Photos.isValidName(name)) {
                            val target = File(photoDir, name)
                            var written = 0L
                            target.outputStream().use { o ->
                                val b = ByteArray(64 * 1024)
                                while (true) {
                                    val n = zip.read(b); if (n < 0) break
                                    written += n
                                    if (written > MAX_PHOTO_BYTES) break
                                    o.write(b, 0, n)
                                }
                            }
                            if (written > MAX_PHOTO_BYTES) target.delete()
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        return text?.let { Incoming(it, photoDir) }
    }

    /** Full restore: stored photos are replaced by the backup's. */
    fun restorePhotos(ctx: Context, incoming: Incoming) {
        val src = incoming.photoDir ?: return
        val dir = Photos.dir(ctx)
        dir.listFiles()?.forEach { it.delete() }
        src.listFiles()?.forEach { it.copyTo(File(dir, it.name), overwrite = true) }
    }

    /** Merge: adds the backup's photos that the merged entries use, keeping existing ones. */
    fun adoptPhotos(ctx: Context, incoming: Incoming, names: Collection<String>) {
        val src = incoming.photoDir ?: return
        names.filter(Photos::isValidName).forEach { n ->
            val f = File(src, n)
            val target = Photos.file(ctx, n)
            if (f.exists() && !target.exists()) f.copyTo(target)
        }
    }
}
