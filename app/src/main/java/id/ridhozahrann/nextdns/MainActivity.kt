package id.ridhozahrann.nextdns

import android.app.UiModeManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.security.BiometricAuthHelper
import id.ridhozahrann.nextdns.core.security.BiometricAuthOutcome
import id.ridhozahrann.nextdns.core.security.BiometricAvailability
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.SharedPreferencesStore
import id.ridhozahrann.nextdns.core.util.extractDomainFromSharedText
import id.ridhozahrann.nextdns.tile.NextDnsTileService
import id.ridhozahrann.nextdns.ui.screens.AppLockScreen
import id.ridhozahrann.nextdns.ui.screens.AuthScreen
import id.ridhozahrann.nextdns.ui.screens.ConnectionErrorScreen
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

    private lateinit var biometricAuthHelper: BiometricAuthHelper
    private var biometricAvailabilityState by mutableStateOf(BiometricAvailability.UNAVAILABLE)
    private var pendingOpenTroubleshooter by mutableStateOf(false)
    private var pendingSharedDomain by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        biometricAuthHelper = BiometricAuthHelper(this)
        biometricAvailabilityState = biometricAuthHelper.checkAvailability()

        val initialPrefs = SharedPreferencesStore(applicationContext)
        val initialThemeMode = initialPrefs.themeMode
        val isSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialDarkTheme = when (initialThemeMode) {
            AppThemeMode.DARK, AppThemeMode.SHIELD_DARK, AppThemeMode.AMOLED -> true
            AppThemeMode.LIGHT -> false
            AppThemeMode.SYSTEM -> isSystemDark
        }
        window.setBackgroundDrawable(
            ColorDrawable(
                launchBackgroundColorInt(
                    initialDarkTheme,
                    amoled = initialThemeMode == AppThemeMode.AMOLED,
                    shieldDark = initialThemeMode == AppThemeMode.SHIELD_DARK,
                ),
            ),
        )
        applySecureWindowFlag(initialPrefs.appLockEnabled && initialPrefs.hideAppPreview)
        enableEdgeToEdge(
            statusBarStyle = systemBarStyleFor(initialDarkTheme),
            navigationBarStyle = systemBarStyleFor(initialDarkTheme),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val strings = AppStrings.En
            val darkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK, AppThemeMode.SHIELD_DARK, AppThemeMode.AMOLED -> true
            }

            LaunchedEffect(state.activeProfile?.id, state.activeProfile?.name) {
                NextDnsTileService.requestRefresh(applicationContext)
            }

            LaunchedEffect(state.themeMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        val uiModeManager = getSystemService(UiModeManager::class.java)
                        val nightMode = when (state.themeMode) {
                            AppThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                            AppThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                            AppThemeMode.DARK, AppThemeMode.SHIELD_DARK, AppThemeMode.AMOLED -> UiModeManager.MODE_NIGHT_YES
                        }
                        uiModeManager?.setApplicationNightMode(nightMode)
                    }
                }
            }

            LaunchedEffect(state.appLockEnabled, state.hideAppPreview) {
                applySecureWindowFlag(state.appLockEnabled && state.hideAppPreview)
            }

            DisposableEffect(darkTheme, state.themeMode) {
                window.setBackgroundDrawable(
                    ColorDrawable(
                        launchBackgroundColorInt(
                            darkTheme,
                            amoled = state.themeMode == AppThemeMode.AMOLED,
                            shieldDark = state.themeMode == AppThemeMode.SHIELD_DARK,
                        ),
                    ),
                )
                val barStyle = systemBarStyleFor(darkTheme)
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                onDispose {}
            }

            val showLockOverlay = state.appLockEnabled &&
                state.isAppLocked &&
                state.authStage != AuthStage.UNAUTHENTICATED

            var lockErrorMessage by remember { mutableStateOf<String?>(null) }
            var hasAutoPrompted by remember { mutableStateOf(false) }

            fun requestUnlock() {
                biometricAuthHelper.authenticate(
                    title = strings.appLockPromptTitle,
                    subtitle = strings.appLockPromptSubtitle,
                    fallbackButtonLabel = strings.appLockFallbackButton,
                ) { outcome ->
                    when (outcome) {
                        BiometricAuthOutcome.Success -> {
                            lockErrorMessage = null
                            viewModel.unlockApp()
                            viewModel.checkDnsConnectionIfStale()
                        }
                        BiometricAuthOutcome.Cancelled -> {
                            lockErrorMessage = strings.appLockCancelledHint
                        }
                        is BiometricAuthOutcome.Error -> {
                            lockErrorMessage = outcome.message.ifBlank { strings.appLockCancelledHint }
                        }
                    }
                }
            }

            LaunchedEffect(showLockOverlay) {
                if (showLockOverlay) {
                    if (!hasAutoPrompted) {
                        hasAutoPrompted = true
                        requestUnlock()
                    }
                } else {
                    hasAutoPrompted = false
                    lockErrorMessage = null
                }
            }

            CompositionLocalProvider(LocalStrings provides strings) {
                NextDnsTheme(themeMode = state.themeMode) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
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
                                        onSubmitApiKey = viewModel::loginWithApiKey,
                                        onClearError = viewModel::clearAuthError,
                                    )
                                }

                                AuthStage.CONNECTION_ERROR -> {
                                    ConnectionErrorScreen(
                                        message = state.authError,
                                        onRetry = viewModel::restoreSession,
                                        onSignOut = viewModel::logout,
                                    )
                                }

                                AuthStage.NO_PROFILES -> {
                                    NoProfilesScreen(
                                        statusMessage = state.authError,
                                        isBusy = state.isMutatingProfile || state.isAuthenticating || state.isSwitchingAccount,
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
                                        biometricAvailability = biometricAvailabilityState,
                                        openTroubleshooterRequest = pendingOpenTroubleshooter,
                                        onConsumeOpenTroubleshooter = { pendingOpenTroubleshooter = false },
                                        sharedDomainRequest = pendingSharedDomain,
                                        onConsumeSharedDomain = { pendingSharedDomain = null },
                                        onToggleAppLock = { targetEnabled ->
                                            val avail = biometricAuthHelper.checkAvailability()
                                            biometricAvailabilityState = avail
                                            if (targetEnabled) {
                                                if (avail != BiometricAvailability.AVAILABLE) return@HomeShell
                                                biometricAuthHelper.authenticate(
                                                    title = strings.appLockEnablePromptTitle,
                                                    subtitle = strings.appLockPromptSubtitle,
                                                    fallbackButtonLabel = strings.appLockFallbackButton,
                                                ) { outcome ->
                                                    if (outcome is BiometricAuthOutcome.Success) {
                                                        viewModel.setAppLockEnabled(true)
                                                    }
                                                }
                                            } else {
                                                if (avail == BiometricAvailability.AVAILABLE) {
                                                    biometricAuthHelper.authenticate(
                                                        title = strings.appLockDisablePromptTitle,
                                                        subtitle = strings.appLockPromptSubtitle,
                                                        fallbackButtonLabel = strings.appLockFallbackButton,
                                                    ) { outcome ->
                                                        if (outcome is BiometricAuthOutcome.Success) {
                                                            viewModel.setAppLockEnabled(false)
                                                        }
                                                    }
                                                } else {
                                                    viewModel.setAppLockEnabled(false)
                                                }
                                            }
                                        },
                                        onOpenSecuritySettings = {
                                            BiometricAuthHelper.openSecuritySettings(this@MainActivity)
                                        },
                                    )
                                }
                            }

                            if (showLockOverlay) {
                                AppLockScreen(
                                    errorMessage = lockErrorMessage,
                                    onUnlockClick = { requestUnlock() },
                                    onMoveToBackground = { moveTaskToBack(true) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !biometricAuthHelper.isPromptInFlight) {
            viewModel.onAppBackgrounded(SystemClock.elapsedRealtime())
        }
    }

    override fun onResume() {
        super.onResume()
        val latestAvailability = biometricAuthHelper.checkAvailability()
        biometricAvailabilityState = latestAvailability
        viewModel.onAppForegrounded(
            elapsedRealtimeMillis = SystemClock.elapsedRealtime(),
            biometricStillAvailable = latestAvailability == BiometricAvailability.AVAILABLE,
        )
        if (!viewModel.uiState.value.isAppLocked) {
            viewModel.checkDnsConnectionIfStale()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::biometricAuthHelper.isInitialized) {
            biometricAuthHelper.cancelPending()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        when (incoming.action) {
            Intent.ACTION_SEND -> {
                if (incoming.type?.startsWith("text/") == true) {
                    val extracted = extractDomainFromSharedText(incoming.getStringExtra(Intent.EXTRA_TEXT))
                        ?: extractDomainFromSharedText(incoming.getStringExtra(Intent.EXTRA_SUBJECT))
                    if (extracted != null) {
                        pendingSharedDomain = extracted
                    }
                }
            }
            else -> {
                if (incoming.getBooleanExtra(NextDnsTileService.EXTRA_OPEN_TROUBLESHOOTER, false)) {
                    pendingOpenTroubleshooter = true
                }
            }
        }
    }

    private fun applySecureWindowFlag(secure: Boolean) {
        if (secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun launchBackgroundColorInt(
        darkTheme: Boolean,
        amoled: Boolean = false,
        shieldDark: Boolean = false,
    ): Int = when {
        amoled -> LAUNCH_BG_AMOLED
        shieldDark -> LAUNCH_BG_SHIELD_DARK
        darkTheme -> LAUNCH_BG_DARK
        else -> LAUNCH_BG_LIGHT
    }

    private fun systemBarStyleFor(darkTheme: Boolean): SystemBarStyle =
        if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }

    private companion object {
        const val LAUNCH_BG_LIGHT = 0xFFFAFAFA.toInt()
        const val LAUNCH_BG_DARK = 0xFF0F172A.toInt()
        const val LAUNCH_BG_SHIELD_DARK = 0xFF0F172A.toInt()
        const val LAUNCH_BG_AMOLED = 0xFF000000.toInt()
    }
}
