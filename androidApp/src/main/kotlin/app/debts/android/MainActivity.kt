package app.debts.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.debts.presentation.DebtsViewModel
import app.debts.ui.App
import app.debts.ui.isDark

class MainActivity : ComponentActivity() {
    private val app
        get() = application as DebtsApplication

    private val viewModel: DebtsViewModel by viewModels {
        viewModelFactory { initializer { DebtsViewModel(app.repository) } }
    }
    private var opened = false

    private val consent =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
            app.auth.onConsentResult(it.data)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app.auth.showConsent = { consent.launch(IntentSenderRequest.Builder(it).build()) }
        setContent {
            // The theme can be set in the app, so the status bar icons have to follow it.
            val dark = isDark(viewModel.app.theme)
            LaunchedEffect(dark) {
                val bars =
                    if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            App(viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        // The repository already does this when it is first created.
        if (opened) viewModel.refresh()
        opened = true
    }

    override fun onDestroy() {
        if (isFinishing) app.auth.showConsent = null
        super.onDestroy()
    }
}
