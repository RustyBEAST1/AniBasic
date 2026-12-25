package app.anibasic.android

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.repository.AniListPosterRepository
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.model.TitlePreference
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.usecase.SyncProviderUseCase
import app.anibasic.android.ui.navigation.AniBasicAppShell
import app.anibasic.android.ui.theme.LocalAniListPosterRepository
import app.anibasic.android.ui.theme.AniBasicTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferencesRepository: PreferencesRepositoryImpl
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var syncProvider: SyncProviderUseCase
    @Inject lateinit var aniListPosterRepository: AniListPosterRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Draw the deep canvas into the display-cutout area on API 28-34; Android 15+ already
        // enforces edge-to-edge for apps targeting 35. Content stays clear of the cutout through
        // the horizontal safe-drawing inset in AniAppScaffold.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        handleOAuthIntent(intent)

        setContent {
            val appearance by preferencesRepository.observeAppearance()
                .collectAsStateWithLifecycle()
            val titleLanguage by preferencesRepository.observePreferredTitle()
                .collectAsStateWithLifecycle()
            // System bar icons must follow the app's own theme mode, not just the system setting,
            // so a light app theme on a dark system keeps its status icons readable (and vice versa).
            val barsDark = when (appearance.themeMode) {
                ExtendedThemeMode.SYSTEM -> isSystemInDarkTheme()
                ExtendedThemeMode.LIGHT -> false
                ExtendedThemeMode.DARK, ExtendedThemeMode.AMOLED -> true
            }
            SideEffect {
                // Keep the global title preference in sync with the persisted DataStore flow so
                // every composable reading Anime.preferredTitle recomposes when it changes.
                TitlePreference.language = titleLanguage
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !barsDark
                    isAppearanceLightNavigationBars = !barsDark
                }
            }

            CompositionLocalProvider(LocalAniListPosterRepository provides aniListPosterRepository) {
                AniBasicTheme(appearance = appearance) {
                    AniBasicAppShell()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "anibasic") return
        lifecycleScope.launch {
            when (val result = authRepository.handleRedirect(data.toString())) {
                is AppResult.Success -> {
                    val account = result.data
                    Toast.makeText(
                        this@MainActivity,
                        "Connected ${account.provider.displayName} as ${account.username}",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (preferencesRepository.get().autoSyncOnConnect) {
                        syncProvider(account.provider, SyncTrigger.CONNECT)
                    }
                }

                is AppResult.Failure -> {
                    Toast.makeText(
                        this@MainActivity,
                        result.error.userMessage(),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }
}
