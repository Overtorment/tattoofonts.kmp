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
