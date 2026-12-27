package com.ai.assistance.operit.api.chat.llmprovider

import com.ai.assistance.operit.data.collects.ModelThinkingConfigDefaults
import com.ai.assistance.operit.data.model.ApiProviderType
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CodexRequiredReasoningTest {
    private val provider = ApiProviderType.OPENAI_CODEX.name
    private val endpoint = "https://chatgpt.com/backend-api/codex/responses"

    @Test
    fun `Astra disabled reasoning regularizes generic none to low`() {
        val request = JSONObject().put("model", "gpt-6.3-astra")
        ThinkingConfigurationApplier.apply(
            requestJson = request,
            providerTypeId = provider,
            modelName = "gpt-6.3-astra",
            apiEndpoint = endpoint,
            thinkingConfigurations = ModelThinkingConfigDefaults.forProvider(provider),
            enableThinking = false,
            optionId = "medium",
        )
        assertEquals("none", request.getJSONObject("reasoning").getString("effort"))
        CodexRequiredReasoning.normalize(request)
        assertEquals("low", request.getJSONObject("reasoning").getString("effort"))
    }

    @Test
    fun `explicit supported effort and reasoning metadata are preserved`() {
        listOf("low", "medium", "high", "xhigh", "max").forEach { effort ->
            val request = JSONObject().put("model", "gpt-6.3-astra").put(
                "reasoning", JSONObject().put("effort", effort).put("summary", "auto")
            )
            CodexRequiredReasoning.normalize(request)
            assertEquals(effort, request.getJSONObject("reasoning").getString("effort"))
            assertEquals("auto", request.getJSONObject("reasoning").getString("summary"))
        }
    }

    @Test
    fun `missing Astra effort becomes low without changing other providers or models`() {
        val astra = JSONObject().put("model", "gpt-6.3-astra-fast")
        CodexRequiredReasoning.normalize(astra)
        assertEquals("low", astra.getJSONObject("reasoning").getString("effort"))
        val luna = JSONObject().put("model", "gpt-5.6-luna")
        CodexRequiredReasoning.normalize(luna)
        assertFalse(luna.has("reasoning"))
        val other = JSONObject().put("model", "gpt-5.6-luna").put(
            "reasoning", JSONObject().put("effort", "none")
        )
        CodexRequiredReasoning.normalize(other)
        assertEquals("none", other.getJSONObject("reasoning").getString("effort"))
    }
}
