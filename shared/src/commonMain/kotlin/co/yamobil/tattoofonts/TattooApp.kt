package co.yamobil.tattoofonts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Paper = Color(0.9f, 0.9f, 0.9f)
private val Ink = Color.Black
private val Bar = Color(23, 23, 26)
private val NameBlue = Color(6, 90, 163)
private val Version = "3.0.0"
private const val DefaultFont = "alba"

private enum class Screen { Splash, Main, Fonts, Fullscreen, Multiline, About }

private enum class Ask { None, Export, Exported }

@Composable
fun TattooApp() {
    val assets = TattooAssetStore.assets
    if (assets == null) {
        Box(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.Center) {
            Text("Fonts are not loaded.")
        }
        return
    }
    val catalog = remember(assets) {
        parseCatalog(assets.readBytes("fonts/catalog.txt")?.decodeToString().orEmpty())
    }
    var screen by remember { mutableStateOf(Screen.Splash) }
    var forward by remember { mutableStateOf(true) }
    var phrase by remember { mutableStateOf("Hello Tatto!") }
    var fontName by remember {
        mutableStateOf(catalog.firstOrNull { it.name == DefaultFont }?.name ?: catalog.firstOrNull()?.name.orEmpty())
    }
    var textSize by remember { mutableFloatStateOf(72f) }
    fun go(next: Screen, toTheLeft: Boolean) {
        forward = toTheLeft
        screen = next
    }
    val face = catalog.firstOrNull { it.name == fontName } ?: catalog.firstOrNull()
    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (forward) {
                slideInHorizontally(tween(400)) { it } togetherWith slideOutHorizontally(tween(400)) { -it / 3 }
            } else {
                slideInHorizontally(tween(400)) { -it } togetherWith slideOutHorizontally(tween(400)) { it / 3 }
            }
        },
    ) { current ->
        when (current) {
            Screen.Splash -> SplashScreen { go(Screen.Main, true) }
            Screen.Main -> MainScreen(
                phrase, face, textSize,
                onPhrase = { phrase = it },
                onSize = { textSize = it },
                onFonts = { go(Screen.Fonts, true) },
                onFull = { go(Screen.Fullscreen, true) },
                onMulti = { go(Screen.Multiline, true) },
                onAbout = { go(Screen.About, true) },
            )
            Screen.Fonts -> FontsScreen(
                catalog, phrase,
                onPick = { fontName = it; go(Screen.Main, false) },
                onBack = { go(Screen.Main, false) },
            )
            Screen.Fullscreen -> FullscreenScreen(phrase, face, textSize) { go(Screen.Main, false) }
            Screen.Multiline -> MultilineScreen(phrase) { phrase = it; go(Screen.Main, false) }
            Screen.About -> AboutScreen { go(Screen.Main, false) }
        }
    }
}

@Composable
private fun SplashScreen(onDone: () -> Unit) {
    val logo = rememberAsset("logo")
    LaunchedEffect(Unit) {
        delay(2000)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (logo != null) Image(logo, contentDescription = "yaMobil", modifier = Modifier.size(200.dp))
            Text("yaMobil.co", color = Color(0.4f, 0.4f, 0.4f), fontSize = 20.sp)
        }
    }
}

