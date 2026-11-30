package com.yijian.translate

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ReasoningTest {
    private fun body(model: ModelConfig, fast: Boolean = false) = requestBody(RequestSnapshot("p", "Hello", null, Preset(), model, emptyList()), translationOnly = fast)

    @Test fun defaultsDoNotSendReasoningParametersAndOldModelsEnableStreaming() {
        val restored = ModelConfig.from(JSONObject().put("id", "old").put("endpoint", "https://example.com/v1").put("model", "test"))
        assertTrue(restored.streamExtras); assertEquals("", restored.reasoningEffort)
        val request = body(restored)
        assertFalse(request.has("reasoning_effort")); assertFalse(request.has("thinking"))
    }

    @Test fun supportedStandardEffortsAreAppliedToBothRequestsAndSurviveStorage() {
        for (level in reasoningLevels.keys.filter(String::isNotEmpty)) {
            val model = ModelConfig(reasoningEffort = level, streamExtras = false)
            assertEquals(model, ModelConfig.from(JSONObject(model.json().toString())))
            assertEquals(level, body(model).getString("reasoning_effort"))
            assertEquals(level, body(model, true).getString("reasoning_effort"))
            assertFalse(body(model).has("thinking"))
        }
    }

    @Test fun deepseekOffAndSupportedEffortsUseTheirDocumentedToggleAndMappings() {
        val model = ModelConfig(reasoningProtocol = "deepseek")
        val off = body(model.copy(reasoningEffort = "none"))
        assertEquals("disabled", off.getJSONObject("thinking").getString("type")); assertFalse(off.has("reasoning_effort"))
        for ((selected, expected) in mapOf("minimal" to "low", "low" to "low", "medium" to "high", "high" to "high", "xhigh" to "high", "max" to "max")) {
            val request = body(model.copy(reasoningEffort = selected))
            assertEquals("enabled", request.getJSONObject("thinking").getString("type")); assertEquals(expected, request.getString("reasoning_effort"))
        }
        assertFalse(body(model).has("thinking"))
    }

    @Test fun requestSnapshotsKeepTheSelectedReasoningAndStreamingPreferences() {
        val model = ModelConfig("m", reasoningEffort = "low", reasoningProtocol = "deepseek", streamExtras = false)
        val snapshot = RequestSnapshot("p", "source", null, Preset(), model, emptyList())
        val restored = RequestSnapshot.from(JSONObject(snapshot.json().toString()))
        assertEquals(model, restored.model)
        assertEquals("low", body(restored.model).getString("reasoning_effort"))
    }
}
