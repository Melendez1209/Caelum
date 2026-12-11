package com.melendez.caelum.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.melendez.caelum.util.llm.LlmProviderOption

/**
 * One model provider the student has added. The endpoint and the chosen model are stored here;
 * the API key is not, it lives in the secret store under a slot derived from [id] and is never
 * shown again after the provider is saved.
 */
@Entity(tableName = "llm_providers")
data class LlmProvider(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val baseUrl: String,
    val model: String,
    val optionValue: Int = LlmProviderOption.CUSTOM.value,
    /** Model ids the provider exposed last time they were fetched, newline-joined, for the picker. */
    val models: String = "",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
