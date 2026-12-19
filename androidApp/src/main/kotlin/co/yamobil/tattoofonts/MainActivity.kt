package co.yamobil.tattoofonts

import android.content.res.AssetManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        bindAndroidContext(this)
        TattooAssetStore.assets = AssetBytes(assets)
        setContent {
            App()
        }
    }
}

private class AssetBytes(private val assets: AssetManager) : TattooAssets {
    override fun readBytes(path: String): ByteArray? =
        try {
            assets.open(path).use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
}
