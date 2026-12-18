package com.developbettersolutions.miqaat.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.home.HomeScreen
import com.developbettersolutions.miqaat.ui.qibla.QiblaScreen
import com.developbettersolutions.miqaat.ui.radio.RadioScreen
import com.developbettersolutions.miqaat.ui.settings.SettingsScreen
import com.developbettersolutions.miqaat.ui.theme.Background
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import com.developbettersolutions.miqaat.vm.MiqaatViewModel

private enum class Tab(val icon: ImageVector, val labelKey: String) {
    HOME(Icons.Filled.Home, "tab.home"),
    QIBLA(Icons.Filled.Explore, "tab.qibla"),
    RADIO(Icons.Filled.Radio, "tab.radio"),
}

/**
 * The app shell: a 3-tab bottom bar (Home, Qibla, Radio) over the shared view
 * model, with Settings presented as a full-screen overlay from the Home gear.
 */
@Composable
fun AppScaffold(
    vm: MiqaatViewModel,
    state: MiqaatUiState,
    onToggleNotifications: () -> Unit,
    onUseMyLocation: () -> Unit,
) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsScreen(
            vm = vm,
            state = state,
            onUseMyLocation = onUseMyLocation,
            onClose = { showSettings = false },
        )
        return
    }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = Card) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = tr(t.labelKey)) },
                        label = { Text(tr(t.labelKey)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Primary,
                            selectedTextColor = Primary,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                            indicatorColor = Card,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    state = state,
                    notificationsEnabled = state.settings.notificationsEnabled,
                    onToggleNotifications = onToggleNotifications,
                    onOpenSettings = { showSettings = true },
                )
                Tab.QIBLA -> QiblaScreen(vm, state)
                Tab.RADIO -> RadioScreen()
            }
        }
    }
}
