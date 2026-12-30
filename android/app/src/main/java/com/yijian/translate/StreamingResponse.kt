package com.yijian.translate

import okio.BufferedSource
import org.json.JSONArray
import org.json.JSONObject

// Inspect only a short prefix; don't wait for a newline on a one-line JSON body.
internal fun BufferedSource.looksLikeSse(): Boolean {
    val probe = peek()
    if (probe.rangeEquals(0, okio.ByteString.of(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte()))) probe.skip(3)
    repeat(4096) {
        if (probe.exhausted()) return false
        when (probe.readByte().toInt().toChar()) {
            ' ', '\r', '\n', '\t' -> Unit
            ':' -> return true
            'd' -> return probe.request(4) && probe.readUtf8(4) == "ata:"
            'e' -> return probe.request(5) && probe.readUtf8(5) == "vent:"
            'i' -> return probe.request(2) && probe.readUtf8(2) == "d:"
            else -> return false
        }
    }
    return false
}

private fun deltaText(value: Any?): String = when (value) {
    is String -> value // Spaces at chunk boundaries are part of the generated text.
    is JSONArray -> (0 until value.length()).joinToString("") { i ->
        val part = value.opt(i)
        if (part is String) part else (part as? JSONObject)?.str("text").orEmpty()
    }
    else -> ""
}

fun readChatStream(source: BufferedSource, apiKey: String, onPartial: (Translation) -> Unit): Translation {
    val projection = StreamingJson()
    val event = StringBuilder()
    var finished = false
    var finishReason = ""
    fun dispatch() {
        val data = event.toString().trim(); event.setLength(0)
        if (data.isEmpty()) return
        if (data == "[DONE]") { finished = true; return }
        val chunk = runCatching { JSONObject(data) }.getOrElse { throw IllegalStateException("流式响应格式异常，已收到的完整内容仍会保留。") }
        chunk.opt("error")?.takeUnless { it == JSONObject.NULL }?.let { error ->
            val rawDetail = (error as? JSONObject)?.str("message")?.ifBlank { null } ?: "模型返回错误"
            val detail = redactSecret(rawDetail, apiKey).take(200)
            throw IllegalStateException("流式请求失败：$detail")
        }
        val choice = chunk.optJSONArray("choices")?.optJSONObject(0) ?: return
        val delta = choice.optJSONObject("delta")
        if (delta?.str("refusal").orEmpty().isNotBlank()) throw IllegalStateException("模型未提供本次翻译，请调整输入后重试。")
        // reasoning_content and other thinking fields never enter the visible or saved result.
        val text = deltaText(delta?.opt("content") ?: choice.optJSONObject("message")?.opt("content"))
        if (text.isNotEmpty()) projection.append(text)?.let(onPartial)
        choice.str("finish_reason").takeIf(String::isNotBlank)?.let {
            finishReason = it; finished = true
        }
    }
    while (!finished) {
        val line = source.readUtf8Line()?.removePrefix("\uFEFF") ?: break
        if (line.isBlank()) dispatch()
        else if (line.startsWith("data:")) {
            if (event.isNotEmpty()) event.append('\n')
            event.append(line.substring(5).removePrefix(" "))
            require(event.length <= 1_048_576) { "流式数据帧过长，已停止接收" }
        }
    }
    if (event.isNotEmpty() && !finished) dispatch()
    when (finishReason.lowercase()) {
        "content_filter" -> throw IllegalStateException("模型输出被安全策略拦截，已收到的完整内容已保留。")
        "aborted", "insufficient_system_resource" -> throw IllegalStateException("模型生成中途中断，已收到的完整内容已保留。")
        "tool_calls", "function_call" -> throw IllegalStateException("模型返回了工具调用而非译文，请更换或调整模型。")
    }
    if (projection.content.isBlank()) throw IllegalStateException("模型没有返回译文正文；可降低思考等级或提高最大输出长度后重试。")
    if (!projection.complete && (projection.startedObject || !finished)) {
        throw IllegalStateException(if (finishReason == "length") "模型达到输出长度限制，已收到的完整内容已保留，可提高最大输出长度后重试。"
            else "流式连接结束时 JSON 尚未收齐，已收到的完整内容已保留。")
    }
    val result = parseModelContent(projection.content)
    return if (finishReason == "length") result.copy(warning = listOf("模型达到输出长度限制，已保留收到的内容。", result.warning).filter(String::isNotBlank).joinToString("\n")) else result
}
