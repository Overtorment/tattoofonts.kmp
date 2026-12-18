package co.yamobil.tattoofonts

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test

class AppTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun emptyCatalogShowsTitleAndBodyOnly() = runComposeUiTest {
        setContent { App() }
        onNodeWithText("Tattoo Fonts").assertExists()
        onNodeWithText("No fonts yet.").assertExists()
        onNodeWithText("Tattoo Fonts No fonts yet.").assertDoesNotExist()
        onNodeWithText("Hello Android", substring = true).assertDoesNotExist()
        onNodeWithText("Blackletter").assertDoesNotExist()
    }
}
