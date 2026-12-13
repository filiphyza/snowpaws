package com.snowpaws.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snowpaws.data.ArtworkStore
import com.snowpaws.data.Picture
import com.snowpaws.paint.LineArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Category(val id: String, val label: String, val color: Color)

private val categories = listOf(
    Category("all", "All pictures", Navy),
    Category("princess", "Snow Princess", Sky),
    Category("kittens", "Kittens", Color(0xFFE8457A)),
    Category("winter", "Winter fun", Color(0xFF1E9E9E)),
    Category("magic", "Magic patterns", Color(0xFF8B6CF0)),
)

private val tints = listOf(0xFFDDEFFF, 0xFFFFE4EC, 0xFFE6E4FF, 0xFFFFF1CC, 0xFFDDF5F2, 0xFFEEE6FF).map { Color(it) }

@Composable
fun GalleryScreen(
    pictures: List<Picture>,
    store: ArtworkStore,
    refreshKey: Int,
    category: String,
    onCategory: (String) -> Unit,
    gridState: LazyGridState,
    onOpen: (Picture) -> Unit,
) {
    val shown = if (category == "all") pictures else pictures.filter { it.category == category }

    Column(Modifier.fillMaxSize().background(Ice).padding(horizontal = 40.dp, vertical = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).chunky(24.dp), contentAlignment = Alignment.Center) { Logo(Modifier.size(56.dp)) }
            Spacer(Modifier.width(18.dp))
            Column {
                Text("Snowpaws", style = TitleStyle.copy(fontSize = 40.sp))
                Text("What shall we color today?", style = LabelStyle.copy(color = Muted, fontSize = 20.sp))
            }
        }
        Spacer(Modifier.height(18.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(categories) { c ->
                val on = c.id == category
                Box(
                    Modifier
                        .height(56.dp)
                        .chunky(28.dp, face = if (on) c.color else Color.White, shadow = if (on) c.color.copy(alpha = 0.45f) else Shadow, depth = 4.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { onCategory(c.id) }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(c.label, style = LabelStyle.copy(color = if (on) Color.White else Navy, fontWeight = FontWeight.ExtraBold))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(300.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
            contentPadding = PaddingValues(bottom = 40.dp),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
        ) {
            items(shown, key = { it.id }) { pic ->
                PictureCard(pic, store, tints[pictures.indexOf(pic) % tints.size], refreshKey) { onOpen(pic) }
            }
        }
    }
}

@Composable
private fun PictureCard(pic: Picture, store: ArtworkStore, tint: Color, refreshKey: Int, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumb: Bitmap? by produceState<Bitmap?>(null, pic.id, refreshKey) {
        value = withContext(Dispatchers.IO) {
            store.loadPreview(pic.id) ?: runCatching { LineArt.renderSource(context, pic, 420) }.getOrNull()
        }
    }
    val done = store.isDone(pic.id)
    Column(
        Modifier
            .fillMaxWidth()
            .chunky(30.dp, depth = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = pic.name },
    ) {
        Box(Modifier.fillMaxWidth().height(210.dp).background(tint), contentAlignment = Alignment.Center) {
            thumb?.let {
                Image(it.asImageBitmap(), null, Modifier.size(190.dp).clip(RoundedCornerShape(16.dp)))
            }
            if (done) {
                Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(38.dp).clip(CircleShape).background(Leaf), contentAlignment = Alignment.Center) {
                    LineIcon(Icon.CHECK, Color.White, Modifier.size(24.dp), 3f)
                }
            } else if (pic.isNew) {
                Text(
                    "NEW",
                    Modifier.align(Alignment.TopEnd).padding(14.dp).clip(RoundedCornerShape(14.dp)).background(Berry).padding(horizontal = 12.dp, vertical = 4.dp),
                    style = LabelStyle.copy(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(pic.name, style = CardTitleStyle, modifier = Modifier.weight(1f), maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (n in 1..3) {
                    val on = n <= pic.level
                    LineIcon(Icon.STAR, if (on) Navy else Color(0xFFC9D3E6), Modifier.size(22.dp), 1.6f, fill = if (on) Sun else Color.White)
                }
            }
        }
    }
}

@Composable
private fun Logo(modifier: Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 60f
        val navy = Navy
        fun o(x: Float, y: Float) = Offset(x * k, y * k)
        val ears = androidx.compose.ui.graphics.Path().apply {
            moveTo(14 * k, 24 * k); lineTo(12 * k, 6 * k); lineTo(26 * k, 16 * k); close()
            moveTo(46 * k, 24 * k); lineTo(48 * k, 6 * k); lineTo(34 * k, 16 * k); close()
        }
        drawPath(ears, Color(0xFFFF8FB1))
        drawPath(ears, navy, style = Stroke(3 * k))
        drawCircle(Color.White, 19 * k, o(30f, 32f))
        drawCircle(navy, 19 * k, o(30f, 32f), style = Stroke(3 * k))
        drawCircle(navy, 2.8f * k, o(23f, 31f))
        drawCircle(navy, 2.8f * k, o(37f, 31f))
        drawLine(Sky, o(50f, 44f), o(50f, 58f), 2.6f * k)
        drawLine(Sky, o(44f, 47f), o(56f, 55f), 2.6f * k)
        drawLine(Sky, o(44f, 55f), o(56f, 47f), 2.6f * k)
    }
}
