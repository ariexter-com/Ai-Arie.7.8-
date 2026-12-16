package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SkillDao {
    @Query("SELECT * FROM skills ORDER BY isBuiltIn DESC, id ASC")
    fun observeAllSkills(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE id = :id LIMIT 1")
    suspend fun getSkillById(id: Long): SkillEntity?

    @Query("SELECT COUNT(*) FROM skills WHERE isBuiltIn = 1")
    suspend fun getBuiltInCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(skills: List<SkillEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(skill: SkillEntity): Long

    @Update
    suspend fun update(skill: SkillEntity)

    @Query("DELETE FROM skills WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomSkill(id: Long)
}

@Dao
interface AddonDao {
    @Query("SELECT * FROM blender_addons ORDER BY createdAt DESC")
    fun observeAllAddons(): Flow<List<BlenderAddonEntity>>

    @Query("SELECT * FROM blender_addons WHERE id = :id LIMIT 1")
    suspend fun getAddonById(id: Long): BlenderAddonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(addon: BlenderAddonEntity): Long

    @Query("DELETE FROM blender_addons WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}
