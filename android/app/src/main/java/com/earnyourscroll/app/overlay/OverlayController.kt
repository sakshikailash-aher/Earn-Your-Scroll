package com.earnyourscroll.app.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.earnyourscroll.app.domain.GameChoice
import com.earnyourscroll.app.domain.TargetApp
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Attaches and updates the full-screen Jetpack Compose blocking overlay using WindowManager.
 */
class OverlayController(
    private val context: Context,
    private val onLaunchGame: (GameChoice) -> Unit,
    private val onGoHome: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val uiState = MutableStateFlow(OverlayUiState())

    private var rootContainer: FrameLayout? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    val isShowing: Boolean
        get() = rootContainer != null

    val isPreviewShowing: Boolean
        get() = rootContainer != null && uiState.value.isPreview

    fun show(app: TargetApp, mode: OverlayMode) {
        if (!Settings.canDrawOverlays(context)) return

        uiState.value = OverlayUiState(targetApp = app, mode = mode)
        if (rootContainer != null) return

        val owner = OverlayLifecycleOwner()
        val container = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    if (uiState.value.isPreview) {
                        hide()
                    } else {
                        onGoHome()
                    }
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val state by uiState.collectAsState()
                MaterialTheme {
                    BlockingOverlayContent(
                        state = state,
                        onLaunchGame = { choice ->
                            hide()
                            onLaunchGame(choice)
                        },
                        onClosePreview = { hide() },
                        onGoHome = {
                            hide()
                            onGoHome()
                        }
                    )
                }
            }
        }

        container.addView(composeView)
        owner.attachToView(container)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        runCatching {
            windowManager.addView(container, layoutParams)
            rootContainer = container
            lifecycleOwner = owner
        }.onFailure {
            owner.destroy()
        }
    }

    fun hide() {
        val container = rootContainer ?: return
        rootContainer = null
        runCatching { windowManager.removeViewImmediate(container) }
        lifecycleOwner?.destroy()
        lifecycleOwner = null
    }
}
