package id.ridhozahrann.nextdns

import android.graphics.Color as AndroidColor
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.i18n.stringsFor
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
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
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val strings = stringsFor(state.appLanguage)
            val darkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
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
                                    isBusy = state.isMutatingProfile || state.isAuthenticating,
                                    appLanguage = state.appLanguage,
                                    onSelectLanguage = viewModel::setAppLanguage,
                                    events = viewModel.events,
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
        viewModel.refreshAndroidPrivateDns()
    }
}
