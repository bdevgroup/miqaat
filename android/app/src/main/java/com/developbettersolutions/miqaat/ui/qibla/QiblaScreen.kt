package com.developbettersolutions.miqaat.ui.qibla

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.components.SectionLabel
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.vm.MiqaatUiState
import kotlin.math.roundToInt

/**
 * Foundation Qibla tab: the computed great-circle bearing and distance. The live
 * compass rose, the sensor heading with the turn-left/right guidance and the map
 * are built by the Qibla feature session; the math shown here is already final.
 */
@Composable
fun QiblaScreen(state: MiqaatUiState) {
    val q = state.qibla
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionLabel(tr("qibla.title"), modifier = Modifier.padding(bottom = 6.dp))
        Text(state.location.name, color = Muted)
        Text(
            "%.1f°".format(q.bearing),
            color = Ink,
            fontSize = 48.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(tr("qibla.from_north"), color = Muted)
        Text(
            "${q.distanceKm.roundToInt()} km ${tr("qibla.to_makkah")}",
            color = Muted,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
