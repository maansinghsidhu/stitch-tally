package io.appfactory.stitchtally

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.stitchtally.platform.LaunchExtras
import io.appfactory.stitchtally.ui.AppRoot

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableStateOf(LaunchExtras.TAB_COUNTER)
    private var volumeKeyEnabled: Boolean = false
    private var isCounterTabActive: Boolean = true
    private var volumeStepEvents by mutableIntStateOf(0)
    private var lastVolumeDelta by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedTab = intent?.getStringExtra(LaunchExtras.EXTRA_START_TAB) ?: LaunchExtras.TAB_COUNTER

        setContent {
            AppRoot(
                initialTab = requestedTab,
                onKeepScreenAwakeChanged = { keepAwake ->
                    if (keepAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                },
                onVolumeKeyStateChanged = { enabled, onCounter ->
                    volumeKeyEnabled = enabled
                    isCounterTabActive = onCounter
                },
                volumeStepEvents = volumeStepEvents,
                lastVolumeDelta = lastVolumeDelta,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val tab = intent.getStringExtra(LaunchExtras.EXTRA_START_TAB)
        if (!tab.isNullOrBlank()) {
            requestedTab = tab
        }
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        val delta =
            if (volumeKeyEnabled && isCounterTabActive) {
                when (keyCode) {
                    KeyEvent.KEYCODE_VOLUME_UP -> 1
                    KeyEvent.KEYCODE_VOLUME_DOWN -> -1
                    else -> 0
                }
            } else {
                0
            }
        if (delta != 0) {
            lastVolumeDelta = delta
            volumeStepEvents += 1
        }
        return if (delta != 0) true else super.onKeyDown(keyCode, event)
    }
}
