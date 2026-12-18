package com.developbettersolutions.miqaat.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.BuildConfig
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.service.CalculationCatalog
import com.developbettersolutions.miqaat.service.Location
import com.developbettersolutions.miqaat.ui.components.MiqCard
import com.developbettersolutions.miqaat.ui.components.SectionLabel
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import com.developbettersolutions.miqaat.vm.MiqaatViewModel

/**
 * Settings sheet: location, calculation (method/madhab/custom angles), language,
 * and About. The Athan section (reciter, per-prayer, custom upload) is filled by
 * the Athan feature session; its header is shown here as a placeholder.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: MiqaatViewModel,
    state: MiqaatUiState,
    onUseMyLocation: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("settings.done"), tint = Ink)
            }
            Text(tr("settings.title"), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }

        // Location
        MiqCard {
            SectionLabel(tr("section.location"))
            Text(state.location.name, color = Ink, modifier = Modifier.padding(top = 8.dp))
            Text(
                if (state.settings.pinned != null) tr("loc.pinned") else tr("loc.using_gps"),
                color = Muted,
            )
            if (state.settings.pinned != null) {
                TextButton(onClick = onUseMyLocation, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(tr("loc.use_mine"), color = Primary)
                }
            }
            Text(tr("loc.quick_pick"), color = Muted, modifier = Modifier.padding(top = 10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Location.PRESETS.forEach { preset ->
                    AssistChip(onClick = { vm.pin(preset) }, label = { Text(preset.name) })
                }
            }
        }

        // Calculation
        MiqCard {
            SectionLabel(tr("section.calculation"))
            MenuRow(
                label = tr("settings.method"),
                value = CalculationCatalog.methodName(state.settings.method),
                options = CalculationCatalog.methods.map { it.name to it.id },
                onSelect = { vm.setMethod(it) },
            )
            MenuRow(
                label = tr("settings.madhab"),
                value = CalculationCatalog.madhabName(state.settings.madhab),
                options = CalculationCatalog.madhabs.map { "${it.name} · ${it.note}" to it.id },
                onSelect = { vm.setMadhab(it) },
            )
        }

        // Athan (placeholder — filled by the Athan session)
        MiqCard {
            SectionLabel(tr("section.athan"))
            Text(tr("athan.hint.on"), color = Muted, modifier = Modifier.padding(top = 8.dp))
        }

        // Language
        MiqCard {
            SectionLabel(tr("section.language"))
            MenuRow(
                label = tr("section.language"),
                value = state.settings.effectiveLanguage.native,
                options = AppLang.entries.map { it.native to it },
                onSelect = { vm.setLanguage(it) },
            )
        }

        // About
        MiqCard {
            Text("Miqāt", color = Ink, fontWeight = FontWeight.SemiBold)
            Text("${tr("settings.version")} ${BuildConfig.VERSION_NAME}", color = Muted)
        }
    }
}

/** A labelled dropdown row: shows the current [value] and a menu of [options]. */
@Composable
private fun <T> MenuRow(
    label: String,
    value: String,
    options: List<Pair<String, T>>,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Muted)
        Column {
            OutlinedButton(onClick = { expanded = true }) {
                Text(value, color = Ink)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (optLabel, optValue) ->
                    DropdownMenuItem(
                        text = { Text(optLabel) },
                        onClick = {
                            expanded = false
                            onSelect(optValue)
                        },
                    )
                }
            }
        }
    }
}
