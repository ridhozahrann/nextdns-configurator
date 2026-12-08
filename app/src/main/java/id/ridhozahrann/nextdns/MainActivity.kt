package id.ridhozahrann.nextdns

import android.app.UiModeManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.i18n.stringsFor
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.SharedPreferencesStore
import id.ridhozahrann.nextdns.ui.screens.AuthScreen
import id.ridhozahrann.nextdns.ui.screens.HomeShell
import id.ridhozahrann.nextdns.ui.screens.NoProfilesScreen
import id.ridhozahrann.nextdns.ui.state.AuthStage
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.theme.NextDnsTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by lazy {
        ViewModelProvider(
            this,
            MainViewModel.Factory(applicationContext),
        )[MainViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialThemeMode = SharedPreferencesStore(applicationContext).themeMode
        val isSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialDarkTheme = when (initialThemeMode) {
            AppThemeMode.DARK -> true
            AppThemeMode.LIGHT -> false
            AppThemeMode.SYSTEM -> isSystemDark
        }
        window.setBackgroundDrawable(ColorDrawable(launchBackgroundColorInt(initialDarkTheme)))
        enableEdgeToEdge(
            statusBarStyle = systemBarStyleFor(initialDarkTheme),
            navigationBarStyle = systemBarStyleFor(initialDarkTheme),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val strings = stringsFor(state.appLanguage)
            val darkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(state.themeMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        val uiModeManager = getSystemService(UiModeManager::class.java)
                        val nightMode = when (state.themeMode) {
                            AppThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                            AppThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                            AppThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                        }
                        uiModeManager?.setApplicationNightMode(nightMode)
                    }
                }
            }

            DisposableEffect(darkTheme) {
                window.setBackgroundDrawable(ColorDrawable(launchBackgroundColorInt(darkTheme)))
                val barStyle = systemBarStyleFor(darkTheme)
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                onDispose {}
            }

            CompositionLocalProvider(LocalStrings provides strings) {
                NextDnsTheme(themeMode = state.themeMode) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        when (state.authStage) {
                            AuthStage.INITIALIZING -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = LocalStrings.current.loadingSession,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 14.dp),
                                    )
                                }
                            }

                            AuthStage.UNAUTHENTICATED -> {
                                AuthScreen(
                                    isLoading = state.isAuthenticating,
                                    errorMessage = state.authError,
                                    appLanguage = state.appLanguage,
                                    onSelectLanguage = viewModel::setAppLanguage,
                                    onSubmitApiKey = viewModel::loginWithApiKey,
                                    onClearError = viewModel::clearAuthError,
                                )
                            }

                            AuthStage.NO_PROFILES -> {
                                NoProfilesScreen(
                                    statusMessage = state.authError,
                                    isBusy = state.isMutatingProfile || state.isAuthenticating || state.isSwitchingAccount,
                                    appLanguage = state.appLanguage,
                                    onSelectLanguage = viewModel::setAppLanguage,
                                    events = viewModel.events,
                                    accounts = state.accounts,
                                    activeAccountId = state.activeAccountId,
                                    onSwitchAccount = { id -> viewModel.switchAccount(id) },
                                    onCreateProfile = viewModel::createProfile,
                                    onReload = viewModel::restoreSession,
                                    onLogout = viewModel::logout,
                                )
                            }

                            AuthStage.AUTHENTICATED -> {
                                HomeShell(
                                    state = state,
                                    viewModel = viewModel,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkDnsConnectionIfStale()
    }

    private fun launchBackgroundColorInt(darkTheme: Boolean): Int =
        if (darkTheme) LAUNCH_BG_DARK else LAUNCH_BG_LIGHT

    private fun systemBarStyleFor(darkTheme: Boolean): SystemBarStyle =
        if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }

    private companion object {
        const val LAUNCH_BG_LIGHT = 0xFFF8F9FD.toInt()
        const val LAUNCH_BG_DARK = 0xFF111318.toInt()
    }
}
