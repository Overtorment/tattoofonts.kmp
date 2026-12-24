package co.yamobil.tattoofonts

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

class DesktopFlowTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun screensSliderAndExport() = runComposeUiTest {
        val assets = File("/home/ghost/Documents/tattoofonts.kmp/androidApp/src/main/assets")
        assertTrue(File(assets, "fonts/catalog.txt").isFile)
        assertTrue(File(assets, "fonts/alba.ttf").isFile)
        TattooAssetStore.assets = object : TattooAssets {
            override fun readBytes(path: String): ByteArray? {
                val file = File(assets, path)
                return if (file.isFile) file.readBytes() else null
            }
        }
        val out = File(System.getProperty("user.home"), "Pictures/TattooFonts")
        out.mkdirs()
        val before = out.listFiles()?.map { it.name }?.toSet().orEmpty()

        setContent { App() }
        waitForIdle()
        mainClock.advanceTimeBy(2500)
        waitForIdle()

        onNodeWithText("Tattoo Fonts 2").assertExists()
        assertTrue(onAllNodesWithText("Hello Tatto!").fetchSemanticsNodes().size >= 2)
        val link = onNodeWithText("multiline text").fetchSemanticsNode().boundsInRoot
        val root = onRoot().fetchSemanticsNode().boundsInRoot
        val mid = (link.left + link.right) / 2f
        assertTrue(kotlin.math.abs(mid - root.width / 2f) < 2f, "multiline text center $mid, screen ${root.width}")

        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).performTouchInput { swipeRight() }
        waitForIdle()
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).performTouchInput { swipeLeft() }
        waitForIdle()

        onNodeWithText("multiline text").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Input Text").assertExists()
        onNodeWithText("Tattoo Fonts 2").assertDoesNotExist()
        onNode(androidx.compose.ui.test.isEditable()).performClick()
        onNode(androidx.compose.ui.test.isEditable()).performTextReplacement("Hello Tatto! Line two")
        val edited = onNode(androidx.compose.ui.test.isEditable()).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertTrue(edited.contains("Line two"), edited)
        onNodeWithText("OK").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        val shown = onRoot().fetchSemanticsNode().dumpText()
        assertTrue(shown.contains("Line two"), shown)

        onNodeWithText("Fonts List     >").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Fonts List").assertExists()
        onNodeWithText("alba").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Tattoo Fonts 2").assertExists()

        onNodeWithText("Fullscreen     >").performClick()
        mainClock.advanceTimeBy(900)
        waitForIdle()
        onNodeWithText("Fullscreen").assertDoesNotExist()
        val full = onRoot().fetchSemanticsNode().dumpText()
        assertTrue(full.contains("Line two"), full)
        onRoot().performClick()
        waitForIdle()
        onNodeWithText("Fullscreen").assertExists()
        onNodeWithText("Back").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("About").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Tattoo Fonts v3.0.0").assertExists()
        onNodeWithText("Design your own text tattoo").assertExists()
        onNodeWithText("Close").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("Export").performClick()
        waitForIdle()
        onNodeWithText("Export tattoo sketch to phone memory?").assertExists()
        onNodeWithText("Cancel").assertExists()
        val exports = onAllNodesWithText("Export")
        exports[exports.fetchSemanticsNodes().lastIndex].performClick()
        waitForIdle()
        onNodeWithText("Tattoo sketch was exported successfully").assertExists()

        val created = out.listFiles()?.filter { it.name !in before && it.name.endsWith(".png") }.orEmpty()
        assertTrue(created.isNotEmpty(), "export wrote no png")
        val image = ImageIO.read(created.maxBy { it.lastModified() })
        assertTrue(image.width >= 64 && image.height >= 64)
        assertTrue(image.hasInk(), "exported png has no dark pixels")
    }
}

private fun SemanticsNode.dumpText(): String {
    val here = config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()
    val editable = config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
    val kids = children.joinToString(" | ") { it.dumpText() }
    return listOf(here, editable, kids).filter { it.isNotBlank() }.joinToString(" | ")
}

private fun BufferedImage.hasInk(): Boolean {
    var dark = 0
    val stepX = (width / 40).coerceAtLeast(1)
    val stepY = (height / 40).coerceAtLeast(1)
    var y = 0
    while (y < height) {
        var x = 0
        while (x < width) {
            val rgb = getRGB(x, y) and 0xFFFFFF
            if (rgb < 0x808080) dark++
            x += stepX
        }
        y += stepY
    }
    return dark > 4
}
