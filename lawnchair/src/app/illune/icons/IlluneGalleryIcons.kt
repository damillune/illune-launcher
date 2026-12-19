package app.illune.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.Log
import app.lawnchair.icons.CustomAdaptiveIconDrawable
import app.lawnchair.icons.picker.IconEntry
import java.io.File

/**
 * App icons made from a picture of the gallery.
 *
 * The picture is cropped to a centered square and stored in the app's files. It is then shown as
 * an adaptive icon, so the icon shape chosen in the settings crops it like every other icon.
 * Icon overrides refer to it with a pseudo icon pack: [PACK] and the file name.
 */
object IlluneGalleryIcons {

    /** Pseudo icon pack name of the pictures: never the name of an installed app. */
    const val PACK = "illune.gallery"

    private const val TAG = "IlluneGalleryIcons"
    private const val DIR = "illune_gallery_icons"

    /** Size of the stored square picture, in pixels. */
    private const val SIZE = 432

    fun isGalleryIcon(entry: IconEntry?): Boolean = entry?.packPackageName == PACK

    /** Crops the picture to a square and stores it. Returns its file name, or null if it can't be read. */
    fun save(context: Context, uri: Uri): String? = try {
        val picture = decode(context, uri)
        if (picture == null) {
            null
        } else {
            val side = minOf(picture.width, picture.height)
            val square = Bitmap.createBitmap(
                picture,
                (picture.width - side) / 2,
                (picture.height - side) / 2,
                side,
                side,
            )
            val icon = Bitmap.createScaledBitmap(square, SIZE, SIZE, true)
            val name = "icon_${System.currentTimeMillis()}.png"
            val dir = File(context.filesDir, DIR).apply { mkdirs() }
            File(dir, name).outputStream().use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
            name
        }
    } catch (t: Throwable) {
        Log.e(TAG, "Can't save the picture", t)
        null
    }

    /** The icon for a stored picture, or null if the file is gone. */
    fun load(context: Context, name: String): Drawable? = try {
        val file = File(File(context.filesDir, DIR), name)
        val picture = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        if (picture == null) {
            null
        } else {
            // The layers of an adaptive icon are 1.5 times the size of the visible icon:
            // the picture goes in the middle so that it fills exactly the visible icon.
            val layer = Bitmap.createBitmap(picture.width * 3 / 2, picture.height * 3 / 2, Bitmap.Config.ARGB_8888)
            Canvas(layer).drawBitmap(picture, picture.width / 4f, picture.height / 4f, null)
            CustomAdaptiveIconDrawable(
                BitmapDrawable(context.resources, layer),
                ColorDrawable(Color.TRANSPARENT),
            )
        }
    } catch (t: Throwable) {
        Log.e(TAG, "Can't load the picture $name", t)
        null
    }

    /** Deletes the pictures that no icon uses anymore. */
    fun deleteUnused(context: Context, usedNames: Collection<String>) {
        try {
            File(context.filesDir, DIR).listFiles()
                ?.filter { it.name !in usedNames }
                ?.forEach { it.delete() }
        } catch (t: Throwable) {
            Log.w(TAG, "Can't clean up the pictures", t)
        }
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                // Software bitmap, so it can be cropped; no need to decode a big photo in full size
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                var sample = 1
                while (minOf(info.size.width, info.size.height) / (sample * 2) >= SIZE) sample *= 2
                decoder.setTargetSampleSize(sample)
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIZE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
