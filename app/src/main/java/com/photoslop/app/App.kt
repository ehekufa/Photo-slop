package com.photoslop.app

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.photoslop.app.data.ProjectStore
import com.photoslop.app.data.StickerStore
import com.photoslop.app.data.Store
import com.photoslop.app.data.WallpaperStore
import com.photoslop.app.model.AppSettings
import com.photoslop.app.model.BrushPreset
import com.photoslop.app.model.Lang
import com.photoslop.app.model.ProjectMeta
import com.photoslop.app.model.WallpaperScreen
import com.photoslop.app.model.stringsFor
import com.photoslop.app.ui.BuiltInThemes
import com.photoslop.app.ui.EditorScreen
import com.photoslop.app.ui.GalleryScreen
import com.photoslop.app.ui.LocalStrings
import com.photoslop.app.ui.MenuScreen
import com.photoslop.app.ui.PhotoSlopTheme
import com.photoslop.app.ui.SettingsScreen
import com.photoslop.app.ui.ThemeSpec

class AppState(context: Context) {
    val store = Store(context)
    val projectStore = ProjectStore(context)
    val stickerStore = StickerStore(context)
    val wallpaperStore = WallpaperStore(context)

    private val resolver: ContentResolver = context.applicationContext.contentResolver

    var wallpaperVersion by mutableIntStateOf(0)
        private set

    var lang by mutableStateOf(store.lang)
        private set
    var theme by mutableStateOf(store.resolveTheme())
        private set
    var customThemes by mutableStateOf(store.customThemes)
        private set
    var settings by mutableStateOf(store.settings)
        private set
    var brushes by mutableStateOf(store.brushes)
        private set

    val allThemes: List<ThemeSpec> get() = BuiltInThemes + customThemes

    fun changeLang(value: Lang) {
        store.lang = value
        lang = value
    }

    fun applyTheme(value: ThemeSpec) {
        store.themeId = value.id
        theme = value
    }

    fun saveTheme(value: ThemeSpec) {
        store.saveTheme(value)
        customThemes = store.customThemes
        theme = value
    }

    fun deleteTheme(id: String) {
        store.deleteTheme(id)
        customThemes = store.customThemes
        theme = store.resolveTheme()
    }

    fun updateSettings(value: AppSettings) {
        store.settings = value
        settings = value
    }

    fun setWallpaper(screen: WallpaperScreen, uri: Uri): Boolean {
        val saved = wallpaperStore.save(screen, uri, resolver)
        if (saved) wallpaperVersion++
        return saved
    }

    fun setWallpaperBytes(screen: WallpaperScreen, bytes: ByteArray): Boolean {
        val saved = wallpaperStore.saveBytes(screen, bytes)
        if (saved) wallpaperVersion++
        return saved
    }

    fun clearWallpaper(screen: WallpaperScreen) {
        wallpaperStore.clear(screen)
        wallpaperVersion++
    }

    fun saveBrush(value: BrushPreset) {
        store.saveBrush(value)
        brushes = store.brushes
    }

    fun deleteBrush(id: String) {
        store.deleteBrush(id)
        brushes = store.brushes
    }

    fun defaultCanvasName(): String = stringsFor(lang).defaultProjectName(projectStore.list().size + 1)
}

sealed interface Screen {
    data object Menu : Screen
    data object Gallery : Screen
    data object Settings : Screen
    data class Editor(val meta: ProjectMeta) : Screen
}

@Composable
fun PhotoSlopApp() {
    val context = LocalContext.current
    val app = remember { AppState(context.applicationContext) }
    val strings = remember(app.lang) { stringsFor(app.lang) }
    val view = LocalView.current

    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !app.theme.dark
            controller.isAppearanceLightNavigationBars = !app.theme.dark
        }
    }

    PhotoSlopTheme(app.theme) {
        CompositionLocalProvider(LocalStrings provides strings) {
            var screen by remember { mutableStateOf<Screen>(Screen.Menu) }
            var galleryRefresh by remember { mutableStateOf(0) }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when (val current = screen) {
                    Screen.Menu -> MenuScreen(
                        app = app,
                        onDraw = { screen = Screen.Gallery },
                        onSettings = { screen = Screen.Settings }
                    )

                    Screen.Gallery -> GalleryScreen(
                        app = app,
                        refreshKey = galleryRefresh,
                        onBack = { screen = Screen.Menu },
                        onOpen = { meta -> screen = Screen.Editor(meta) }
                    )

                    Screen.Settings -> SettingsScreen(
                        app = app,
                        onBack = { screen = Screen.Menu }
                    )

                    is Screen.Editor -> EditorScreen(
                        app = app,
                        meta = current.meta,
                        onExit = {
                            galleryRefresh++
                            screen = Screen.Gallery
                        }
                    )
                }
            }
        }
    }
}
