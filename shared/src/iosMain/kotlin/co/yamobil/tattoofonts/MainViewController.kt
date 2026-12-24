package co.yamobil.tattoofonts

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    if (TattooAssetStore.assets == null) {
        TattooAssetStore.assets = IosBundleAssets()
    }
    return ComposeUIViewController { App() }
}
