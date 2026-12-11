package com.sovit.pixsweep.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sovit.pixsweep.R
import com.sovit.pixsweep.ui.theme.BrandGreen
import com.sovit.pixsweep.ui.theme.BrandPurple

/**
 * Free-tier daily smart-group quota gate: watch a rewarded video (with the
 * AdMob player's own skip countdown) for +3 sessions, or remove ads via Premium.
 */
@Composable
fun QuotaDialog(
    quotaLeft: Int,
    onWatchAd: () -> Unit,
    onPremium: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        icon = { Icon(Icons.Default.PlayCircle, null, tint = BrandGreen, modifier = Modifier.size(40.dp)) },
        title = { Text(stringResource(R.string.quota_title), fontSize = 20.sp, fontWeight = FontWeight.Bold) },
        text = { Text(stringResource(R.string.quota_body), fontSize = 15.sp) },
        confirmButton = {
            Button(
                onClick = onWatchAd,
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen, contentColor = MaterialTheme.colorScheme.background),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(stringResource(R.string.watch_ad), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPremium,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, null, tint = BrandPurple, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.go_premium_adfree), fontSize = 14.sp)
                }
                TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 2.dp)) {
                    Text(androidx.compose.ui.res.stringResource(android.R.string.cancel), fontSize = 13.sp)
                }
            }
        }
    )
}
