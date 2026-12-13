package com.snowpaws.ui

import android.graphics.Bitmap
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.core.content.ContextCompat
import com.snowpaws.data.PhotoSaver
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.snowpaws.data.ArtworkStore
import com.snowpaws.data.Picture
import com.snowpaws.paint.LineArt
import com.snowpaws.paint.PaintColor
import com.snowpaws.paint.PaintEngine
import com.snowpaws.paint.PaintingView
import com.snowpaws.paint.Palette
import com.snowpaws.paint.Sounds
import com.snowpaws.paint.StampShape
import com.snowpaws.paint.Tool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CANVAS_SIZE = 1600

@Composable
fun PaintScreen(picture: Picture, store: ArtworkStore, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var engine by remember { mutableStateOf<PaintEngine?>(null) }
    var tool by remember { mutableStateOf(Tool.CRAYON) }
    var color by remember { mutableStateOf(Palette.byId("m-frost")) }
    var sizeIndex by remember { mutableIntStateOf(Palette.DEFAULT_SIZE) }
    var stamp by remember { mutableStateOf(StampShape.STAR) }
    var version by remember { mutableIntStateOf(0) } // bumps after each change, refreshes undo/redo
    var confirmClear by remember { mutableStateOf(false) }
    var celebrate by remember { mutableStateOf(false) }
    val view = remember { PaintingView(context) }
    val settings = remember { context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE) }
    var soundOn by remember { mutableStateOf(settings.getBoolean("sound", true)) }
    val sounds = remember { Sounds(context) }
    DisposableEffect(Unit) {
        view.sounds = sounds
        onDispose { view.sounds = null; sounds.release() }
    }
    sounds.enabled = soundOn

    // ---- photo of the finished picture
    val flash = remember { Animatable(0f) }
    fun takePhoto() {
        val e = engine ?: return
        sounds.shutter()
        scope.launch { flash.snapTo(1f); flash.animateTo(0f, tween(450)) }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { PhotoSaver.save(context, composite(e, e.size), picture.name) }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) "Saved to Photos!" else "The picture could not be saved", Toast.LENGTH_SHORT).show()
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) takePhoto()
        else Toast.makeText(context, "Allow storage access to save pictures", Toast.LENGTH_LONG).show()
    }
    fun photo() {
        if (PhotoSaver.needsPermission && ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else takePhoto()
    }

    LaunchedEffect(picture.id) {
        val e = withContext(Dispatchers.Default) {
            val art = LineArt.load(context, picture, CANVAS_SIZE)
            PaintEngine(art).also { eng -> store.loadLayer(picture.id)?.let { eng.loadLayer(it); it.recycle() } }
        }
        engine = e
        view.engine = e
    }

    // Keep the engine in step with the controls.
    engine?.let {
        it.tool = tool
        it.color = color
        it.sizeIndex = sizeIndex
        it.stamp = stamp
    }

    fun save() {
        val e = engine ?: return
        store.save(picture.id, e.paintLayer, preview(e))
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, engine) {
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_STOP) save() }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    fun exit() { save(); onExit() }
    BackHandler { if (celebrate) celebrate = false else exit() }

    Box(Modifier.fillMaxSize().background(Ice)) {
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)) {
            // ---- top bar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundButton("Back to pictures", onClick = ::exit) { LineIcon(Icon.HOME, Navy, Modifier.size(30.dp)) }
                Text(picture.name, style = TitleStyle, modifier = Modifier.weight(1f).padding(start = 6.dp), maxLines = 1)
                val e = engine
                version.let { } // read so buttons recompose after changes
                RoundButton("Undo", enabled = e?.canUndo == true, onClick = { e?.undo(); view.invalidate(); version++ }) {
                    LineIcon(Icon.UNDO, Navy, Modifier.size(30.dp))
                }
                RoundButton("Redo", enabled = e?.canRedo == true, onClick = { e?.redo(); view.invalidate(); version++ }) {
                    LineIcon(Icon.REDO, Navy, Modifier.size(30.dp))
                }
                RoundButton("Save a photo of the picture", onClick = ::photo) {
                    LineIcon(Icon.CAMERA, Navy, Modifier.size(30.dp))
                }
                RoundButton(if (soundOn) "Sound is on" else "Sound is off", onClick = {
                    soundOn = !soundOn
                    settings.edit().putBoolean("sound", soundOn).apply()
                }) {
                    LineIcon(if (soundOn) Icon.SOUND_ON else Icon.SOUND_OFF, if (soundOn) Navy else Muted, Modifier.size(30.dp))
                }
                RoundButton("Start over", onClick = { confirmClear = true }) { LineIcon(Icon.TRASH, Muted, Modifier.size(28.dp), 2.4f) }
                Row(
                    Modifier
                        .height(64.dp)
                        .chunky(32.dp, face = Leaf, shadow = LeafDark)
                        .clip(RoundedCornerShape(32.dp))
                        .clickable {
                            save(); store.markDone(picture.id); celebrate = true
                        }
                        .padding(horizontal = 26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LineIcon(Icon.CHECK, Color.White, Modifier.size(28.dp), 3f)
                    Text("Done!", style = CardTitleStyle.copy(color = Color.White))
                }
            }
            Spacer(Modifier.height(16.dp))
            // ---- canvas | colors | tools
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().chunky(36.dp, depth = 8.dp).clip(RoundedCornerShape(36.dp))) {
                    AndroidView(
                        factory = { view.apply { onChanged = { version++ } } },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (flash.value > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flash.value)))
                    if (engine == null) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Sky)
                    Box(
                        Modifier.align(Alignment.BottomStart).padding(16.dp).size(48.dp).clip(CircleShape).background(Color(0xFFF2F7FD))
                            .clickable { view.resetZoom() }
                            .semantics { contentDescription = "Fit picture to screen" },
                        contentAlignment = Alignment.Center,
                    ) { LineIcon(Icon.ZOOM_RESET, Muted, Modifier.size(24.dp)) }
                }
                ColorShelf(tool, color, sizeIndex, stamp, onColor = { color = it }, onSize = { sizeIndex = it }, onStamp = { stamp = it })
                ToolsPanel(tool, brushFor(color), sizeIndex, onTool = { tool = it }, onSize = { sizeIndex = it })
            }
        }

        if (confirmClear) {
            Dialog(
                title = "Start this picture again?",
                yes = "Yes, start over",
                no = "Keep it",
                onYes = { engine?.clearAll(); view.invalidate(); version++; confirmClear = false },
                onNo = { confirmClear = false },
            )
        }
        if (celebrate) {
            Dialog(
                title = "Beautiful!",
                yes = "Back to pictures",
                no = "Keep coloring",
                onYes = { celebrate = false; exit() },
                onNo = { celebrate = false },
                stars = true,
                extra = {
                    Row(
                        Modifier.height(56.dp).chunky(28.dp, face = SkyPale).clip(RoundedCornerShape(28.dp))
                            .clickable { photo() }.padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LineIcon(Icon.CAMERA, Navy, Modifier.size(28.dp))
                        Text("Save a photo", style = LabelStyle.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp))
                    }
                },
            )
        }
    }
}

