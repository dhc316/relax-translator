package com.yijian.translate

import java.util.Locale
import org.json.JSONObject

val voiceSamples = linkedMapOf("zh" to "你好，欢迎使用轻松翻译。", "en" to "Hello, welcome to Relax Translator.", "ja" to "こんにちは。らくらく翻訳へようこそ。")

data class SpeechOptions(val rate: Float = .88f, val voices: Map<String, String> = emptyMap()) {
    fun json() = JSONObject().put("rate", rate.toDouble()).put("voices", JSONObject(voices))
    companion object {
        fun from(j: JSONObject?): SpeechOptions {
            val rate = j?.optDouble("rate", .88)?.takeIf { it.isFinite() }?.coerceIn(.5, 1.5)?.toFloat() ?: .88f
            val voices = j?.optJSONObject("voices")
            return SpeechOptions(rate, voiceSamples.keys.mapNotNull { code ->
                (voices?.opt(code) as? String)?.takeIf { it.isNotBlank() }?.let { code to it }
            }.toMap())
        }
    }
}

fun speechLocale(hint: String, text: String): Locale {
    val code = when (val tag = hint.trim().replace('_', '-').lowercase(Locale.ROOT)) {
        "日语", "日本語", "jp", "ja", "japanese" -> "ja-JP"
        "中文", "汉语", "简体中文", "zh", "chinese", "zh-hans", "cmn" -> "zh-CN"
        "繁体中文", "zh-hant" -> "zh-TW"
        "英语", "en", "english" -> "en-US"
        else -> tag.takeIf { it.substringBefore('-') in languages.map { l -> l.code.substringBefore('-') } }
            ?: when {
                text.any { it in '\u3040'..'\u30ff' } -> "ja-JP"
                text.any { it in '\uac00'..'\ud7af' } -> "ko-KR"
                text.any { it in '\u4e00'..'\u9fff' } -> "zh-CN"
                else -> "en-US"
            }
    }
    return Locale.forLanguageTag(code)
}

// Never split a surrogate pair, even for a long sentence without punctuation.
fun speechChunks(text: String, limit: Int): List<String> = buildList {
    require(limit >= 2)
    var start = 0
    while (start < text.length) {
        var end = minOf(start + limit, text.length)
        if (end < text.length) {
            if (text[end - 1].isHighSurrogate()) end--
            val pause = (end - 1 downTo start + limit / 2).firstOrNull { text[it] in "。！？.!?\n " }
            if (pause != null) end = pause + 1
        }
        add(text.substring(start, end))
        start = end
    }
}
