package com.sysgas.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.presentation.navigation.SysgasNavigation
import com.sysgas.app.ui.theme.SysgasTheme
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    /** Pedido pendiente de abrir Seguimiento (al tocar una notificación). La navegación lo confirma. */
    private val openTrackingRequest = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val auth = SupabaseClientProvider.client.auth
        // El logo se mantiene mientras se recupera la sesión guardada: así no parpadea el login.
        splash.setKeepOnScreenCondition { auth.sessionStatus.value is SessionStatus.Initializing }

        SupabaseClientProvider.client.handleDeeplinks(intent)
        if (savedInstanceState == null) openTrackingRequest.value = intent.wantsTracking()
        enableEdgeToEdge()

        setContent {
            val openTracking by openTrackingRequest.collectAsStateWithLifecycle()
            SysgasTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SysgasNavigation(
                        openTrackingRequested = openTracking,
                        onTrackingRequestHandled = { openTrackingRequest.value = false },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        SupabaseClientProvider.client.handleDeeplinks(intent)
        if (intent.wantsTracking()) openTrackingRequest.value = true
    }

    private fun Intent?.wantsTracking() = this?.getBooleanExtra(EXTRA_OPEN_TRACKING, false) == true

    companion object {
        const val EXTRA_OPEN_TRACKING = "open_tracking"
    }
}
