package com.ssoma.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.ssoma.app.core.ui.theme.SSOMATheme
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.presentation.auth.AuthViewModel
import com.ssoma.app.presentation.navigation.NavGraph

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModel.Factory(SSOMAApp.instance.authRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Se abrió tocando una notificación del celular
        if (savedInstanceState == null) atenderIntent(intent)
        setContent {
            // El modo oscuro se elige en Configuración y se aplica al instante
            val modoOscuro by SSOMAApp.instance.preferencias.modoOscuro.collectAsState()
            SSOMATheme(darkTheme = modoOscuro) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = SurfaceGray
                ) {
                    NavGraph(viewModel = authViewModel)
                }
            }
        }
    }

    // La app ya estaba abierta y se tocó una notificación
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        atenderIntent(intent)
    }

    private fun atenderIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_ABRIR_NOTIFICACIONES, false) == true) {
            SSOMAApp.instance.avisos.solicitarAbrirNotificaciones()
            intent.removeExtra(EXTRA_ABRIR_NOTIFICACIONES)
        }
    }

    companion object {
        const val EXTRA_ABRIR_NOTIFICACIONES = "abrir_notificaciones"
    }
}
