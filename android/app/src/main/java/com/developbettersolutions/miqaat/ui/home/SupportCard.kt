package com.developbettersolutions.miqaat.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.ui.components.MiqCard
import com.developbettersolutions.miqaat.ui.theme.Border
import com.developbettersolutions.miqaat.ui.theme.Ink
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary

private const val PAYPAL_URL = "https://paypal.me/bitardev"
private const val SUPPORT_EMAIL = "contact@miqaaat.com"

/**
 * Support card at the foot of Home, a port of the iOS `SupportCardView`: a
 * one-off PayPal donation link and a Zakat / Sadaqa mail contact with copy. No
 * money moves in the app; the buttons just open PayPal or a pre-addressed mail.
 */
@Composable
fun SupportCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(1600)
            copied = false
        }
    }

    MiqCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.VolunteerActivism,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.padding(end = 6.dp),
            )
            Text(
                tr("support.title").uppercase(),
                color = Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
            )
        }

        Text(
            tr("support.desc"),
            color = Ink.copy(alpha = 0.9f),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 14.dp),
        )

        // Donate.
        Column(
            modifier = Modifier.padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(tr("support.donate.title"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(tr("support.donate.desc"), color = Muted, fontSize = 12.sp)
            PillButton(
                text = tr("support.donate.cta"),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PAYPAL_URL)))
                },
            )
        }

        HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 14.dp))

        // Zakat / Sadaqa contact.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("support.zakat.title"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(tr("support.zakat.desc"), color = Muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    text = tr("support.zakat.email_cta"),
                    icon = Icons.Filled.Email,
                    onClick = {
                        val subject = Uri.encode("Miqaat: Zakat / Sadaqa inquiry")
                        val uri = Uri.parse("mailto:$SUPPORT_EMAIL?subject=$subject")
                        context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
                    },
                )
                // Copy-email chip.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, Border, RoundedCornerShape(50))
                        .clickable {
                            clipboard.setText(AnnotatedString(SUPPORT_EMAIL))
                            copied = true
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Icon(
                        if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = null,
                        tint = Muted,
                    )
                    Text(
                        if (copied) tr("support.email_copied") else SUPPORT_EMAIL,
                        color = Muted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PillButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Primary.copy(alpha = 0.18f))
            .border(1.dp, Primary.copy(alpha = 0.5f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Ink)
        Text(text, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
