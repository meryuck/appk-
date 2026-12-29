package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipmentDao {
    @Query("SELECT * FROM equipment ORDER BY updatedAt DESC, designation ASC")
    fun observeAll(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment ORDER BY designation ASC")
    suspend fun getAllOnce(): List<EquipmentEntity>

    @Query("""
        SELECT * FROM equipment
        WHERE designation LIKE '%' || :query || '%'
           OR serialNumber LIKE '%' || :query || '%'
           OR internalCode LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
    """)
    fun search(query: String): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment WHERE id = :id")
    suspend fun getById(id: Long): EquipmentEntity?

    @Query("SELECT COUNT(*) FROM equipment")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: EquipmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<EquipmentEntity>)

    @Update
    suspend fun update(item: EquipmentEntity)

    @Delete
    suspend fun delete(item: EquipmentEntity)

    @Query("DELETE FROM equipment")
    suspend fun deleteAll()
}

@Dao
interface LabelTemplateDao {
    @Query("SELECT * FROM label_templates ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAll(): Flow<List<LabelTemplateEntity>>

    @Query("SELECT * FROM label_templates ORDER BY isDefault DESC, name ASC")
    suspend fun getAllOnce(): List<LabelTemplateEntity>

    @Query("SELECT * FROM label_templates WHERE type = :type ORDER BY isDefault DESC, updatedAt DESC")
    fun observeByType(type: String): Flow<List<LabelTemplateEntity>>

    @Query("SELECT COUNT(*) FROM label_templates WHERE isDefault = 1")
    suspend fun countDefaults(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: LabelTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<LabelTemplateEntity>)

    @Update
    suspend fun update(template: LabelTemplateEntity)

    @Query("DELETE FROM label_templates WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomById(id: Long)

    @Query("DELETE FROM label_templates")
    suspend fun deleteAll()
}

@Dao
interface LabelHistoryDao {
    @Query("SELECT * FROM label_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<LabelHistoryEntity>>

    @Query("SELECT * FROM label_history ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<LabelHistoryEntity>

    @Query("SELECT * FROM label_history ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<LabelHistoryEntity>>

    @Query("SELECT * FROM label_history WHERE equipmentId = :equipmentId ORDER BY createdAt DESC")
    fun observeForEquipment(equipmentId: Long): Flow<List<LabelHistoryEntity>>

    @Query("SELECT COUNT(*) FROM label_history")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: LabelHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<LabelHistoryEntity>)

    @Query("DELETE FROM label_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM label_history")
    suspend fun deleteAll()
}

@Dao
interface CompanySettingsDao {
    @Query("SELECT * FROM company_settings WHERE id = 1")
    fun observeSettings(): Flow<CompanySettingsEntity?>

    @Query("SELECT * FROM company_settings WHERE id = 1")
    suspend fun getSettingsOnce(): CompanySettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(settings: CompanySettingsEntity)
}
