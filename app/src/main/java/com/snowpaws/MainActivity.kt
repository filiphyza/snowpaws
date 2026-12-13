package com.snowpaws

import android.os.Bundle
import androidx.activity.ComponentActivity
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.snowpaws.data.ArtworkStore
import com.snowpaws.data.Catalog
import com.snowpaws.data.MyPictures
import com.snowpaws.ui.GalleryScreen
import com.snowpaws.ui.PaintScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Full screen: hide system bars so small fingers don't hit them while painting.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val builtIn = Catalog.load(this)
        val store = ArtworkStore(this)
        val mine = MyPictures(this)

        setContent {
            MaterialTheme {
                var openId by rememberSaveable { mutableStateOf<String?>(null) }
                var refresh by remember { mutableIntStateOf(0) }
                var category by rememberSaveable { mutableStateOf("all") }
                var myPictures by remember { mutableStateOf(mine.list()) }
                val pictures = builtIn + myPictures
                val gridState = rememberLazyGridState()
                val scope = rememberCoroutineScope()
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
                    if (uris.isNotEmpty()) scope.launch {
                        val failed = withContext(Dispatchers.IO) {
                            uris.count { uri ->
                                runCatching { mine.add(uri) }.onFailure { Log.w("Snowpaws", "Could not add $uri", it) }.getOrNull() == null
                            }
                        }
                        myPictures = mine.list()
                        if (failed > 0) Toast.makeText(this@MainActivity, if (failed == 1) "A picture could not be opened" else "$failed pictures could not be opened", Toast.LENGTH_LONG).show()
                    }
                }
                val open = pictures.firstOrNull { it.id == openId }
                if (open == null) {
                    GalleryScreen(
                        pictures, store, refresh, category, { category = it }, gridState,
                        onOpen = { openId = it.id },
                        onAdd = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onDelete = { pic ->
                            mine.delete(pic)
                            store.delete(pic.id)
                            myPictures = mine.list()
                        },
                    )
                } else {
                    PaintScreen(open, store) {
                        openId = null
                        refresh++
                    }
                }
            }
        }
    }
}
