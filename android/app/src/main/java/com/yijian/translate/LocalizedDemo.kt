package com.yijian.translate

/** Local examples use the same explanation-language snapshot as a real request. */
internal fun Translation.localizedDemo(request: RequestSnapshot): Translation {
    if (request.explanationLanguage == "zh") return this
    fun t(en: String, ja: String) = if (request.explanationLanguage == "ja") ja else en
    if (request.image != null) return Translation(
        t("Add a vision model to translate photos.", "画像を翻訳するには画像対応モデルを追加してください。"),
        warning = t("Offline demo. No image was uploaded or analyzed.", "デモでは画像を送信・解析しません。"))
    if (text.startsWith("这里将显示")) return Translation(
        t("Your translation will appear here.", "ここに訳文が表示されます。"),
        info = t("Try a sample or add a model in Settings.", "例文を試すか、設定でモデルを追加してください。"),
        warning = t("Offline demo only. Nothing was translated or uploaded.", "デモのため、翻訳や送信は行っていません。"))
    val notes = when (learning.direction) {
        "zh_to_foreign" -> learning.copy(
            usage = t("A good fit describes compatibility, not just meeting requirements. There is no need to translate 很 as very here.",
                "a good fit は単に条件を満たすだけでなく相性が良いことを表します。ここでは「很」を very と直訳しません。"),
            vocabulary = listOf(
                Vocabulary("适合", t("Choose the word that fits the situation.", "場面によって言い方が変わります。"), listOf(
                    WordChoice("a good fit", meaning = t("A good match", "相性が良い"), usage = t("Use for a person and a job or team.", "人と仕事やチームの相性に使います。"), example = "This role is a good fit for you.", exampleTranslation = t("", "この役割はあなたにぴったりです。")),
                    WordChoice("suitable", meaning = t("Meets a requirement", "条件に合う"), usage = t("Suitable for highlights purpose or audience.", "suitable for は目的や対象への適性を表します。"), example = "This course is suitable for beginners.", exampleTranslation = t("", "この講座は初心者向けです。")),
                    WordChoice("appropriate", meaning = t("Right for the occasion", "場にふさわしい"), usage = t("Often about manners, tone or clothing.", "行動、口調、服装などの妥当性を表します。"), example = "Wear appropriate clothes.", exampleTranslation = t("", "場に合った服装をしてください。"))
                )),
                Vocabulary("工作", t("A position or the work itself?", "職と作業を区別します。"), listOf(
                    WordChoice("job", meaning = t("A specific position, countable.", "具体的な職。可算名詞です。"), example = "She has a new job."),
                    WordChoice("work", meaning = t("Tasks or labor, usually uncountable.", "作業や労働。通常は不可算名詞です。"), example = "I have a lot of work to do."),
                    WordChoice("role", meaning = t("A set of responsibilities.", "職務上の役割です。"), example = "What does this role involve?")
                ))
            ))
        "foreign_to_zh" -> learning.copy(pronunciation = sourceReading.phonetic, correctionSummary = "",
            usage = t("Could you + verb makes a polite request. In get this right, right describes the intended result.",
                "Could you ＋動詞の原形は丁寧な依頼です。get this right の right は結果の状態を表します。"),
            vocabulary = listOf(
                Vocabulary("a moment", t("A brief wait, not a specific point in time.", "特定の時点でなく、少しの時間を指します。"), listOf(
                    WordChoice("a moment", meaning = t("A short time", "少々"), example = "Just a moment, please."),
                    WordChoice("a second", meaning = t("More casual; not literally a second.", "より口語的で、正確な1秒ではありません。"), example = "Give me a second."))),
                Vocabulary("get this right", t("Do the task correctly.", "きちんと仕上げること。"), listOf(
                    WordChoice("get something right", usage = t("Contrast with get it wrong.", "反対は get it wrong です。"), example = "Let's get the details right.")))
            ))
        else -> learning
    }
    fun Reading.localized() = if (this.notes.isBlank()) this else copy(notes = t("British English pronunciation.", "イギリス英語の発音です。"))
    return copy(learning = notes, sourceReading = sourceReading.localized(), targetReading = targetReading.localized(),
        evaluation = t("Clear and natural.", "明確で自然な表現です。"),
        suggestions = when (request.source) {
            SAMPLE_CHINESE -> t("For hiring: This role would suit you well.", "採用の場面では This role would suit you well. とも言えます。")
            SAMPLE_SOURCE -> t("More casual: Give me a second.", "くだけた場面では Give me a second. も使えます。")
            else -> t("Adjust the level of formality to your audience.", "相手との関係に合わせて丁寧さを調整してください。")
        },
        warning = t("Built-in example. No model request was made.", "内蔵の例文です。モデルへの送信はありません。"))
}
