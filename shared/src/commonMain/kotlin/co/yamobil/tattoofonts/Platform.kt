package co.yamobil.tattoofonts

import androidx.compose.ui.text.font.FontFamily

interface TattooAssets {
    fun readBytes(path: String): ByteArray?
}

object TattooAssetStore {
    var assets: TattooAssets? = null
}

data class FaceFont(val name: String, val file: String)

fun parseCatalog(text: String): List<FaceFont> =
    text.lineSequence()
        .map { it.trim().removeSuffix("\r") }
        .filter { '|' in it }
        .map { line ->
            val name = line.substringBefore('|')
            val file = line.substringAfter('|')
            FaceFont(name, "fonts/$file")
        }
        .filter { it.name.isNotEmpty() && it.file != "fonts/" }
        .toList()

expect fun decodeImage(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap

expect fun fontFamily(assetPath: String): FontFamily

expect fun saveSketch(assetPath: String, text: String, sizePx: Float): Boolean

expect fun openStoreListing()

fun appleStoreListing(): String =
    "https://itunes.apple.com/us/app/tattoo-fonts/id802273000"

internal fun sketchSlack(sizePx: Float): Float = maxOf(16f, sizePx * 0.25f)

internal data class InkEdges(val left: Int, val top: Int, val right: Int, val bottom: Int)

internal fun cropAroundInk(ink: InkEdges, pad: Int, canvasWidth: Int, canvasHeight: Int): InkEdges =
    InkEdges(
        left = (ink.left - pad).coerceIn(0, canvasWidth - 1),
        top = (ink.top - pad).coerceIn(0, canvasHeight - 1),
        right = (ink.right + pad).coerceIn(0, canvasWidth - 1),
        bottom = (ink.bottom + pad).coerceIn(0, canvasHeight - 1),
    )
