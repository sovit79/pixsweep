package com.sovit.pixsweep.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovit.pixsweep.AppViewModel
import com.sovit.pixsweep.Category
import com.sovit.pixsweep.analyze.AnalysisWorker
import com.sovit.pixsweep.hasPermission
import com.sovit.pixsweep.ui.screens.DashboardScreen
import com.sovit.pixsweep.ui.screens.DoneScreen
import com.sovit.pixsweep.ui.screens.IndexingScreen
import com.sovit.pixsweep.ui.screens.OnboardingScreen
import com.sovit.pixsweep.ui.screens.SwipeScreen
import com.sovit.pixsweep.ui.screens.TrashScreen

enum class Screen { ONBOARDING, INDEXING, DASHBOARD, SWIPE, TRASH, DONE }

@Composable
fun AppRoot(vm: AppViewModel) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(initialScreen(context)) }

    // Edge-to-edge (forced on targetSdk 35): keep all content inside system bars.
    Scaffold(
        containerColor = Color(0xFF0E0B1A),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
            ScreenContent(vm, screen) { screen = it }
        }
    }
}

@Composable
private fun ScreenContent(vm: AppViewModel, screen: Screen, setScreen: (Screen) -> Unit) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var quotaBlocked by remember { mutableStateOf<Pair<Category, String?>?>(null) }

    // auto-advance indexing -> dashboard when analysis finishes
    LaunchedEffect(progress, screen) {
        val p = progress
        if (screen == Screen.INDEXING && p != null && p.second > 0 && p.first >= p.second) {
            setScreen(Screen.DASHBOARD)
        }
    }

    when (screen) {
        Screen.ONBOARDING -> OnboardingScreen(
            onStart = {
                setScreen(Screen.INDEXING)
                vm.billing.connect()
            }
        )
        Screen.INDEXING -> IndexingScreen(vm, onSkip = { setScreen(Screen.DASHBOARD) })
        Screen.DASHBOARD -> DashboardScreen(
            vm = vm,
            onSwipe = { category, month ->
                val smart = category == Category.SIMILAR || category == Category.BLURRY
                if (vm.tryConsumeSmart(smart)) {
                    vm.buildQueue(category, month)
                    setScreen(Screen.SWIPE)
                } else {
                    quotaBlocked = category to month
                }
            },
            onTrash = { setScreen(Screen.TRASH) },
            onPremium = { vm.billing.debugUnlock() } // replaced by paywall sheet in v1.1
        )
        Screen.SWIPE -> SwipeScreen(
            vm = vm,
            onExit = {
                setScreen(if (vm.sessionSwipes.value > 0) Screen.DONE else Screen.DASHBOARD)
            },
            onGoTrash = { setScreen(Screen.TRASH) }
        )
        Screen.DONE -> DoneScreen(
            vm = vm,
            onHome = { setScreen(Screen.DASHBOARD) },
            onGoTrash = { setScreen(Screen.TRASH) }
        )
        Screen.TRASH -> TrashScreen(vm, onBack = { setScreen(Screen.DASHBOARD) })
    }

    quotaBlocked?.let { (category, month) ->
        QuotaDialog(
            quotaLeft = vm.smartQuotaLeft(),
            onWatchAd = {
                quotaBlocked = null
                com.sovit.pixsweep.ads.AdsManager.get(context).showRewarded(
                    context as? androidx.activity.ComponentActivity,
                    onReward = {
                        vm.grantReward()
                        vm.buildQueue(category, month)
                        setScreen(Screen.SWIPE)
                    },
                    onDismissed = { }
                )
            },
            onPremium = {
                quotaBlocked = null
                vm.billing.debugUnlock()
            },
            onDismiss = { quotaBlocked = null }
        )
    }
}

private fun initialScreen(context: android.content.Context): Screen {
    val granted = hasPermission(
        context,
        if (android.os.Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_IMAGES
        else android.Manifest.permission.READ_EXTERNAL_STORAGE
    )
    return if (granted) {
        AnalysisWorker.enqueueInitial(context)
        Screen.INDEXING
    } else Screen.ONBOARDING
}
