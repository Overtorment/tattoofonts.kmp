package co.yamobil.tattoofonts

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

class ExportBoundsTest {
    @Test
    fun bleedingCowboysKeepsAMargin() {
        val assets = File("/home/ghost/Documents/tattoofonts.kmp/androidApp/src/main/assets")
        TattooAssetStore.assets = object : TattooAssets {
            override fun readBytes(path: String): ByteArray? {
                val file = File(assets, path)
                return if (file.isFile) file.readBytes() else null
            }
        }
        val out = File(System.getProperty("user.home"), "Pictures/TattooFonts")
        val before = out.listFiles()?.map { it.name }?.toSet().orEmpty()
        assertTrue(saveSketch("fonts/bleedingcowboys.ttf", "Hello Tatto!", 160f))
        val created = out.listFiles()?.filter { it.name !in before && it.name.endsWith(".png") }.orEmpty()
        assertTrue(created.isNotEmpty())
        val image = ImageIO.read(created.maxBy { it.lastModified() })
        val w = image.width
        val h = image.height
        fun ink(x: Int, y: Int) = (image.getRGB(x, y) ushr 24) != 0
        val top = (0 until h).first { y -> (0 until w).any { x -> ink(x, y) } }
        val bottom = (h - 1 downTo 0).first { y -> (0 until w).any { x -> ink(x, y) } }
        val left = (0 until w).first { x -> (0 until h).any { y -> ink(x, y) } }
        val right = (w - 1 downTo 0).first { x -> (0 until h).any { y -> ink(x, y) } }
        assertTrue(top in 20..28, "top margin $top")
        assertTrue(left >= 8, "left margin $left")
        assertTrue(w - 1 - right >= 8, "right margin ${w - 1 - right}")
        assertTrue(h - 1 - bottom >= 8, "bottom margin ${h - 1 - bottom}")
    }
}
