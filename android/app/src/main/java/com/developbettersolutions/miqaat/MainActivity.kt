package com.developbettersolutions.miqaat

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developbettersolutions.miqaat.i18n.ProvideAppLang
import com.developbettersolutions.miqaat.ui.onboarding.OnboardingScreen
import com.developbettersolutions.miqaat.ui.shell.AppScaffold
import com.developbettersolutions.miqaat.ui.theme.Background
import com.developbettersolutions.miqaat.ui.theme.MiqaatTheme
import com.developbettersolutions.miqaat.vm.MiqaatViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MiqaatApp() }
    }
}

@Composable
private fun MiqaatApp() {
    val context = LocalContext.current
    val vm: MiqaatViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result -> vm.onLocationPermission(result.values.any { it }) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> vm.refreshNotificationStatus(granted) }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun needsNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    LaunchedEffect(Unit) {
        vm.start()
        vm.refreshNotificationStatus(NotificationManagerCompat.from(context).areNotificationsEnabled())
        if (hasLocationPermission()) vm.onLocationPermission(true)
        if (needsNotificationPermission()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val onUseMyLocation: () -> Unit = {
        vm.useCurrentLocation()
        if (!hasLocationPermission()) {
            locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    val onToggleNotifications: () -> Unit = {
        val newValue = !state.settings.notificationsEnabled
        vm.setNotificationsEnabled(newValue)
        if (newValue && needsNotificationPermission()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    MiqaatTheme {
        ProvideAppLang(state.settings.effectiveLanguage) {
            Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                if (!state.settings.onboardingComplete) {
                    OnboardingScreen(vm = vm, state = state, onRequestLocation = onUseMyLocation)
                } else {
                    AppScaffold(
                        vm = vm,
                        state = state,
                        onToggleNotifications = onToggleNotifications,
                        onUseMyLocation = onUseMyLocation,
                    )
                }
            }
        }
    }
}
