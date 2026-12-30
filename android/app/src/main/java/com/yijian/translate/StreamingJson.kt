package com.yijian.translate

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/** A prefix is projected using closed values only. No quotes or word objects are invented. */
private class JsonPrefix(private val text: String) {
    data class Value(val data: Any, val next: Int, val complete: Boolean)
    private fun space(from: Int): Int { var i = from; while (i < text.length && text[i].isWhitespace()) i++; return i }
    private val readingKeys = setOf("sourcereading", "sourcepronunciation", "targetreading", "translationreading", "targetpronunciation", "原文读音", "译文读音")
    fun value(from: Int, depth: Int = 0): Value? {
        if (depth > 64) return null
        val i = space(from)
        if (i >= text.length) return null
        return when (text[i]) {
            '"' -> {
                var escaped = false; var end = i + 1
                while (end < text.length) {
                    val c = text[end++]
                    if (escaped) escaped = false
                    else if (c == '\\') escaped = true
                    else if (c == '"') return runCatching { Value(JSONTokener(text.substring(i, end)).nextValue(), end, true) }.getOrNull()
                }
                null
            }
            '{' -> {
                val obj = JSONObject(); var next = space(i + 1)
                while (next < text.length) {
                    if (text[next] == '}') return Value(obj, next + 1, true)
                    if (text[next] != '"') return Value(obj, next, false)
                    val key = value(next, depth + 1) ?: return Value(obj, next, false)
                    if (key.data !is String) return Value(obj, next, false)
                    next = space(key.next)
                    if (next >= text.length || text[next] != ':') return Value(obj, next, false)
                    val child = value(next + 1, depth + 1) ?: return Value(obj, next, false)
                    val normalized = key.data.lowercase().filter(Char::isLetterOrDigit)
                    if (child.complete || normalized !in readingKeys) obj.put(key.data, child.data)
                    if (!child.complete) return Value(obj, child.next, false)
                    next = space(child.next)
                    if (next >= text.length) return Value(obj, next, false)
                    if (text[next] == '}') return Value(obj, next + 1, true)
                    if (text[next] != ',') return Value(obj, next, false)
                    next = space(next + 1)
                }
                Value(obj, next, false)
            }
            '[' -> {
                val array = JSONArray(); var next = space(i + 1)
                while (next < text.length) {
                    if (text[next] == ']') return Value(array, next + 1, true)
                    val child = value(next, depth + 1) ?: return Value(array, next, false)
                    // In particular, a vocabulary entry is not published before its closing brace.
                    if (!child.complete) return Value(array, child.next, false)
                    array.put(child.data); next = space(child.next)
                    if (next >= text.length) return Value(array, next, false)
                    if (text[next] == ']') return Value(array, next + 1, true)
                    if (text[next] != ',') return Value(array, next, false)
                    next = space(next + 1)
                }
                Value(array, next, false)
            }
            else -> {
                var end = i
                while (end < text.length && text[end] !in ",]} \t\r\n") end++
                if (end == text.length) return null
                val token = text.substring(i, end)
                if (token !in listOf("true", "false", "null") && !Regex("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?").matches(token)) return null
                runCatching { Value(JSONTokener(token).nextValue(), end, true) }.getOrNull()
            }
        }
    }
}

class StreamingJson {
    private val buffer = StringBuilder()
    private var previous: Translation? = null
    var startedObject = false
        private set
    var complete: Boolean = false
        private set
    val content get() = buffer.toString()
    fun append(delta: String): Translation? {
        require(buffer.length + delta.length <= 1_048_576) { "模型回复过长，已停止接收" }
        buffer.append(delta)
        if (delta.none { it in "\"{}]," }) return null
        val raw = buffer.toString()
        var searchFrom = 0
        while (true) {
            val start = raw.indexOf('{', searchFrom)
            val think = raw.indexOf("<think>", searchFrom, ignoreCase = true)
            if (think >= 0 && (start < 0 || think < start)) {
                val end = raw.indexOf("</think>", think, ignoreCase = true)
                if (end < 0) return null
                searchFrom = end + 8
                continue
            }
            if (start < 0) return null
            startedObject = true
            val prefix = JsonPrefix(raw).value(start) ?: return null
            val json = prefix.data as? JSONObject ?: return null
            complete = prefix.complete
            val parsed = runCatching { parseModelContent(json.toString(), allowEmptyTranslation = true) }.getOrNull() ?: return null
            // Do not briefly display a correction before a later has_errors=false arrives.
            val safe = if (!complete && parsed.learning.hasErrors != true) parsed.copy(learning = parsed.learning.copy(corrections = emptyList(), correctionSummary = "")) else parsed
            if (safe == previous) return null
            previous = safe
            return safe
        }
    }
}
