package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.SharedHttpClients
import com.example.data.repository.DeviceMusicScanner
import com.example.data.repository.LastFmRepository
import com.example.ui.SonoraApp
import com.example.ui.components.AudioArtImageLoaderProvider
import com.example.ui.components.RemoteArtImageLoaderProvider
import com.example.ui.theme.ArtworkColorExtractor
import com.example.ui.theme.SonoraTheme
import com.example.ui.viewmodel.SonoraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SharedHttpClients.init(applicationContext)
        configureAdaptiveHighRefreshRate()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val sonoraViewModel: SonoraViewModel = viewModel()
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, sonoraViewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> sonoraViewModel.setUiForeground(true)
                        Lifecycle.Event.ON_STOP -> sonoraViewModel.setUiForeground(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }
            val appearancePreferences by sonoraViewModel.appearancePreferences.collectAsStateWithLifecycle()
            SonoraTheme(appearance = appearancePreferences) {
                SonoraApp(viewModel = sonoraViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AudioArtImageLoaderProvider.trimMemory(level)
        RemoteArtImageLoaderProvider.trimMemory(level)
        ArtworkColorExtractor.trimMemory(level)
        LastFmRepository.trimActiveCaches(level)
        DeviceMusicScanner.trimMemory(level)
    }

    private fun configureAdaptiveHighRefreshRate() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.isFrameRatePowerSavingsBalanced = true
                window.setFrameRateBoostOnTouchEnabled(true)
            } else {
                val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    display ?: @Suppress("DEPRECATION") windowManager.defaultDisplay
                } else {
                    @Suppress("DEPRECATION")
                    windowManager.defaultDisplay
                }
                val currentMode = activeDisplay?.mode ?: return
                val bestMode = activeDisplay.supportedModes
                    .asSequence()
                    .filter { mode ->
                        mode.physicalWidth == currentMode.physicalWidth &&
                            mode.physicalHeight == currentMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: return
                if (bestMode.modeId != currentMode.modeId && bestMode.refreshRate > currentMode.refreshRate + 1f) {
                    val attrs: WindowManager.LayoutParams = window.attributes
                    attrs.preferredDisplayModeId = bestMode.modeId
                    window.attributes = attrs
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        val level = android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        AudioArtImageLoaderProvider.trimMemory(level)
        RemoteArtImageLoaderProvider.trimMemory(level)
        ArtworkColorExtractor.trimMemory(level)
        LastFmRepository.trimActiveCaches(level)
        DeviceMusicScanner.trimMemory(level)
    }
}