/** Composite of white page + paint + outlines, for the gallery thumbnail. */
private fun preview(e: PaintEngine): Bitmap = composite(e, 420)

/** White page + paint + outlines at [s] x [s] pixels. */
private fun composite(e: PaintEngine, s: Int): Bitmap {
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(android.graphics.Color.WHITE)
    val p = AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG)
    val dst = Rect(0, 0, s, s)
    c.drawBitmap(e.paintLayer, null, dst, p)
    c.drawBitmap(e.art.lineLayer, null, dst, p)
    return bmp
}

@Composable
private fun RoundButton(label: String, enabled: Boolean = true, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .chunky(32.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.then(if (enabled) Modifier else Modifier.background(Color.White.copy(alpha = 0.0f)))) { content() }
        if (!enabled) Box(Modifier.size(64.dp).background(Color.White.copy(alpha = 0.6f)))
    }
}

// ------------------------------------------------------------------ colors column

private sealed interface ShelfEntry {
    data class Header(val label: String) : ShelfEntry
    data class ColorItem(val color: PaintColor) : ShelfEntry
    data class StampItem(val stamp: StampShape) : ShelfEntry
    data class EraserItem(val index: Int) : ShelfEntry
}

@Composable
private fun ColorShelf(
    tool: Tool,
    color: PaintColor,
    sizeIndex: Int,
    stamp: StampShape,
    onColor: (PaintColor) -> Unit,
    onSize: (Int) -> Unit,
    onStamp: (StampShape) -> Unit,
) {
    val entries: List<ShelfEntry> = remember(tool) {
        when (tool) {
            Tool.STAMP -> StampShape.entries.map { ShelfEntry.StampItem(it) }
            Tool.ERASER -> Palette.sizes.indices.map { ShelfEntry.EraserItem(it) }
            else -> listOf<ShelfEntry>(ShelfEntry.Header("Magic")) +
                Palette.magic.map { ShelfEntry.ColorItem(it) } +
                ShelfEntry.Header("Colors") +
                Palette.plain.map { ShelfEntry.ColorItem(it) }
        }
    }
    Box(
        Modifier
            .width(170.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(32.dp))
            .background(Shelf)
            .border(BorderStroke(3.dp, Color(0xFFD6E6F7)), RoundedCornerShape(32.dp)),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 28.dp, end = 8.dp, top = 16.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(entries) { entry ->
                when (entry) {
                    is ShelfEntry.Header -> Row(Modifier.padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LineIcon(Icon.STAR, Navy, Modifier.size(18.dp), 1.6f, fill = Sun)
                        Spacer(Modifier.width(6.dp))
                        Text(entry.label, style = LabelStyle.copy(color = Muted, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp))
                    }
                    is ShelfEntry.ColorItem -> ShelfSlot(entry.color.name, entry.color.id == color.id, { onColor(entry.color) }) {
                        ShelfItemArt(tool, brushFor(entry.color), Modifier.size(124.dp, 42.dp))
                    }
                    is ShelfEntry.StampItem -> ShelfSlot(entry.stamp.label, entry.stamp == stamp, { onStamp(entry.stamp) }) {
                        Box(Modifier.size(124.dp, 42.dp), contentAlignment = Alignment.Center) {
                            StampArt(entry.stamp, Modifier.size(42.dp))
                        }
                    }
                    is ShelfEntry.EraserItem -> ShelfSlot(listOf("Small", "Medium", "Big", "Huge")[entry.index] + " eraser", entry.index == sizeIndex, { onSize(entry.index) }) {
                        EraserSizeArt(entry.index, Modifier.size(124.dp, 42.dp))
                    }
                }
            }
        }
        // fade + arrow hint that the column scrolls
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(76.dp)
                .background(Brush.verticalGradient(listOf(Shelf.copy(alpha = 0f), Shelf, Shelf))),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(Modifier.padding(bottom = 10.dp).size(40.dp, 28.dp).chunky(14.dp, depth = 2.dp), contentAlignment = Alignment.Center) {
                LineIcon(Icon.CHEVRON_DOWN, Muted, Modifier.size(20.dp), 3f)
            }
        }
    }
}

