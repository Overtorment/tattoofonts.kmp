package co.yamobil.tattoofonts

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Surface
import java.awt.Desktop
import java.io.File
import java.net.URI

private val families = HashMap<String, FontFamily>()

actual fun decodeImage(bytes: ByteArray): ImageBitmap =
    Image.makeFromEncoded(bytes).toComposeImageBitmap()

actual fun fontFamily(assetPath: String): FontFamily {
    families[assetPath]?.let { return it }
    val bytes = TattooAssetStore.assets?.readBytes(assetPath) ?: return FontFamily.SansSerif
    val file = File.createTempFile("tattoo-", assetPath.substringAfterLast('/', assetPath))
    file.writeBytes(bytes)
    val family = FontFamily(Font(file))
    families[assetPath] = family
    return family
}

actual fun saveSketch(assetPath: String, text: String, sizePx: Float): Boolean {
    val bytes = TattooAssetStore.assets?.readBytes(assetPath) ?: return false
    val typeface = FontMgr.default.makeFromData(Data.makeFromBytes(bytes)) ?: return false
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
    val dir = File(System.getProperty("user.home"), "Pictures/TattooFonts")
    dir.mkdirs()
    File(dir, "tattoo-${System.currentTimeMillis()}.png").writeBytes(png)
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
    val url = URI(appleStoreListing())
    runCatching { Desktop.getDesktop().browse(url) }
}
