package com.yijian.translate

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

data class TranslationUpdate(val result: Translation, val analysisState: String, val analysisError: String = "")
private data class BranchReply(val full: Boolean, val result: Translation? = null, val error: Exception? = null, val partial: Boolean = false)

/** One frozen request snapshot; completed B fields may arrive before either branch finishes. */
suspend fun TranslationClient.translateParallel(snapshot: RequestSnapshot, key: String, imageData: String? = null,
    onUpdate: (TranslationUpdate) -> Unit) = supervisorScope {
    if (!snapshot.preset.extras.requestsAny) {
        onUpdate(TranslationUpdate(translateFast(snapshot, key, imageData), "complete"))
        return@supervisorScope
    }
    val replies = Channel<BranchReply>(Channel.UNLIMITED)
    fun request(full: Boolean) = launch {
        val reply = try {
            val result = if (full) translate(snapshot, key, imageData) { partial ->
                replies.trySend(BranchReply(true, partial, partial = true))
            } else translateFast(snapshot, key, imageData)
            BranchReply(full, result)
        } catch (error: CancellationException) { throw error }
        catch (error: Exception) { BranchReply(full, error = error) }
        replies.send(reply)
    }
    val fastJob = request(false)
    val fullJob = request(true)
    var fast: Translation? = null
    var streamed: Translation? = null
    var fullError: Exception? = null
    var fastError: Exception? = null
    fun best(): Translation? {
        val partial = streamed
        val text = partial?.text?.takeIf(String::isNotBlank) ?: fast?.text ?: return null
        // A target reading must never be attached to a different translation from A.
        val warning = if (partial?.text?.isNotBlank() == true) partial.warning
            else listOf(fast?.warning.orEmpty(), partial?.warning.orEmpty()).filter(String::isNotBlank).distinct().joinToString("\n")
        return partial?.copy(text = text, warning = warning, targetReading = if (partial.text.isNotBlank()) partial.targetReading else Reading()) ?: fast
    }
    fun publish() { best()?.let { onUpdate(TranslationUpdate(it, if (fullError != null) "failed" else if (streamed != null) "streaming" else "pending", fullError?.message.orEmpty())) } }
    try {
        var finished = 0
        while (finished < 2) {
            val reply = replies.receive()
            if (reply.partial) {
                streamed = reply.result
                publish()
                continue
            }
            finished++
            if (reply.full) {
                if (reply.result != null) {
                    onUpdate(TranslationUpdate(reply.result, "complete"))
                    return@supervisorScope
                }
                fullError = reply.error
                publish()
                if (best() != null) return@supervisorScope
            } else {
                fast = reply.result; fastError = reply.error
                publish()
            }
        }
        if (best() == null) throw IllegalStateException("翻译未完成：${fastError?.message ?: "未获取到译文"}\n额外内容：${fullError?.message ?: "未获取到结果"}")
    } finally { fastJob.cancel(); fullJob.cancel(); replies.close() }
}
