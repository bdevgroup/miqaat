package com.developbettersolutions.miqaat.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developbettersolutions.miqaat.BuildConfig
import com.developbettersolutions.miqaat.audio.CustomReciter
import com.developbettersolutions.miqaat.audio.ReciterCatalog
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.location.GeocoderService
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.service.CalculationCatalog
import com.developbettersolutions.miqaat.service.Location
import com.developbettersolutions.miqaat.ui.components.MiqCard
import com.developbettersolutions.miqaat.ui.components.SectionLabel
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import com.developbettersolutions.miqaat.vm.MiqaatViewModel
import kotlinx.coroutines.launch

/**
 * Settings sheet: location (GPS / city search / presets), calculation
 * (method + madhab + custom angles), athan (reciter, per-prayer override, custom
 * upload), language, and About. Mirrors the iOS `SettingsView`; every change
 * applies immediately through the view model and persists.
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

        LocationSection(vm, state, onUseMyLocation)
        CalculationSection(vm, state)
        AthanSection(vm, state)

        // Language
        MiqCard {
            SectionLabel(tr("section.language"))
            MenuRow(
                label = tr("section.language"),
                value = state.settings.effectiveLanguage.native,
                options = AppLang.entries.map { it.native to it },
                selected = state.settings.effectiveLanguage,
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

// --- Location ----------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationSection(
    vm: MiqaatViewModel,
    state: MiqaatUiState,
    onUseMyLocation: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val geocoder = remember { GeocoderService(context) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Location>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        keyboard?.hide()
        searching = true
        scope.launch {
            results = geocoder.search(q)
            searching = false
            searched = true
        }
    }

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

        // City search
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; searched = false },
            placeholder = { Text(tr("loc.search")) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Muted) },
            trailingIcon = {
                if (searching) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
        )
        if (searched && !searching && results.isEmpty()) {
            Text(tr("loc.no_results"), color = Muted, modifier = Modifier.padding(top = 6.dp))
        }
        results.forEach { loc ->
            HorizontalDivider(color = Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        vm.pin(loc)
                        query = ""; results = emptyList(); searched = false
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) {
                    Text(loc.name, color = Ink)
                }
                Text(loc.zoneId, color = Muted, fontSize = 12.sp)
            }
        }

        Text(tr("loc.quick_pick"), color = Muted, modifier = Modifier.padding(top = 10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Location.PRESETS.forEach { preset ->
                AssistChip(onClick = { vm.pin(preset) }, label = { Text(preset.name) })
            }
        }
    }
}

// --- Calculation -------------------------------------------------------------

@Composable
private fun CalculationSection(vm: MiqaatViewModel, state: MiqaatUiState) {
    MiqCard {
        SectionLabel(tr("section.calculation"))
        MenuRow(
            label = tr("settings.method"),
            value = CalculationCatalog.methodName(state.settings.method),
            options = CalculationCatalog.methods.map { it.name to it.id },
            selected = state.settings.method,
            onSelect = { vm.setMethod(it) },
        )
        MenuRow(
            label = tr("settings.madhab"),
            value = CalculationCatalog.madhabName(state.settings.madhab),
            options = CalculationCatalog.madhabs.map { "${it.name} · ${it.note}" to it.id },
            selected = state.settings.madhab,
            onSelect = { vm.setMadhab(it) },
        )
    }
    if (state.settings.method == CalculationCatalog.CUSTOM_METHOD_ID) {
        CustomAnglesCard(vm, state)
    }
}

@Composable
private fun CustomAnglesCard(vm: MiqaatViewModel, state: MiqaatUiState) {
    // Seed from the stored values once; edits flow straight to the view model.
    var fajr by remember { mutableStateOf(state.settings.customFajrAngle?.toString() ?: "") }
    var isha by remember { mutableStateOf(state.settings.customIshaAngle?.toString() ?: "") }

    fun apply() {
        vm.setCustomAngles(fajr.toDoubleOrNull(), isha.toDoubleOrNull(), state.settings.customIshaInterval)
    }

    MiqCard {
        Text(tr("settings.custom_angles"), color = Muted)
        AngleRow(
            label = tr("settings.custom_fajr_angle"),
            value = fajr,
            placeholder = "18",
            onValueChange = { fajr = it; apply() },
        )
        HorizontalDivider(color = Border)
        AngleRow(
            label = tr("settings.custom_isha_angle"),
            value = isha,
            placeholder = "17",
            onValueChange = { isha = it; apply() },
        )
    }
}

@Composable
private fun AngleRow(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(90.dp),
            )
            Text("°", color = Muted, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

// --- Athan -------------------------------------------------------------------

@Composable
private fun AthanSection(vm: MiqaatViewModel, state: MiqaatUiState) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val customList by vm.customReciters.reciters.collectAsStateWithLifecycle()
    val isPlaying by vm.athanPlayer.isPlaying.collectAsStateWithLifecycle()

    var showPerPrayer by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    val noneLabel = tr("athan.none")
    val failedMsg = tr("athan.custom.failed")
    val options = reciterOptions(customList, noneLabel)
    val currentReciter = state.settings.reciter

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importError = null
        adding = true
        val name = (uri.lastPathSegment ?: "Athan").substringAfterLast('/').substringBeforeLast('.')
        scope.launch {
            val id = runCatching { vm.customReciters.add(name, uri) }.getOrNull()
            if (id != null) vm.setReciter(id) else importError = failedMsg
            adding = false
        }
    }

    // Reciter + preview
    MiqCard {
        SectionLabel(tr("section.athan"))
        MenuRow(
            label = tr("athan.reciter"),
            value = reciterDisplay(currentReciter, customList, noneLabel),
            options = options,
            selected = currentReciter,
            onSelect = { vm.setReciter(it) },
        )
        if (currentReciter != ReciterCatalog.NONE_ID) {
            HorizontalDivider(color = Border)
            TextButton(
                onClick = { vm.previewReciter(currentReciter) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
            ) {
                Icon(
                    if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isPlaying) tr("athan.stop_preview") else tr("athan.preview"),
                    color = Primary,
                )
            }
        }
    }

    Text(
        if (currentReciter == ReciterCatalog.NONE_ID) tr("athan.hint.off") else tr("athan.hint.on"),
        color = Muted,
        fontSize = 12.sp,
    )

    // Per-prayer overrides (collapsed by default)
    MiqCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("athan.per_prayer"), color = Ink)
            IconButton(onClick = { showPerPrayer = !showPerPrayer }) {
                Icon(
                    if (showPerPrayer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = tr("athan.per_prayer"),
                    tint = Primary,
                )
            }
        }
        if (showPerPrayer) {
            val defaultLabel = tr("athan.per_prayer.default")
            Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
                val key = prayer.name.lowercase()
                val override = state.settings.perPrayerReciter[key].orEmpty()
                val value = if (override.isEmpty()) defaultLabel
                else options.firstOrNull { it.second == override }?.first ?: override
                HorizontalDivider(color = Border)
                MenuRow(
                    label = tr("prayer.$key"),
                    value = value,
                    options = listOf(defaultLabel to "") + options,
                    selected = override,
                    onSelect = { vm.setPerPrayerReciter(key, it) },
                )
            }
        }
    }

    // Custom athan upload + list
    MiqCard {
        customList.forEach { reciter ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("★ ${reciter.name}", color = Ink)
                IconButton(onClick = { vm.removeCustomReciter(reciter.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = tr("athan.custom.remove"), tint = Muted)
                }
            }
            HorizontalDivider(color = Border)
        }

        if (adding) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(tr("athan.custom.adding"), color = Muted)
            }
        } else {
            TextButton(
                onClick = { importError = null; picker.launch(arrayOf("audio/*")) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Primary)
                Spacer(Modifier.width(8.dp))
                Text(tr("athan.custom.add"), color = Primary)
            }
        }

        importError?.let { Text(it, color = Primary, fontSize = 12.sp) }
        Text(tr("athan.custom.hint"), color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Bundled reciters (minus none), then custom athans (★), then none. */
