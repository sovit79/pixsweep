package com.sovit.pixsweep.ui.screens

import android.app.Activity
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.sovit.pixsweep.AppViewModel
import com.sovit.pixsweep.R
import com.sovit.pixsweep.ui.theme.BrandPink
import com.sovit.pixsweep.util.formatBytes

@Composable
fun TrashScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val photos by vm.photos.collectAsStateWithLifecycle()
    val premium by vm.premium.collectAsStateWithLifecycle()
    val pending = photos.filter { it.pendingTrash }
    androidx.activity.compose.BackHandler { onBack() }

    var showDenied by remember { mutableStateOf(false) }
    var showUnsupported by remember { mutableStateOf(false) }
    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.confirmTrashed()
            onBack()
        } else {
            showDenied = true
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.undo))
            }
            Text(
                stringResource(R.string.trash),
                fontSize = 26.sp, fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                formatBytes(pending.sumOf { it.sizeBytes }),
                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BrandPink
            )
        }
        Text(
            stringResource(R.string.review_trash),
            fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        if (pending.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.trash_empty), fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(pending, key = { it.mediaId }) { p ->
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                            .clickable { vm.restoreFromTrash(p.mediaId) }
                    ) {
                        AsyncImage(
                            model = p.contentUri, contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Box(
                            Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(formatBytes(p.sizeBytes), fontSize = 10.sp, color = Color.White)
                        }
                        Text(
                            stringResource(R.string.restore), fontSize = 11.sp, color = Color.White,
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                .background(BrandPink.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                        // MediaStore trash/delete requests only exist from Android 11 (API 30).
                        showUnsupported = true
                        return@Button
                    }
                    val uris: List<Uri> = vm.pendingUris()
                    if (uris.isEmpty()) return@Button
                    try {
                        val pendingIntent = MediaStore.createTrashRequest(
                            context.contentResolver, uris, true
                        )
                        trashLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    } catch (e: Exception) {
                        showDenied = true
                    } catch (e: LinkageError) {
                        showDenied = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandPink),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) {
                Text(
                    stringResource(R.string.empty_trash, pending.size),
                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
            }
            if (showDenied) {
                Text(
                    "⚠ " + stringResource(R.string.review_trash),
                    fontSize = 13.sp, color = BrandPink, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
            if (showUnsupported) {
                Text(
                    "⚠ " + stringResource(R.string.trash_requires_android11),
                    fontSize = 13.sp, color = BrandPink, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
    }
    if (!premium) {
        com.sovit.pixsweep.ui.AdBanner()
    }
}
