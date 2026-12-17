package com.developbettersolutions.miqaat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Card
import com.developbettersolutions.miqaat.ui.theme.Faint

/** The standard card surface: warm panel, 16dp corners, 1px border. */
@Composable
fun MiqCard(
    modifier: Modifier = Modifier,
    padding: Int = 18,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Card,
        border = BorderStroke(1.dp, Border),
    ) {
        Column(modifier = Modifier.padding(padding.dp), content = content)
    }
}

/** An uppercased, tracked section label in the faint ink. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = Faint,
        fontSize = 12.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

/** A hairline-bordered container (no fill) for grouped rows. */
@Composable
fun OutlinedBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Border, RoundedCornerShape(12.dp))
            .padding(2.dp),
        content = content,
    )
}
