package com.photoslop.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.photoslop.app.AppState
import com.photoslop.app.R
import com.photoslop.app.model.WallpaperScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
fun MenuScreen(app: AppState, onDraw: () -> Unit, onSettings: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    var projectCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        projectCount = withContext(Dispatchers.IO) { app.projectStore.list().size }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(theme.bg, lerp(theme.bg, theme.surface, 0.7f))
                )
            )
    ) {
        WallpaperBackdrop(
            app = app,
            screen = WallpaperScreen.MENU,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, theme.bg.copy(alpha = 0.72f))
                    )
                )
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 130.dp, y = (-150).dp)
                .size(360.dp)
                .background(
                    Brush.radialGradient(
                        listOf(theme.accent2.copy(alpha = 0.33f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-120).dp, y = 130.dp)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        listOf(theme.accent.copy(alpha = 0.18f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        Column(
            Modifier
                .align(Alignment.Center)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 36.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(theme.accent, theme.accent2))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_brush),
                        contentDescription = null,
                        tint = Color(0xFF14120A),
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Row {
                        Text(
                            "Photo",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black,
                            color = theme.text,
                            letterSpacing = (-1.5).sp
                        )
                        Text(
                            "Slop",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black,
                            color = theme.accent,
                            letterSpacing = (-1.5).sp
                        )
                    }
                    Text(
                        strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.muted,
                        modifier = Modifier.widthIn(max = 330.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                MenuCard(
                    title = strings.draw,
                    subtitle = strings.drawSub,
                    iconRes = R.drawable.ic_brush,
                    primary = true,
                    badge = projectCount,
                    onClick = onDraw
                )
                MenuCard(
                    title = strings.settings,
                    subtitle = strings.settingsSub,
                    iconRes = R.drawable.ic_settings,
                    primary = false,
                    badge = 0,
                    onClick = onSettings
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(theme.surface)
                        .border(1.dp, theme.text.copy(alpha = 0.08f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .background(
                                    Brush.linearGradient(listOf(theme.accent, theme.accent2)),
                                    CircleShape
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            theme.displayName(app.lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.text
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Photo Slop · v1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
            }
        }
    }
}

@Composable
private fun MenuCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    primary: Boolean,
    badge: Int,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(26.dp)
    val background = if (primary) {
        Brush.linearGradient(
            listOf(
                lerp(theme.accent, theme.surface, 0.18f),
                lerp(theme.accent2, theme.surface, 0.3f)
            )
        )
    } else {
        Brush.linearGradient(listOf(theme.surface, theme.surface))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(
                1.dp,
                if (primary) theme.accent.copy(alpha = 0.42f) else theme.text.copy(alpha = 0.08f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(if (primary) theme.text else theme.surfaceAlt),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = null,
                    tint = if (primary) theme.bg else theme.accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (primary) theme.text else theme.text
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (primary) lerp(theme.text, theme.surface, 0.42f) else theme.muted
                )
            }
            Text(
                "→",
                fontSize = 24.sp,
                color = if (primary) theme.text else theme.muted
            )
        }
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(theme.bg.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    "${max(badge, 0)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = theme.text
                )
            }
        }
    }
}
