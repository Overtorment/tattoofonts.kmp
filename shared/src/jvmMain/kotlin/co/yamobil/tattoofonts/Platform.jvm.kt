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
    val png = surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG) ?: return false
    val dir = File(System.getProperty("user.home"), "Pictures/TattooFonts")
    dir.mkdirs()
    File(dir, "tattoo-${System.currentTimeMillis()}.png").writeBytes(png.bytes)
    return true
}

actual fun openStoreListing() {
    val url = URI("https://apps.apple.com/app/tattoo-fonts-design-your-text-tattoo/id802273000")
    runCatching { Desktop.getDesktop().browse(url) }
}
