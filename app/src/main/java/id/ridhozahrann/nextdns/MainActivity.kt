package id.ridhozahrann.nextdns

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ridhozahrann.nextdns.core.storage.AndroidKeystoreApiKeyStore
import id.ridhozahrann.nextdns.core.storage.SharedPreferencesStore
import id.ridhozahrann.nextdns.data.api.NextDnsApiClient
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.ui.screens.AuthScreen
import id.ridhozahrann.nextdns.ui.screens.HomeShell
import id.ridhozahrann.nextdns.ui.state.AuthStage
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.theme.NextDnsTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val catalog = FeatureCatalog.loadFromAssets(applicationContext)
        viewModel = MainViewModel(
            repository = NextDnsApiClient(),
            keyStore = AndroidKeystoreApiKeyStore(applicationContext),
            prefsStore = SharedPreferencesStore(applicationContext),
            catalog = catalog,
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            NextDnsTheme(themeMode = state.themeMode) {
                when (state.authStage) {
                    AuthStage.INITIALIZING -> {
                        Scaffold { _ ->
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(
                                    14.dp,
                                    Alignment.CenterVertically,
                                ),
                            ) {
                                CircularProgressIndicator()
                                Text("Memuat sesi NextDNS...")
                            }
                        }
                    }
                    AuthStage.UNAUTHENTICATED -> {
                        AuthScreen(
                            isLoading = state.isAuthenticating,
                            errorMessage = state.authError,
                            onSubmitApiKey = viewModel::loginWithApiKey,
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

    override fun onDestroy() {
        if (::viewModel.isInitialized) {
            viewModel.dispose()
        }
        super.onDestroy()
    }
}
