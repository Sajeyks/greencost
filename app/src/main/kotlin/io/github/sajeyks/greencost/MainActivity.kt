package io.github.sajeyks.greencost

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sajeyks.greencost.core.designsystem.theme.GreenCostTheme
import io.github.sajeyks.greencost.core.model.AppLink
import io.github.sajeyks.greencost.core.model.Appearance
import io.github.sajeyks.greencost.navigation.GreenCostNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Hold the splash until we know whether to show onboarding, so there is no flash.
        splash.setKeepOnScreenCondition { viewModel.state.value is MainUiState.Loading }
        enableEdgeToEdge()
        // Only a fresh start reads the link; after a rotation it was already followed.
        if (savedInstanceState == null) viewModel.open(AppLink.decode(intent?.getStringExtra(AppLink.EXTRA)))
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val ready = state as? MainUiState.Ready ?: return@setContent
            val dark = shouldUseDark(ready.appearance)
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose { }
            }
            // The start screen is decided once; finishing onboarding navigates away itself.
            val startOnboarding = remember { !ready.onboardingComplete }
            val link by viewModel.link.collectAsStateWithLifecycle()
            GreenCostTheme(darkTheme = dark) {
                GreenCostNavHost(startWithOnboarding = startOnboarding, link = link, onLinkHandled = viewModel::linkHandled)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.open(AppLink.decode(intent.getStringExtra(AppLink.EXTRA)))
    }
}

@Composable
private fun shouldUseDark(appearance: Appearance): Boolean = when (appearance) {
    Appearance.SYSTEM -> isSystemInDarkTheme()
    Appearance.LIGHT -> false
    Appearance.DARK -> true
}
