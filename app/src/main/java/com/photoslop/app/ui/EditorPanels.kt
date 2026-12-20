package com.photoslop.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.photoslop.app.R
import com.photoslop.app.model.BrushPreset
import com.photoslop.app.model.LayerBlend
import com.photoslop.app.paint.EditorState
import java.io.File

val DefaultPalette: List<Color> = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF14121C),
    Color(0xFFEF4444),
    Color(0xFFF97316),
    Color(0xFFFACC15),
    Color(0xFF84CC16),
    Color(0xFF22C55E),
    Color(0xFF14B8A6),
    Color(0xFF38BDF8),
    Color(0xFF3B82F6),
    Color(0xFF6366F1),
    Color(0xFFA855F7),
    Color(0xFFEC4899),
    Color(0xFFF43F5E),
    Color(0xFF92400E),
    Color(0xFF78716C)
)

val StickerEmojis: List<String> = listOf(
    "⭐", "✨", "🌈", "💖", "🔥", "💧", "🍀", "🌸", "🎈", "😀",
    "😎", "🤩", "😺", "🐶", "🦄", "🐸", "🍕", "🍩", "☕", "🚀",
    "🎵", "☁️", "⚡", "👑", "🎨", "🍓", "🌙", "☀️", "💫", "🎉",
    "🧡", "💚"
)

@Composable
fun EditorPanelHost(
    editor: EditorState,
    panel: EditorPanel,
    presets: List<BrushPreset>,
    onNewEffect: () -> Unit,
    onUploadSticker: () -> Unit,
    onPickColor: () -> Unit,
    onDeletePreset: (BrushPreset) -> Unit,
    onRequestDeleteLayer: () -> Unit,
    onImportLayer: () -> Unit
) {
    val theme = LocalAppTheme.current
    Surface(
        color = theme.surfaceAlt,
        modifier = Modifier
            .fillMaxWidth()
            .height(262.dp)
    ) {
        when (panel) {
            EditorPanel.BRUSH -> BrushPanel(
                editor = editor,
                presets = presets,
                onNewEffect = onNewEffect,
                onDeletePreset = onDeletePreset
            )
            EditorPanel.COLOR -> ColorPanel(editor = editor, onPickColor = onPickColor)
            EditorPanel.STICKERS -> StickerPanel(
                editor = editor,
                onUploadSticker = onUploadSticker
            )
            EditorPanel.LAYERS -> LayersPanel(
                editor = editor,
                onRequestDeleteLayer = onRequestDeleteLayer,
                onImportLayer = onImportLayer
            )
            EditorPanel.NONE -> Unit
        }
    }
}

@Composable
private fun BrushPanel(
    editor: EditorState,
    presets: List<BrushPreset>,
    onNewEffect: () -> Unit,
    onDeletePreset: (BrushPreset) -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.toolName(editor.tool),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = theme.text
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${editor.brush.size.toInt()} px",
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
        }
        Slider(
            value = editor.brush.size.coerceIn(1f, 300f),
            onValueChange = { editor.setBrushSize(it) },
            valueRange = 1f..300f,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.opacity,
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
            Spacer(Modifier.weight(1f))
            Text(
                percentText(editor.brush.opacity),
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
        }
        Slider(
            value = editor.brush.opacity.coerceIn(0.02f, 1f),
            onValueChange = { editor.setBrushOpacity(it) },
            valueRange = 0.02f..1f,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            presets.forEach { preset ->
                BrushChip(
                    preset = preset,
                    selected = editor.activePresetId == preset.id,
                    onClick = { editor.selectPreset(preset) },
                    onDelete = { onDeletePreset(preset) }
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, theme.accent.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .clickable(onClick = onNewEffect)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_sparkles),
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    strings.newEffect,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DefaultPalette.forEach { color ->
                ColorSwatch(
                    color = color,
                    selected = color.toHexString() == editor.color.toHexString(),
                    onClick = { editor.changeColor(color) }
                )
            }
        }
    }
}

@Composable
private fun BrushChip(
    preset: BrushPreset,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val theme = LocalAppTheme.current
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) theme.accent.copy(alpha = 0.18f) else theme.surface)
            .border(
                1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.1f),
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_sparkles),
            contentDescription = null,
            tint = if (selected) theme.accent else theme.muted,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            preset.name,
            style = MaterialTheme.typography.labelSmall,
            color = theme.text,
            maxLines = 1
        )
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = theme.muted,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun ColorPanel(editor: EditorState, onPickColor: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(editor.color)
                    .border(1.dp, theme.text.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onPickColor)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    editor.color.toHexString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = theme.text
                )
                Text(
                    strings.pickColor,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
            }
            TextButton(onClick = onPickColor) { Text(strings.customColor) }
        }

        Spacer(Modifier.height(8.dp))
        DefaultPalette.chunked(8).forEach { rowColors ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                rowColors.forEach { color ->
                    ColorSwatch(
                        color = color,
                        selected = color.toHexString() == editor.color.toHexString(),
                        size = 30.dp,
                        onClick = { editor.changeColor(color) }
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
        }

        if (editor.recentColors.isNotEmpty()) {
            Text(
                strings.recent,
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                editor.recentColors.take(8).forEach { color ->
                    ColorSwatch(
                        color = color,
                        selected = color.toHexString() == editor.color.toHexString(),
                        size = 26.dp,
                        onClick = { editor.changeColor(color) }
                    )
                }
            }
        }
    }
}

