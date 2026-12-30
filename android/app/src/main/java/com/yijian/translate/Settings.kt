package com.yijian.translate

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, onModel: (ModelConfig?) -> Unit, onExport: () -> Unit) {
    val ui = LocalUi.current
    var languageMenu by remember { mutableStateOf(false) }
    var voiceMenu by remember { mutableStateOf(false) }
    var clearConfirm by remember { mutableStateOf(false) }
    var removeModel by remember { mutableStateOf<ModelConfig?>(null) }
    var editPreset by remember { mutableStateOf(false) }
    var removePreset by remember { mutableStateOf<Preset?>(null) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleAction("back", ui(R.string.back_home), onClick = onBack)
            Text(ui(R.string.settings), fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 19.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
            GroupCard {
                SettingRow("globe", ui(R.string.language), ui(R.string.language_note), onClick = { languageMenu = true }) {
                    Text(languageTitle(vm.data.uiLanguage, ui), fontSize = 11.sp, color = Ink.Blue)
                    Glyph("right", Modifier.size(15.dp), Ink.Muted)
                }
                SettingRow("speaker", ui(R.string.voice), ui(R.string.voice_hint), onClick = { voiceMenu = true }) {
                    Text(rateLabel(vm.data.speech.rate), fontSize = 11.sp, color = Ink.Blue)
                    Glyph("right", Modifier.size(15.dp), Ink.Muted)
                }
            }
            SectionTitle(ui(R.string.models), ui(R.string.connect))
            GroupCard {
                vm.data.models.forEach { model ->
                    SettingRow("model", ui.name(model), if (model.isDemo) ui(R.string.offline) else model.model, onClick = { if (!model.isDemo) onModel(model) }) {
                        if (model.isDemo) TinyTag(ui(R.string.demo)) else {
                            IconButton(onClick = { removeModel = model }, modifier = Modifier.size(38.dp)) { Glyph("trash", Modifier.size(17.dp), Ink.Muted, ui(R.string.remove_model, ui.name(model))) }
                            Glyph("right", Modifier.size(15.dp), Ink.Muted)
                        }
                    }
                }
                TextButton(onClick = { onModel(null) }, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Glyph("plus", Modifier.size(17.dp), Ink.Blue); Spacer(Modifier.width(7.dp)); Text(ui(R.string.model_new), fontSize = 13.sp)
                }
            }
            SectionTitle(ui(R.string.presets), ui(R.string.swipe))
            GroupCard {
                vm.data.presets.forEachIndexed { index, preset ->
                    SettingRow("context", ui.name(preset), "${ui.lang(preset.target)} · ${vm.data.models.find { it.id == preset.modelId }?.let { ui.name(it) } ?: ui(R.string.demo_name)}", onClick = { vm.selectPreset(index); editPreset = true }) {
                        if (vm.data.presets.size > 1) IconButton(onClick = { removePreset = preset }, modifier = Modifier.size(38.dp)) { Glyph("trash", Modifier.size(17.dp), Ink.Muted, ui(R.string.remove_preset, ui.name(preset))) }
                        Glyph("right", Modifier.size(15.dp), Ink.Muted)
                    }
                }
            }
            SectionTitle(ui(R.string.extras), ui(R.string.current_preset, ui.name(vm.workingPreset).ifBlank { ui(R.string.new_preset) }))
            GroupCard {
                SettingRow("spark", ui(R.string.request_extras), ui.extras(vm.workingPreset.extras)) {
                    Switch(vm.workingPreset.extras.enabled, { value -> vm.updatePreset { it.copy(extraContent = it.extras.copy(enabled = value)) } })
                }
                Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp)) {
                    ExtraContentChoices(vm.workingPreset.extras) { next -> vm.updatePreset { it.copy(extraContent = next) } }
                }
            }
            SectionTitle(ui(R.string.appearance))
            GroupCard {
                SettingRow("spark", ui(R.string.theme), ui(R.string.theme_hint)) { Box(Modifier.size(13.dp).background(Ink.Blue, CircleShape)); Text(ui(R.string.mist), fontSize = 12.sp, color = Ink.Muted) }
                Text(ui(R.string.font), fontSize = 13.sp, modifier = Modifier.padding(start = 20.dp, top = 7.dp, bottom = 13.dp))
                Row(Modifier.padding(horizontal = 14.dp).padding(bottom = 17.dp).fillMaxWidth().background(Ink.Pale, RoundedCornerShape(20.dp)).padding(4.dp)) {
                    listOf(.9f to ui(R.string.small), 1f to ui(R.string.normal), 1.15f to ui(R.string.large), 1.3f to ui(R.string.xl)).forEach { (scale, label) ->
                        Surface(onClick = { vm.setFontScale(scale) }, shape = RoundedCornerShape(17.dp), color = if (vm.data.fontScale == scale) Color.White else Color.Transparent, modifier = Modifier.weight(1f)) {
                            Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(label, fontSize = 12.sp, color = if (vm.data.fontScale == scale) Ink.Blue else Ink.Muted) }
                        }
                    }
                }
            }
            SectionTitle(ui(R.string.data))
            GroupCard {
                SettingRow("download", ui(R.string.export), ui(R.string.export_note, vm.data.records.size), onClick = onExport) { Glyph("right", Modifier.size(15.dp), Ink.Muted) }
                SettingRow("trash", ui(R.string.clear), ui(R.string.keep), onClick = { clearConfirm = true }) { Glyph("right", Modifier.size(15.dp), Ink.Muted) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 29.dp, bottom = 35.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                BrandMark(Modifier.size(24.dp)); Text("${ui(R.string.app_name)}  ${BuildConfig.VERSION_NAME}", fontSize = 11.sp, color = Ink.Muted, modifier = Modifier.padding(start = 7.dp))
            }
        }
    }
    if (languageMenu) AlertDialog(onDismissRequest = { languageMenu = false }, containerColor = Ink.Card,
        title = { Text(ui(R.string.language)) }, text = {
            Column {
                uiLanguages.forEach { lang ->
                    Row(Modifier.fillMaxWidth().testTag("language-$lang").clickable {
                        vm.setLanguage(lang); languageMenu = false
                    }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(languageTitle(lang, ui), Modifier.weight(1f), fontSize = 16.sp)
                        if (lang == vm.data.uiLanguage) Glyph("check", tint = Ink.Blue)
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { languageMenu = false }) { Text(ui(R.string.cancel)) } })
    if (voiceMenu) VoiceDialog(vm) { voiceMenu = false }
    if (clearConfirm) ConfirmDialog(ui(R.string.clear_ask), ui(R.string.clear_hint), { clearConfirm = false }) { vm.clearHistory(); clearConfirm = false }
    removeModel?.let { model -> ConfirmDialog(ui(R.string.delete_named, ui.name(model)), ui(R.string.model_fallback), { removeModel = null }) { vm.deleteModel(model.id); removeModel = null } }
    removePreset?.let { preset -> ConfirmDialog(ui(R.string.delete_named, ui.name(preset)), ui(R.string.delete_what), { removePreset = null }) { vm.deletePreset(preset.id); removePreset = null } }
    if (editPreset) PresetEditor(vm) { editPreset = false }
}

@Composable fun SectionTitle(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 7.dp, top = 24.dp, bottom = 12.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink.Muted)
        if (subtitle != null) Text(subtitle, fontSize = 10.sp, color = Ink.Muted.copy(alpha = .8f), modifier = Modifier.padding(top = 4.dp))
    }
}
@Composable fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(27.dp), color = Color.White.copy(alpha = .77f), border = BorderStroke(1.dp, Color.White.copy(alpha = .65f))) { Column(content = content) }
}
@Composable fun SettingRow(icon: String, title: String, subtitle: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).background(Color(0xFFE7EDF9), CircleShape), contentAlignment = Alignment.Center) { Glyph(icon, Modifier.size(19.dp), Ink.Blue.copy(alpha = .8f)) }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp)) {
            Text(title, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, fontSize = 10.sp, color = Ink.Muted, modifier = Modifier.padding(top = 5.dp), maxLines = 2)
        }
        trailing()
    }
}
@Composable fun ConfirmDialog(title: String, message: String, dismiss: () -> Unit, confirm: () -> Unit) {
    val ui = LocalUi.current
    AlertDialog(onDismissRequest = dismiss, shape = RoundedCornerShape(28.dp), containerColor = Color(0xFFFCFCFF),
        title = { Text(title, fontSize = 19.sp) }, text = { Text(message, color = Ink.Muted) },
        confirmButton = { TextButton(onClick = confirm) { Text(ui(R.string.confirm)) } }, dismissButton = { TextButton(onClick = dismiss) { Text(ui(R.string.cancel)) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ModelEditor(vm: AppViewModel, original: ModelConfig?, dismiss: () -> Unit) {
    val ui = LocalUi.current
    val initial = remember(original?.id) { original ?: ModelConfig() }
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var endpoint by remember(initial.id) { mutableStateOf(initial.endpoint) }
    var modelId by remember(initial.id) { mutableStateOf(initial.model) }
    var key by remember(initial.id) { mutableStateOf(runCatching { vm.keyFor(initial.id) }.getOrDefault("")) }
    var showKey by remember(initial.id) { mutableStateOf(false) }
    var vision by remember(initial.id) { mutableStateOf(initial.vision) }
    var json by remember(initial.id) { mutableStateOf(initial.jsonMode) }
    var modern by remember(initial.id) { mutableStateOf(initial.modernTokens) }
    var streaming by remember(initial.id) { mutableStateOf(initial.streamExtras) }
    var reasoning by remember(initial.id) { mutableStateOf(initial.reasoningEffort) }
    var reasoningProtocol by remember(initial.id) { mutableStateOf(initial.reasoningProtocol) }
    var maxTokens by remember(initial.id) { mutableStateOf(initial.maxTokens.toString()) }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(initial.id) { vm.clearModelTest() }
    fun candidate() = initial.copy(name = name.trim(), endpoint = endpoint.trim(), model = modelId.trim(), vision = vision, jsonMode = json, modernTokens = modern, maxTokens = maxTokens.toIntOrNull()?.coerceIn(256, 16384) ?: 4096,
        streamExtras = streaming, reasoningEffort = reasoning, reasoningProtocol = reasoningProtocol)
    Dialog(onDismissRequest = { if (!vm.testingModel) dismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(18.dp).heightIn(max = (LocalConfiguration.current.screenHeightDp * .89f).dp), shape = RoundedCornerShape(30.dp), color = Color(0xFFFCFCFF)) {
            Column(Modifier.padding(22.dp).imePadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (original == null) ui(R.string.model_new) else ui(R.string.model_edit), fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                        Text(ui(R.string.compatible), fontSize = 10.sp, color = Ink.Muted, modifier = Modifier.padding(top = 6.dp))
                    }
                    IconButton(onClick = dismiss) { Glyph("close", description = ui(R.string.model_close)) }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(16.dp))
                    SmallField(name, { name = it.take(40) }, ui(R.string.display_name))
                    Spacer(Modifier.height(10.dp))
                    SmallField(endpoint, { endpoint = it }, ui(R.string.base_url))
                    Spacer(Modifier.height(10.dp))
                    SmallField(modelId, { modelId = it }, ui(R.string.model_id))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(key, { key = it }, label = { Text(ui(R.string.api_key), fontSize = 12.sp) }, singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), shape = RoundedCornerShape(15.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp), modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) ui(R.string.hide) else ui(R.string.show), fontSize = 10.sp) } })
                    Text(ui(R.string.key_info), fontSize = 10.sp, lineHeight = 17.sp, color = Ink.Muted, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp))
                    CompactToggle(ui(R.string.stream), ui(R.string.stream_hint), streaming) { streaming = it }
                    Text(ui(R.string.effort), fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp, bottom = 7.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(ui(R.string.standard), reasoningProtocol == "standard") { reasoningProtocol = "standard" }
                        Pill("DeepSeek", reasoningProtocol == "deepseek") {
                            reasoningProtocol = "deepseek"
                            reasoning = when (reasoning) { "minimal" -> "low"; "medium", "xhigh" -> "high"; else -> reasoning }
                        }
                    }
                    FlowRow(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        reasoningLevels.filterKeys { reasoningProtocol != "deepseek" || it in listOf("", "none", "low", "high", "max") }.forEach { (level, _) ->
                            Pill(ui.effort(level), reasoning == level) { reasoning = level }
                        }
                    }
                    Text(ui(R.string.effort_hint), fontSize = 10.sp, lineHeight = 17.sp, color = Ink.Muted, modifier = Modifier.padding(top = 8.dp, bottom = 11.dp))
                    CompactToggle(ui(R.string.vision), ui(R.string.vision_hint), vision) { vision = it }
                    CompactToggle(ui(R.string.json_mode), ui(R.string.json_hint), json) { json = it }
                    CompactToggle(ui(R.string.modern), ui(R.string.modern_hint), modern) { modern = it }
                    Spacer(Modifier.height(6.dp))
                    SmallField(maxTokens, { maxTokens = it.filter(Char::isDigit).take(5) }, ui(R.string.max_tokens), numeric = true)
                    if (error != null) Text(ui.message(error.orEmpty()), color = Color(0xFFAE665D), fontSize = 11.sp, modifier = Modifier.padding(top = 9.dp))
                    vm.modelTestMessage?.let { message -> Text(ui.message(message), color = if (message.startsWith("连接成功")) Ink.Green else Color(0xFFAE665D), fontSize = 11.sp, modifier = Modifier.padding(top = 9.dp)) }
                    Spacer(Modifier.height(13.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        error = runCatching { endpointUrl(endpoint); require(modelId.isNotBlank()) { ui(R.string.model_id_required) } }.exceptionOrNull()?.message
                        if (error == null) vm.testModel(candidate(), key)
                    }, enabled = !vm.testingModel, shape = RoundedCornerShape(17.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text(if (vm.testingModel) ui(R.string.testing) else ui(R.string.test), fontSize = 12.sp) }
                    PrimaryButton(ui(R.string.save_model), Modifier.weight(1f), !vm.testingModel) {
                        error = runCatching { endpointUrl(endpoint); require(name.isNotBlank() && modelId.isNotBlank()) { ui(R.string.model_invalid) } }.exceptionOrNull()?.message
                        if (error == null && vm.saveModel(candidate(), key)) dismiss()
                    }
                }
            }
        }
    }
}

