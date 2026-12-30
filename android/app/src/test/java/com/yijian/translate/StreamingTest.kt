package com.yijian.translate

import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class StreamingTest {
    private fun frame(text: String) = "data: " + JSONObject().put("choices", JSONArray().put(JSONObject()
        .put("delta", JSONObject().put("content", text)))).toString() + "\n\n"
    private val end = "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}\n\ndata: [DONE]\n\n"
    private fun snap(model: ModelConfig = ModelConfig("m", "test", "https://example.com/v1", "test")) = RequestSnapshot("p", "Hello", null, Preset("p"), model, emptyList())
    private fun envelope(text: String) = JSONObject().put("choices", JSONArray().put(JSONObject().put("message", JSONObject().put("content", text)))).toString()
    private class GatedBody(prefix: String, suffix: String, private val gate: CountDownLatch) : ResponseBody() {
        private val first = Buffer().writeUtf8(prefix)
        private val rest = Buffer().writeUtf8(suffix)
        private val buffered = object : Source {
            override fun read(sink: Buffer, byteCount: Long): Long {
                if (first.size > 0) return first.read(sink, byteCount)
                check(gate.await(4, TimeUnit.SECONDS)) { "Test did not observe the first field before the response ended" }
                return rest.read(sink, byteCount)
            }
            override fun timeout() = Timeout.NONE
            override fun close() { gate.countDown() }
        }.buffer()
        override fun contentType() = "text/event-stream".toMediaType()
        override fun contentLength() = -1L
        override fun source(): BufferedSource = buffered
    }
    private fun client(respond: (Request) -> ResponseBody) = TranslationClient(OkHttpClient.Builder().addInterceptor { chain ->
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(respond(chain.request())).build()
    }.build())

    @Test fun stringsWaitForClosingQuotesAndDecodeEscapesUnicodeAndBracesCorrectly() {
        val json = StreamingJson()
        assertEquals("", json.append("{\"translation\":\"尚未")?.text.orEmpty())
        val update = json.append("完成\\n\\\"引号\\\" {括号} \\u4F60\\u597D 😀\",\"evaluation\":\"等")!!
        assertEquals("尚未完成\n\"引号\" {括号} 你好 😀", update.text)
        assertTrue(update.evaluation.isBlank()); assertFalse(json.complete)
        assertEquals("等待结束", json.append("待结束\"}")!!.evaluation); assertTrue(json.complete)
    }

    @Test fun readingObjectsAppearOnlyAfterTheirOwnClosingBrace() {
        val json = StreamingJson()
        val first = json.append("{\"translation\":\"测试\",\"source_reading\":{\"language\":\"en\",\"phonetic\":\"test\"")!!
        assertFalse(first.sourceReading.hasContent)
        val second = json.append("},\"target_reading\":{\"phonetic\":\"cè shì\"")!!
        assertEquals("test", second.sourceReading.phonetic); assertFalse(second.targetReading.hasContent)
        assertEquals("cè shì", json.append("}}")!!.targetReading.phonetic)
    }

    @Test fun eachCompleteVocabularyObjectCanAppearBeforeTheArrayAndLearningObjectEnd() {
        val json = StreamingJson()
        val before = json.append("{\"translation\":\"fit\",\"learning\":{\"direction\":\"zh_to_foreign\",\"vocabulary\":[")!!
        assertTrue(before.learning.vocabulary.isEmpty())
        assertNull(json.append("{\"source_term\":\"适合\",\"choices\":[{\"term\":\"fit\"}"))
        val first = json.append("]}, {\"source_term\":\"场景\"")!!
        assertEquals(listOf("适合"), first.learning.vocabulary.map { it.sourceTerm })
        assertEquals(2, json.append("}]}}")!!.learning.vocabulary.size)
    }

    @Test fun correctionsAreNotShownBeforeTheModelDecidesThatThereAreErrors() {
        val json = StreamingJson()
        val first = json.append("{\"translation\":\"他去\",\"learning\":{\"corrections\":[{\"original\":\"He go\",\"corrected\":\"He goes\",\"explanation\":\"主谓一致\"}],")!!
        assertFalse(first.learning.showCorrections)
        assertTrue(json.append("\"has_errors\":true,")!!.learning.showCorrections)
    }

    @Test fun wrappedPrefixesAndThinkingPreamblesDoNotExposeThinkingOrFakeTranslations() {
        val json = StreamingJson()
        assertNull(json.append("<think>{\"translation\":\"内部推理不展示\"}"))
        val value = json.append("</think>```json\n{\"data\":{\"source_reading\":{\"phonetic\":\"həˈləʊ\"},")!!
        assertTrue(value.text.isBlank()); assertEquals("həˈləʊ", value.sourceReading.phonetic)
        assertEquals("你好", json.append("\"translation\":\"你好\"}}\n```")!!.text)
    }

    @Test fun sseHandlesCrLfCommentsMultiLineEventsUsageAndWhitespaceWithoutReadingReasoning() {
        val reasoning = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"不应展示的思考\"}}]}\r\n\r\n"
        val stream = ": heartbeat\r\n\r\n" + reasoning + frame("{\"translation\":\"Hello") + frame(" world\",\"evaluation\":\"自然\"}") +
            "data: {\"choices\":[],\n" + "data: \"usage\":{\"total_tokens\":10}}\n\n" + end
        val parts = mutableListOf<Translation>()
        val result = readChatStream(Buffer().writeUtf8(stream), "") { parts += it }
        assertEquals("Hello world", result.text); assertEquals("自然", result.evaluation)
        assertFalse(result.json().toString().contains("不应展示"))
        assertTrue(parts.any { it.text == "Hello world" })
    }

    @Test fun oneByteUtf8TransportChunksStillPreserveJapaneseAndEmoji() {
        val bytes = Buffer().writeUtf8(frame("{\"translation\":\"今日は😀\"}") + end)
        val source = object : Source {
            override fun read(sink: Buffer, byteCount: Long) = bytes.read(sink, minOf(1L, byteCount))
            override fun timeout() = Timeout.NONE
            override fun close() {}
        }.buffer()
        assertEquals("今日は😀", readChatStream(source, "") {}.text)
    }

    @Test fun incompleteEofAndMalformedEventsKeepOnlyPreviouslyCompletedFields() {
        for (tail in listOf("", "data: not-json\n\n")) {
            val parts = mutableListOf<Translation>()
            val error = runCatching { readChatStream(Buffer().writeUtf8(frame("{\"translation\":\"已收到\",\"evaluation\":\"未收完") + tail), "") { parts += it } }.exceptionOrNull()
            assertNotNull(error)
            assertEquals("已收到", parts.last().text); assertTrue(parts.last().evaluation.isBlank())
        }
    }

    @Test fun inBandErrorsAreRedactedAndLengthLimitDoesNotPublishAnUnfinishedString() {
        val error = runCatching { readChatStream(Buffer().writeUtf8("data: {\"error\":{\"message\":\"bad secret-stream\"}}\n\n"), "secret-stream") {} }.exceptionOrNull()!!
        assertFalse(error.message!!.contains("secret-stream"))
        val parts = mutableListOf<Translation>()
        val truncated = runCatching { readChatStream(Buffer().writeUtf8(frame("{\"translation\":\"译文\",\"suggestions\":\"没结束") +
            "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"length\"}]}\n\n"), "") { parts += it } }.exceptionOrNull()!!
        assertTrue(truncated.message!!.contains("长度")); assertTrue(parts.last().suggestions.isBlank())
    }

    @Test fun fullRequestPublishesCompleteFieldsBeforeTheResponseIsAllowedToFinish() = runBlocking {
        val gate = CountDownLatch(1); val observed = CountDownLatch(1)
        val body = GatedBody(frame("{\"translation\":\"完整译文\",\"source_reading\":{\"phonetic\":\"reading\"},"), frame("\"evaluation\":\"最终评价\"}") + end, gate)
        val requests = CopyOnWriteArrayList<JSONObject>()
        val client = client { request ->
            val json = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8()); requests += json
            if (json.getBoolean("stream")) body else envelope("快速译文").toResponseBody("application/json".toMediaType())
        }
        val updates = mutableListOf<TranslationUpdate>()
        try {
            val job = async { client.translateParallel(snap(), "") { updates += it; if (it.result.sourceReading.hasContent) observed.countDown() } }
            assertTrue(withContext(Dispatchers.IO) { observed.await(3, TimeUnit.SECONDS) })
            assertFalse(job.isCompleted); assertEquals("streaming", updates.last().analysisState)
            assertEquals("完整译文", updates.last().result.text); assertTrue(updates.last().result.evaluation.isBlank())
            gate.countDown(); job.await()
            assertEquals("最终评价", updates.last().result.evaluation); assertEquals("complete", updates.last().analysisState)
            assertEquals(listOf(false, true), requests.map { it.getBoolean("stream") }.sorted())
        } finally { gate.countDown() }
    }

    @Test fun lateQuickReplyCannotEraseStreamedReadingsOrReplaceTheirTranslation() = runBlocking {
        val gate = CountDownLatch(1); val releaseA = CountDownLatch(1); val observed = CountDownLatch(1)
        val client = client { request ->
            val json = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
            if (json.getBoolean("stream")) GatedBody(frame("{\"translation\":\"B译文\",\"target_reading\":{\"phonetic\":\"B读音\"},"), frame("\"evaluation\":\"完成\"}") + end, gate)
            else { check(releaseA.await(3, TimeUnit.SECONDS)); envelope("迟到的A译文").toResponseBody("application/json".toMediaType()) }
        }
        val updates = mutableListOf<TranslationUpdate>()
        try {
            val job = async { client.translateParallel(snap(), "") { updates += it; if (it.result.targetReading.hasContent) observed.countDown() } }
            assertTrue(withContext(Dispatchers.IO) { observed.await(3, TimeUnit.SECONDS) })
            releaseA.countDown(); delay(80)
            assertTrue(updates.all { it.result.text == "B译文" && it.result.targetReading.phonetic == "B读音" })
            gate.countDown(); job.await(); assertEquals("B译文", updates.last().result.text)
        } finally { releaseA.countDown(); gate.countDown() }
    }

    @Test fun disconnectedFullStreamKeepsItsCompletedExtrasAndRecoversAsInterruptedFromDisk() = runBlocking {
        val client = client { request ->
            val json = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
            if (json.getBoolean("stream")) (frame("{\"translation\":\"保留译文\",\"evaluation\":\"完整评价\",\"suggestions\":\"半截")).toResponseBody("text/event-stream".toMediaType())
            else envelope("A译文").toResponseBody("application/json".toMediaType())
        }
        val updates = mutableListOf<TranslationUpdate>()
        client.translateParallel(snap(), "") { updates += it }
        assertEquals("failed", updates.last().analysisState); assertEquals("完整评价", updates.last().result.evaluation)
        assertTrue(updates.last().result.suggestions.isBlank()); assertTrue(updates.last().analysisError.contains("保留"))
        val restored = Record.from(JSONObject(Record("r", snap(), updates.last().result, analysisState = "streaming").json().toString()))
        assertEquals("interrupted", restored.analysisState); assertEquals("完整评价", restored.result.evaluation)
    }

    @Test fun readingsBeforeTheBTranslationCanUseAForTextWithoutAttachingTheWrongTargetReading() = runBlocking {
        val gate = CountDownLatch(1); val observed = CountDownLatch(1)
        val client = client { request ->
            val json = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
            if (json.getBoolean("stream")) GatedBody(frame("{\"source_reading\":{\"phonetic\":\"source\"},\"target_reading\":{\"phonetic\":\"B读音\"},"), frame("\"translation\":\"B译文\"}") + end, gate)
            else envelope("A译文").toResponseBody("application/json".toMediaType())
        }
        val updates = mutableListOf<TranslationUpdate>()
        try {
            val job = async { client.translateParallel(snap(), "") { updates += it; if (it.result.sourceReading.hasContent) observed.countDown() } }
            assertTrue(withContext(Dispatchers.IO) { observed.await(3, TimeUnit.SECONDS) })
            assertEquals("A译文", updates.last().result.text); assertFalse(updates.last().result.targetReading.hasContent)
            gate.countDown(); job.await()
            assertEquals("B译文", updates.last().result.text); assertEquals("B读音", updates.last().result.targetReading.phonetic)
        } finally { gate.countDown() }
    }

    @Test fun providersThatIgnoreStreamingOrUsersThatDisableItStillReturnOrdinaryJson() = runBlocking {
        for (enabled in listOf(true, false)) {
            val client = client { request ->
                val json = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
                assertEquals(enabled, json.getBoolean("stream"))
                envelope("{\"translation\":\"正常兼容\",\"evaluation\":\"结果\"}").toResponseBody("application/json".toMediaType())
            }
            assertEquals("正常兼容", client.translate(snap(snap().model.copy(streamExtras = enabled)), "").text)
        }
    }

    @Test fun sseHandlesNullRefusalAndMultipleThinkingBlocksAndEncodedKeyRedaction() {
        val withNullRefusal = "data: {\"choices\":[{\"delta\":{\"content\":\"{\\\"translation\\\":\\\"你好\\\"}\",\"refusal\":null},\"finish_reason\":null}]}\n\n" + end
        assertEquals("你好", readChatStream(Buffer().writeUtf8(withNullRefusal), "") {}.text)
        assertEquals("", JSONObject().put("refusal", JSONObject.NULL).str("refusal"))

        val json = StreamingJson()
        assertNull(json.append("<think>first</think><think>{\"translation\":\"internal\"}"))
        assertNull(json.append("</think>"))
        assertEquals("final", json.append("{\"translation\":\"final\"}")!!.text)

        val err = runCatching { readChatStream(Buffer().writeUtf8("data: {\"error\":{\"message\":\"token=a%2Bb\"}}\n\n"), "a+b") {} }.exceptionOrNull()!!
        assertFalse(err.message!!.contains("a%2Bb"))

        val filtered = runCatching {
            readChatStream(Buffer().writeUtf8(frame("{\"translation\":\"你好\"}") + "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"content_filter\"}]}\n\n"), "") {}
        }.exceptionOrNull()!!
        assertTrue(filtered.message!!.contains("安全策略"))
        assertTrue(localMessage(filtered.message!!, "en").contains("safety") || localMessage(filtered.message!!, "en").contains("filtered"))
    }
}
