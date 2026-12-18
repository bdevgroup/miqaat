package com.developbettersolutions.miqaat.ui.content

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developbettersolutions.miqaat.content.ContentClients
import com.developbettersolutions.miqaat.i18n.LocalAppLang
import com.developbettersolutions.miqaat.i18n.tr
import com.developbettersolutions.miqaat.prayer.ContentRotation
import com.developbettersolutions.miqaat.ui.theme.Muted
import com.developbettersolutions.miqaat.ui.theme.Primary
import com.developbettersolutions.miqaat.ui.theme.Secondary

/** Load state for a cache-first daily item: loading, loaded, or failed. */
internal sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T) : Load<T>
    data object Failed : Load<Nothing>
}

/**
 * Runs [load] cache-first and exposes its state plus a retry action. The fetch
 * restarts whenever [keys] change (e.g. the language) or retry is invoked, and
 * runs once per key set otherwise, so switching back to a loaded tab neither
 * refetches nor flashes a spinner (the client itself is cache-first).
 */
@Composable
internal fun <T> rememberContent(
    vararg keys: Any?,
    load: suspend () -> T,
): Pair<Load<T>, () -> Unit> {
    var retry by remember { mutableIntStateOf(0) }
    val state = produceState<Load<T>>(Load.Loading, retry, *keys) {
        value = Load.Loading
        value = try {
            Load.Ok(load())
        } catch (e: Exception) {
            Load.Failed
        }
    }
    return state.value to { retry++ }
}

/** Epoch seconds captured once per composition, for the day-index pickers. */
@Composable
internal fun rememberNowSeconds(): Long = remember { System.currentTimeMillis() / 1000L }

// MARK: Loaders (cache-first via ContentClients)

@Composable
internal fun rememberVerseOfDay(): Pair<Load<com.developbettersolutions.miqaat.content.AttributedAyah>, () -> Unit> {
    val lang = LocalAppLang.current.code
    val context = LocalContext.current
    val now = rememberNowSeconds()
    return rememberContent(lang, now) {
        val t = com.developbettersolutions.miqaat.content.QuranEncCatalog.translation(lang)
        ContentClients.quran(context).ayah(t.key, ContentRotation.KAHF_SURAH, ContentRotation.kahfAyaOfDay(now))
    }
}

@Composable
internal fun rememberSurahOfDay(): Pair<Load<Pair<com.developbettersolutions.miqaat.content.AttributedAyah, Int>>, () -> Unit> {
    val lang = LocalAppLang.current.code
    val context = LocalContext.current
    val now = rememberNowSeconds()
    return rememberContent(lang, now) {
        val t = com.developbettersolutions.miqaat.content.QuranEncCatalog.translation(lang)
        val sura = ContentRotation.surahOfDay(now)
        // Ayah 1 as a teaser; a full reader is a later step.
        ContentClients.quran(context).ayah(t.key, sura, 1) to sura
    }
}

@Composable
internal fun rememberHadithOfDay(): Pair<Load<com.developbettersolutions.miqaat.content.Hadith>, () -> Unit> {
    val lang = LocalAppLang.current.code
    val context = LocalContext.current
    val now = rememberNowSeconds()
    return rememberContent(lang, now) {
        ContentClients.hadeeth(context).hadith(ContentRotation.hadithOfDay(now), lang)
    }
}

// MARK: Shared rendering pieces

/** A shimmering placeholder shown while a daily item loads. */
@Composable
internal fun DailyContentSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton-alpha",
    )
    val brush = Brush.horizontalGradient(
        listOf(
            Secondary.copy(alpha = alpha * 0.6f),
            Secondary.copy(alpha = alpha),
            Secondary.copy(alpha = alpha * 0.6f),
        ),
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SkeletonBar(brush, 0.9f)
        SkeletonBar(brush, 0.7f)
        SkeletonBar(brush, 0.8f)
        SkeletonBar(brush, 0.4f)
    }
}

@Composable
private fun SkeletonBar(brush: Brush, widthFraction: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(brush),
    ) {}
}

/**
 * The enforced attribution line, always shown with the text: a muted "Source: "
 * label, the platform name in the accent (underlined, tappable), then the
 * optional credit suffix. Mirrors the iOS `sourceLine`.
 */
@Composable
internal fun SourceLine(platform: String, suffix: String, url: String) {
    val context = LocalContext.current
    val label = tr("content.source")
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = Muted)) { append("$label: ") }
        withStyle(SpanStyle(color = Primary, textDecoration = TextDecoration.Underline)) { append(platform) }
        if (suffix.isNotEmpty()) {
            withStyle(SpanStyle(color = Muted)) { append(" · $suffix") }
        }
    }
    Text(
        text = text,
        fontSize = 11.sp,
        modifier = Modifier
            .padding(top = 2.dp)
            .clickable {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
    )
}

/** The retry row shown when a daily item fails to load and nothing is cached. */
@Composable
internal fun FailedRow(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("content.error"), color = com.developbettersolutions.miqaat.ui.theme.Ink)
        Text(
            tr("content.retry"),
            color = Primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onRetry() },
        )
    }
}
