package io.github.adityasinghmann.devpulse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import io.github.adityasinghmann.devpulse.ui.dashboard.DashboardRoute
import io.github.adityasinghmann.devpulse.ui.settings.SettingsRoute
import io.github.adityasinghmann.devpulse.ui.theme.DevPulseTheme
import kotlinx.serialization.Serializable

@Serializable
object DashboardDestination

@Serializable
object SettingsDestination

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DevPulseTheme {
                RequestNotificationPermission()
                DevPulseNavHost()
            }
        }
    }
}

@Composable
private fun DevPulseNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = DashboardDestination) {
        composable<DashboardDestination> {
            DashboardRoute(onOpenSettings = { navController.navigate(SettingsDestination) })
        }
        composable<SettingsDestination> {
            SettingsRoute(onBack = { navController.popBackStack() })
        }
    }
}

/** Android 13+ needs runtime permission for the evening streak reminder. */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (granted) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
