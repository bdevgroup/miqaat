package com.developbettersolutions.miqaat.ui.home

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.ui.theme.Secondary
import com.developbettersolutions.miqaat.vm.LocationState
import com.developbettersolutions.miqaat.vm.MiqaatUiState

/**
 * The rich Home tab, composed to mirror the live iOS `HomeView` in a phone
 * column: a location header, the ambient solar-phase hero, the Hijri clock, the
 * prayer grid, a slot for the daily content tabs and the support card. Every
 * card reads from the shared [MiqaatUiState]; no prayer maths happens here.
 *
 * The [DailyTabs] slot below [PrayerGrid] is owned by the Content feature
 * session (`content/` + `DailyTabs`/`VerseOfDay`) and is left as a placeholder
 * so the two sessions do not collide.
 */
@Composable
fun HomeScreen(
    state: MiqaatUiState,
    notificationsEnabled: Boolean,
    onToggleNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val notifDenied = notificationsEnabled && !state.notificationsGranted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header: location + notification toggle + settings gear.
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = locationIcon(state.locationState),
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(
                    state.location.name,
                    color = Ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onToggleNotifications) {
                    Icon(
                        imageVector = bellIcon(notificationsEnabled, notifDenied),
                        contentDescription = null,
                        tint = if (notificationsEnabled && !notifDenied) Primary else Muted,
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = tr("settings.title"), tint = Muted)
                }
            }

            if (state.locationState == LocationState.DENIED || notifDenied) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.locationState == LocationState.DENIED) {
                        StatusChip(
                            icon = Icons.Filled.MyLocation,
                            text = tr("home.loc_chip"),
                            onClick = onOpenSettings,
                        )
                    }
                    if (notifDenied) {
                        StatusChip(
                            icon = Icons.Filled.NotificationsOff,
                            text = tr("home.notif_chip"),
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        NextPrayerHero(state)
        HijriCard(state)
        PrayerGrid(state)

        // --- DailyTabs slot (owned by the Content session) ---------------------
        // The verse / hadith / Kahf tabs render here once `content/` lands.

        SupportCard()
    }
}

@Composable
private fun StatusChip(icon: ImageVector, text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(shape)
            .background(Secondary)
            .border(1.dp, Border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Muted, modifier = Modifier.padding(end = 1.dp))
        Text(text, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
    }
}

private fun locationIcon(state: LocationState): ImageVector = when (state) {
    LocationState.DENIED -> Icons.Filled.LocationOff
    else -> Icons.Filled.LocationOn
}

private fun bellIcon(enabled: Boolean, denied: Boolean): ImageVector = when {
    !enabled -> Icons.Filled.NotificationsOff
    denied -> Icons.Filled.NotificationsActive
    else -> Icons.Filled.Notifications
}

/** i18n key suffix for a prayer marker (prayer.<key>). Shared across ui/home/. */
val Prayer.i18nKey: String
    get() = when (this) {
        Prayer.FAJR -> "fajr"
        Prayer.SUNRISE -> "sunrise"
        Prayer.DHUHR -> "dhuhr"
        Prayer.ASR -> "asr"
        Prayer.MAGHRIB -> "maghrib"
        Prayer.ISHA -> "isha"
    }
