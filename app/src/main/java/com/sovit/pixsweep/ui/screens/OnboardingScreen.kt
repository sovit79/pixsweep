package com.sovit.pixsweep.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovit.pixsweep.AppViewModel
import com.sovit.pixsweep.R
import com.sovit.pixsweep.rememberPhotoPermission
import com.sovit.pixsweep.ui.theme.BrandGreen
import com.sovit.pixsweep.ui.theme.BrandPink
import com.sovit.pixsweep.ui.theme.BrandPurple

@Composable
fun OnboardingScreen(onStart: () -> Unit) {
    val (granted, request) = rememberPhotoPermission(onGranted = onStart)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1B1035), Color(0xFF2D1B69))))
            .padding(28.dp)
    ) {
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.app_name),
                fontSize = 52.sp, fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                stringResource(R.string.tagline),
                fontSize = 20.sp, color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(36.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, null, tint = BrandGreen)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.permission_body),
                    fontSize = 15.sp, color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.width(280.dp)
                )
            }
            Spacer(Modifier.height(40.dp))
            Button(
                onClick = { if (granted) onStart() else request() },
                colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(60.dp)
            ) {
                Text(stringResource(R.string.grant_photos), fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun IndexingScreen(vm: AppViewModel, onSkip: () -> Unit) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val done = progress?.first ?: 0
    val total = progress?.second ?: 0
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Check, null, tint = BrandGreen, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            if (total > 0) stringResource(R.string.analyzing, done, total)
            else stringResource(R.string.indexing),
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(20.dp))
        LinearProgressIndicator(
            progress = { if (total > 0) done.toFloat() / total else 0f },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = BrandPink, trackColor = Color.White.copy(alpha = 0.1f)
        )
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onSkip) {
            Text(stringResource(R.string.start_swiping), fontSize = 16.sp)
        }
    }
}
