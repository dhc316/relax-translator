package com.yijian.translate

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

class SpeechController(context: Context, private val uiProvider: () -> UiStrings, private val notify: (String) -> Unit) {
    private val ui get() = uiProvider()
    private val main = Handler(Looper.getMainLooper())
    private var closed = false
    private var lastId: String? = null
    var ready by mutableStateOf<Boolean?>(null)
        private set
    var voices by mutableStateOf<List<Voice>>(emptyList())
        private set
    var speaking by mutableStateOf(false)
        private set
    private val engine: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        main.post { if (!closed) initialize(status) }
    }
    private fun initialize(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready != true) return
        voices = runCatching { engine.voices.orEmpty().filter {
            !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
        }.sortedWith(compareBy({ it.locale.toLanguageTag() }, { it.name })) }.getOrDefault(emptyList())
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            private fun handleError(id: String?) {
                main.post { if (!closed && id != null && id.substringBefore(':') == lastId?.substringBefore(':')) {
                    stop(); notify(ui(R.string.tts_error))
                } }
            }
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { main.post { if (!closed && id == lastId) { speaking = false; lastId = null } } }
            override fun onStop(id: String?, interrupted: Boolean) {
                main.post { if (!closed && id != null && id.substringBefore(':') == lastId?.substringBefore(':')) { speaking = false; lastId = null } }
            }
            override fun onError(id: String?, errorCode: Int) = handleError(id)
            @Deprecated("Platform callback") override fun onError(id: String?) = handleError(id)
        })
    }

    fun speak(text: String, language: String, options: SpeechOptions) {
        if (closed || text.isBlank()) return
        if (ready != true) { notify(ui(if (ready == null) R.string.tts_wait else R.string.tts_fail)); return }
        stop()
        val locale = speechLocale(language, text)
        val candidates = voices.filter { it.locale.language == locale.language }
        val choice = candidates.find { it.name == options.voices[locale.language] }
            ?: candidates.find { it.locale.country == locale.country } ?: candidates.firstOrNull()
        val status = if (choice != null) engine.setVoice(choice) else engine.setLanguage(locale)
        if (status < 0) { notify(ui(R.string.tts_missing, locale.getDisplayLanguage(ui.locale))); return }
        if (engine.setSpeechRate(options.rate) == TextToSpeech.ERROR) { notify(ui(R.string.tts_error)); return }
        val id = newId()
        val parts = speechChunks(text, TextToSpeech.getMaxSpeechInputLength())
        lastId = "$id:${parts.lastIndex}"
        speaking = true
        parts.forEachIndexed { index, part ->
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (engine.speak(part, mode, null, "$id:$index") == TextToSpeech.ERROR) {
                stop(); notify(ui(R.string.tts_error)); return
            }
        }
    }
    fun stop() { lastId = null; speaking = false; runCatching { engine.stop() } }
    fun close() { closed = true; stop(); runCatching { engine.shutdown() } }
}

@Composable fun rememberSpeech(notify: (String) -> Unit): SpeechController {
    val context = LocalContext.current
    val currentUi by rememberUpdatedState(LocalUi.current)
    val currentNotify by rememberUpdatedState(notify)
    val controller = remember(context) { SpeechController(context, { currentUi }) { currentNotify(it) } }
    DisposableEffect(controller) { onDispose { controller.close() } }
    return controller
}
