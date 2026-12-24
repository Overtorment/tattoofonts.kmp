@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package co.yamobil.tattoofonts

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Surface
import org.jetbrains.skia.Typeface
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum

private val families = HashMap<String, FontFamily>()

internal class IosBundleAssets : TattooAssets {
    override fun readBytes(path: String): ByteArray? {
        val file = path.substringAfterLast('/')
        val directory = path.substringBeforeLast('/', "").ifEmpty { null }
        val base = file.substringBeforeLast('.')
        val ext = file.substringAfterLast('.', "")
        val located = NSBundle.mainBundle.pathForResource(base, ext, directory) ?: return null
        return NSData.create(contentsOfFile = located)?.toByteArray()
    }
}

actual fun decodeImage(bytes: ByteArray): ImageBitmap =
    org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()

actual fun fontFamily(assetPath: String): FontFamily {
    families[assetPath]?.let { return it }
    val bytes = TattooAssetStore.assets?.readBytes(assetPath) ?: return FontFamily.Default
    val family = FontFamily(Font(identity = assetPath, data = bytes))
    families[assetPath] = family
    return family
}

@OptIn(ExperimentalForeignApi::class)
actual fun saveSketch(assetPath: String, text: String, sizePx: Float): Boolean {
    val bytes = TattooAssetStore.assets?.readBytes(assetPath) ?: return false
    val typeface = org.jetbrains.skia.FontMgr.default.makeFromData(org.jetbrains.skia.Data.makeFromBytes(bytes)) ?: return false
    val font = org.jetbrains.skia.Font(typeface, sizePx)
    val lines = text.ifBlank { " " }.lines()
    val paint = Paint().apply { color = org.jetbrains.skia.Color.BLACK }
    val margin = 24f
    val canvasPad = margin + sketchSlack(sizePx)
    val measured = lines.map { font.measureText(it.ifEmpty { " " }, paint) }
    val left = measured.minOf { it.left }.coerceAtMost(0f)
    val right = measured.maxOf { it.right }.coerceAtLeast(1f)
    val glyphTop = measured.minOf { it.top }
    val glyphBottom = measured.maxOf { it.bottom }
    val lineStep = (font.metrics.descent - font.metrics.ascent).coerceAtLeast(glyphBottom - glyphTop)
    val width = (right - left + canvasPad * 2).toInt().coerceIn(64, 8000)
    val height = (glyphBottom - glyphTop + lineStep * (lines.size - 1) + canvasPad * 2).toInt().coerceIn(64, 8000)
    val surface = Surface.makeRasterN32Premul(width, height)
    surface.canvas.clear(org.jetbrains.skia.Color.TRANSPARENT)
    var baseline = canvasPad - glyphTop
    for (line in lines) {
        surface.canvas.drawString(line, canvasPad - left, baseline, font, paint)
        baseline += lineStep
    }
    val png = cropSketch(surface.makeImageSnapshot(), margin.toInt()) ?: return false
    val image = UIImage.imageWithData(png.toNsData()) ?: return false
    UIImageWriteToSavedPhotosAlbum(image, null, null, null)
    return true
}

private fun cropSketch(image: org.jetbrains.skia.Image, pad: Int): ByteArray? {
    val bitmap = org.jetbrains.skia.Bitmap()
    if (!bitmap.allocN32Pixels(image.width, image.height) || !image.readPixels(bitmap)) return null
    var left = bitmap.width
    var top = bitmap.height
    var right = -1
    var bottom = -1
    for (y in 0 until bitmap.height) {
        for (x in 0 until bitmap.width) {
            if (bitmap.getAlphaf(x, y) <= 0f) continue
            if (x < left) left = x
            if (x > right) right = x
            if (y < top) top = y
            if (y > bottom) bottom = y
        }
    }
    if (right < 0) return null
    val crop = cropAroundInk(InkEdges(left, top, right, bottom), pad, bitmap.width, bitmap.height)
    val out = Surface.makeRasterN32Premul(crop.right - crop.left + 1, crop.bottom - crop.top + 1)
    out.canvas.drawImage(image, -crop.left.toFloat(), -crop.top.toFloat())
    return out.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)?.bytes
}

actual fun openStoreListing() {
    val url = platform.Foundation.NSURL.URLWithString(appleStoreListing()) ?: return
    platform.UIKit.UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>(), null)
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNsData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
}

private fun NSData.toByteArray(): ByteArray {
    val length = this.length.toInt()
    if (length == 0) return ByteArray(0)
    val out = ByteArray(length)
    bytes?.let { pointer ->
        out.usePinned { pinned ->
            platform.posix.memcpy(pinned.addressOf(0), pointer, length.toULong())
        }
    }
    return out
}
