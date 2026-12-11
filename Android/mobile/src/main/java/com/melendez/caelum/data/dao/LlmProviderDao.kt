package com.melendez.caelum.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.melendez.caelum.data.entity.LlmProvider
import kotlinx.coroutines.flow.Flow

@Dao
interface LlmProviderDao {

    @Query("SELECT * FROM llm_providers ORDER BY isActive DESC, createdAt ASC")
    fun providers(): Flow<List<LlmProvider>>

    @Query("SELECT * FROM llm_providers WHERE isActive = 1 LIMIT 1")
    suspend fun active(): LlmProvider?

    @Query("SELECT * FROM llm_providers WHERE id = :id")
    suspend fun byId(id: Long): LlmProvider?

    @Insert
    suspend fun insert(provider: LlmProvider): Long

    @Update
    suspend fun update(provider: LlmProvider)

    @Delete
    suspend fun delete(provider: LlmProvider)

    /** Flip the single active flag in one statement so two providers can never both be active. */
    @Query("UPDATE llm_providers SET isActive = (id = :id)")
    suspend fun activate(id: Long)

    @Query("UPDATE llm_providers SET isActive = 0")
    suspend fun clearActive()
}
