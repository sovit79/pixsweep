package com.sovit.pixsweep.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovit.pixsweep.AppViewModel
import com.sovit.pixsweep.Category
import com.sovit.pixsweep.R
import com.sovit.pixsweep.ui.theme.BrandGreen
import com.sovit.pixsweep.ui.theme.BrandPink
import com.sovit.pixsweep.ui.theme.CardDark
import com.sovit.pixsweep.util.formatBytes

@Composable
fun DashboardScreen(
    vm: AppViewModel,
    onSwipe: (Category, String?) -> Unit,
    onTrash: () -> Unit,
    onPremium: () -> Unit
) {
    val stats by vm.stats.collectAsStateWithLifecycle()
    val premium by vm.premium.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
    Column(
        Modifier.weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.app_name),
                fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            AssistChip(
                onClick = onPremium,
                label = { Text(stringResource(R.string.premium), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp)) }
            )
        }
        Spacer(Modifier.height(16.dp))

        // Reclaim gauge
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(stringResource(R.string.reclaimable), fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    formatBytes(stats.reclaimableBytes),
                    fontSize = 44.sp, fontWeight = FontWeight.Black, color = BrandGreen
                )
                Spacer(Modifier.height(12.dp))
                if (stats.pendingCount > 0) {
                    Surface(
                        color = BrandPink.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onTrash)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.IosShare, null, tint = BrandPink,
                                modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                stringResource(R.string.empty_trash, stats.pendingCount),
                                fontSize = 15.sp, modifier = Modifier.weight(1f)
                            )
                            Text(formatBytes(stats.pendingBytes), fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        CategoryCard(
            icon = Icons.Default.Collections,
            title = stringResource(R.string.general_title),
            subtitle = stringResource(R.string.photos_n, stats.generalCount)
                    + " · " + formatBytes(stats.generalBytes)
                    + " · " + stringResource(R.string.general_unlimited),
            smart = false,
            onClick = { onSwipe(Category.GENERAL, null) }
        )
        CategoryCard(
            icon = Icons.Default.PhotoLibrary,
            title = stringResource(R.string.similar_photos),
            subtitle = stringResource(R.string.groups, stats.similarGroups)
                    + " · " + stringResource(R.string.photos_n, stats.similarPhotos)
                    + " · " + formatBytes(stats.similarBytes),
            onClick = { onSwipe(Category.SIMILAR, null) }
        )
        CategoryCard(
            icon = Icons.Default.BlurOn,
            title = stringResource(R.string.blurry_photos),
            subtitle = stringResource(R.string.photos_n, stats.blurryCount)
                    + " · " + formatBytes(stats.blurryBytes),
            onClick = { onSwipe(Category.BLURRY, null) }
        )
        CategoryCard(
            icon = Icons.Default.Schedule,
            title = stringResource(R.string.screenshots),
            subtitle = stringResource(R.string.photos_n, stats.screenshotCount)
                    + " · " + formatBytes(stats.screenshotBytes),
            onClick = { onSwipe(Category.SCREENSHOTS, null) }
        )
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.by_month), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        for (m in stats.months.take(8)) {
            Surface(
                color = CardDark, shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clickable { onSwipe(Category.MONTH, m.label) }
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(m.label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.photos_n, m.count), fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text(formatBytes(m.bytes), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (!premium) {
            Text(
                stringResource(R.string.quota_left, vm.smartQuotaLeft()),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(30.dp))
    }
    if (!premium) com.sovit.pixsweep.ui.AdBanner()
    }
}

@Composable
private fun CategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    smart: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(BrandPink.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = BrandPink) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (smart) Icon(Icons.Default.AutoAwesome, null, tint = BrandGreen, modifier = Modifier.size(20.dp))
            else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
