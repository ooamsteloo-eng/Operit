package com.ai.assistance.operit.data.stats

import com.ai.assistance.operit.data.model.ApiProviderType
import com.ai.assistance.operit.data.model.FunctionType

internal data class ReleasedProviderModelKey(
    val storedProviderModel: String,
    val provider: String,
    val model: String,
)

/** Decodes released `provider:model` keys stored as `provider_model`. */
internal object ReleasedProviderModelKeyDecoder {
    private val builtInProviderAliases = ApiProviderType.entries.associate { it.name to it.name }

    fun decode(
        encoded: String,
        additionalProviderAliases: Map<String, String> = emptyMap(),
    ): ReleasedProviderModelKey {
        val aliases = buildMap {
            putAll(builtInProviderAliases)
            additionalProviderAliases.forEach { (rawAlias, rawIdentity) ->
                val alias = rawAlias.trim()
                val identity = rawIdentity.trim()
                require(alias.isNotEmpty() && identity.isNotEmpty())
                val previous = put(alias, identity)
                require(previous == null || previous == identity)
            }
        }
        val known = aliases.keys.sortedByDescending(String::length)
            .firstOrNull { encoded == it || encoded.startsWith("${it}_") }
        // Old function-scoped counters (including the removed FILE_BINDING
        // function) have no provider/model identity. Do not split their names
        // at an underscore and accidentally attribute usage to an invented provider.
        require(known != null || (encoded != "FILE_BINDING" && FunctionType.entries.none { it.name == encoded })) {
            "legacy function key does not contain a provider and model: $encoded"
        }
        val separator = known?.length ?: encoded.indexOf('_')
        require(separator > 0 && separator < encoded.lastIndex) {
            "released token key does not contain a provider and model: $encoded"
        }
        val providerAlias = encoded.substring(0, separator)
        val model = encoded.substring(separator + 1)
        return ReleasedProviderModelKey(
            storedProviderModel = "$providerAlias:$model",
            provider = if (known == null) providerAlias else aliases.getValue(providerAlias),
            model = model,
        )
    }

    /** Used by migration code for released keys from before provider/model identities existed. */
    fun decodeOrNull(
        encoded: String,
        additionalProviderAliases: Map<String, String> = emptyMap(),
    ): ReleasedProviderModelKey? =
        try {
            decode(encoded, additionalProviderAliases)
        } catch (_: IllegalArgumentException) {
            null
        }
}
