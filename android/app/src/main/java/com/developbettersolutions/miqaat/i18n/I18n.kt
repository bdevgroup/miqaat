package com.developbettersolutions.miqaat.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** The language in effect for the current composition. */
val LocalAppLang = staticCompositionLocalOf { AppLang.EN }

/** Localised string for [key] in the current composition language. */
@Composable
@ReadOnlyComposable
fun tr(key: String): String = Strings.t(key, LocalAppLang.current)

/** Localised string with format args, in the current composition language. */
@Composable
@ReadOnlyComposable
fun tr(key: String, vararg args: Any?): String = Strings.t(key, LocalAppLang.current, *args)

/**
 * Provides [lang] to the subtree and flips the layout direction for RTL
 * languages (Arabic, Urdu), so every child composable lays out and localises
 * consistently — the Compose analogue of iOS's environment `layoutDirection`.
 */
@Composable
fun ProvideAppLang(lang: AppLang, content: @Composable () -> Unit) {
    val direction = if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalAppLang provides lang,
        LocalLayoutDirection provides direction,
        content = content,
    )
}