@Composable
private fun MainScreen(
    phrase: String,
    face: FaceFont?,
    textSize: Float,
    onPhrase: (String) -> Unit,
    onSize: (Float) -> Unit,
    onFonts: () -> Unit,
    onFull: () -> Unit,
    onMulti: () -> Unit,
    onAbout: () -> Unit,
) {
    val bg = rememberAsset("bg")
    var slider by remember { mutableFloatStateOf(((textSize - 28f) / 112f).coerceIn(0f, 1f)) }
    var ask by remember { mutableStateOf(Ask.None) }
    Box(Modifier.fillMaxSize().background(Paper)) {
        if (bg != null) {
            Image(bg, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        }
        Toolbar("Tattoo Fonts 2")
        DarkButton("About", Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 10.dp, end = 10.dp).width(60.dp), onAbout)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 70.dp, bottom = 200.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = phrase,
                    onValueChange = onPhrase,
                    singleLine = true,
                    textStyle = TextStyle(color = Ink, fontSize = 16.sp),
                    cursorBrush = SolidColor(Ink),
                    modifier = Modifier.width(240.dp).height(30.dp).background(Color.White).border(1.dp, Ink).padding(horizontal = 6.dp, vertical = 4.dp),
                )
                DarkButton("OK", Modifier.padding(start = 8.dp).width(45.dp)) {}
            }
            Text(
                "multiline text",
                color = Color.Blue,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp).clickable(onClick = onMulti).align(Alignment.Start).padding(start = 24.dp),
            )
            SketchText(phrase, face, textSize.sp, Modifier.padding(top = 8.dp).fillMaxWidth().weight(1f))
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Slider(
                value = slider,
                onValueChange = { slider = it },
                onValueChangeFinished = { onSize(28f + slider * 112f) },
                modifier = Modifier.fillMaxWidth(0.8f),
            )
            OutlineButton("Fullscreen     >", onFull)
            OutlineButton("Fonts List     >", onFonts)
            OutlineButton("Export") { ask = Ask.Export }
        }
        ExportDialogs(ask, onAsk = { ask = it }) {
            val chosen = face ?: return@ExportDialogs false
            saveSketch(chosen.file, phrase, textSize * 2f)
        }
    }
}

