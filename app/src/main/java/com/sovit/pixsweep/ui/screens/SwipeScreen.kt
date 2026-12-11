package com.sovit.pixsweep.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.sovit.pixsweep.AppViewModel
import com.sovit.pixsweep.R
import com.sovit.pixsweep.analyze.QueueItem
import com.sovit.pixsweep.ui.theme.BrandGreen
import com.sovit.pixsweep.ui.theme.BrandPink
import com.sovit.pixsweep.util.formatBytes
import kotlinx.coroutines.launch
import kotlin.math.min

@Composable
fun SwipeScreen(
    vm: AppViewModel,
    onExit: () -> Unit,
    onGoTrash: () -> Unit
) {
    val queue by vm.queue.collectAsStateWithLifecycle()
    val saved by vm.sessionSavedBytes.collectAsStateWithLifecycle()
    val swipes by vm.sessionSwipes.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()

    androidx.activity.compose.BackHandler { onExit() }
    LaunchedEffect(queue, swipes) { if (queue.isEmpty() && swipes > 0) onExit() }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(44.dp)
        ) {
            TextButton(onClick = onExit) { Text("✕", fontSize = 22.sp) }
            Spacer(Modifier.weight(1f))
            Text(
                "${swipes + 1} / ${swipes + queue.size}",
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            BadgedBox(badge = {
                if (stats.pendingCount > 0) Badge { Text("${stats.pendingCount}") }
            }) {
                IconButton(onClick = onGoTrash) {
                    Icon(Icons.Default.Delete, stringResource(R.string.trash))
                }
            }
        }

        // Card area: the photo scales down to fit leftover height so controls never get pushed off
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val maxW = maxWidth.value
            val maxH = maxHeight.value
            val cardHPx = min(maxH, maxW / 0.72f)
            val cardWPx = min(maxW, cardHPx * 0.72f)
            val cardH = cardHPx.dp
            val cardW = cardWPx.dp
            val current = queue.firstOrNull()
            val next = queue.getOrNull(1)
            if (next != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    DeckCard(next, interactive = false, scale = 0.93f, cardW, cardH) { }
                }
            }
            if (current != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    DeckCard(current, interactive = true, scale = 1f, cardW, cardH) { keep ->
                        vm.decide(keep)
                    }
                }
            }
        }

        // similar-mode hint strip
        val head = queue.firstOrNull()
        Row(
            Modifier.fillMaxWidth().height(28.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (head != null && head.groupSize > 1) {
                Icon(Icons.Default.Star, null, tint = Color(0xFFFFC94D), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.groups, head.groupSize) +
                        " · ★ " + stringResource(R.string.best_shot),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Controls
        Row(
            Modifier.fillMaxWidth().height(72.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = { vm.undo() },
                enabled = swipes > 0,
                modifier = Modifier.size(52.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors()
            ) { Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo)) }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.saved_so_far), fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "+${formatBytes(saved)}",
                    fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = BrandGreen
                )
            }
            Spacer(Modifier.weight(1f))
            CircleAction(Icons.Default.Close, BrandPink) { vm.decide(false) }
            Spacer(Modifier.width(10.dp))
            CircleAction(Icons.Default.Check, BrandGreen) { vm.decide(true) }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CircleAction(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onTap: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(color.copy(alpha = 0.16f))
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(26.dp))
    }
}

/**
 * Tinder-style card: horizontal drag with rotation, KEEP/DELETE overlays,
 * spring-back or fly-off past threshold.
 */
@Composable
private fun DeckCard(
    item: QueueItem,
    interactive: Boolean,
    scale: Float,
    cardWidth: Dp,
    cardHeight: Dp,
    onSwipe: (Boolean) -> Unit
) {
    val dragX = remember(item.photo.mediaId) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var boxWidthPx by remember { mutableFloatStateOf(1f) }
    val threshold = boxWidthPx * 0.32f
    val keepAlpha = (dragX.value / threshold).coerceIn(0f, 1f)
    val deleteAlpha = (-dragX.value / threshold).coerceIn(0f, 1f)

    Box(
        Modifier
            .size(cardWidth, cardHeight)
            .onSizeChanged { boxWidthPx = it.width.coerceAtLeast(1).toFloat() }
            .graphicsLayer {
                translationX = dragX.value
                rotationZ = dragX.value / boxWidthPx * 14f
                scaleX = scale; scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF241B3F))
            .pointerInput(item.photo.mediaId, interactive) {
                if (!interactive) return@pointerInput
                detectDragGestures(
                    onDrag = { change: PointerInputChange, drag: Offset ->
                        change.consume()
                        scope.launch { dragX.snapTo(dragX.value + drag.x) }
                    },
                    onDragEnd = {
                        scope.launch {
                            when {
                                dragX.value > threshold -> {
                                    dragX.animateTo(boxWidthPx * 1.5f, tween(170))
                                    onSwipe(true)
                                }
                                dragX.value < -threshold -> {
                                    dragX.animateTo(-boxWidthPx * 1.5f, tween(170))
                                    onSwipe(false)
                                }
                                else -> dragX.animateTo(0f, tween(220))
                            }
                        }
                    }
                )
            }
    ) {
        AsyncImage(
            model = item.photo.contentUri,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.fillMaxSize().background(BrandGreen.copy(alpha = keepAlpha * 0.28f)),
            contentAlignment = Alignment.TopStart
        ) {
            if (keepAlpha > 0.05f) {
                Text(
                    "KEEP", fontSize = 28.sp, fontWeight = FontWeight.Black, color = BrandGreen,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
        Box(
            Modifier.fillMaxSize().background(BrandPink.copy(alpha = deleteAlpha * 0.28f)),
            contentAlignment = Alignment.TopEnd
        ) {
            if (deleteAlpha > 0.05f) {
                Text(
                    "DELETE", fontSize = 28.sp, fontWeight = FontWeight.Black, color = BrandPink,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(formatBytes(item.photo.sizeBytes), fontSize = 14.sp, color = Color.White,
                fontWeight = FontWeight.SemiBold)
            if (item.isBest) {
                Spacer(Modifier.width(10.dp))
                Surface(color = Color(0xFFFFC94D), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        "★ " + stringResource(R.string.best_shot),
                        fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        color = Color.Black, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (item.groupSize > 1) {
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.groups, item.groupSize),
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}
