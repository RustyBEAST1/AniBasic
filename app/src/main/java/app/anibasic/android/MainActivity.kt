package app.anibasic.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.anibasic.android.core.AppResult
import app.anibasic.android.core.userMessage
import app.anibasic.android.data.artwork.BetterPosterRepository
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.usecase.SyncProviderUseCase
import app.anibasic.android.ui.navigation.AniBasicAppShell
import app.anibasic.android.ui.theme.LocalPosterRepository
import app.anibasic.android.ui.theme.AniBasicTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferencesRepository: PreferencesRepositoryImpl
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var syncProvider: SyncProviderUseCase
    @Inject lateinit var betterPosterRepository: BetterPosterRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOAuthIntent(intent)

        setContent {
            val appearance by preferencesRepository.observeAppearance()
                .collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalPosterRepository provides betterPosterRepository) {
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
