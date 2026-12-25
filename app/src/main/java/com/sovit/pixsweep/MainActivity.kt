package com.sovit.pixsweep

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovit.pixsweep.analyze.AnalysisWorker
import com.sovit.pixsweep.ui.AppRoot
import com.sovit.pixsweep.ui.theme.PixSweepTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ask for notification permission once (API 33+), after media permission exists
        if (Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 99)
        }
        if (intent?.getBooleanExtra("notify_test", false) == true) {
            com.sovit.pixsweep.notify.ReminderWorker.fireNow(this)
        }
        com.sovit.pixsweep.ui.RatingState.onLaunch(applicationContext)
        setContent {
            PixSweepTheme {
                AppRoot(viewModel)
            }
        }
    }
}

/** Permission gate helper shared by onboarding. */
@Composable
fun rememberPhotoPermission(
    onGranted: () -> Unit
): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var granted by remember { mutableStateOf(hasPermission(context, permission)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        granted = ok
        if (ok) {
            AnalysisWorker.enqueueInitial(context)
            onGranted()
        }
    }
    return granted to { launcher.launch(permission) }
}

fun hasPermission(context: android.content.Context, permission: String): Boolean =
    androidx.core.content.ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
