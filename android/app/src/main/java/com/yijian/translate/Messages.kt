package com.yijian.translate

// Stored v1.x errors are Chinese strings. Match only known app messages, never translate free text.
private val messages = mapOf(
    "上次接收已中断，已收到的译文和额外内容已保留。" to ("Interrupted last time. Received content was saved." to "前回の受信は中断されました。受信済みの内容は保存されています。"),
    "已停止补充解析，已收到的译文和额外内容已保留。" to ("Stopped receiving extras. Received content was saved." to "追加情報の受信を停止しました。受信済みの内容は保存されています。"),
    "已停止补充解析，已收到的内容已保留" to ("Stopped. Received content saved." to "受信停止。受信済みの内容を保存しました。"),
    "已取消，输入内容已保留" to ("Canceled. Input kept." to "キャンセルしました。入力は保持されています。"),
    "模型配置已变更，请点击重新翻译。" to ("Model changed. Tap Translate again." to "モデル設定が変更されました。再翻訳してください。"),
    "本地数据读取失败，原文件已保留恢复副本。" to ("Could not read local data. A recovery copy was kept." to "データを読み込めませんでした。復旧用のコピーを保存しました。"),
    "本地保存失败，请检查手机剩余空间。" to ("Save failed. Check free storage." to "保存に失敗しました。空き容量をご確認ください。"),
    "至少保留一个预设" to ("Keep at least one preset." to "プリセットを1つ以上残してください。"),
    "当前模型未启用图片支持" to ("Image input is disabled for this model." to "画像入力が無効です。"),
    "当前模型未启用图片支持，请选择视觉模型" to ("Choose a model with image input enabled." to "画像入力に対応したモデルを選択してください。"),
    "图片读取失败" to ("Could not read the photo." to "画像を読み込めませんでした。"),
    "无法读取这张图片，请选择常见的 JPG、PNG 或 WebP 图片" to ("Choose a readable JPG, PNG or WebP image." to "JPG、PNG、WebP 画像を選んでください。"),
    "请填写显示名称" to ("Enter a display name." to "表示名を入力してください。"),
    "请填写模型 ID" to ("Enter the model ID." to "モデル ID を入力してください。"),
    "模型已保存，可在输入卡片中选择" to ("Model saved. Select it on the input card." to "モデルを保存しました。入力カードで選択できます。"),
    "保存失败" to ("Save failed." to "保存に失敗しました。"),
    "密钥保存失败" to ("Could not save the key." to "キーを保存できません。"),
    "已保存的密钥无法解密，请在模型设置中重新填写" to ("Re-enter your API key in model settings." to "モデル設定で API キーを再入力してください。"),
    "连接成功，模型已返回翻译结果" to ("Connected. Translation received." to "接続成功。訳文を受信しました。"),
    "连接测试失败" to ("Connection test failed." to "接続テストに失敗しました。"),
    "先保存这张卡片的预设" to ("Set up this preset first." to "先にプリセットを設定してください。"),
    "输入文字或添加图片后再翻译" to ("Add text or a photo first." to "文字か画像を追加してください。"),
    "单次文字请控制在 30000 字符以内" to ("Use at most 30,000 characters." to "3万文字以内で入力してください。"),
    "翻译失败，请重试" to ("Translation failed. Try again." to "翻訳に失敗しました。再試行してください。"),
    "接口地址需要使用 HTTPS" to ("Use HTTPS for the endpoint." to "HTTPS の接続先を指定してください。"),
    "请填写有效的接口基础地址，不附带参数" to ("Enter a valid base URL without parameters." to "パラメーターを含まない有効な URL を入力してください。"),
    "请求超时，请稍后重试" to ("Request timed out. Try again later." to "時間切れです。後でもう一度お試しください。"),
    "网络连接失败，请检查网络与接口地址" to ("Check your network and endpoint." to "ネットワークと接続先をご確認ください。"),
    "请检查 API 密钥和接口权限" to ("Check the API key and permissions." to "API キーと権限をご確認ください。"),
    "请求过于频繁或额度不足" to ("Rate limit or quota reached." to "利用制限または上限に達しました。"),
    "请检查接口是否支持流式和所选思考等级；可在模型设置中改回接口默认或关闭流式" to ("Try default reasoning or disable streaming in model settings." to "思考レベルを既定に戻すか、逐次表示をオフにしてください。"),
    "请检查模型配置和输出长度" to ("Check model settings and output limit." to "モデル設定と出力上限をご確認ください。"),
    "接口发生重定向，请填写最终 HTTPS 地址" to ("Use the final HTTPS URL, without redirects." to "リダイレクト先の HTTPS URL を入力してください。"),
    "请检查服务状态和模型配置" to ("Check service status and model settings." to "サービスの状態とモデル設定をご確認ください。"),
    "模型没有返回正文" to ("Empty model response." to "応答が空です。"),
    "接收超时，已收到的内容仍会保留。" to ("Read timed out. Received content kept." to "受信がタイムアウトしました。受信済みの内容は保持されます。"),
    "连接已中断，已收到的内容仍会保留。" to ("Disconnected. Received content kept." to "接続が中断されました。受信済みの内容は保持されます。"),
    "模型未完整提供双向注音，可重新翻译补充。" to ("Pronunciation incomplete. Try translating again." to "読み方が不完全です。再翻訳をお試しください。"),
    "模型返回了纯文本译文，未提供结构化解析。" to ("Plain translation only. No structured extras." to "訳文のみで、追加情報はありません。"),
    "流式响应格式异常，已收到的完整内容仍会保留。" to ("Invalid stream. Completed sections kept." to "受信形式が不正です。受信済みの項目は保持されます。"),
    "模型返回错误" to ("Model error" to "モデルエラー"),
    "模型未提供本次翻译，请调整输入后重试。" to ("No translation returned. Try different input." to "訳文がありません。入力を変えてお試しください。"),
    "流式数据帧过长，已停止接收" to ("Stream frame too large. Stopped." to "フレームが大きすぎるため受信を停止しました。"),
    "模型回复过长，已停止接收" to ("Response too large. Stopped." to "応答が長すぎるため受信を停止しました。"),
    "模型没有返回译文正文；可降低思考等级或提高最大输出长度后重试。" to ("No translation. Lower reasoning effort or increase the output limit." to "訳文がありません。思考レベルを下げるか出力上限を増やしてください。"),
    "模型达到输出长度限制，已收到的完整内容已保留，可提高最大输出长度后重试。" to ("Output limit reached. Complete sections kept. Try a higher limit." to "出力上限に達しました。受信済みの項目を保持しました。上限を増やしてください。"),
    "流式连接结束时 JSON 尚未收齐，已收到的完整内容已保留。" to ("Incomplete JSON. Completed sections kept." to "JSON が途中で終了しました。受信済みの項目を保持しました。"),
    "模型达到输出长度限制，已保留收到的内容。" to ("Output limit reached. Received content kept." to "出力上限に達しました。受信済みの内容を保持しました。"),
    "接口没有返回有效 JSON，请检查地址是否为兼容的聊天接口" to ("Invalid JSON. Check the chat endpoint." to "JSON が無効です。チャット API の接続先をご確認ください。"),
    "响应缺少 choices，请检查接口协议" to ("Missing choices. Check the API protocol." to "choices がありません。API 仕様をご確認ください。"),
    "响应缺少 message" to ("Missing message." to "message がありません。"),
    "模型没有返回正文；可提高输出长度后重试" to ("Empty response. Try a higher output limit." to "応答が空です。出力上限を増やしてください。"),
    "模型达到输出长度限制，已保留可恢复的译文，解析可能不完整。" to ("Output limit reached. Notes may be incomplete." to "出力上限に達したため解説が不完全な場合があります。"),
    "回复格式不完整，已恢复译文；其他解析未能读取。" to ("Recovered the translation but not the notes." to "訳文のみ復元しました。解説は読み込めません。"),
    "模型回复结构不完整，未能读取译文。请提高最大输出长度后重试。" to ("Incomplete reply. Increase the output limit." to "応答が不完全です。出力上限を増やしてください。"),
    "模型回复缺少翻译结果，请重试或调整模型" to ("Translation missing. Try another model." to "訳文がありません。モデルを変更してください。"),
    "回复结构不完整，已恢复译文；部分解析可能缺失。" to ("Recovered translation. Some notes may be missing." to "訳文を復元しました。一部の解説がない場合があります。"),
    "词汇解析格式不完整，已保留译文。" to ("Invalid vocabulary format. Translation kept." to "語句の形式が無効です。訳文は保持しました。"),
    "未获取到译文" to ("No translation" to "訳文なし"),
    "未获取到结果" to ("No result" to "結果なし"),
    "翻译未完成：" to ("Translation failed: " to "翻訳失敗："),
    "额外内容：" to ("Extras: " to "追加情報："),
    "流式请求失败：" to ("Stream failed: " to "ストリームエラー："),
    "这条旧记录的回复结构不完整，请重新翻译。" to ("Incomplete old entry. Translate again." to "過去の履歴が不完全です。再翻訳してください。"),
    "模型输出被安全策略拦截，请调整输入后重试。" to ("Output blocked by safety filter. Try different input." to "安全フィルターにより出力が制限されました。入力を変えてお試しください。"),
    "模型输出被安全策略拦截，已收到的完整内容已保留。" to ("Output filtered. Received content kept." to "出力が制限されました。受信済みの内容は保持されます。"),
    "模型生成中途中断，请重试。" to ("Generation interrupted. Try again." to "生成が途中で中断されました。再試行してください。"),
    "模型生成中途中断，已收到的完整内容已保留。" to ("Generation interrupted. Received content kept." to "生成が中断されました。受信済みの内容は保持されます。"),
    "模型返回了工具调用而非译文，请更换或调整模型。" to ("Model returned a tool call instead of a translation." to "訳文ではなくツール呼び出しが返されました。モデル設定をご確認ください。")
)

fun localMessage(value: String, language: String): String {
    if (language == "zh") return value
    fun lookup(text: String) = messages[text]?.let { if (language == "ja") it.second else it.first } ?: text
    return value.lines().joinToString("\n") { line ->
        val label = listOf("翻译未完成：", "额外内容：", "流式请求失败：").firstOrNull(line::startsWith).orEmpty()
        val body = line.removePrefix(label)
        val http = if (body.startsWith("HTTP ") && " · " in body) body.substringBefore(" · ") + " · " else ""
        lookup(label) + http + lookup(body.removePrefix(http))
    }
}
