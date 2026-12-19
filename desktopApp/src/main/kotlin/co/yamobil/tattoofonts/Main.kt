package co.yamobil.tattoofonts

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.io.File

fun main() {
    TattooAssetStore.assets = DirectoryAssets(assetRoots())
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Tattoo Fonts",
            state = rememberWindowState(width = 420.dp, height = 900.dp),
        ) {
            App()
        }
    }
}

private fun assetRoots(): List<File> {
    val home = File(System.getProperty("user.dir"))
    return listOf(home, home.parentFile, home.parentFile?.parentFile)
        .filterNotNull()
        .flatMap { root ->
            listOf(
                File(root, "androidApp/src/main/assets"),
                File(root, "src/main/assets"),
            )
        }
        .filter { File(it, "fonts/catalog.txt").isFile }
        .distinct()
}

private class DirectoryAssets(private val roots: List<File>) : TattooAssets {
    override fun readBytes(path: String): ByteArray? {
        val file = roots.firstNotNullOfOrNull { root -> File(root, path).takeIf(File::isFile) } ?: return null
        return file.readBytes()
    }
}
