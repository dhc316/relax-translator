package com.yijian.translate

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable fun DetailScreen(vm: AppViewModel, onSettings: () -> Unit) {
    val ui = LocalUi.current
    val record = vm.detailRecord
    val request = vm.detailRequest ?: return
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val ime = WindowInsets.ime.getBottom(density)
    val speech = rememberSpeech(vm::showNotice)
    val sourceText = record?.result?.recognized?.takeUnless { vm.detailDirty }.orEmpty().ifBlank { vm.detailInput }
    val sourceLanguage = if (vm.detailDirty) "" else record?.result?.sourceReading?.language.orEmpty().ifBlank { record?.result?.learning?.sourceLanguage.orEmpty() }
    LaunchedEffect(request.createdAt, vm.detailInput) { if (speech.speaking) speech.stop() }
    val clipboard = LocalClipboardManager.current
    val bring = remember { BringIntoViewRequester() }
    var sourceFocused by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var entered by remember(request.createdAt) { mutableStateOf(!vm.detailEnterFromComposer) }
    val arrival by animateFloatAsState(if (entered) 1f else 0f, spring(dampingRatio = .88f, stiffness = 165f), label = "input-card-rise")
    val riseDistance = with(density) { (LocalConfiguration.current.screenHeightDp.dp * .48f).toPx() }
    LaunchedEffect(request.createdAt) { entered = true; list.scrollToItem(0) }
    LaunchedEffect(ime, sourceFocused) {
        if (ime > 0 && sourceFocused) { delay(80); list.scrollToItem(0); bring.bringIntoView() }
    }
    FrostedPage({ list.firstVisibleItemIndex * 100000 + list.firstVisibleItemScrollOffset }, (record?.hashCode() ?: 0) + vm.detailInput.hashCode(), header = {
        Row(Modifier.fillMaxWidth().heightIn(min = 78.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleAction("back", ui(R.string.back_history)) { focus.clearFocus(); keyboard?.hide(); vm.closeDetail() }
            Column(Modifier.weight(1f).padding(start = 15.dp)) {
                Text(ui(R.string.detail), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("${ui.name(request.model)} · ${ui.lang(request.preset.target)}", color = Ink.Muted, fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
            }
            CircleAction("settings", ui(R.string.detail_settings), onClick = onSettings)
        }
    }) { headerHeight ->
        LazyColumn(Modifier.fillMaxSize().navigationBarsPadding().imePadding().testTag("detailScroll"), state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = headerHeight + 15.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item(key = "translation-card") {
                Surface(Modifier.fillMaxWidth().graphicsLayer {
                    translationY = riseDistance * (1f - arrival); scaleX = .97f + .03f * arrival; scaleY = .97f + .03f * arrival; alpha = .3f + .7f * arrival
                }.testTag("translationCard"), shape = RoundedCornerShape(28.dp), color = Ink.Card, border = BorderStroke(1.dp, Color.White)) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ui(R.string.source), fontSize = 11.sp, color = Ink.Muted, modifier = Modifier.weight(1f))
                            TinyTag(sourceLanguage.ifBlank { ui(R.string.auto) }, Ink.Lavender)
                            if (sourceText.isNotBlank()) IconButton(onClick = { speech.speak(sourceText, sourceLanguage, vm.data.speech) }, modifier = Modifier.size(36.dp)) {
                                Glyph("speaker", Modifier.size(17.dp), Ink.Blue, ui(R.string.play_source))
                            }
                            request.image?.let { LocalPhoto(it, Modifier.padding(start = 10.dp).size(38.dp)) }
                        }
                        BasicTextField(vm.detailInput, vm::editDetail, textStyle = TextStyle(color = Ink.Dark, fontSize = 17.sp, lineHeight = 27.sp),
                            cursorBrush = SolidColor(Ink.Blue), maxLines = 6,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp).heightIn(min = 58.dp, max = 164.dp)
                                .bringIntoViewRequester(bring).testTag("detailInput").onFocusChanged { state ->
                                    sourceFocused = state.isFocused
                                    if (state.isFocused) scope.launch { delay(250); list.animateScrollToItem(0); bring.bringIntoView() }
                                }, decorationBox = { field -> Box { if (vm.detailInput.isBlank()) Text(if (request.image != null) ui(R.string.photo_hint) else ui(R.string.edit_source), color = Ink.Muted, fontSize = 16.sp); field() } })
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                            if (ime > 0) TextButton(onClick = { focus.clearFocus(); keyboard?.hide() }) { Text(ui(R.string.keyboard), fontSize = 11.sp) }
                            TextButton(onClick = { focus.clearFocus(); keyboard?.hide(); if (vm.detailLoading) vm.cancel() else vm.sendDetail() }, enabled = !vm.busy || vm.detailLoading) {
                                Glyph(if (vm.detailLoading) "stop" else "reload", Modifier.size(14.dp), Ink.Blue)
                                Text(if (vm.detailLoading) ui(R.string.cancel) else ui(R.string.again), fontSize = 11.sp, modifier = Modifier.padding(start = 5.dp))
                            }
                        }
                        HorizontalDivider(color = Ink.Line, modifier = Modifier.padding(top = 2.dp, bottom = 16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glyph("globe", Modifier.size(16.dp), Ink.Blue)
                            Text(ui(R.string.translated, ui.lang(request.preset.target)), color = Ink.Blue, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 7.dp).weight(1f))
                            if (request.model.isDemo) TinyTag(ui(R.string.demo))
                            if (record != null && !vm.detailDirty) IconButton(onClick = { speech.speak(record.result.text, request.preset.target, vm.data.speech) }, modifier = Modifier.size(36.dp)) {
                                Glyph("speaker", Modifier.size(17.dp), Ink.Blue, ui(R.string.play_target))
                            }
                            if (record != null && !vm.detailDirty) IconButton(onClick = { clipboard.setText(AnnotatedString(record.result.text)); vm.showNotice(ui(R.string.copied)) }, modifier = Modifier.size(31.dp)) { Glyph("copy", Modifier.size(16.dp), Ink.Muted, ui(R.string.copy)) }
                        }
                        when {
                            vm.detailDirty -> Text(ui(R.string.changed), color = Ink.Muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 22.dp))
                            record != null -> SelectionContainer { Text(record.result.text, color = Ink.Dark, fontSize = 21.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 13.dp, bottom = 4.dp).testTag("translationResult")) }
                            vm.detailLoading -> Row(Modifier.padding(vertical = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(ui(R.string.translating), color = Ink.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp))
                            }
                            vm.lastError != null -> Column(Modifier.padding(top = 16.dp)) {
                                Text(ui(R.string.failed), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(ui.message(vm.lastError.orEmpty()), color = Ink.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                                TextButton(onClick = vm::retry) { Text(ui(R.string.retry)) }
                            }
                            else -> Text(ui(R.string.canceled), color = Ink.Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 18.dp))
                        }
                        if (speech.speaking) TextButton(onClick = speech::stop) { Text(ui(R.string.stop)) }
                    }
                }
            }
            if (record != null && !vm.detailDirty) {
                val result = record.result
                val learning = result.learning
                val extras = request.preset.extras
                val receiving = record.analysisState in listOf("pending", "streaming")
                if (record.analysisState != "complete") item(key = "analysis-progress") {
                    Surface(color = Ink.Pale.copy(alpha = .8f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().testTag("analysisProgress")) {
                        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (receiving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Column(Modifier.padding(start = if (receiving) 12.dp else 0.dp)) {
                                Text(when (record.analysisState) { "pending" -> ui(R.string.pending); "streaming" -> ui(R.string.receiving); else -> ui(R.string.retained) }, color = Ink.Blue, fontSize = 12.sp)
                                if (record.analysisError.isNotBlank()) Text(ui.message(record.analysisError), color = Ink.Muted, fontSize = 11.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
                                if (!receiving) Text(ui(R.string.complete_tip), color = Ink.Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
                val sourceReading = result.sourceReading.let { if (it.hasContent) it else Reading(learning.sourceLanguage, learning.pronunciation) }
                if (extras.includes(ExtraSection.READINGS) && (record.analysisState == "complete" || sourceReading.hasContent || result.targetReading.hasContent)) item(key = "readings") {
                        Column(Modifier.testTag("readingsSection")) {
                            DetailHeading(ui(R.string.readings), "speaker")
                            Surface(color = Ink.Card, shape = RoundedCornerShape(24.dp)) {
                                Column(Modifier.fillMaxWidth().padding(start = 19.dp, end = 19.dp, bottom = 19.dp, top = 5.dp)) {
                                    if (sourceReading.hasContent || record.analysisState == "complete") ReadingBlock(true, sourceReading, result.recognized.ifBlank { request.source }, learning.sourceLanguage, speech, vm.data.speech)
                                    if ((sourceReading.hasContent && result.targetReading.hasContent) || record.analysisState == "complete") HorizontalDivider(color = Ink.Line, modifier = Modifier.padding(top = 14.dp, bottom = 5.dp))
                                    if (result.targetReading.hasContent || record.analysisState == "complete") ReadingBlock(false, result.targetReading, result.text, request.preset.target, speech, vm.data.speech)
                                    if (speech.speaking) TextButton(onClick = speech::stop) { Text(ui(R.string.stop), fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                    if (extras.includes(ExtraSection.CORRECTIONS) && learning.showCorrections) item(key = "corrections") { CorrectionSection(learning) }
                    if (extras.includes(ExtraSection.VOCABULARY) && learning.vocabulary.isNotEmpty()) item(key = "vocabulary") {
                        Column {
                            DetailHeading(if (learning.direction == "zh_to_foreign") ui(R.string.expressions) else ui(R.string.words), "book")
                            learning.vocabulary.forEach { word -> VocabularyCard(word) }
                        }
                    }
                    if (extras.includes(ExtraSection.USAGE) && learning.usage.isNotBlank()) item(key = "usage") { LearningSection(ui(R.string.usage), "note", learning.usage) }
                    if (extras.includes(ExtraSection.BACKGROUND) && result.info.isNotBlank()) item(key = "background") { LearningSection(ui(R.string.background), "book", result.info) }
                    if (extras.includes(ExtraSection.EVALUATION) && result.evaluation.isNotBlank()) item(key = "evaluation") { LearningSection(ui(R.string.evaluation), "note", result.evaluation) }
                    if (extras.includes(ExtraSection.SUGGESTIONS) && result.suggestions.isNotBlank()) item(key = "suggestions") { LearningSection(ui(R.string.suggestions), "spark", result.suggestions) }
                if (result.warning.isNotBlank()) item { Text(ui.message(result.warning), color = Ink.Muted, fontSize = 10.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 5.dp)) }
                item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(ui(R.string.record_footer, record.request.history.size), fontSize = 10.sp, color = Ink.Muted, modifier = Modifier.weight(1f).padding(horizontal = 5.dp))
                    IconButton(onClick = { confirmDelete = true }) { Glyph("trash", Modifier.size(17.dp), Ink.Muted, ui(R.string.delete_record)) }
                } }
            }
        }
    }
    if (confirmDelete && record != null) ConfirmDialog(ui(R.string.delete_record_ask), ui(R.string.delete_record_what), { confirmDelete = false }) { vm.deleteRecord(record.id); confirmDelete = false }
}

@Composable private fun DetailHeading(title: String, icon: String) {
    Row(Modifier.padding(start = 5.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, Modifier.size(17.dp), Ink.Blue)
        Text(title, fontSize = 14.sp, color = Ink.Dark, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
    }
}
@Composable private fun LearningSection(title: String, icon: String, body: String) {
    Column { DetailHeading(title, icon); Surface(color = Ink.Card, shape = RoundedCornerShape(24.dp)) {
        SelectionContainer { Text(body, fontSize = 13.sp, lineHeight = 23.sp, color = Ink.Dark.copy(alpha = .84f), modifier = Modifier.fillMaxWidth().padding(19.dp)) }
    } }
}
@Composable private fun VocabularyCard(word: Vocabulary) {
    Surface(color = Ink.Card, shape = RoundedCornerShape(25.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), border = BorderStroke(1.dp, Color.White)) {
        Column(Modifier.padding(19.dp)) {
            Text(word.sourceTerm, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink.Dark)
            if (word.explanation.isNotBlank()) Text(word.explanation, color = Ink.Muted, fontSize = 12.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
            word.choices.forEachIndexed { index, choice ->
                HorizontalDivider(color = Ink.Line, modifier = Modifier.padding(top = 15.dp, bottom = 15.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TinyTag("${index + 1}", Ink.Lavender)
                    Text(choice.term, color = Ink.Blue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 9.dp))
                }
                if (choice.pronunciation.isNotBlank()) Text(choice.pronunciation, fontSize = 12.sp, color = Ink.Lavender, modifier = Modifier.padding(top = 5.dp))
                if (choice.meaning.isNotBlank()) Text(choice.meaning, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
                if (choice.usage.isNotBlank()) Text(choice.usage, color = Ink.Muted, fontSize = 12.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 7.dp))
                if (choice.example.isNotBlank()) Surface(color = Ink.Pale.copy(alpha = .65f), shape = RoundedCornerShape(13.dp), modifier = Modifier.padding(top = 11.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        SelectionContainer { Text(choice.example, color = Ink.Dark, fontSize = 13.sp, lineHeight = 21.sp) }
                        if (choice.exampleTranslation.isNotBlank()) Text(choice.exampleTranslation, color = Ink.Muted, fontSize = 11.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
    }
}

@Composable private fun CorrectionSection(learning: LearningInfo) {
    val ui = LocalUi.current
    Column {
        DetailHeading(ui(R.string.corrections), "edit")
        Surface(color = Ink.Card, shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                if (learning.correctionSummary.isNotBlank()) Text(learning.correctionSummary, fontSize = 13.sp, lineHeight = 23.sp, color = Ink.Muted)
                learning.corrections.filter { it.original.trim() != it.corrected.trim() }.forEach { correction ->
                    Spacer(Modifier.height(13.dp))
                    Text(correction.original, color = Color(0xFFA5736B), fontSize = 14.sp)
                    Text("→ ${correction.corrected}", color = Ink.Green, fontSize = 14.sp, modifier = Modifier.padding(top = 5.dp))
                    Text(correction.explanation, color = Ink.Muted, fontSize = 12.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable private fun ReadingBlock(source: Boolean, reading: Reading, text: String, language: String, speech: SpeechController, options: SpeechOptions) {
    val ui = LocalUi.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).testTag(if (source) "sourceReading" else "targetReading")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (source) ui(R.string.source_note) else ui(R.string.target_note), color = Ink.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { speech.speak(text, reading.language.ifBlank { language }, options) }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp), modifier = Modifier.heightIn(min = 34.dp)) {
                Glyph("speaker", Modifier.size(14.dp), Ink.Blue)
                Text(ui(R.string.play), fontSize = 11.sp, modifier = Modifier.padding(start = 5.dp))
            }
        }
        if (reading.hasContent) {
            if (reading.phonetic.isNotBlank()) SelectionContainer { Text(reading.phonetic, fontSize = 12.sp, lineHeight = 20.sp, color = Ink.Dark) }
            if (reading.kana.isNotBlank()) SelectionContainer { Text(ui(R.string.kana, reading.kana), fontSize = 12.sp, lineHeight = 20.sp, color = Ink.Dark) }
            if (reading.romaji.isNotBlank()) SelectionContainer { Text(ui(R.string.romaji, reading.romaji), fontSize = 12.sp, lineHeight = 20.sp, color = Ink.Blue) }
            if (reading.notes.isNotBlank()) Text(reading.notes, fontSize = 10.sp, lineHeight = 17.sp, color = Ink.Muted)
        } else Text(ui(R.string.missing), fontSize = 11.sp, color = Ink.Muted)
    }
}
