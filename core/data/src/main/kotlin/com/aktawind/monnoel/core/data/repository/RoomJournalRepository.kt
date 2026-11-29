package com.aktawind.monnoel.core.data.repository

import com.aktawind.monnoel.core.database.dao.JournalDao
import com.aktawind.monnoel.core.database.entity.JournalPhotoEntity
import com.aktawind.monnoel.core.database.entity.asEntity
import com.aktawind.monnoel.core.database.entity.asModel
import com.aktawind.monnoel.core.domain.journal.JournalRepository
import com.aktawind.monnoel.core.model.JournalEntry
import javax.inject.Inject
import kotlinx.coroutines.flow.combine

class RoomJournalRepository @Inject constructor(private val dao: JournalDao) : JournalRepository {
    override fun observeEntries() = combine(dao.observeEntries(), dao.observePhotos()) { entries, photos ->
        val byEntry = photos.groupBy { it.entryId }
        entries.map { it.asModel(byEntry[it.id].orEmpty()) }
    }

    override suspend fun getEntry(id: String) = dao.getEntry(id)?.asModel(dao.getPhotos(id))

    override suspend fun saveEntry(entry: JournalEntry) = dao.saveEntry(
        entry.asEntity(),
        entry.photoPaths.mapIndexed { i, path -> JournalPhotoEntity("${entry.id}-$i", entry.id, path, i) },
    )

    override suspend fun deleteEntry(id: String) = dao.deleteEntry(id)
}
