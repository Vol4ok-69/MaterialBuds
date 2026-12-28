package com.pixelpods.app.ui.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.pixelpods.app.MainActivity
import com.pixelpods.app.R
import com.pixelpods.app.data.AirPodsRepository
import com.pixelpods.app.ui.components.FastPairHalfSheet
import com.pixelpods.app.ui.i18n.LocalAppStrings
import com.pixelpods.app.ui.i18n.resolveStrings
import com.pixelpods.app.ui.theme.PixelPodsTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Displays the authentic Google Fast Pair half-sheet as a true system overlay (TYPE_APPLICATION_OVERLAY)
 * so Android 14-17 Background Activity Launch (BAL) restrictions never block it.
 */
object FastPairOverlayManager {
    private const val TAG = "FastPairOverlay"

    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentView: ComposeView? = null
    private var currentOwner: OverlayLifecycleOwner? = null

    private val _isShowing = MutableStateFlow(false)
    val isShowing: StateFlow<Boolean> = _isShowing.asStateFlow()

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun show(context: Context) {
        val appContext = context.applicationContext
        if (!Settings.canDrawOverlays(appContext)) {
            Log.w(TAG, "SYSTEM_ALERT_WINDOW not granted, skipping overlay")
            return
        }

        mainHandler.post {
            dismissInternal(appContext)

            val windowManager = appContext.getSystemService(WindowManager::class.java) ?: return@post
            val owner = OverlayLifecycleOwner()
            owner.onCreate()
            owner.onStart()
            owner.onResume()

            val themedContext = ContextThemeWrapper(appContext, R.style.Theme_PixelPods)
            val composeView = ComposeView(themedContext).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)

                setContent {
                    PixelPodsTheme {
                        val baseState by AirPodsRepository.state.collectAsStateWithLifecycle()
                        val previewOverride by AirPodsRepository.previewModelOverride.collectAsStateWithLifecycle()
                        val state = if (previewOverride != null) {
                            baseState.copy(
                                model = previewOverride!!,
                                modelLabel = "${previewOverride!!.displayName} (демо)"
                            )
                        } else {
                            baseState
                        }
                        val appStrings = remember(baseState.languageOverride) {
                            resolveStrings(baseState.languageOverride)
                        }
                        CompositionLocalProvider(LocalAppStrings provides appStrings) {
                            FastPairHalfSheet(
                                state = state,
                                autoDismissMs = 6000L,
                                onDismiss = { dismiss(appContext) },
                                onOpenApp = {
                                    runCatching {
                                        appContext.startActivity(
                                            Intent(appContext, MainActivity::class.java).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }

            runCatching {
                windowManager.addView(composeView, params)
                currentView = composeView
                currentOwner = owner
                _isShowing.value = true
                Log.i(TAG, "Fast Pair overlay shown")
            }.onFailure {
                Log.e(TAG, "Failed to add overlay: ${it.message}")
                _isShowing.value = false
                owner.onDestroy()
            }
        }
    }

    fun dismiss(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            dismissInternal(appContext)
        }
    }

    private fun dismissInternal(context: Context) {
        val view = currentView ?: return
        currentView = null
        val owner = currentOwner
        currentOwner = null
        _isShowing.value = false

        val windowManager = context.getSystemService(WindowManager::class.java)
        runCatching { windowManager?.removeViewImmediate(view) }
        runCatching { owner?.onDestroy() }
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        SavedStateRegistryOwner,
        ViewModelStoreOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun onStart() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }

        fun onResume() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            viewModelStore.clear()
        }
    }
}
