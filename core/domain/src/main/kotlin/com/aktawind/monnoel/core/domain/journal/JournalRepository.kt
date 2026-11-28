package com.aktawind.monnoel.core.domain.journal

import com.aktawind.monnoel.core.model.JournalEntry
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeEntries(): Flow<List<JournalEntry>>

    suspend fun getEntry(id: String): JournalEntry?

    suspend fun saveEntry(entry: JournalEntry)

    suspend fun deleteEntry(id: String)
}
