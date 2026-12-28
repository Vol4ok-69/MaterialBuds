package com.pixelpods.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixelpods.app.data.AirPodsRepository
import com.pixelpods.app.ui.components.FastPairHalfSheet
import com.pixelpods.app.ui.i18n.LocalAppStrings
import com.pixelpods.app.ui.i18n.resolveStrings
import com.pixelpods.app.ui.theme.PixelPodsTheme

class PopupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AirPodsRepository.init(this)

        setContent {
            PixelPodsTheme {
                val state by AirPodsRepository.state.collectAsStateWithLifecycle()
                val appStrings = remember(state.languageOverride) { resolveStrings(state.languageOverride) }
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    FastPairHalfSheet(
                        state = state,
                        autoDismissMs = 6000L,
                        onDismiss = { finish() },
                        onOpenApp = {
                            startActivity(
                                Intent(this, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                            )
                            finish()
                        }
                    )
                }
            }
        }
    }
}
