package com.ai.assistance.operit.api.chat.llmprovider

import org.json.JSONObject

/** Provider wire compatibility for models that reject disabling reasoning entirely. */
internal object CodexRequiredReasoning {
    fun normalize(request: JSONObject) {
        // The actual API returned unsupported_value for "none" on gpt-6.3-astra
        // and listed low/medium/high/xhigh/max. Do not infer other model families.
        val model = request.optString("model", "").trim().lowercase().removeSuffix("-fast")
        if (model != "gpt-6.3-astra") return
        val reasoning = request.optJSONObject("reasoning") ?: JSONObject()
        val effort = reasoning.optString("effort", "").trim()
        if (effort.isEmpty() || effort.equals("none", ignoreCase = true)) {
            reasoning.put("effort", "low")
            request.put("reasoning", reasoning)
        }
    }
}