@Composable
private fun ShelfSlot(label: String, selected: Boolean, onClick: () -> Unit, art: @Composable () -> Unit) {
    val shift: Dp by animateDpAsState(if (selected) (-18).dp else 0.dp, label = "slide")
    val shape = RoundedCornerShape(topStart = 25.dp, bottomStart = 25.dp, topEnd = 12.dp, bottomEnd = 12.dp)
    Box(
        Modifier
            .offset(x = shift)
            .size(132.dp, 50.dp)
            .then(if (selected) Modifier.chunky(25.dp, depth = 4.dp).border(3.dp, Sky, shape) else Modifier)
            .clip(shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected; role = Role.Button }
            .padding(start = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) { art() }
}

// ------------------------------------------------------------------ tools panel

@Composable
private fun ToolsPanel(tool: Tool, tint: Brush, sizeIndex: Int, onTool: (Tool) -> Unit, onSize: (Int) -> Unit) {
    Column(
        Modifier
            .width(96.dp)
            .fillMaxHeight()
            .chunky(32.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Tool.entries.forEach { t ->
            val on = t == tool
            Box(
                Modifier
                    .size(78.dp, 64.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (on) SkyPale else Color.Transparent)
                    .border(3.dp, if (on) Sky else Color.Transparent, RoundedCornerShape(22.dp))
                    .clickable { onTool(t) }
                    .semantics { contentDescription = t.label; selected = on; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                ToolIcon(t, if (t == Tool.ERASER) SolidColor(Color.White) else tint, Modifier.size(if (on) 52.dp else 48.dp))
            }
        }
        Box(Modifier.padding(vertical = 4.dp).size(56.dp, 3.dp).background(Color(0xFFE2ECF8)))
        listOf(8.dp, 14.dp, 22.dp, 32.dp).forEachIndexed { i, d ->
            Box(
                Modifier
                    .size(58.dp, 44.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(3.dp, if (i == sizeIndex) Sky else Color.Transparent, RoundedCornerShape(24.dp))
                    .clickable { onSize(i) }
                    .semantics { contentDescription = listOf("Thin", "Medium", "Thick", "Huge")[i] + " line"; selected = i == sizeIndex },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(d).clip(CircleShape).background(Navy)) }
        }
    }
}

// ------------------------------------------------------------------ dialog

@Composable
private fun Dialog(
    title: String, yes: String, no: String, onYes: () -> Unit, onNo: () -> Unit,
    stars: Boolean = false, extra: (@Composable () -> Unit)? = null,
) {
    Box(
        Modifier.fillMaxSize().background(Navy.copy(alpha = 0.45f)).clickable(onClick = onNo),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.width(520.dp).chunky(36.dp, depth = 8.dp).clickable(enabled = false) {}.padding(36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            if (stars) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                LineIcon(Icon.STAR, Navy, Modifier.size(56.dp), 1.4f, fill = Color(0xFFFF8FB1))
                LineIcon(Icon.STAR, Navy, Modifier.size(84.dp), 1.2f, fill = Sun)
                LineIcon(Icon.STAR, Navy, Modifier.size(56.dp), 1.4f, fill = Color(0xFF7FC8F8))
            }
            Text(title, style = TitleStyle.copy(fontSize = 34.sp))
            extra?.invoke()
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.height(64.dp).chunky(32.dp, face = Color.White).border(3.dp, Shadow, RoundedCornerShape(32.dp))
                        .clip(RoundedCornerShape(32.dp)).clickable(onClick = onNo).padding(horizontal = 26.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(no, style = LabelStyle.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)) }
                Box(
                    Modifier.height(64.dp).chunky(32.dp, face = Sun, shadow = SunDark)
                        .clip(RoundedCornerShape(32.dp)).clickable(onClick = onYes).padding(horizontal = 26.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(yes, style = LabelStyle.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)) }
            }
        }
    }
}
