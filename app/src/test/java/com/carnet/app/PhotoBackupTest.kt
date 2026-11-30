package com.carnet.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.carnet.app.data.AppData
import com.carnet.app.data.Backup
import com.carnet.app.data.Entry
import com.carnet.app.data.EntryType
import com.carnet.app.data.Photos
import com.carnet.app.data.Repo
import com.carnet.app.data.Seed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class PhotoBackupTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun photo(name: String) {
        val b = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        Photos.file(ctx, name).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }

    private fun data() = Seed.initial().copy(entries = listOf(
        Entry("v1", EntryType.SERVICE, "2026-11-28", km = 284_270, title = "Durite", photos = listOf("a.jpg", "b.jpg")),
        Entry("v2", EntryType.FUEL, "2026-11-29", km = 284_400, litres = 40.0),
    ))

    @Test fun zipBackupRoundTripsDataAndPhotos() {
        photo("a.jpg"); photo("b.jpg"); photo("orphan.jpg")
        val out = ByteArrayOutputStream()
        Backup.writeZip(ctx, data(), out)
        val inc = Backup.read(ByteArrayInputStream(out.toByteArray()), File(ctx.cacheDir, "t1"))!!
        assertEquals(setOf("a.jpg", "b.jpg"), inc.photoNames()) // unreferenced photos are not exported
        val back = Repo.decode(inc.text)
        assertEquals(listOf("a.jpg", "b.jpg"), back.entries.first { it.id == "v1" }.photos)

        // Full restore replaces stored photos with the backup's
        Photos.delete(ctx, listOf("a.jpg", "b.jpg"))
        photo("other.jpg")
        Backup.restorePhotos(ctx, inc)
        assertTrue(Photos.file(ctx, "a.jpg").exists())
        assertFalse(Photos.file(ctx, "other.jpg").exists())
        assertNotNull(Photos.load(ctx, "a.jpg", 100))
    }

    @Test fun plainJsonBackupStillReads() {
        val text = Repo.json.encodeToString(AppData.serializer(), data())
        val inc = Backup.read(ByteArrayInputStream(text.toByteArray()), File(ctx.cacheDir, "t2"))!!
        assertEquals(null, inc.photoDir)
        assertEquals(2, Repo.decode(inc.text).entries.size)
    }

    @Test fun unsafeZipNamesAreIgnored() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry("data.json")); z.write(Repo.json.encodeToString(AppData.serializer(), data()).toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("photos/../../evil.jpg")); z.write(byteArrayOf(1, 2, 3)); z.closeEntry()
            z.putNextEntry(ZipEntry("photos/ok.jpg")); z.write(byteArrayOf(1, 2, 3)); z.closeEntry()
        }
        val root = File(ctx.cacheDir, "t3")
        val inc = Backup.read(ByteArrayInputStream(out.toByteArray()), root)!!
        assertEquals(setOf("ok.jpg"), inc.photoNames())
        assertFalse(File(ctx.cacheDir, "evil.jpg").exists())
    }

    @Test fun mergeKeepsPhotosWhenFileHasNone() {
        val d = data()
        // e.g. a corrected entries file made in chat, without photos
        val merged = Repo.merge(d, listOf(Entry("v1", EntryType.SERVICE, "2026-11-28", km = 284_270, cost = 600.0, title = "Durite")))
        val v1 = merged.entries.first { it.id == "v1" }
        assertEquals(600.0, v1.cost!!, 0.0)
        assertEquals(listOf("a.jpg", "b.jpg"), v1.photos)
    }

    @Test fun importImageRotatesAndShrinks() {
        val src = File(ctx.cacheDir, "big.jpg")
        Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            .let { b -> src.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 80, it) } }
        androidx.exifinterface.media.ExifInterface(src.path).apply {
            setAttribute(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION, androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        val u = android.net.Uri.fromFile(src)
        val name = Photos.importImage(ctx, u)!!
        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(Photos.file(ctx, name).path, opts)
        assertEquals(2048, maxOf(opts.outWidth, opts.outHeight))
        assertTrue(opts.outHeight > opts.outWidth) // portrait after applying the EXIF rotation
    }
}