@Composable
fun ColorSwatch(
    color: Color,
    selected: Boolean,
    size: Dp = 28.dp,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(color)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.22f),
                RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun StickerPanel(editor: EditorState, onUploadSticker: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    val version = editor.stickersVersion
    val files = remember(version) { editor.customStickers() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.stickerSize,
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${editor.stickerSize.toInt()} px",
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
        }
        Slider(
            value = editor.stickerSize.coerceIn(16f, 600f),
            onValueChange = { editor.changeStickerSize(it) },
            valueRange = 16f..600f,
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(StickerEmojis) { emoji ->
                val selected = editor.selectedEmoji == emoji
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) theme.accent.copy(alpha = 0.18f) else theme.surface)
                        .border(
                            1.dp,
                            if (selected) theme.accent else theme.text.copy(alpha = 0.08f),
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { editor.selectEmoji(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 23.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.myStickers,
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onUploadSticker) {
                Icon(
                    painterResource(R.drawable.ic_upload),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = theme.accent
                )
                Spacer(Modifier.width(4.dp))
                Text(strings.uploadSticker, style = MaterialTheme.typography.labelSmall)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(files, key = { it.absolutePath }) { file ->
                CustomStickerChip(
                    file = file,
                    selected = editor.selectedStickerFile?.absolutePath == file.absolutePath,
                    onSelect = { editor.selectStickerFile(file) },
                    onDelete = { editor.deleteCustomSticker(file) }
                )
            }
            if (files.isEmpty()) {
                item {
                    Text(
                        strings.stickerHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomStickerChip(
    file: File,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val theme = LocalAppTheme.current
    val image: ImageBitmap? = remember(file.absolutePath, file.lastModified()) {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }
    Box(
        Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(theme.surface)
            .border(
                1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.08f),
                RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(4.dp),
                contentScale = ContentScale.Fit
            )
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(16.dp)
                .clip(CircleShape)
                .background(theme.bg.copy(alpha = 0.75f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = theme.text,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

@Composable
private fun LayersPanel(
    editor: EditorState,
    onRequestDeleteLayer: () -> Unit,
    onImportLayer: () -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    val active = editor.activeLayer

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "toolbar") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { editor.addLayer() }) {
                    Icon(
                        painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addLayer, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(
                    onClick = { editor.duplicateLayer() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_copy),
                        contentDescription = strings.duplicateLayer,
                        tint = theme.muted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onImportLayer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_photo),
                        contentDescription = strings.importLayer,
                        tint = theme.muted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onRequestDeleteLayer,
                    enabled = active != null && !active.locked && editor.layers.size > 1,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_trash),
                        contentDescription = strings.deleteLayer,
                        tint = if (active != null && !active.locked && editor.layers.size > 1) {
                            MaterialTheme.colorScheme.error
                        } else {
                            theme.muted.copy(alpha = 0.3f)
                        },
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "${editor.layers.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
            }
        }

        items(
            items = editor.layers.indices.reversed().toList(),
            key = { index -> editor.layers[index].id }
        ) { index ->
            val layer = editor.layers[index]
            LayerRow(
                editor = editor,
                index = index,
                selected = index == editor.activeIndex,
                onSelect = { editor.selectLayer(index) },
                onToggle = { editor.toggleVisibility(index) }
            )
        }

        if (active != null) {
            item(key = "opacity") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            strings.layerOpacity,
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.muted
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            percentText(active.opacity),
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.muted
                        )
                    }
                    Slider(
                        value = active.opacity,
                        onValueChange = { editor.setLayerOpacity(editor.activeIndex, it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.fillMaxWidth().height(26.dp)
                    )
                }
            }

            item(key = "blend") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LayerBlend.entries.forEach { blend ->
                        SelectChip(
                            label = strings.blendName(blend),
                            selected = active.blend == blend,
                            onClick = { editor.setLayerBlend(editor.activeIndex, blend) }
                        )
                    }
                }
            }

            item(key = "flags") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LayerFlagChip(
                        label = strings.clipToBelow,
                        selected = active.clipToBelow,
                        enabled = editor.activeIndex > 0,
                        onClick = { editor.toggleClipToBelow(editor.activeIndex) }
                    )
                    LayerFlagChip(
                        label = strings.alphaLock,
                        selected = active.alphaLock,
                        onClick = { editor.toggleAlphaLock(editor.activeIndex) }
                    )
                }
            }

            if (active.locked) {
                item(key = "hint") {
                    Text(
                        strings.firstLayerHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LayerFlagChip(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(
                when {
                    !enabled -> theme.surface.copy(alpha = 0.4f)
                    selected -> theme.accent.copy(alpha = 0.2f)
                    else -> theme.surface
                }
            )
            .border(
                1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.1f),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) (if (selected) theme.text else theme.muted) else theme.muted.copy(alpha = 0.4f),
            maxLines = 1
        )
    }
}

@Composable
private fun LayerRow(
    editor: EditorState,
    index: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggle: () -> Unit
) {
    val theme = LocalAppTheme.current
    val layer = editor.layers[index]

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) theme.accent.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) theme.accent.copy(alpha = 0.5f) else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
            Icon(
                painterResource(if (layer.visible) R.drawable.ic_eye else R.drawable.ic_eye_off),
                contentDescription = null,
                tint = if (layer.visible) theme.text else theme.muted.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(theme.bg.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = layer.bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                layer.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = theme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                percentText(layer.opacity),
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
        }
        if (layer.locked) {
            Icon(
                painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = theme.muted,
                modifier = Modifier.size(14.dp).padding(end = 4.dp)
            )
        }
    }
}
