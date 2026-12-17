package com.developbettersolutions.miqaat.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import com.developbettersolutions.miqaat.vm.MiqaatViewModel

private const val LAST_STEP = 2

/** First-launch onboarding: language, madhab, location. Mirrors the iOS flow. */
@Composable
fun OnboardingScreen(
    vm: MiqaatViewModel,
    state: MiqaatUiState,
    onRequestLocation: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Progress dots
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0..LAST_STEP) {
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (i == step) 22.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (i == step) Primary else Border),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (step) {
            0 -> StepLanguage(state, onSelect = { vm.setLanguage(it) })
            1 -> StepMadhab(state, onSelect = { vm.setMadhab(it) })
            else -> StepLocation(onUseLocation = onRequestLocation)
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                TextButton(onClick = { step-- }) { Text(tr("onboarding.back"), color = Muted) }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Button(onClick = {
                if (step < LAST_STEP) step++ else vm.completeOnboarding()
            }) {
                Text(if (step < LAST_STEP) tr("onboarding.continue") else tr("onboarding.start"))
            }
        }
    }
}

@Composable
private fun StepLanguage(state: MiqaatUiState, onSelect: (AppLang) -> Unit) {
    Text(tr("onboarding.language.title"), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    Text(tr("onboarding.welcome.subtitle"), color = Muted)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        AppLang.entries.forEach { lang ->
            SelectRow(
                title = lang.native,
                selected = state.settings.effectiveLanguage == lang,
                onClick = { onSelect(lang) },
            )
        }
    }
}

@Composable
private fun StepMadhab(state: MiqaatUiState, onSelect: (Int) -> Unit) {
    Text(tr("onboarding.madhab.title"), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    Text(tr("onboarding.madhab.subtitle"), color = Muted)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        SelectRow(tr("madhab.standard"), tr("madhab.standard.note"), state.settings.madhab == 0) { onSelect(0) }
        SelectRow(tr("madhab.hanafi"), tr("madhab.hanafi.note"), state.settings.madhab == 1) { onSelect(1) }
    }
}

@Composable
private fun StepLocation(onUseLocation: () -> Unit) {
    Text(tr("onboarding.location.title"), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    Text(tr("onboarding.location.subtitle"), color = Muted)
    OutlinedButton(onClick = onUseLocation, modifier = Modifier.padding(top = 12.dp)) {
        Text(tr("loc.use_mine"))
    }
    Text(tr("onboarding.location.hint"), color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun SelectRow(
    title: String,
    note: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Primary.copy(alpha = 0.15f) else Card,
        border = BorderStroke(1.dp, if (selected) Primary else Border),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Medium)
            if (note != null) Text(note, color = Muted, fontSize = 13.sp)
        }
    }
}
