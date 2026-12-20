package com.photoslop.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.photoslop.app.AppState
import com.photoslop.app.data.ThemeShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.photoslop.app.R
import com.photoslop.app.model.BackgroundPattern
import com.photoslop.app.model.Lang
import com.photoslop.app.model.WallpaperScreen
import com.photoslop.app.model.newId
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(app: AppState, onBack: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    var showThemeEditor by remember { mutableStateOf(false) }
    var showPasteTheme by remember { mutableStateOf(false) }
    var pasteThemeText by remember { mutableStateOf("") }
    var wallpaperTarget by remember { mutableStateOf<WallpaperScreen?>(null) }
    val context = LocalContext.current
    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val target = wallpaperTarget
        if (uri != null && target != null) {
            val saved = app.setWallpaper(target, uri)
            Toast.makeText(
                context,
                if (saved) strings.wallpaperDone else strings.wallpaperFailed,
                Toast.LENGTH_SHORT
            ).show()
        }
        wallpaperTarget = null
    }
    val scope = rememberCoroutineScope()

    fun applyThemePayload(payload: ThemeShare.Payload) {
        app.saveTheme(payload.theme)
        app.updateSettings(
            app.settings.copy(
                wallpaperDim = payload.dim,
                wallpaperBlur = payload.blur,
                wallpaperPattern = payload.pattern
            )
        )
        payload.wallpapers.forEach { (screen, bytes) ->
            app.setWallpaperBytes(screen, bytes)
        }
    }

    val themeExport = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            val theme = app.theme
            val settings = app.settings
            val wallpapers = WallpaperScreen.entries.associateWith { app.wallpaperStore.file(it) }
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    ThemeShare.write(resolver, uri, theme, settings, wallpapers)
                }
                val size = if (ok) {
                    withContext(Dispatchers.IO) { ThemeShare.documentSize(resolver, uri) }
                } else {
                    0L
                }
                Toast.makeText(
                    context,
                    if (ok) "${strings.themeExported} · ${(size / 1024).coerceAtLeast(1)} KB"
                    else strings.themeExportFailed,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val themeImport = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            scope.launch {
                val size = withContext(Dispatchers.IO) { ThemeShare.documentSize(resolver, uri) }
                if (size == 0L) {
                    Toast.makeText(context, strings.themeFileEmpty, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val payload = withContext(Dispatchers.IO) { ThemeShare.read(resolver, uri) }
                if (payload == null) {
                    Toast.makeText(context, strings.themeShareFailed, Toast.LENGTH_SHORT).show()
                } else {
                    applyThemePayload(payload)
                    Toast.makeText(context, strings.themeImported, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val wallpaperFiles = remember(app.wallpaperVersion) {
        WallpaperScreen.entries.associateWith { app.wallpaperStore.has(it) }
    }
    var editingTheme by remember { mutableStateOf<ThemeSpec?>(null) }
    var deleteThemeTarget by remember { mutableStateOf<ThemeSpec?>(null) }

    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(theme.bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_back),
                    contentDescription = strings.close,
                    tint = theme.text
                )
            }
            Column {
                Text(
                    strings.settings,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.text
                )
                Text(
                    strings.settingsSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsCard(
                title = strings.language,
                subtitle = strings.languageHint,
                icon = R.drawable.ic_globe
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LanguageButton(
                        code = "RU",
                        label = "Русский",
                        selected = app.lang == Lang.RU,
                        modifier = Modifier.weight(1f)
                    ) { app.changeLang(Lang.RU) }
                    LanguageButton(
                        code = "EN",
                        label = "English",
                        selected = app.lang == Lang.EN,
                        modifier = Modifier.weight(1f)
                    ) { app.changeLang(Lang.EN) }
                }
            }

            SettingsCard(
                title = strings.themeTitle,
                subtitle = strings.themeHint,
                icon = R.drawable.ic_palette
            ) {
                app.allThemes.chunked(2).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { spec ->
                            ThemeCard(
                                spec = spec,
                                lang = app.lang,
                                selected = app.theme.id == spec.id,
                                custom = app.customThemes.any { it.id == spec.id },
                                modifier = Modifier.weight(1f),
                                onClick = { app.applyTheme(spec) },
                                onDelete = { deleteThemeTarget = spec }
                            )
                        }
                        if (row.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (app.customThemes.any { it.id == app.theme.id }) {
                    TextButton(
                        onClick = {
                            editingTheme = app.theme
                            showThemeEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_pencil),
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = theme.text
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.editTheme, color = theme.text)
                    }
                }
                Button(
                    onClick = {
                        editingTheme = null
                        showThemeEditor = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent.copy(alpha = 0.16f),
                        contentColor = theme.accent
                    )
                ) {
                    Icon(
                        painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.createTheme, fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            val json = ThemeShare.toJson(
                                theme = app.theme,
                                settings = app.settings,
                                includeWallpapers = false
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, strings.shareTheme)
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(intent, strings.shareTheme)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.shareTheme, color = theme.accent)
                    }
                    TextButton(
                        onClick = { themeExport.launch("photoslop-theme.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.exportToFile, color = theme.accent)
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            themeImport.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.importTheme, color = theme.accent)
                    }
                    TextButton(
                        onClick = { showPasteTheme = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.pasteTheme, color = theme.accent)
                    }
                }
            }

            SettingsCard(
                title = strings.wallpapers,
                subtitle = strings.wallpapersHint,
                icon = R.drawable.ic_photo
            ) {
                val screens = listOf(
                    WallpaperScreen.MENU to strings.wallpaperMenu,
                    WallpaperScreen.GALLERY to strings.wallpaperGallery,
                    WallpaperScreen.EDITOR to strings.wallpaperEditor
                )
                screens.forEach { (screen, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.text,
                            modifier = Modifier.weight(1f)
                        )
                        if (wallpaperFiles[screen] == true) {
                            IconButton(onClick = { app.clearWallpaper(screen) }) {
                                Icon(
                                    painterResource(R.drawable.ic_trash),
                                    contentDescription = strings.wallpaperClear,
                                    tint = theme.muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                wallpaperTarget = screen
                                wallpaperPicker.launch("image/*")
                            }
                        ) {
                            Text(strings.wallpaperPick, color = theme.accent)
                        }
                    }
                }

                SliderRow(
                    label = strings.wallpaperDim,
                    value = app.settings.wallpaperDim,
                    valueText = percentText(app.settings.wallpaperDim),
                    range = 0f..0.85f
                ) { value ->
                    app.updateSettings(app.settings.copy(wallpaperDim = value))
                }

                SliderRow(
                    label = strings.wallpaperBlur,
                    value = app.settings.wallpaperBlur,
                    valueText = "${app.settings.wallpaperBlur.roundToInt()}",
                    range = 0f..24f
                ) { value ->
                    app.updateSettings(app.settings.copy(wallpaperBlur = value))
                }
                Text(
                    strings.wallpaperBlurHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )

                Text(
                    strings.wallpaperPattern,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.text
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val patterns = listOf(
                        BackgroundPattern.NONE to strings.patternNone,
                        BackgroundPattern.HEARTS to strings.patternHearts,
                        BackgroundPattern.STARS to strings.patternStars,
                        BackgroundPattern.GRID to strings.patternGrid
                    )
                    patterns.forEach { (pattern, label) ->
                        SelectChip(
                            label = label,
                            selected = app.settings.wallpaperPattern == pattern,
                            onClick = {
                                app.updateSettings(app.settings.copy(wallpaperPattern = pattern))
                            }
                        )
                    }
                }
            }

            SettingsCard(
                title = strings.drawing,
                subtitle = strings.drawingHint,
                icon = R.drawable.ic_brush
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        strings.smoothing,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.text
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        percentText(app.settings.smoothing),
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.muted
                    )
                }
                Slider(
                    value = app.settings.smoothing.coerceIn(0f, 0.9f),
                    onValueChange = {
                        app.updateSettings(app.settings.copy(smoothing = it))
                    },
                    valueRange = 0f..0.9f,
                    modifier = Modifier.fillMaxWidth()
                )
                SwitchRow(
                    title = strings.autosave,
                    subtitle = strings.autosaveHint,
                    checked = app.settings.autosave
                ) {
                    app.updateSettings(app.settings.copy(autosave = it))
                }
                SwitchRow(
                    title = strings.checker,
                    subtitle = strings.checkerHint,
                    checked = app.settings.checker
                ) {
                    app.updateSettings(app.settings.copy(checker = it))
                }
                SwitchRow(
                    title = strings.tips,
                    subtitle = strings.tipsHint,
                    checked = app.settings.tips
                ) {
                    app.updateSettings(app.settings.copy(tips = it))
                }
                SwitchRow(
                    title = strings.sounds,
                    subtitle = strings.soundsHint,
                    checked = app.settings.sounds
                ) {
                    app.updateSettings(app.settings.copy(sounds = it))
                }
            }

            SettingsCard(
                title = strings.aboutTitle,
                subtitle = "Photo Slop · v1.0",
                icon = R.drawable.ic_sparkles
            ) {
                Text(
                    strings.aboutText,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.muted
                )
                Text(
                    "Kotlin · Jetpack Compose · Android",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted.copy(alpha = 0.8f)
                )
            }
        }
    }

    if (showThemeEditor) {
        ThemeEditorDialog(
            app = app,
            existing = editingTheme,
            onDismiss = { showThemeEditor = false }
        )
    }

    if (showPasteTheme) {
        AppDialog(
            title = strings.pasteTheme,
            onDismiss = { showPasteTheme = false },
            footer = {
                TextButton(onClick = { showPasteTheme = false }) {
                    Text(strings.cancel, color = theme.muted)
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        val payload = ThemeShare.parse(pasteThemeText)
                        if (payload == null) {
                            Toast.makeText(
                                context,
                                strings.themeShareFailed,
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            applyThemePayload(payload)
                            Toast.makeText(context, strings.themeImported, Toast.LENGTH_SHORT)
                                .show()
                            showPasteTheme = false
                            pasteThemeText = ""
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent,
                        contentColor = theme.bg
                    )
                ) {
                    Text(strings.themeApply, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            OutlinedTextField(
                value = pasteThemeText,
                onValueChange = { pasteThemeText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                placeholder = {
                    Text("{ \"app\": \"photoslop\", ... }", color = theme.muted)
                }
            )
        }
    }

    deleteThemeTarget?.let { spec ->
        ConfirmDialog(
            title = strings.deleteTheme,
            message = strings.deleteThemeConfirm(spec.displayName(app.lang)),
            confirmLabel = strings.delete,
            onDismiss = { deleteThemeTarget = null },
            onConfirm = { app.deleteTheme(spec.id) }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String? = null,
    icon: Int,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalAppTheme.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.surface)
            .border(1.dp, theme.text.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.surfaceAlt),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = theme.text
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.muted
                    )
                }
            }
        }
        content()
    }
}

@Composable
private fun LanguageButton(
    code: String,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier
            .clip(shape)
            .background(if (selected) theme.accent.copy(alpha = 0.12f) else theme.surfaceAlt)
            .border(
                1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.08f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (selected) theme.accent else theme.surface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                code,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) {
                    if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                } else {
                    theme.muted
                }
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = theme.text
        )
        if (selected) {
            Spacer(Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ThemeCard(
    spec: ThemeSpec,
    lang: Lang,
    selected: Boolean,
    custom: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier
            .clip(shape)
            .background(theme.surfaceAlt)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.08f),
                shape
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(spec.bg)
        ) {
            Column(Modifier.fillMaxSize().padding(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(spec.text, CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier
                            .width(24.dp)
                            .height(5.dp)
                            .background(spec.muted, RoundedCornerShape(50))
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(14.dp)
                            .background(spec.surface, RoundedCornerShape(4.dp))
                    )
                    Box(Modifier.size(13.dp).background(spec.accent, CircleShape))
                    Box(Modifier.size(13.dp).background(spec.accent2, CircleShape))
                }
            }
            if (custom) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                spec.displayName(lang),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = theme.text,
                maxLines = 1
            )
            if (selected) {
                Spacer(Modifier.weight(1f))
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val theme = LocalAppTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = theme.text
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private enum class ColorField { BG, SURFACE, TEXT, ACCENT, ACCENT2 }

@Composable
fun ThemeEditorDialog(app: AppState, existing: ThemeSpec?, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    var name by remember {
        mutableStateOf(existing?.displayName(app.lang) ?: strings.newTheme)
    }
    var bg by remember { mutableStateOf(existing?.bg ?: app.theme.bg) }
    var surface by remember { mutableStateOf(existing?.surface ?: app.theme.surface) }
    var text by remember { mutableStateOf(existing?.text ?: app.theme.text) }
    var accent by remember { mutableStateOf(existing?.accent ?: app.theme.accent) }
    var accent2 by remember { mutableStateOf(existing?.accent2 ?: app.theme.accent2) }
    var pickerFor by remember { mutableStateOf<ColorField?>(null) }

    val dark = bg.luminance() < 0.45f
    val previewSpec = ThemeSpec(
        id = existing?.id ?: "preview",
        nameRu = name,
        nameEn = name,
        dark = dark,
        bg = bg,
        surface = surface,
        surfaceAlt = lerp(surface, text, 0.06f),
        text = text,
        muted = lerp(text, bg, 0.5f),
        accent = accent,
        accent2 = accent2
    )

    AppDialog(
        title = if (existing == null) strings.newTheme else strings.themeTitle,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
            Button(
                onClick = {
                    val spec = previewSpec.copy(
                        id = existing?.id ?: newId("theme"),
                        nameRu = name.ifBlank { strings.newTheme },
                        nameEn = name.ifBlank { strings.newTheme }
                    )
                    app.saveTheme(spec)
                    onDismiss()
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                )
            ) { Text(strings.saveTheme, fontWeight = FontWeight.Bold) }
        }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(previewSpec.bg)
                .border(1.dp, previewSpec.text.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
        ) {
            Row(
                Modifier.fillMaxSize().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewSpec.surface)
                )
                Column(
                    Modifier.width(96.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(previewSpec.text, RoundedCornerShape(50))
                    )
                    Box(
                        Modifier
                            .fillMaxWidth(0.65f)
                            .height(8.dp)
                            .background(previewSpec.muted, RoundedCornerShape(50))
                    )
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .background(previewSpec.accent, CircleShape)
                        )
                        Box(
                            Modifier
                                .size(26.dp)
                                .background(previewSpec.accent2, CircleShape)
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(strings.themeName) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            strings.colors,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = theme.text
        )
        ThemeColorRow(strings.bgColor, bg) { pickerFor = ColorField.BG }
        ThemeColorRow(strings.surfaceColor, surface) { pickerFor = ColorField.SURFACE }
        ThemeColorRow(strings.textColor, text) { pickerFor = ColorField.TEXT }
        ThemeColorRow(strings.accentColor, accent) { pickerFor = ColorField.ACCENT }
        ThemeColorRow(strings.accent2Color, accent2) { pickerFor = ColorField.ACCENT2 }

        Text(
            strings.themeHint,
            style = MaterialTheme.typography.labelSmall,
            color = theme.muted
        )
    }

    pickerFor?.let { field ->
        val initial = when (field) {
            ColorField.BG -> bg
            ColorField.SURFACE -> surface
            ColorField.TEXT -> text
            ColorField.ACCENT -> accent
            ColorField.ACCENT2 -> accent2
        }
        val label = when (field) {
            ColorField.BG -> strings.bgColor
            ColorField.SURFACE -> strings.surfaceColor
            ColorField.TEXT -> strings.textColor
            ColorField.ACCENT -> strings.accentColor
            ColorField.ACCENT2 -> strings.accent2Color
        }
        ColorPickerDialog(
            title = label,
            initial = initial,
            onDismiss = { pickerFor = null },
            onPick = { picked ->
                when (field) {
                    ColorField.BG -> bg = picked
                    ColorField.SURFACE -> surface = picked
                    ColorField.TEXT -> text = picked
                    ColorField.ACCENT -> accent = picked
                    ColorField.ACCENT2 -> accent2 = picked
                }
            }
        )
    }
}

@Composable
private fun ThemeColorRow(label: String, color: Color, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = theme.surfaceAlt,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = theme.text,
                modifier = Modifier.weight(1f)
            )
            Text(
                color.toHexString(),
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, theme.text.copy(alpha = 0.2f), CircleShape)
            )
        }
    }
}
