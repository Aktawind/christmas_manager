package com.aktawind.monnoel.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.aktawind.monnoel.core.database.entity.JournalEntryEntity
import com.aktawind.monnoel.core.database.entity.JournalPhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entry")
    fun observeEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entry")
    suspend fun getAllEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entry WHERE id = :id")
    suspend fun getEntry(id: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_photo")
    fun observePhotos(): Flow<List<JournalPhotoEntity>>

    @Query("SELECT * FROM journal_photo")
    suspend fun getAllPhotos(): List<JournalPhotoEntity>

    @Query("SELECT * FROM journal_photo WHERE entry_id = :entryId")
    suspend fun getPhotos(entryId: String): List<JournalPhotoEntity>

    @Upsert
    suspend fun upsertEntry(entity: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntries(entities: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(entities: List<JournalPhotoEntity>)

    @Query("DELETE FROM journal_photo WHERE entry_id = :entryId")
    suspend fun deletePhotos(entryId: String)

    /** Enregistre le moment et remplace ses photos. */
    @Transaction
    suspend fun saveEntry(entry: JournalEntryEntity, photos: List<JournalPhotoEntity>) {
        upsertEntry(entry)
        deletePhotos(entry.id)
        insertPhotos(photos)
    }

    @Query("DELETE FROM journal_entry WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("DELETE FROM journal_entry")
    suspend fun deleteAll()
}