@Composable
private fun FontsScreen(catalog: List<FaceFont>, phrase: String, onPick: (String) -> Unit, onBack: () -> Unit) {
    val bg = rememberAsset("bg")
    val sample = phrase.lineSequence().firstOrNull().orEmpty().ifBlank { "Hello Tatto!" }
    Box(Modifier.fillMaxSize().background(Paper)) {
        if (bg != null) Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        Toolbar("Fonts List")
        DarkButton("Back", Modifier.statusBarsPadding().padding(top = 10.dp, start = 10.dp).width(60.dp), onBack)
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 50.dp)) {
            items(catalog, key = { it.file }) { face ->
                Row(
                    Modifier.fillMaxWidth().height(52.dp).background(Color.White.copy(alpha = 0.9f)).clipToBounds().clickable { onPick(face.name) }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        sample,
                        fontFamily = remember(face.file) { fontFamily(face.file) },
                        fontSize = 20.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Ink,
                        modifier = Modifier.weight(1f).clipToBounds(),
                    )
                    Text(face.name, color = NameBlue, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
                    Text(">", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun FullscreenScreen(phrase: String, face: FaceFont?, textSize: Float, onBack: () -> Unit) {
    val bg = rememberAsset("bg2")
    var chrome by remember { mutableStateOf(true) }
    var ask by remember { mutableStateOf(Ask.None) }
    LaunchedEffect(Unit) {
        delay(350)
        chrome = false
    }
    Box(Modifier.fillMaxSize().background(Paper).clickable { chrome = !chrome }) {
        if (bg != null) Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        Box(Modifier.fillMaxSize().fullScreenSketch(), contentAlignment = Alignment.Center) {
            SketchText(phrase, face, (textSize * 1.15f).sp, Modifier.fillMaxWidth())
        }
        if (chrome) {
            Toolbar("Fullscreen")
            DarkButton("Back", Modifier.statusBarsPadding().padding(10.dp).width(60.dp), onBack)
            DarkButton("Export", Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(10.dp).width(60.dp)) { ask = Ask.Export }
        }
        ExportDialogs(ask, onAsk = { ask = it }) {
            val chosen = face ?: return@ExportDialogs false
            saveSketch(chosen.file, phrase, textSize * 3f)
        }
    }
}

private fun Modifier.fullScreenSketch(): Modifier = layout { measurable, constraints ->
    val swapped = constraints.copy(
        minWidth = constraints.minHeight,
        maxWidth = constraints.maxHeight,
        minHeight = constraints.minWidth,
        maxHeight = constraints.maxWidth,
    )
    val placeable = measurable.measure(swapped)
    val layoutWidth = constraints.maxWidth
    val layoutHeight = constraints.maxHeight
    layout(layoutWidth, layoutHeight) {
        placeable.place(
            (layoutWidth - placeable.width) / 2,
            (layoutHeight - placeable.height) / 2,
        )
    }
}.rotate(-90f)

@Composable
private fun MultilineScreen(phrase: String, onDone: (String) -> Unit) {
    var draft by remember { mutableStateOf(phrase) }
    val bg = rememberAsset("bg")
    Box(Modifier.fillMaxSize().background(Paper)) {
        if (bg != null) Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        Toolbar("Input Text")
        DarkButton("Back", Modifier.statusBarsPadding().padding(10.dp).width(60.dp)) { onDone(draft) }
        DarkButton("OK", Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(10.dp).width(60.dp)) { onDone(draft) }
        BasicTextField(
            value = draft,
            onValueChange = { draft = it },
            textStyle = TextStyle(color = Ink, fontSize = 18.sp),
            cursorBrush = SolidColor(Ink),
            modifier = Modifier.align(Alignment.Center).width(280.dp).height(140.dp).background(Color.White).border(1.dp, Ink).padding(8.dp),
        )
    }
}

@Composable
private fun AboutScreen(onClose: () -> Unit) {
    val bg = rememberAsset("bg")
    val logo = rememberAsset("logo")
    val mark = rememberAsset("f")
    Box(Modifier.fillMaxSize().background(Paper)) {
        if (bg != null) Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        Toolbar("About")
        DarkButton("Back", Modifier.statusBarsPadding().padding(10.dp).width(60.dp), onClose)
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (logo != null) Image(logo, null, Modifier.size(100.dp))
            Text("yaMobil.co", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (mark != null) Image(mark, null, Modifier.padding(top = 12.dp).size(100.dp))
            Text("Tattoo Fonts v$Version", fontWeight = FontWeight.Bold, fontSize = 25.sp, modifier = Modifier.padding(top = 24.dp))
            Text("Design your own text tattoo", fontSize = 20.sp)
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            OutlineButton("Rate this app") { openStoreListing() }
            OutlineButton("Close", onClose)
        }
    }
}

@Composable
private fun SketchText(text: String, face: FaceFont?, size: TextUnit, modifier: Modifier) {
    val family = if (face == null) FontFamily.Default else remember(face.file) { fontFamily(face.file) }
    var drawSize by remember(size, text, face?.file) { mutableStateOf(size) }
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            text.ifBlank { " " },
            fontFamily = family,
            fontSize = drawSize,
            color = Ink,
            textAlign = TextAlign.Center,
            lineHeight = drawSize * 1.05f,
            softWrap = true,
            onTextLayout = { result ->
                if ((result.didOverflowHeight || result.didOverflowWidth) && drawSize.value > 18f) {
                    drawSize = (drawSize.value * 0.92f).sp
                }
            },
        )
    }
}

@Composable
private fun Toolbar(title: String) {
    Box(
        Modifier.fillMaxWidth().background(Bar).statusBarsPadding().height(50.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DarkButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(30.dp).background(Color(23, 23, 23)).border(1.dp, Color.Gray).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun OutlineButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(top = 8.dp).width(155.dp).height(30.dp).background(Color.White).border(1.dp, Ink).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Ink, fontSize = 14.sp)
    }
}

@Composable
private fun ExportDialogs(ask: Ask, onAsk: (Ask) -> Unit, export: () -> Boolean) {
    if (ask == Ask.Export) {
        AlertDialog(
            onDismissRequest = { onAsk(Ask.None) },
            title = { Text("Tattoo") },
            text = { Text("Export tattoo sketch to phone memory?") },
            confirmButton = {
                TextButton(onClick = { onAsk(if (export()) Ask.Exported else Ask.None) }) { Text("Export") }
            },
            dismissButton = { TextButton(onClick = { onAsk(Ask.None) }) { Text("Cancel") } },
        )
    }
    if (ask == Ask.Exported) {
        AlertDialog(
            onDismissRequest = { onAsk(Ask.None) },
            title = { Text("Tattoo") },
            text = { Text("Tattoo sketch was exported successfully") },
            confirmButton = { TextButton(onClick = { onAsk(Ask.None) }) { Text("OK") } },
        )
    }
}

@Composable
private fun rememberAsset(name: String): ImageBitmap? {
    val assets = TattooAssetStore.assets ?: return null
    return remember(name) {
        sequenceOf("$name@4x.png", "$name@2x.png", "$name.png")
            .firstNotNullOfOrNull { assets.readBytes(it) }
            ?.let { decodeImage(it) }
    }
}
