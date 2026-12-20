package com.photoslop.app.ui

import android.graphics.BitmapFactory
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.photoslop.app.AppState
import com.photoslop.app.R
import com.photoslop.app.model.ProjectMeta
import com.photoslop.app.model.WallpaperScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GalleryScreen(
    app: AppState,
    refreshKey: Int,
    onBack: () -> Unit,
    onOpen: (ProjectMeta) -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var projects by remember { mutableStateOf<List<ProjectMeta>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    var showNew by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<ProjectMeta?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectMeta?>(null) }
    var renameValue by remember { mutableStateOf("") }

    fun reload() {
        reloadKey++
    }

    LaunchedEffect(refreshKey, reloadKey) {
        projects = withContext(Dispatchers.IO) { app.projectStore.list() }
        loaded = true
    }

    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize()) {
        WallpaperBackdrop(
            app = app,
            screen = WallpaperScreen.GALLERY,
            modifier = Modifier.fillMaxSize()
        )
        Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_back),
                    contentDescription = strings.cancel,
                    tint = theme.text
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    strings.galleryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.text
                )
                Text(
                    strings.projectCount(projects.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
            }
            Button(
                onClick = { showNew = true },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(strings.create, fontWeight = FontWeight.Bold)
            }
        }

        if (loaded && projects.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(34.dp))
                        .background(Brush.linearGradient(listOf(theme.accent, theme.accent2))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_photo),
                        contentDescription = null,
                        tint = Color(0xFF14120A),
                        modifier = Modifier.size(52.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    strings.emptyTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = theme.text
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.emptySub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.muted
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { showNew = true },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.create, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(148.dp),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    NewProjectCard { showNew = true }
                }
                items(projects, key = { it.id }) { meta ->
                    Box {
                        ProjectCard(
                            app = app,
                            meta = meta,
                            onOpen = { onOpen(meta) },
                            onMenu = { menuFor = meta.id }
                        )
                        DropdownMenu(
                            expanded = menuFor == meta.id,
                            onDismissRequest = { menuFor = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.open) },
                                onClick = {
                                    menuFor = null
                                    onOpen(meta)
                                },
                                leadingIcon = {
                                    Icon(painterResource(R.drawable.ic_brush), contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.rename) },
                                onClick = {
                                    menuFor = null
                                    renameTarget = meta
                                    renameValue = meta.name
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.duplicate) },
                                onClick = {
                                    menuFor = null
                                    scope.launch {
                                        val copy = withContext(Dispatchers.IO) {
                                            app.projectStore.duplicate(
                                                meta,
                                                meta.name + " " + strings.copySuffix
                                            )
                                        }
                                        if (copy != null) {
                                            Toast.makeText(context, strings.projectCopied, Toast.LENGTH_SHORT).show()
                                        }
                                        reload()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuFor = null
                                    deleteTarget = meta
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNew) {
        NewCanvasDialog(
            app = app,
            onDismiss = { showNew = false },
            onCreated = { meta ->
                showNew = false
                onOpen(meta)
            }
        )
    }

    renameTarget?.let { meta ->
        AppDialog(
            title = strings.rename,
            onDismiss = { renameTarget = null },
            footer = {
                TextButton(onClick = { renameTarget = null }) { Text(strings.cancel) }
                Button(
                    onClick = {
                        val target = meta
                        val newName = renameValue.trim()
                        renameTarget = null
                        if (newName.isNotEmpty()) {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    app.projectStore.rename(target, newName)
                                }
                                reload()
                            }
                        }
                    }
                ) { Text(strings.save) }
            }
        ) {
            OutlinedTextField(
                value = renameValue,
                onValueChange = { renameValue = it },
                label = { Text(strings.nameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    deleteTarget?.let { meta ->
        ConfirmDialog(
            title = strings.delete,
            message = strings.deleteProjectConfirm(meta.name),
            confirmLabel = strings.delete,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                scope.launch {
                    withContext(Dispatchers.IO) { app.projectStore.delete(meta.id) }
                    Toast.makeText(context, strings.deleted, Toast.LENGTH_SHORT).show()
                    reload()
                }
            }
        )
    }
}

}

@Composable
private fun NewProjectCard(onClick: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(theme.surface.copy(alpha = 0.55f))
            .border(1.dp, theme.text.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(theme.accent, theme.accent2))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    tint = Color(0xFF14120A),
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                strings.create,
                fontWeight = FontWeight.Bold,
                color = theme.text
            )
            Text(
                strings.newCanvasSub,
                style = MaterialTheme.typography.labelSmall,
                color = theme.muted
            )
        }
    }
}

@Composable
private fun ProjectCard(
    app: AppState,
    meta: ProjectMeta,
    onOpen: () -> Unit,
    onMenu: () -> Unit
) {
    val theme = LocalAppTheme.current
    val strings = LocalStrings.current
    val thumb by produceState<ImageBitmap?>(initialValue = null, meta.id, meta.updated) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(app.projectStore.thumbFile(meta.id).absolutePath)?.asImageBitmap()
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(theme.surface)
            .border(1.dp, theme.text.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
    ) {
        Column {
            CheckerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
                cell = 10.dp
            ) {
                thumb?.let {
                    Image(
                        bitmap = it,
                        contentDescription = meta.name,
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                        contentScale = ContentScale.Fit
                    )
                } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_photo),
                        contentDescription = null,
                        tint = theme.muted.copy(alpha = 0.5f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Column(Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 10.dp)) {
                Text(
                    meta.name.ifBlank { strings.untitled },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = theme.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    strings.pixels(meta.width, meta.height),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
                Text(
                    DateUtils.getRelativeTimeSpanString(
                        meta.updated,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                    ).toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(theme.bg.copy(alpha = 0.55f))
                .clickable(onClick = onMenu),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_more),
                contentDescription = strings.menuTitle,
                tint = theme.text,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
