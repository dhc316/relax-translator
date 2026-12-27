package com.yijian.translate

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

val LocalUi = staticCompositionLocalOf<UiStrings> { error("Missing localized resources") }

@Composable fun LocalizedApp(preference: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val language = resolveLanguage(preference, config.locales[0].language)
    val ui = remember(context, config, language) { UiStrings(context, language) }
    CompositionLocalProvider(LocalUi provides ui, content = content)
}

// Keep language resolution independent of the system locale and translation target.
// Explicit resource handles also work in non-composable callbacks and lazy list builders.
class UiStrings(context: Context, val language: String) {
    val locale = Locale.forLanguageTag(if (language == "zh") "zh-CN" else language)
    private val resources = context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(this@UiStrings.locale) }).resources
    operator fun invoke(@StringRes id: Int, vararg args: Any): String =
        if (args.isEmpty()) resources.getString(id) else resources.getString(id, *args)

    fun name(model: ModelConfig) = if (model.isDemo) invoke(R.string.demo_name) else model.name
    fun name(preset: Preset): String = when (val n = preset.automaticName) {
        null -> preset.name
        0 -> invoke(R.string.daily)
        else -> invoke(R.string.preset_no, n)
    }
    fun lang(code: String, short: Boolean = false): String = when (code) {
        "zh-CN" -> invoke(if (short) R.string.short_cn else R.string.lang_cn)
        "zh-TW" -> invoke(if (short) R.string.short_tw else R.string.lang_tw)
        else -> if (language == "zh") languageName(code) else Locale.forLanguageTag(code).getDisplayLanguage(locale).ifBlank { code }
    }
    fun context(p: ContextPolicy) = when {
        !p.enabled -> invoke(R.string.ctx_off)
        p.mode == "time" -> invoke(R.string.ctx_time, p.minutes)
        p.mode == "both" -> invoke(R.string.ctx_both, p.minutes, p.count)
        else -> invoke(R.string.ctx_recent, p.count)
    }
    fun extras(e: ExtraContent) = if (e.requestsAny) invoke(R.string.extras_selected, e.sections.size) else invoke(R.string.only)
    fun section(section: ExtraSection, hint: Boolean = false) = invoke(when (section) {
        ExtraSection.READINGS -> if (hint) R.string.readings_hint else R.string.readings
        ExtraSection.VOCABULARY -> if (hint) R.string.vocabulary_hint else R.string.vocabulary
        ExtraSection.USAGE -> if (hint) R.string.usage_hint else R.string.usage
        ExtraSection.CORRECTIONS -> if (hint) R.string.corrections_hint else R.string.corrections
        ExtraSection.BACKGROUND -> if (hint) R.string.background_hint else R.string.background
        ExtraSection.EVALUATION -> if (hint) R.string.evaluation_hint else R.string.evaluation
        ExtraSection.SUGGESTIONS -> if (hint) R.string.suggestions_hint else R.string.suggestions
    })
    fun effort(level: String) = invoke(when (level) {
        "none" -> R.string.effort_none
        "minimal" -> R.string.effort_minimal
        "low" -> R.string.effort_low
        "medium" -> R.string.effort_medium
        "high" -> R.string.effort_high
        "xhigh" -> R.string.effort_xhigh
        "max" -> R.string.effort_max
        else -> R.string.effort_default
    })
    fun message(value: String) = localMessage(value, language)
}
