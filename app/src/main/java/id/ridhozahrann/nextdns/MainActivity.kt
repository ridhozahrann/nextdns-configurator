package id.ridhozahrann.nextdns

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

        viewModel = ViewModelProvider(
            this,
            MainViewModel.Factory(applicationContext),
        )[MainViewModel::class.java]

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            NextDnsTheme(themeMode = state.themeMode) {
                when (state.authStage) {
                    AuthStage.INITIALIZING -> {
                        Scaffold { innerPadding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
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
}
