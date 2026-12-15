package com.developbettersolutions.miqaat

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.developbettersolutions.miqaat.location.LocationRepository
import com.developbettersolutions.miqaat.notifications.PrayerAlarmScheduler
import com.developbettersolutions.miqaat.service.AdhanPrayerTimeService
import com.developbettersolutions.miqaat.ui.PrayerTimesScreen
import com.developbettersolutions.miqaat.ui.VerseOfDayCard
import com.developbettersolutions.miqaat.ui.theme.MiqaatTheme
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiqaatTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen()
                }
            }
        }
    }
}

@SuppressLint("MissingPermission") // currentDeviceLocation() checks the grant itself.
@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    val service = remember { AdhanPrayerTimeService() }
    val locationRepo = remember { LocationRepository(context) }
    val scope = rememberCoroutineScope()

    var location by remember { mutableStateOf(locationRepo.lastKnownOrDefault()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch { locationRepo.currentDeviceLocation()?.let { location = it } }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* result handled by the system; alarms are scheduled regardless */ }

    LaunchedEffect(Unit) {
        if (locationRepo.hasLocationPermission()) {
            locationRepo.currentDeviceLocation()?.let { location = it }
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Keep prayer reminders armed for the current location.
    LaunchedEffect(location) {
        PrayerAlarmScheduler(context).schedule(location = location)
    }

    // Tick once a second to drive the countdown.
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(1000)
        }
    }

    val zone = ZoneId.of(location.zoneId)
    val today = now.atZone(zone).toLocalDate()
    val schedule = remember(location, today) { service.schedule(today, location) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        PrayerTimesScreen(locationName = location.name, schedule = schedule, now = now)
        VerseOfDayCard()
    }
}
