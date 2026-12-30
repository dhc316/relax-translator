# 轻松翻译 / Relax Translator · Agent 交接手册

适用基线：**v1.3.1 / versionCode 13**，上一版 [v1.3.0](https://github.com/dhc316/relax-translator/releases/tag/v1.3.0)（code 12，提交 `601031a`）。以实际 checkout 的提交、Gradle 配置和对应版本的验证报告为准，不把旧测试结果当作本地刚跑的结果。本文是公开仓库的交接入口，不含私人路径、密钥和设备数据。

## 0. 五分钟接手

1. 仓库：[dhc316/relax-translator](https://github.com/dhc316/relax-translator)，默认分支 `main`。Windows 本机工作区项目子目录为 `08_LLM翻译App`；以下命令都在含 `build.ps1`、`android/` 的仓库根执行，而非上一级项目集合。先读适用的 AGENTS.md。用户偏好中文简洁汇报，先做可逆工作，避免不必要确认。
2. 运行下列只读核对。用户可能在 GitHub 直接改 README。先保留本地变更，再决定能否快进；不要用 reset --hard、强推或覆盖用户文案。

```powershell
git rev-parse --show-toplevel
git status -sb
git log -3 --oneline
git remote get-url origin
git fetch origin --tags
git log --left-right --oneline HEAD...origin/main
git diff --stat
# 仅当工作区干净、分支确实应快进时：
# git merge --ff-only origin/main
```

3. 没有模型密钥也能工作。用内置演示点击示例 → 发送 → 返回 → 历史卡 → 详情。随意输入只会产生演示提示，**不是离线翻译**。网络测试使用 MockWebServer，不把用户文本或图片发给第三方。
4. Windows 已有本地工具时，直接在 **PowerShell 7** 执行 `./build.ps1`。首次环境见下节。先跑基线再做小范围改动，记录原提交、APK 哈希、失败和退出码。构建与调试文件均放项目内 `.local/`，交付放 `artifacts/vX.Y.Z/`。
5. 先看 [中文说明](使用说明.md)、[英文 README](../README.en.md)、[开发与验证](开发与验证.md)、[版本报告](../artifacts/v1.3.1/verification.json)。有历史名称“译间 / yijian”是正常的，**不要**为统一品牌改 applicationId、签名、密钥别名或数据文件名。

## 1. 工具与构建

| 项目 | 配置 |
|---|---|
| App | 单模块 `android/:app`，Kotlin 2.1.20，Compose BOM 2025.03.01，Material 3；无 WebView、无服务器 |
| Android | `com.yijian.translate`；min 26（Android 8），compile/target 35，Build Tools 35.0.0 |
| 构建 | JDK 17+，本机 JDK 21，字节码 17；AGP 8.9.2、Gradle 8.11.1。无仓库内 gradlew，使用脚本或在 Android Studio 打开 android/ |
| 网络 | OkHttp 4.12.0，协程 1.10.1，Android org.json；JVM 测试用 org.json:20240303，行为并非完全一样 |
| 测试工具 | Python 3.12、PowerShell 7、Android SDK；Windows 的 zoneinfo 若缺 Asia/Shanghai，在自己的 Python 虚拟环境安装 tzdata |

```powershell
$env:PYTHONUTF8 = '1'
# 按本机实际路径设置，示例：
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
New-Item -ItemType Directory -Force .local/tmp | Out-Null
$env:TEMP = (Resolve-Path .local/tmp).Path
$env:TMP = $env:TEMP
# 首次、同意 SDK 许可后运行；已有工具跳过。会联网下载并接受许可。
./tools/setup-sdk.ps1 -WithEmulator
# 日常编译、测试
./build.ps1 -Tasks @('assembleDebug','testDebugUnitTest','lintDebug','assembleDebugAndroidTest') *> .local/v13-debug-checks.log
if ($LASTEXITCODE) { Get-Content .local/v13-debug-checks.log -Tail 60; throw 'debug checks failed' }
```

- `build.ps1` 负责项目内 SDK、ANDROID_USER_HOME、Gradle 缓存、TEMP/TMP、短路径。目录一般为 `.local/sdk`、`.local/gradle/gradle-8.11.1`、`.local/gradle-home`。独立 adb 命令仍需单独设置 TEMP **和** TMP，否则全局 adb.log 无权写入。不要为此删除全局日志。
- 多任务要传 PowerShell 数组，不要在 `pwsh -File` 末尾写逗号分隔的一串任务，会变成一个任务名。中文路径受 Windows 的短文件名与 Java 参数文件编码影响。本机 gradle.properties 的 GBK 是启动器参数兼容设置，源码、XML、日志均用 UTF-8。若新机器禁用 8.3 短名或 aapt 读不了路径，优先使用纯 ASCII 的独立 checkout，不改系统编码。
- 输出：`android/app/build/outputs/apk/debug/app-debug.apk`、`.../apk/androidTest/debug/app-debug-androidTest.apk`、`.../apk/release/app-release.apk`。release 开 R8；脚本对 assembleRelease 强制 no-build-cache、rerun-tasks、no-daemon。无原签名配置的克隆只能自己调试，不要把 debug 或 unsigned 包冒充可覆盖升级包。
- 测试原始结果：`android/app/build/test-results/testDebugUnitTest/TEST-*.xml`、`android/app/build/outputs/androidTest-results/connected/debug/TEST-*.xml`、`android/app/build/reports/lint-results-debug.xml`；网页报告在 build/reports 下。以失败、错误、跳过数和退出码判定；确认 XML 时间戳，避免混用其他设备的旧结果。
- 仅定位单个 JVM 测试：`./build.ps1 -Tasks @(':app:testDebugUnitTest','--tests','com.yijian.translate.LanguageSpeechTest')`。定位单个仪器测试用 `-Pandroid.testInstrumentationRunnerArguments.class=com.yijian.translate.AppJourneyTest#languagePickerLocalizesImmediatelyAndSurvivesRestart` 加 `:app:connectedDebugAndroidTest`，之后必须重跑全量再打包。

## 2. 源码导航

主代码以 `android/app/src/main/java/com/yijian/translate/` 为根；`src/test/java/` 和 `src/androidTest/java/` 下包路径相同。

| 改动目的 | 首先读 | 必须保持的行为 |
|---|---|---|
| 路由、返回、抽屉、导出、提示 | MainActivity.kt | home/detail/settings 交叉淡入；详情进设置返回详情；选择器取消不清草稿 |
| 状态和动作 | AppViewModel.kt | 工作预设、输入草稿、图片、详情状态、活跃请求和保存队列统一管理。Compose 主线程更新状态 |
| 首页和堆叠 | Home.kt | 左卡在上，右卡在下；卡面内容不能滑完才替换；标题、历史、底栏跟随同一 pager 进度 |
| 图标、雾蓝主题、阴影、模糊 | Design.kt、Glass.kt、ProgressiveBlur.kt、res/drawable、res/mipmap* | 背景模糊不影响前景标题；保留渐变、圆角、轻阴影和输入法避让 |
| 向上菜单、设置、模型 | Menus.kt、Settings.kt | 目标语言、额外内容、上下文三入口，图库按钮右侧模型菜单；保留编辑常用语言 |
| 详情、播放 | Detail.kt、Speech.kt、SpeechOptions.kt | 可编辑原文和结果始终第一，之后才是进度、读音、纠错、词汇等，历史页不要展开学习内容 |
| 三语 UI | Localization.kt、Messages.kt、res/values*/strings.xml | 不改用户自定义名、模型 ID、返回正文和旧记录。区分系统语言、界面语言、翻译目标与朗读语言 |
| 数据协议 | Core.kt、PresetContexts.kt、ExtraContent.kt、Learning.kt、Readings.kt、Reasoning.kt | 数据类字段追加默认值，JSON 双向兼容；不要修改稳定 section id、语言 code 和 provider 参数名 |
| 请求与响应 | TranslationClient.kt、ParallelTranslation.kt、StreamingResponse.kt、StreamingJson.kt、ResponseParser.kt | 快译优先、增量补齐，取消和错误保留完整字段，不能出现重复记录或 JSON 原样铺屏 |
| 示例 | TranslationClient.kt 底部、DemoLearning.kt、DemoReadings.kt、LocalizedDemo.kt | 预置输入和目标成对匹配；样例文字不改，解析按请求时语言显示；不联网 |
| 持久化、图片 | Storage.kt、GalleryPicker.kt、AndroidManifest.xml、res/xml/network_security_config.xml | 图片先导入私有目录；密钥单独保存；不向历史或日志输出密钥 |

### 首页交互和性能

- `HorizontalPager` 有真实预设数 + 1 页。最后一页 ID 为 `new`，是新建入口，不是已保存会话。切换在滚动结束后提交；PageBlend 根据 currentPage + offsetFraction 同时显示相邻两页，切勿把拖拽过程写为每帧持久化。左卡 zIndex 较高，遮挡小于 5%，不应盖住编辑区；右侧卡压缩在后方。保留看得见与实际点得到的一致性。
- 卡片编辑页可删除，至少留一张；顶部只有菜单，不加回全局加号。预设变更自动保存。每个预设单独的历史、上下文、草稿及图片；预设和会话已经合并，不要按旧 sessions 再建一套历史。
- FrostedPage 单次记录内容图层，读取工具栏区，缩至最大 320px 宽后在后台做渐变模糊。拒绝不透明度异常的帧，底缘短距离融合，标题和按钮最后绘制。修改时测试手指按住未抬起、中途换页、返回、空态、大字号，不要只看静态截图。
- 详情输入使用 imePadding、BringIntoViewRequester；首页根据可用高度调卡片大小。导航栏、状态栏、键盘和大字体都可能改变 UI。首页标题和侧栏标题可同时存在于语义树，测试要断言可见节点，不要假设品牌文字唯一。

## 3. 从按下发送到写入历史

1. `AppViewModel.send` / `sendDetail` 检查空输入、30,000 字符上限、图片及视觉能力，按预设选上下文。详情重译排除当前记录，不用旧预设对象覆盖现在的预设。每次发送固定一份 `RequestSnapshot`（源文、图片路径、preset、model、history、createdAt、contextTrimmed、explanationLanguage）。后续编辑不改变这个请求。
2. `selectPresetContext` 按 preset.id 隔离，兼容旧 sessionId，排除演示和未来时间。count 默认 5 条、time 默认 30 分钟，both 取交集；范围 1–100 条、1–10080 分钟。按新到旧选完整记录后按时间正序发，约 16000 **字符**预算，每条另计 128，不是 token 数。旧图片只发识别文字或输入；不重发旧图片本身。
3. `endpointUrl` 要求 HTTPS，无账号、查询串和 fragment；允许测试用 localhost、127.0.0.1、10.0.2.2 的 HTTP。基础地址自动追加 /chat/completions，完整路径不重复追加。禁用重定向。连接 20 秒、读取 120 秒、整次 150 秒。密钥从 AppStore 单取，认证头用 Bearer；不在 snapshot 内。
4. master 开关关闭或 sections 为空 → **仅 A**；否则同一模型并发 A、B。A 非流式，仅译文（JSON 模式也只要 translation）。B 要求结构化译文及指定字段，默认 stream=true；兼容不支持 SSE 而返回普通 JSON 的服务。选择了图片时可能上传两次，两个分支都可能计费。测试连接只发一次 Hello，不能证明 B、图片、JSON、流式全都支持。
5. `ExtraSection` 的七个 ID 是 readings、vocabulary、usage、corrections、background、evaluation、suggestions。没选的不写进 schema，响应仍经 withExtras 过滤。关总开关保留勾选。旧 showInfo 等由 ExtraContent.legacy 处理。新增板块需同时改枚举、选择器和三语资源、提示词、数据类 JSON、增量投影、过滤、详情显示及测试。
6. 通用 reasoning_effort 默认不传；DeepSeek 模式下关闭发送 thinking.type=disabled，启用传 enabled 并映射等级。通用和 DeepSeek UI 可选等级不同，A/B 使用同一个快照。长度字段为 max_tokens 或 max_completion_tokens，256–16384。收到 400 不自动重发付费请求；建议回默认、关闭不支持的选项。修改协议时重新核对供应商文档，见 [开发记录](开发与验证.md)。
7. `StreamingResponse` 消费 SSE 的 data 事件，识别 BOM、CRLF、注释、[DONE] 和 finish_reason；Content-Type 不准时用 peek 看前缀，最多跳过 4096 字节空白，不吞正文。只合并 delta.content，不显示 reasoning_content。普通 JSON 走 parseResponse。HTTP 200 内嵌错误也要对已知密钥脱敏，排错时不要记录原请求或用户输入。
8. `StreamingJson` 缓存上限 1,048,576 字符，JsonPrefix 深度保护 64。只投影闭合字段；注音需等对象闭合，词汇按完整条目发布，未确认的纠错不提前显示。流式尾部截断不能当成完整成功。非流式兼容代码围栏、嵌套对象、转义和截断恢复。不要给流式半个字符串补结束引号。遇到坏样本先做脱敏最小复现，同时测 Android 与 JVM 的 JSONObject 差异。
9. OkHttp 回调 → 合并更新通道 → 调用协程 → `translateParallel` → ViewModel。以 generation 防止取消后旧回调复活。A 先到显示 pending，B 部分字段到 streaming，完整时 complete；B 译文优先，绝不把 B 译文的注音挂到 A 的不同译文上。B 完整先到可取消 A；失败保留已有结果。B 先给词汇但还没任何译文时暂不建历史。每次发送只更新一条 recordId；再次主动重译是新请求。
10. 详情/历史在设备端读取 record，状态包括 pending、streaming、complete、failed、cancelled、interrupted。进程死亡后，已落盘的 pending/streaming 转 interrupted，不自动恢复远程请求。模型改过后禁止旧地址搭配新 key 重试，应使用“重新翻译”。切换预设时不得清掉另一张卡的输入。

## 4. 本地数据与隐私

- App 私有目录 `files/state.json`，通过 AtomicFile + 锁保存。当前 schema version **3**，不是应用版本。AppData 包含 presets、models、favorites、records、sessions（旧兼容）、selectedSession、selectedPreset、fontScale、draft、draftImage、drafts、uiLanguage、speech。缺失字段用默认值；版本小于 3 时从旧记录恢复归档预设。解析失败留存 state-recovery-时间戳.json。改结构先做旧版 fixture、JSON 往返和真机覆盖升级验证。
- 输入防抖 350ms。saveQueue 在 IO 协程按顺序写，并合并等待中的连续全量快照，同时保留附件清理候选。删除之前检查最新草稿、所有预设、历史和在途图片引用。进程强杀仍可能丢最后未写入的输入，不能宣传实时云备份。历史没有数据库分页，长历史下全量 JSON 是后续性能关注点。
- 相册：支持系统 Photo Picker 优先，旧系统 ACTION_PICK 带 images URI 和 image/*，无对应图库才回退 GET_CONTENT。图片校正 EXIF、限制最长边 1800px，JPEG 质量 88，落入 files/attachments。新图片异步导入按最初 owner 保存，替换图片不应删除被历史或其他草稿引用的文件。
- 模型 key 用 Android Keystore 的 AES/GCM 加密，别名 `yijian_api_keys`，密文在 encrypted_model_keys SharedPreferences。普通历史、图片、模型地址和草稿**不是**同样加密。导出 JSON 只导出预设与记录，含上下文、模型配置和本机图片路径，不含密钥和图片文件；没有导入/整机恢复功能。不要公开本机导出、logcat、签名配置、用户参考图或真实服务密钥。
- 若本地密钥失效，在模型设置重新录入；不可尝试恢复旧密钥。release 签名与运行时 Keystore 完全不同。不要为了修构建报错生成同名签名覆盖原签名。

## 5. 多语言与朗读：如何接着改

### 语言分层

- 新装跟随系统：zh 系列→简体中文、ja→日语、其他→英语；旧 state 缺 uiLanguage 时保留原中文。用户可在设置第一行选 system / zh / en / ja。AppData 存首选项；resolveLanguage 决定显示语言。界面资源按 Configuration 创建专用 Resources，`LocalizedApp` 通过 LocalUi 提供；无须重启 Activity。系统键盘、图库、系统设置及启动器名称仍由 Android 控制。
- UI 资源路径 `android/app/src/main/res/{values,values-en,values-ja}/strings.xml`。默认 values 是简中。Composable 中用 `val ui = LocalUi.current`，再调用 `ui(R.string.xxx, value)`；回调和 lazy builder 要提前捕获 ui。用 `python tools/check-locales.py` 核对三份键名、格式参数编号和类型（本版每份 231 条）。不要用本地化显示串做身份判断或数据库键。App Bundle 禁止语言拆包，避免安装后缺少手选语言。
- `UiStrings` 负责目标语言名称、模型/预设名、上下文摘要、七板块和思考等级。目标语言列表 36 项，中文标签沿用原名，其他使用 Locale 名称。内置演示显示名按 id 判断。自动命名由 preset.automaticName 标记：0 是首张，正数按编号，null 原样显示；用户修改名称后置 null。升级来的旧名称没有标记，保留原字面值，不能批量覆盖用户名称。
- `Messages.kt` 匹配已知旧错误消息以及 HTTP/双分支前缀，不翻译任意服务商错误或模型正文。添加新错误时同时加三语映射和测试。若需改变界面语言之外的“说明语言”，改 snapshot 构建、Core.requestBody、ExtraContent.extraInstructions、LocalizedDemo 及对应测试。只在发新请求时决定说明语言，用户选择的目标语言单独保存。中文系统提示词是内部协议，不是漏翻 UI。
- 新增语言顺序：增加资源目录与键 → 更新 uiLanguages / resolveLanguage、配置页名称和映射 → 扩展解释语言和示例 → 错误映射 → 在旧状态、重启、长标签、搜索、多张卡上验收。若是 RTL，还需处理布局方向与卡片产品规则，不只是翻译字符串。

### 音色和语速

- `SpeechOptions.rate` 默认 0.88，限制 0.50–1.50，步长 0.02。voices 是 zh/en/ja → Android Voice.name 的映射，不存音频。滑动结束保存语速；选音色自动保存。详情用原文和译文旁的扬声器，不依赖额外内容；注音区也能朗读。
- 进入详情或朗读弹窗时创建系统 TextToSpeech，等待成功回调后枚举引擎报告已安装且无需网络的音色；不要把“系统引擎已装”当作“三个语音包都装好”。优先用户选项，再匹配语言地区、同语言其他音色，最后尝试系统 setLanguage；引擎可能联网。试听使用固定样句，不调用翻译模型。纯汉字日语缺语言提示可能判成中文，其他文字系统回退有限。
- `speechChunks` 按引擎上限拆长句，优先标点，保护 UTF-16 代理对。第一段 QUEUE_FLUSH，其余 QUEUE_ADD。按本次 UUID 的末段判断完成，旧回调不应打断新播放；退出时 stop/shutdown。没有音色时提供系统设置入口；设置 intent 在部分 ROM 不可用，此时手动搜索“文字转语音”。从系统安装新音色后退出并重进弹窗刷新。
- 真机试听清单：安装中文、日文、英文离线包，分别选音色、调至 0.7× 与 1.3×、试听、重新打开确认保存；交替播放原文/译文、快速停止、退出；开关额外内容各试一次；断网观察离线音色。模拟器无音频启动，自动化不证明听感或每个声音都能发声。

## 6. 模拟器与回归

**只允许项目专用、可丢弃的模拟器。** 测试会写入固定状态，smoke 脚本会卸载同包应用，capture 脚本会执行 pm clear。不要在手机、用户日用模拟器或未知设备运行。先检查 `adb devices -l`、AVD 名与启动路径。最好只有一台与 connectedDebugAndroidTest 相连的设备。多台时先断开无关设备，不能随意清数据。下面是 Windows 会话示例：

```powershell
$adb = (Resolve-Path .local/sdk/platform-tools/adb.exe).Path
$env:ANDROID_SERIAL = 'emulator-5554'
& $adb devices -l
Start-Process pwsh -WindowStyle Hidden -ArgumentList @('-NoProfile','-File','tools/start-emulator.ps1','-Avd','yijian_api30','-Port','5554') -RedirectStandardOutput '.local/em30.log' -RedirectStandardError '.local/em30.err'
& $adb -s emulator-5554 wait-for-device
& $adb -s emulator-5554 shell getprop sys.boot_completed
& $adb -s emulator-5554 emu avd name
# 确认 boot_completed=1、名称正确，且没有误连设备：
./build.ps1 -Tasks @('connectedDebugAndroidTest') *> .local/v13-ui-checks.log
if ($LASTEXITCODE) { Get-Content .local/v13-ui-checks.log -Tail 60; throw 'UI checks failed' }
```

- 已有开发环境用 `yijian_api30`（Android 11 / 5554）、`yijian_api35`（Android 15 / 5580）。启动脚本查找 `.local/android-user/avd`，优先用 `.local/emulator35/emulator/emulator.exe`，其次 SDK/emulator。启动参数会禁音、无窗口、不读写快照、使用 host GPU。端口占用就换空闲偶数端口并同步所有 serial。检查宿主机虚拟化、剩余内存及驱动。
- 新克隆没有现成 AVD。setup-sdk -WithEmulator 只下载模拟器和 API 30 镜像，不创建 AVD。按需配置环境并执行：

```powershell
$env:ANDROID_HOME = (Resolve-Path .local/sdk).Path
$env:ANDROID_USER_HOME = Join-Path $PWD '.local/android-user'
$env:ANDROID_AVD_HOME = Join-Path $env:ANDROID_USER_HOME 'avd'
New-Item -ItemType Directory -Force $env:ANDROID_AVD_HOME | Out-Null
$bin = Join-Path $env:ANDROID_HOME 'cmdline-tools/latest/bin'
& "$bin/sdkmanager.bat" "--sdk_root=$env:ANDROID_HOME" 'system-images;android-35;google_apis;x86_64'
& "$bin/avdmanager.bat" list avd
# 仅创建不存在的测试设备，不加 --force
'no' | & "$bin/avdmanager.bat" create avd -n yijian_api30 -k 'system-images;android-30;google_apis;x86_64' -d pixel_5
'no' | & "$bin/avdmanager.bat" create avd -n yijian_api35 -k 'system-images;android-35;google_apis;x86_64' -d pixel_5
```

- 调试签名与正式签名不同；遇 INSTALL_FAILED_UPDATE_INCOMPATIBLE 时，**只在已核对的可丢弃 AVD 上**卸载旧测试包，其他设备必须保留。旧 release 升级测试要用同签名的原包，安装时不清应用状态。模拟器还需可用输入法，必要时在该测试 AVD 开启硬件键盘下显示软键盘。调试间歇可看 `adb -s emulator-5554 logcat -d -s TestRunner:I`，不要随意公开完整日志。
- JVM 重点：CoreTest（上下文、持久化、请求、响应）、LearningTest、RecoveryAndPresetTest、ExtraContentTest、ReasoningTest、ParallelTranslationTest、StreamingTest、ProgressiveBlurTest、LanguageSpeechTest。仪器测试：AppJourneyTest 通过 Compose 操作和本地 HTTP 复现真实流程；GradientBackdropTest 验证像素。测试辅助 launch 对普通夹具固定中文，避免设备默认语言干扰；新装跟随系统应另跑正式包截图验证。
- UI 断言尽量用 testTag。入口示例：presetStack、presetCard-0、draftInput、homeSubtitle、extrasSelector、extrasEnabled、extra-readings、detailScroll、detailInput、translationResult、analysisProgress、readingsSection、language-en、language-ja、speechRate、preview-ja。翻译后的字符串不要当数据键。
- 调试回归建议：①首次启动和旧版升级 ②手动切换语言、杀进程、保留草稿 ③切换带图片的预设，确认不卡顿、不串历史 ④软键盘与大字号 ⑤仅翻译 1 请求、指定额外内容 2 请求 ⑥SSE 分片、A/B 乱序、断流、取消、重启、删除 ⑦普通 JSON 回退、错误脱敏 ⑧日文读音、无错误不显示纠错 ⑨试听、无引擎提示、旧记录播放 ⑩导出与删除。没有真实模型授权时用本机 stub；单独列清未验证项。

## 7. 签名、打包和证据

1. 先核对 `android/app/build.gradle.kts` 中版本、`project.json`、.gitignore 当前交付白名单、README 两种语言、docs 版本说明。包名与签名必须延续。原机签名配置在 .local/signing/signing.properties，密钥库也在该私有目录。不要打印内容、发给模型、提交或公开。证书 SHA-256（公开指纹）：
   `2071eef5007ad70a305d75e2b11ac60b56ea277667c81833cc57a72f7f9487c1`。
2. **版本化脚本写死版本与测试期望**。以下命令以本版为例；下版复制为新后缀并更新版本、基线、测试数量、资源、截图预期和目录，不能改旧报告冒充新版本。先获取 [1.2.0](https://github.com/dhc316/relax-translator/releases/tag/v1.2.0) 旧签名 APK 放到 `artifacts/v1.2.0/relax-translator-v1.2.0.apk`，核对 SHA-256 `4dc986da0660fa22efddc923782b248f5754cbd9d580a17ea073b98813061458`。仅复现旧版时才用这条基线。
3. 构建与核验，逐条检查退出码，任一步失败就停止发布：

```powershell
./build.ps1 -Tasks @('assembleRelease') *> .local/v13-release-build.log
if ($LASTEXITCODE) { throw 'release failed' }
python tools/seal-v13.py
# 先确认两台项目专用 AVD 均已启动、身份核对无误；操作会卸载测试应用！
python tools/smoke-v13.py --serial emulator-5554 --label android11 --upgrade
python tools/smoke-v13.py --serial emulator-5580 --label android15 --upgrade
# 以下会清除指定测试 AVD 的应用数据，并覆盖仓库中的产品截图
python tools/capture-v13.py emulator-5554
```

4. seal 脚本用 Windows 短路径、aapt 和 apksigner 验包名、版本、三语标签、v2 签名与指纹，再复制 APK。smoke 先装基线，建示例历史，再 install -r 新包，核对历史、注音、开关、思考设置、英文朗读设置、日语重启等。脚本复用 tools/smoke-v03.py 开头的 adb 辅助，不要随意移除旧版文件。UI 文本、分辨率、启动器动画和系统差异会影响自动化；失败先看 .local 下日志和 artifacts 版本目录的截图，不用伪造报告绕过断言。
5. capture 在干净的测试状态截取 PNG，输出 docs/assets/screenshots 和本地 product-screenshots.json。人工打开图片检查有没有键盘、对话框残影、截字、个人数据或凭据。测试截图不等于发布截图，产品截图来自签名 APK。
6. package-v13.py 读取 **git ls-files 的清单和当前工作树的文件内容**。先审视 git status，显式 git add 新的源代码、测试、资源、文档、脚本、产品截图，再运行打包，否则新文件可能缺失。不要让仓库里出现 SDK、构建目录、个人参考图、签名、设备日志、密钥或临时脚本。旧包只从当前索引移出，保留本地、历史 tag 和 Release。下列示例假设白名单已改、旧包已另存：

```powershell
git status --short
git diff --check
# 仅暂存审核过的源码、说明、测试、截图等后：
python tools/package-v13.py
Get-FileHash artifacts/v1.3.0/*.apk -Algorithm SHA256
Get-FileHash artifacts/v1.3.0/*source.zip -Algorithm SHA256
git add -- artifacts/v1.3.0
git diff --cached --stat
git diff --cached --check
```

7. 检查报告版本与 APK 哈希、测试数量、Lint、两台设备升级记录、截图哈希。源码包不含 artifacts、签名材料和 git 历史。仓库只跟踪当前 APK、verification.json 和两个 smoke 摘要；Release 附件为 APK、源码 ZIP、SHA256SUMS。不要把 Python 的 assert 校验用 -O 跳过。没有原签名时交付调试包和未完成说明，不能标成正式升级成功。

## 8. GitHub 发布与回滚

- 只有用户要求时才发布。授权目标 **dhc316/relax-translator**，公开仓库，仓库 ID 1466970407。当前环境用本地 Git / Git Credential Manager 的 dhc316 身份。曾有另一连接器对应非用户账号，**不要**沿用未核实的云端连接。确认 origin URL、本人授权身份与仓库 owner 三者一致。Git author 并不等于已认证身份。切勿输出 git credential fill 的密码、把 token 放进 URL 或把私有发布助手提交进仓库。
- 本机 `.local/publish-v13.py` 为本次发布使用的**非仓库**脚本。仅在检查脚本内容、GitHub 认证目标、版本号和预期仓库后运行 identity / release / verify。不是每台机器都有它。新机器可用已获授权的 GitHub CLI 执行 `gh api user --jq .login` 和 `gh repo view dhc316/relax-translator --json nameWithOwner,visibility`；无授权就停在本地交付。
- 示例流程（只适用于首次发布，先替换版本，不可重打已存在的标签）：

```powershell
git fetch origin --tags
git status -sb
git log --left-right --oneline HEAD...origin/main
git ls-remote origin refs/heads/main refs/tags/v1.3.0
# 远端无新提交，版本未被使用，暂存内容审核通过后：
git commit -m "Describe the actual change"
git tag -a v1.3.0 -m "Relax Translator 1.3.0"
git push --atomic origin main refs/tags/v1.3.0
# 有 GitHub CLI 且身份已核实时，可替代本地发布脚本，二选一：
# gh release create v1.3.0 --verify-tag --repo dhc316/relax-translator --title "轻松翻译 1.3 · Relax Translator" --notes-file docs/1.3更新说明.md artifacts/v1.3.0/relax-translator-v1.3.0.apk artifacts/v1.3.0/relax-translator-v1.3.0-source.zip artifacts/v1.3.0/SHA256SUMS
```

- 发布后核验远端 main 与本地 HEAD 和 tree、附注 tag 指向、Release 的 draft/prerelease/latest、三项附件的大小和回下载 SHA-256、README 中英文链接和图片、交接文档链接。若提交已推但附件失败，不要重推或删 tag；先看草稿、资产名称和版本，补传缺项再核验。任何无法验证的事项如实说明。
- 代码回退：先保存本地工作。查看旧版可用 `git worktree add --detach .local/inspect-v12 v1.2.0`，不碰当前分支。已公开版本有回归时，优先新分支修复或 `git revert <commit>` 再发更高 versionCode 的补丁；禁止改写历史。应用通常不能直接覆盖降级，不要建议用户卸载来回滚私有数据。导出的历史不能替代完整可还原备份。
- 收尾：确认 `adb -s <serial> emu avd name` 和启动进程路径均为项目所有，再用明确 serial 的 `emu kill` 停止本轮启动的无窗口 AVD；可用 `./build.ps1 -Tasks @('--stop')` 停本项目 Gradle。不要 kill 全局 adb、其他 Java、模拟器或用户进程。

### v1.3.1 实际调试记录

- 针对 Android 平台 `org.json.JSONObject.optString()` 会将 `JSONObject.NULL` 转为 `"null"` 导致 OpenAI 流式 `"refusal": null` 误报拒答的问题，新增 `JSONObject.str()` 空值安全封装，并在 JVM 单测与 Android 11 模拟器仪器测试中双端验证。
- 同步修复多段 `<think>` 块泄露、`finish_reason` 异常结束分类、非流式未闭合主译文保护、单条损坏历史容错、附件清理保护与单次流导入、TTS `onError(id, code)` / `onStop` 回调、`FrostedPage` 延迟读滚动状态、正式包纯 HTTPS 与 Android 12+ `dataExtractionRules`、以及 `build.ps1`/`start-emulator.ps1` 在 Windows PowerShell 5.1 下的脚本编码兼容。
- 97 项 JVM 单测与 32 项 Android 11 仪器测试全部通过，无跳过；Lint 0 错误（警告由 20 降至 9）；Android 11 / 15 正式签名包从 v1.3.0 覆盖升级验收通过。

### v1.3.0 实际调试记录

- 改动前已保存原版 APK 哈希与基线，旧提交 `0963f7a` 的默认构建成功（任务命中本地缓存）。当前版本执行 `python tools/check-locales.py`，三语言各 231 个键，格式参数一致。95 项 JVM 和 31 项 Android 11 仪器测试全部通过，无跳过；Lint 无错误，不等于没有警告。
- 首轮联调时源文件仍在写入导致编译找不到新函数，待文件完整后重跑。首轮 Android 检查发现隐藏抽屉也有“らくらく翻訳”标题，单节点断言失败；修为在同名节点里检查实际显示的标题后，重跑整个测试集。Lint 还找出 Compose 同名资源 selected、语言包拆分和旧版 ACTION_PICK 地址被清空问题，均已处理。
- 正式 APK 在 Android 11 项目模拟器中列出 3 个英语系统音色；选中 en-US-language 后强制停止并重启，选择仍保留，点试听后界面显示停止按钮。此环境没有可选的中、日离线音色。未进行录音或主观听感测试。网络路径用本地测试服务，未用真实供应商的付费 API。
- Windows 上 `adb emu avd name` 若无输出，分别读取 `adb -s <serial> shell getprop ro.kernel.qemu.avd_name` 和 `ro.boot.qemu.avd_name`（本机 API 30 / 35 分别命中前者、后者），并结合 QEMU 的完整路径、-avd、-port 三者核对。任何不匹配都停止。已确认归属的专用 AVD 若 emu kill 无响应，可在再次核对身份后用指定 serial 的 shell reboot -p 关机。不要在真实手机上执行。

## 9. 常见故障定位与后续工作

| 表现 | 最短定位路径 |
|---|---|
| 界面无变化或部分仍中文 | 检查 AppData.uiLanguage、resolveLanguage、配置上下文与三份资源；确认看到的不是用户预设、旧记录、服务器原始错误或系统对话框。不要误用 Configuration.locale 遮蔽 UiStrings.locale |
| 真机没有某语言音色 | 检查引擎初始化、语音包、Voice.features 和是否要求网络；安装后重进页面。未装包不是 LLM 错误 |
| 启动快译很慢 | 看 A/B 先后和 firstResultMs；接口开始生成前流式没有内容。降低思考等级或关闭不需要的额外内容；不要默认重发 |
| 有正文却卡在等待 | 用脱敏 SSE 样本检查 Content-Type、BOM、空行、data、finish_reason、字段闭合和 UI 过滤。代理缓冲、供应商忽略 stream 都可能造成整包返回 |
| 读音与译文不匹配 | 对照 B 的 translation 和 target_reading，核查 best() 在 B 尚无译文时是否隐藏该读音；检查 A 迟到覆盖 |
| 只有 Android 解析异常 | JVM 与 Android 的 org.json 行为有差异，添加相同 fixture 到两套测试，检查 JSONObject.NULL、反斜杠和截断 |
| 设置保存或图片丢失 | 看 workingPreset.id、selectedPreset、drafts、owner、saveQueue 和附件引用保护；先备份脱敏复现，不要清真实用户数据 |
| UI 测试找到两个标题 | 抽屉和首页可能都在语义树中；限定可见性或 testTag，不移除产品组件迁就测试 |
| Gradle 挂住 / 资源不足 | 读最近任务和 daemon 日志，避免并发重复 Gradle；一次运行一台 AVD，检查内存、SDK、临时目录和中文路径 |
| 签名安装失败 | 对比 package、versionCode、证书、测试设备上原包来源。不要通过删除用户应用或换签名解决 |

优先可做：在有语音包的不同品牌真机试听、对长历史做启动与写盘基准、给服务端异常逐步改用稳定错误 ID、补更多系统语言与极窄屏实测。**这些是后续建议，不代表已测。** 修改完成后更新本手册、使用说明、测试证据和交付目录，汇报版本、实测边界、可点击下载地址与任何缺项。
