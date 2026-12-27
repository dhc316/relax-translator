package com.yijian.translate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        setContent {
            val vm: AppViewModel = viewModel()
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * vm.data.fontScale)) { LocalizedApp(vm.data.uiLanguage) { RelaxTranslatorTheme { App(vm) } } }
        }
    }
}

@Composable private fun App(vm: AppViewModel) {
    val ui = LocalUi.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val snack = remember { SnackbarHostState() }
    var route by rememberSaveable { mutableStateOf("home") }
    var settingsReturn by rememberSaveable { mutableStateOf("home") }
    var showModel by remember { mutableStateOf(false) }
    var editModel by remember { mutableStateOf<ModelConfig?>(null) }
    val picker = rememberLauncherForActivityResult(GalleryImageContract()) { uri -> if (uri != null) vm.importImage(uri) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val json = JSONObject().put("app", ui(R.string.app_name)).put("version", 3).put("presets", JSONArray(vm.data.presets.map { it.json() })).put("records", JSONArray(vm.data.records.map { it.json() })).toString(2)
            scope.launch {
                try { withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) } ?: error("无法写入文件") }; vm.showNotice(ui(R.string.export_ok)) }
                catch (_: Exception) { vm.showNotice(ui(R.string.export_error)) }
            }
        }
    }
    LaunchedEffect(vm.notice) { vm.notice?.let { snack.showSnackbar(ui.message(it), duration = SnackbarDuration.Short); vm.clearNotice() } }
    BackHandler(drawer.isOpen || route != "home" || vm.detailOpen) {
        when { drawer.isOpen -> scope.launch { drawer.close() }; route == "settings" -> route = settingsReturn; vm.detailOpen -> vm.closeDetail(); else -> route = "home" }
    }
    ModalNavigationDrawer(drawerState = drawer, gesturesEnabled = drawer.isOpen, scrimColor = Color(0xFF313B60).copy(alpha = .22f), drawerContent = {
        DrawerContent(vm, onClose = { scope.launch { drawer.close() } }, onSettings = { settingsReturn = "home"; route = "settings"; scope.launch { drawer.close() } })
    }) {
        Box(Modifier.fillMaxSize()) {
            MistBackground()
            Crossfade(if (route == "settings") "settings" else if (vm.detailOpen) "detail" else "home", animationSpec = androidx.compose.animation.core.tween(180), label = "screen") { page ->
                if (page == "home") HomeScreen(vm, { scope.launch { drawer.open() } }, { runCatching { picker.launch(Unit) }.onFailure { vm.showNotice(ui(R.string.gallery_error)) } },
                    { editModel = null; showModel = true }, { settingsReturn = "home"; route = "settings" })
                else if (page == "detail") DetailScreen(vm) { settingsReturn = "home"; route = "settings" }
                else SettingsScreen(vm, { route = settingsReturn }, { model -> editModel = model; showModel = true }, { exporter.launch(ui(R.string.history_export_filename)) })
            }
            SnackbarHost(snack, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 80.dp, start = 18.dp, end = 18.dp)) { data ->
                Snackbar(data, containerColor = Color(0xFF374363), contentColor = Color.White, shape = RoundedCornerShape(17.dp))
            }
        }
    }
    if (showModel) ModelEditor(vm, editModel) { showModel = false }
}

@Composable private fun DrawerContent(vm: AppViewModel, onClose: () -> Unit, onSettings: () -> Unit) {
    val ui = LocalUi.current
    var search by remember { mutableStateOf("") }
    var deletePreset by remember { mutableStateOf<Preset?>(null) }
    ModalDrawerSheet(modifier = Modifier.fillMaxWidth(.88f), drawerShape = RoundedCornerShape(topEnd = 33.dp, bottomEnd = 33.dp), drawerContainerColor = Color(0xFFEAF0FC)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                BrandMark(Modifier.size(40.dp)); BrandTitle(Modifier.weight(1f).padding(start = 10.dp))
                CircleAction("close", ui(R.string.close_menu), onClick = onClose)
            }
            PrimaryButton(ui(R.string.menu_new), Modifier.fillMaxWidth()) { vm.beginNewPreset(); onClose() }
            Spacer(Modifier.height(17.dp))
            SmallField(search, { search = it }, ui(R.string.search_presets))
            Text(ui(R.string.preset_list), fontSize = 12.sp, color = Ink.Muted, modifier = Modifier.padding(top = 27.dp, bottom = 13.dp, start = 5.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                vm.data.presets.filter { preset -> search.isBlank() || ui.name(preset).contains(search, true) || vm.data.records.any { it.request.preset.id == preset.id && (it.request.source.contains(search, true) || it.result.text.contains(search, true)) } }.forEach { preset ->
                    val selected = vm.workingPreset.id == preset.id
                    Row(Modifier.fillMaxWidth().padding(bottom = 7.dp).background(if (selected) Color(0xFFDCE4F7) else Color.Transparent, RoundedCornerShape(19.dp))
                        .clickable { vm.choosePreset(preset.id); onClose() }.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ui.name(preset).ifBlank { ui(R.string.unnamed) }, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(ui(R.string.count_translations, vm.data.records.count { it.request.preset.id == preset.id }), fontSize = 10.sp, color = Ink.Muted, modifier = Modifier.padding(top = 6.dp))
                        }
                        IconButton(onClick = { deletePreset = preset }, modifier = Modifier.size(36.dp)) { Glyph("trash", Modifier.size(15.dp), Ink.Muted, ui(R.string.delete_preset)) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 21.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(Ink.Green, androidx.compose.foundation.shape.CircleShape))
                Column(Modifier.weight(1f).padding(start = 9.dp)) { Text(ui(R.string.local), fontSize = 12.sp); Text(ui(R.string.resume), fontSize = 10.sp, color = Ink.Muted, modifier = Modifier.padding(top = 4.dp)) }
                CircleAction("settings", ui(R.string.open_settings), onClick = onSettings)
            }
        }
    }
    deletePreset?.let { preset -> ConfirmDialog(ui(R.string.delete_ask), ui(R.string.delete_what), { deletePreset = null }) { vm.deletePreset(preset.id); deletePreset = null } }
}
