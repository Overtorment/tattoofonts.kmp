@file:OptIn(InternalComposeUiApi::class)

package co.yamobil.tattoofonts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.platform.PlatformWindowInsetsProviderNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class FontListInsetTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun fontListFillsTheScreenWhenNavigationBarIsPresent() = runComposeUiTest {
        val assets = File("/home/ghost/Documents/tattoofonts.kmp/androidApp/src/main/assets")
        TattooAssetStore.assets = object : TattooAssets {
            override fun readBytes(path: String): ByteArray? {
                val file = File(assets, path)
                return if (file.isFile) file.readBytes() else null
            }
        }
        val navBottom = 63
        setContent {
            Box(Modifier.fillMaxSize().then(NavInsetElement(navBottom))) {
                App()
            }
        }
        waitForIdle()
        mainClock.advanceTimeBy(2500)
        waitForIdle()
        onNodeWithText("Fonts List     >").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Fonts List").assertExists()

        val root = onRoot().fetchSemanticsNode().boundsInRoot
        val list = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .fetchSemanticsNode()
            .boundsInRoot
        val gap = root.bottom - list.bottom
        assertTrue(gap < 1f, "font list stops ${gap}px above the screen (nav inset $navBottom)")
    }
}

private class NavBarInsets(private val bottomPx: Int) : PlatformWindowInsets {
    override val navigationBars: PlatformInsets = PlatformInsets(bottom = bottomPx)
}

private class NavInsetElement(private val bottomPx: Int) : ModifierNodeElement<NavInsetNode>() {
    override fun create(): NavInsetNode = NavInsetNode(bottomPx)
    override fun update(node: NavInsetNode) {}
    override fun equals(other: Any?): Boolean = other is NavInsetElement && other.bottomPx == bottomPx
    override fun hashCode(): Int = bottomPx
}

private class NavInsetNode(private val bottomPx: Int) : PlatformWindowInsetsProviderNode(NavBarInsets(bottomPx)) {
    override fun calculatePlatformInsets(ancestorWindowInsets: PlatformWindowInsets): PlatformWindowInsets =
        NavBarInsets(bottomPx)
}
