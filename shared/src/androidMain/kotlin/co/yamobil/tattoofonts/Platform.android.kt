package co.yamobil.tattoofonts

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily

private var appContext: android.content.Context? = null
private val families = HashMap<String, FontFamily>()
private val typefaces = HashMap<String, Typeface>()

fun bindAndroidContext(context: android.content.Context) {
    appContext = context.applicationContext
}

actual fun decodeImage(bytes: ByteArray): ImageBitmap {
    val options = BitmapFactory.Options().apply { inScaled = false }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        ?: error("Could not decode image")
    return bitmap.asImageBitmap()
}

actual fun fontFamily(assetPath: String): FontFamily {
    families[assetPath]?.let { return it }
    val family = FontFamily(typeface(assetPath))
    families[assetPath] = family
    return family
}

actual fun saveSketch(assetPath: String, text: String, sizePx: Float): Boolean {
    val context = appContext ?: return false
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = sizePx
        typeface = typeface(assetPath)
        textAlign = Paint.Align.LEFT
    }
    val lines = text.ifBlank { " " }.split('\n')
    val pad = 24
    val measured = lines.map { line ->
        val rect = Rect()
        val sample = line.ifEmpty { " " }
        paint.getTextBounds(sample, 0, sample.length, rect)
        rect
    }
    val left = measured.minOf { it.left }.coerceAtMost(0)
    val right = measured.maxOf { it.right }.coerceAtLeast(1)
    val glyphTop = measured.minOf { it.top }
    val glyphBottom = measured.maxOf { it.bottom }
    val lineStep = (paint.fontMetrics.descent - paint.fontMetrics.ascent).coerceAtLeast((glyphBottom - glyphTop).toFloat())
    val width = (right - left + pad * 2).coerceIn(64, 2000)
    val height = (glyphBottom - glyphTop + lineStep * (lines.size - 1) + pad * 2).toInt().coerceIn(64, 2000)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    var baseline = pad - glyphTop.toFloat()
    for (line in lines) {
        canvas.drawText(line, (pad - left).toFloat(), baseline, paint)
        baseline += lineStep
    }
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "tattoo-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TattooFonts")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    return context.contentResolver.openOutputStream(uri)?.use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    } ?: false
}

actual fun openStoreListing() {
    val context = appContext ?: return
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=com.gmail.corona.overtorment.bitmapfont"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun typeface(assetPath: String): Typeface =
    typefaces.getOrPut(assetPath) {
        Typeface.createFromAsset(appContext?.assets, assetPath)
    }