private fun reciterOptions(
    custom: List<CustomReciter>,
    noneLabel: String,
): List<Pair<String, String>> {
    val bundled = ReciterCatalog.reciters
        .filter { it.id != ReciterCatalog.NONE_ID }
        .map { r -> (if (r.who.isEmpty()) r.name else "${r.name} · ${r.who}") to r.id }
    val customs = custom.map { "★ ${it.name}" to it.id }
    return bundled + customs + (noneLabel to ReciterCatalog.NONE_ID)
}

/** The display name for the selected reciter (★ for custom, label for none). */
private fun reciterDisplay(
    id: String,
    custom: List<CustomReciter>,
    noneLabel: String,
): String = when {
    id == ReciterCatalog.NONE_ID -> noneLabel
    CustomReciter.isCustom(id) -> custom.firstOrNull { it.id == id }?.let { "★ ${it.name}" } ?: ReciterCatalog.name(id)
    else -> ReciterCatalog.name(id)
}

// --- Shared menu row ---------------------------------------------------------

/** A labelled dropdown row: shows the current [value] and a menu of [options],
 *  marking the one matching [selected]. */
@Composable
private fun <T> MenuRow(
    label: String,
    value: String,
    options: List<Pair<String, T>>,
    selected: T? = null,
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
                        trailingIcon = if (optValue == selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, tint = Primary) }
                        } else {
                            null
                        },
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
