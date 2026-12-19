@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package co.yamobil.tattoofonts

import androidx.compose.ui.window.ComposeUIViewController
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
import platform.UIKit.UIViewController

private val families = HashMap<String, FontFamily>()

fun MainViewController(): UIViewController {
    if (TattooAssetStore.assets == null) {
        TattooAssetStore.assets = IosBundleAssets()
    }
    return ComposeUIViewController { App() }
}

private class IosBundleAssets : TattooAssets {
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
    val pad = 24f
    val measured = lines.map { font.measureText(it.ifEmpty { " " }, paint) }
    val left = measured.minOf { it.left }.coerceAtMost(0f)
    val right = measured.maxOf { it.right }.coerceAtLeast(1f)
    val glyphTop = measured.minOf { it.top }
    val glyphBottom = measured.maxOf { it.bottom }
    val lineStep = (font.metrics.descent - font.metrics.ascent).coerceAtLeast(glyphBottom - glyphTop)
    val width = (right - left + pad * 2).toInt().coerceIn(64, 2400)
    val height = (glyphBottom - glyphTop + lineStep * (lines.size - 1) + pad * 2).toInt().coerceIn(64, 4000)
    val surface = Surface.makeRasterN32Premul(width, height)
    surface.canvas.clear(org.jetbrains.skia.Color.TRANSPARENT)
    var baseline = pad - glyphTop
    for (line in lines) {
        surface.canvas.drawString(line, pad - left, baseline, font, paint)
        baseline += lineStep
    }
    val png = surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)?.bytes ?: return false
    val image = UIImage.imageWithData(png.toNsData()) ?: return false
    UIImageWriteToSavedPhotosAlbum(image, null, null, null)
    return true
}

actual fun openStoreListing() = Unit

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
