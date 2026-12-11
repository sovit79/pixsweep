package com.sovit.pixsweep.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovit.pixsweep.AppViewModel
import com.sovit.pixsweep.R
import com.sovit.pixsweep.ui.theme.BrandGreen
import com.sovit.pixsweep.ui.theme.BrandPurple
import com.sovit.pixsweep.util.formatBytes
import kotlinx.coroutines.delay

@Composable
fun DoneScreen(
    vm: AppViewModel,
    onHome: () -> Unit,
    onGoTrash: () -> Unit
) {
    val saved by vm.sessionSavedBytes.collectAsStateWithLifecycle()
    val premium by vm.premium.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val stats by vm.stats.collectAsStateWithLifecycle()
    var adShown by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler { onHome() }

    // Interstitial after a cleanup session (free tier only), once per visit here.
    LaunchedEffect(Unit) {
        if (!premium && !adShown) {
            adShown = true
            delay(600)
            com.sovit.pixsweep.ads.AdsManager.get(context).showInterstitial(
                context as? android.app.Activity
            )
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF10331F), Color(0xFF0E0B1A)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Box(
                Modifier.size(92.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(BrandGreen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, null, tint = BrandGreen, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.done), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.session_done, formatBytes(saved)),
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(40.dp))
            if (stats.pendingCount > 0) {
                Button(
                    onClick = onGoTrash,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen,
                        contentColor = Color.Black),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                ) {
                    Text(
                        stringResource(R.string.empty_trash, stats.pendingCount),
                        fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            OutlinedButton(
                onClick = onHome,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) {
                Text(stringResource(R.string.dashboard), fontSize = 16.sp)
            }
        }
    }
}
