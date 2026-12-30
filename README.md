<div align="center">

**简体中文** · [English](README.en.md)

![轻松翻译 · Relax Translator](docs/assets/readme-hero.png)

**轻松翻译：由AI大语言模型（LLM）驱动的翻译安卓APP**

自选大模型，按语境翻译；工作、旅行、学习，各有自己的预设和上下文。

**简体中文 · English · 日本語**　｜　[Read the English guide](README.en.md)

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-526BC0?style=flat-square)
![Kotlin · Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7E70C8?style=flat-square)
![LLM 翻译](https://img.shields.io/badge/LLM-Translation-5B8C83?style=flat-square)
[![License: CC BY-NC-SA 4.0](https://img.shields.io/badge/License-CC%20BY--NC--SA%204.0-lightgrey?style=flat-square)](LICENSE)

[**下载 APK**](https://github.com/dhc316/relax-translator/releases/latest) · [界面预览](#界面预览) · [使用说明](docs/使用说明.md) · [构建与验证](docs/开发与验证.md)

</div>

> 可以先用内置演示体验界面。翻译任意内容时，需要添加自己的模型接口与 API 密钥。

## 翻完，也弄明白

“适合”可以是 *suitable*，也可以是 *a good fit* 或 *appropriate*。轻松翻译会结合句子与上下文给出译文，再把不同说法、适用场景和用法展开讲清楚。

| 你想做的事 | 轻松翻译提供什么 |
| --- | --- |
| 迅速得到翻译结果 | 译文优先显示；额外内容按完整字段和词汇项流式补齐 |
| 翻译截图或照片 | 从图库选图，可补充文字说明，再交给支持图片的模型处理 |
| 听原文和译文 | 不请求额外内容也能朗读；可调语速，分别选择中、英、日系统音色。开启注音后，日语可同时显示假名、罗马字 |
| 学会怎么用 | 查看词义辨析、常见搭配、例句、语气评价和替代表达 |
| 接着前面的内容翻 | 为当前预设开启上下文，按最近条数、时间或两者共同限制 |
| 只看自己需要的内容 | 一键仅请求译文，或勾选注音、词汇、语法、纠错、评价、建议等 7 个部分 |
| 在几个场景间切换 | 左右滑动卡片切换预设；模型、语言和偏好自动保存，历史与草稿各自独立 |
| 调整模型思考等级 | 按模型选择接口默认、关闭或不同等级，支持通用与 DeepSeek 参数配置 |
| 切换界面语言 | 跟随系统，或手动选择简体中文、English、日本語。新解析跟随界面语言，翻译目标另选 |
| 使用自己喜欢的模型 | 自定义兼容 Chat Completions 的接口、模型与密钥，按能力启用图片输入 |

译文和可编辑原文排在详情页最上方；开启注音时，注音紧接其后。开启纠错且模型判断原文确实有错时，才出现纠错解析。

## 界面预览

以下均为当前版本在 Android 上的实际运行截图。

<table>
  <tr><th>随手开始翻译</th><th>原文与译文，一眼看到</th><th>把词义和用法讲清楚</th></tr>
  <tr>
    <td><img src="docs/assets/screenshots/home.png" width="260" alt="轻松翻译首页，文字输入、图库、模型和预设卡片" /></td>
    <td><img src="docs/assets/screenshots/translation.png" width="260" alt="原文与翻译结果位于详情页顶部" /></td>
    <td><img src="docs/assets/screenshots/vocabulary.png" width="260" alt="多个英语词汇的意思、适用场景与例句" /></td>
  </tr>
  <tr><th>日语假名与罗马字</th><th>上下文，自己决定</th><th>模型，按需配置</th></tr>
  <tr>
    <td><img src="docs/assets/screenshots/japanese.png" width="260" alt="中文拼音、日语假名、罗马字及朗读入口" /></td>
    <td><img src="docs/assets/screenshots/context.png" width="260" alt="按条数或时间设置当前预设的上下文" /></td>
    <td><img src="docs/assets/screenshots/models.png" width="260" alt="配置模型服务地址、模型 ID 和图片能力" /></td>
  </tr>
</table>

<p align="center"><img src="docs/assets/screenshots/extras.png" width="300" alt="额外内容菜单，可按预设独立选择要请求的模块" /></p>

<p align="center"><img src="docs/assets/screenshots/reasoning.png" width="300" alt="模型设置中的流式开关与思考等级选项" /></p>

<p align="center"><img src="docs/assets/screenshots/home-en.png" width="250" alt="英文首页" /> <img src="docs/assets/screenshots/settings-ja.png" width="250" alt="日文设置" /> <img src="docs/assets/screenshots/voices.png" width="250" alt="音色与语速" /></p>

浅色背景、柔和卡片与渐变模糊，让内容保持清晰。输入区域会避让键盘，历史卡片只显示原文和译文，点开再看完整解析。

## 开始使用

1. 从 [Releases](https://github.com/dhc316/relax-translator/releases/latest) 下载 APK，安装到 Android 8.0 或更新版本的设备。
2. 打开首页示例，先体验翻译详情、词汇辨析和日语注音。
3. 进入 **菜单 → 设置 → 添加翻译模型**，填写接口地址、模型 ID 与密钥，选择目标语言后即可真实翻译。

在 **菜单 → 设置 → 界面语言 / App language / 表示言語** 中切换语言。**朗读设置** 里可以调语速、试听和选择音色。图片输入需要模型支持视觉能力；音色列表取决于系统安装的语音包。未找到离线音色时会尝试系统语言默认声音，是否联网由语音服务决定。完整设置方法见 [使用说明](docs/使用说明.md)。

## 数据和请求

预设、草稿和翻译历史保存在手机上，API 密钥使用 Android Keystore 加密。发起真实翻译时，本次文字或图片以及你开启的上下文会发送到所选模型接口；关闭上下文后只发送本次输入。

关闭额外内容（或全部取消勾选）时，只发送一次译文请求。开启时并行发送两个请求：A 只取译文，B 获取译文与所选内容。B 默认使用流式传输，完整字段或词汇项收齐即显示。最终只保存一条历史；断线或取消时保留已收到的译文和额外内容。接口用量按实际请求计算。

内置示例是本地演示，不调用远程模型；任意内容的真实翻译与解析由你配置的模型完成。

## 本地构建

使用 Android Studio 打开 `android/`，配置 JDK 17 或更高版本、Android SDK 35，即可运行调试构建。

Windows PowerShell 7 用户也可以在安装 Python 与 JDK 后运行：

```powershell
./tools/setup-sdk.ps1
./build.ps1
```

构建工具下载到项目内的 `.local/`。正式签名密钥、模型配置、原始个人参考图和本地缓存不进入仓库。应用沿用原包标识与签名以支持旧版覆盖升级。

| 目录 | 内容 |
| --- | --- |
| `android/` | Kotlin 与 Jetpack Compose 应用、核心及 Android 测试 |
| `docs/` | 使用说明、开发记录、品牌资源和实际截图 |
| `tools/` | 环境准备、品牌资源生成、构建检查与安装验证脚本 |
| `artifacts/` | 当前版本安装包及验证摘要 |

## 版本与验证

当前版本 **1.3.1**：修复 OpenAI 流式空值拒答误判、多段思考块过滤、异常结束保护、单条坏记录容错、图片与状态竞态、TTS 回调复位、滚动性能及正式包 HTTPS / 隐私备份加固。

[验证摘要](artifacts/v1.3.1/verification.json) · [1.3.1 更新说明](docs/1.3.1更新说明.md) · [开发交接文档](docs/HANDOFF.md)

## 开源协议

本项目采用 **[CC BY-NC-SA 4.0（署名-非商业性使用-相同方式共享 4.0 国际）](LICENSE)** 协议开源：

- **自由使用**：允许在非商业前提下自由下载、学习、修改和分发。
- **不得商用**：禁止用于任何商业盈利目的（包括但不限于商业售卖、闭源打包分发或商业推广集成）；如需商业授权，请先联系作者。
- **注明来源**：使用或分发时必须保留原作者署名及本仓库链接（`https://github.com/dhc316/relax-translator`）。
- **必须开源**：基于本项目的任何修改或衍生版本在公开分发时，必须以相同的 CC BY-NC-SA 4.0 协议继续开源。