@Composable fun CompactToggle(title: String, subtitle: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontSize = 12.sp); Text(subtitle, fontSize = 10.sp, color = Ink.Muted, modifier = Modifier.padding(top = 3.dp)) }
        Switch(value, onChange, modifier = Modifier.testTag("toggle-$title").height(33.dp))
    }
}

private fun languageTitle(lang: String, ui: UiStrings) = when (lang) {
    "en" -> "English"
    "zh" -> "简体中文"
    "ja" -> "日本語"
    else -> ui(R.string.system)
}
private fun rateLabel(rate: Float) = java.lang.String.format(java.util.Locale.ROOT, "%.2f×", rate)

@Composable private fun VoiceDialog(vm: AppViewModel, dismiss: () -> Unit) {
    val ui = LocalUi.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var error by remember { mutableStateOf("") }
    val speech = rememberSpeech { error = it }
    val options = vm.data.speech
    var rate by remember { mutableFloatStateOf(options.rate) }
    fun finish() { if (rate != options.rate) vm.setSpeech(options.copy(rate = rate)); dismiss() }
    AlertDialog(onDismissRequest = ::finish, containerColor = Ink.Card, title = { Text(ui(R.string.voice)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ui(R.string.speed), Modifier.weight(1f), fontSize = 14.sp)
                    Text(rateLabel(rate), color = Ink.Blue)
                }
                Slider(rate, { rate = it }, Modifier.testTag("speechRate"), valueRange = .5f..1.5f, steps = 49,
                    onValueChangeFinished = { vm.setSpeech(options.copy(rate = rate)) })
                Text(ui(R.string.voice_note), fontSize = 11.sp, lineHeight = 17.sp, color = Ink.Muted)
                if (speech.ready != true) Text(ui(if (speech.ready == null) R.string.tts_wait else R.string.tts_fail), fontSize = 12.sp, color = Ink.Blue)
                voiceSamples.forEach { (code, sample) ->
                    val voices = speech.voices.filter { it.locale.language == code }
                    val selected = voices.firstOrNull { it.name == options.voices[code] }
                    var expanded by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(languageTitle(code, ui), Modifier.weight(1f), fontSize = 14.sp)
                        TextButton(onClick = { error = ""; speech.speak(sample, code, options.copy(rate = rate)) },
                            enabled = speech.ready == true, modifier = Modifier.testTag("preview-$code")) {
                            Glyph("speaker", Modifier.size(15.dp), Ink.Blue)
                            Text(ui(R.string.preview), fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                        }
                    }
                    Box {
                        Surface(onClick = { expanded = true }, enabled = voices.isNotEmpty(), shape = RoundedCornerShape(14.dp), color = Ink.Pale) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(selected?.name ?: ui(if (voices.isEmpty()) R.string.voice_none else R.string.voice_auto),
                                    Modifier.weight(1f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (voices.isNotEmpty()) Glyph("up", Modifier.size(13.dp), Ink.Muted)
                            }
                        }
                        DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 260.dp)) {
                            DropdownMenuItem(text = { Text(ui(R.string.voice_auto)) }, onClick = {
                                vm.setSpeech(options.copy(voices = options.voices - code)); expanded = false
                            })
                            voices.forEach { voice ->
                                DropdownMenuItem(text = { Text(voice.locale.toLanguageTag() + " · " + voice.name, fontSize = 12.sp) }, onClick = {
                                    vm.setSpeech(options.copy(voices = options.voices + (code to voice.name))); expanded = false
                                })
                            }
                        }
                    }
                }
                if (error.isNotBlank()) Text(error, color = Ink.Blue, fontSize = 12.sp)
                TextButton(onClick = { runCatching { context.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS")) }
                    .onFailure { error = ui(R.string.voice_system_error) } }) { Text(ui(R.string.voice_system), fontSize = 12.sp) }
            }
        }, dismissButton = { if (speech.speaking) TextButton(onClick = speech::stop) { Text(ui(R.string.stop)) } },
        confirmButton = { TextButton(onClick = ::finish) { Text(ui(R.string.done)) } })
}
