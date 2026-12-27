package com.yijian.translate

import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LanguageSpeechTest {
    @Test fun systemFallbackAndManualChoice() {
        assertEquals("zh", resolveLanguage("system", "zh-Hant-TW"))
        assertEquals("ja", resolveLanguage("system", "ja_JP"))
        assertEquals("en", resolveLanguage("system", "de"))
        assertEquals("ja", resolveLanguage("ja", "zh"))
    }
    @Test fun upgradeAndSpeechPersistence() {
        assertEquals("zh", AppData.from(JSONObject()).uiLanguage)
        val prefs = SpeechOptions(1.22f, mapOf("en" to "voice1", "ja" to "voice2"))
        val restored = AppData.from(JSONObject(AppData(uiLanguage = "ja", speech = prefs).json().toString()))
        assertEquals("ja", restored.uiLanguage)
        assertEquals(prefs, restored.speech)
        assertEquals(1.5f, SpeechOptions.from(JSONObject("""{"rate":10}""")).rate)
        assertEquals(.5f, SpeechOptions.from(JSONObject("""{"rate":0}""")).rate)
    }
    @Test fun explanationLanguageFrozenAndIndependentOfTarget() {
        val request = RequestSnapshot("p", SAMPLE_CHINESE, null, Preset(target = "en"), ModelConfig.demo, emptyList(), explanationLanguage = "ja")
        assertEquals(request, RequestSnapshot.from(JSONObject(request.json().toString())))
        val prompt = requestBody(request).getJSONArray("messages").getJSONObject(0).getString("content")
        assertTrue(prompt.contains("说明语言为日语"))
        assertFalse(prompt.contains("说明使用简体中文"))
        assertTrue(prompt.contains("目标语言：英语"))
        assertTrue(demo(request).learning.usage.contains("こと"))
        assertEquals(demo(request).text, demo(request.copy(explanationLanguage = "en")).text)
        assertTrue(demo(request.copy(explanationLanguage = "en")).learning.usage.contains("compatibility"))
    }
    @Test fun speechLocaleRespectsExplicitHintAndScript() {
        assertEquals("ja", speechLocale("Japanese", "今日").language)
        assertEquals("ja", speechLocale("", "こんにちは").language)
        assertEquals("zh", speechLocale("auto", "你好").language)
        assertEquals("TW", speechLocale("zh_TW", "你好").country)
        assertEquals("GB", speechLocale("en-GB", "Hi").country)
        assertEquals("en", speechLocale("", "Hello").language)
    }
    @Test fun speechDoesNotSplitEmoji() {
        val text = "AB😊你。a test!日本語🦊"
        for (n in 2..10) {
            val parts = speechChunks(text, n)
            assertEquals(text, parts.joinToString(""))
            assertTrue(parts.all { it.length <= n && !it.last().isHighSurrogate() })
        }
    }
    @Test fun sniffingSsePreservesBytesAndHandlesBomAndBlankLines() {
        for (prefix in listOf("data:", ":beat", "id:", "event:")) {
            val input = "\uFEFF\r\n\n$prefix"
            val buffer = Buffer().writeUtf8(input)
            assertTrue(buffer.looksLikeSse())
            assertEquals(input, buffer.readUtf8())
        }
        assertFalse(Buffer().writeUtf8("\n{\"translation\":\"hello\"}").looksLikeSse())
    }
    @Test fun thinkingPreambleIsNeverShownInPlainOutput() {
        assertEquals("hello", parseModelContent("<think>private</think>hello").text)
        assertTrue(runCatching { parseModelContent("<think>unfinished") }.isFailure)
        assertEquals("<think>literal</think>", parseModelContent("""{"translation":"<think>literal</think>"}""").text)
    }
    @Test fun protocolErrorsWithSuccessfulHttpAreRedacted() {
        val e = runCatching { parseResponse("""{"error":{"message":"token secret exposed"}}""", "secret") }.exceptionOrNull()
        assertFalse(e!!.message!!.contains("secret"))
    }
    @Test fun messagesAreLocalizedWithoutChangingData() {
        assertEquals("Translation failed: HTTP 401 · Check the API key and permissions.\nExtras: No result",
            localMessage("翻译未完成：HTTP 401 · 请检查 API 密钥和接口权限\n额外内容：未获取到结果", "en"))
        assertEquals("free text", localMessage("free text", "ja"))
    }
}
