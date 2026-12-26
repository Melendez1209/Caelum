package com.melendez.caelum.data.repository

import com.melendez.caelum.data.dao.LlmProviderDao
import com.melendez.caelum.data.entity.LlmProvider
import com.melendez.caelum.util.llm.LlmConfigSource
import com.melendez.caelum.util.llm.LlmProviderConfig
import com.melendez.caelum.util.llm.LlmSecretStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Stores the providers the student has added and the API key of each one. Keys are encrypted in
 * [LlmSecretStore] under a slot per provider and are written on save, never shown again.
 */
class LlmProviderRepository(
    private val dao: LlmProviderDao,
    private val secrets: LlmSecretStore
) : LlmConfigSource {

    val providers: Flow<List<LlmProvider>> = dao.providers()

    override suspend fun currentConfig(): LlmProviderConfig? {
        (val id, val baseUrl, val model, val optionValue) = dao.active() ?: return null
        return LlmProviderConfig(
            baseUrl = baseUrl,
            model = model,
            apiKey = secrets.read(keySlot(id)).orEmpty(),
            optionValue = optionValue
        )
    }

    /** Adds a provider with its key and makes it active when it is the first one. */
    suspend fun add(
        name: String,
        baseUrl: String,
        model: String,
        optionValue: Int,
        apiKey: String,
        models: List<String> = emptyList()
    ): Long {
        val id = dao.insert(
            LlmProvider(
                name = name.trim(),
                baseUrl = baseUrl.trim(),
                model = model.trim(),
                optionValue = optionValue,
                models = models.encode()
            )
        )
        if (apiKey.isNotBlank()) secrets.write(keySlot(id), apiKey.trim())
        if (dao.active() == null) dao.activate(id)
        return id
    }

    suspend fun delete(id: Long) {
        val provider = dao.byId(id) ?: return
        val wasActive = provider.isActive
        dao.delete(provider)
        secrets.delete(keySlot(id))
        if (wasActive) {
            val next = dao.providers().first().firstOrNull()
            if (next != null) dao.activate(next.id) else dao.clearActive()
        }
    }

    suspend fun activate(id: Long) {
        if (dao.byId(id) == null) return
        dao.activate(id)
    }

    suspend fun updateModel(id: Long, model: String) {
        val provider = dao.byId(id) ?: return
        dao.update(provider.copy(model = model.trim()))
    }

    suspend fun updateModels(id: Long, models: List<String>, selectedModel: String? = null) {
        val provider = dao.byId(id) ?: return
        val model = selectedModel?.trim()?.takeIf { it.isNotEmpty() } ?: provider.model
        dao.update(provider.copy(models = models.encode(), model = model))
    }

    /** The stored key of one provider, used when refreshing its model list. */
    fun apiKey(id: Long): String = secrets.read(keySlot(id)).orEmpty()

    /** Decodes the stored model list of one provider for the picker. */
    fun modelsOf(provider: LlmProvider): List<String> =
        if (provider.models.isBlank()) emptyList()
        else provider.models.split(MODEL_SEPARATOR).filter { it.isNotBlank() }

    private fun keySlot(id: Long): String = "$KEY_SLOT_PREFIX$id"

    private companion object {
        const val KEY_SLOT_PREFIX = "llm_api_key_"
        const val MODEL_SEPARATOR = "\n"
    }

    /** Model ids never contain newlines, so a joined string is a safe compact encoding. */
    private fun List<String>.encode(): String = joinToString(MODEL_SEPARATOR)
}
