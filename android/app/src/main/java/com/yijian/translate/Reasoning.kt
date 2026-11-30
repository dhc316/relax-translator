package com.yijian.translate

import org.json.JSONObject

val reasoningLevels = linkedMapOf("" to "接口默认", "none" to "关闭", "minimal" to "极低", "low" to "低", "medium" to "中", "high" to "高", "xhigh" to "超高", "max" to "最高")

fun JSONObject.applyReasoning(model: ModelConfig): JSONObject = apply {
    val effort = model.reasoningEffort.takeIf { it.isNotBlank() && it in reasoningLevels } ?: return@apply
    if (model.reasoningProtocol == "deepseek") {
        put("thinking", JSONObject().put("type", if (effort == "none") "disabled" else "enabled"))
        if (effort != "none") put("reasoning_effort", when (effort) { "minimal", "low" -> "low"; "max" -> "max"; else -> "high" })
    } else put("reasoning_effort", effort)
}
