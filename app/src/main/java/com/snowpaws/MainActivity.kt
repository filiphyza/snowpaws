package com.snowpaws

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

        val pictures = Catalog.load(this)
        val store = ArtworkStore(this)

        setContent {
            MaterialTheme {
                var openId by rememberSaveable { mutableStateOf<String?>(null) }
                var refresh by remember { mutableIntStateOf(0) }
                var category by rememberSaveable { mutableStateOf("all") }
                val gridState = rememberLazyGridState()
                val open = pictures.firstOrNull { it.id == openId }
                if (open == null) {
                    GalleryScreen(pictures, store, refresh, category, { category = it }, gridState) { openId = it.id }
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
