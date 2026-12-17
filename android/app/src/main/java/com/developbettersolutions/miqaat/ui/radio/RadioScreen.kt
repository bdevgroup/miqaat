package com.developbettersolutions.miqaat.ui.radio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.components.SectionLabel
import com.developbettersolutions.miqaat.ui.theme.Muted

/**
 * Foundation Radio tab placeholder. The station catalog and the Media3 ExoPlayer
 * playback (background session, lock-screen controls) are built by the Radio
 * feature session.
 */
@Composable
fun RadioScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel(tr("radio.title"))
        Text(tr("radio.note"), color = Muted)
    }
}
