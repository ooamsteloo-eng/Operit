package com.ai.assistance.operit.data.stats

import com.ai.assistance.operit.data.model.FunctionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasedProviderModelKeyDecoderTest {
    @Test
    fun `provider model key decodes with provider aliases`() {
        assertEquals(
            ReleasedProviderModelKey(
                storedProviderModel = "TOOLPKG_example_provider:deepseek-chat",
                provider = "Example Provider",
                model = "deepseek-chat",
            ),
            ReleasedProviderModelKeyDecoder.decodeOrNull(
                "TOOLPKG_example_provider_deepseek-chat",
                mapOf("TOOLPKG_example_provider" to "Example Provider"),
            ),
        )
    }

    @Test
    fun `pre provider model function key is skipped`() {
        assertNull(ReleasedProviderModelKeyDecoder.decodeOrNull("CHAT"))
        assertNull(ReleasedProviderModelKeyDecoder.decodeOrNull("FILE_BINDING"))
        FunctionType.entries.forEach { function ->
            assertNull(ReleasedProviderModelKeyDecoder.decodeOrNull(function.name))
        }
    }

    @Test
    fun `unregistered provider model still migrates`() {
        assertEquals(
            ReleasedProviderModelKey("Custom:model_v2", "Custom", "model_v2"),
            ReleasedProviderModelKeyDecoder.decodeOrNull("Custom_model_v2"),
        )
    }
}
