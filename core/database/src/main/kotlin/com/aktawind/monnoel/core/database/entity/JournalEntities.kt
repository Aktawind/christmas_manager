package com.aktawind.monnoel.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aktawind.monnoel.core.model.JournalEntry
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "journal_entry",
    foreignKeys = [
        ForeignKey(entity = EditionEntity::class, parentColumns = ["id"], childColumns = ["edition_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("edition_id")],
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "edition_id") val editionId: String,
    val text: String,
    /** Date ISO-8601, facultative. */
    val date: String?,
    val starred: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "journal_photo",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entry_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("entry_id")],
)
data class JournalPhotoEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "entry_id") val entryId: String,
    val path: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

fun JournalEntryEntity.asModel(photos: List<JournalPhotoEntity>) = JournalEntry(
    id,
    editionId,
    text,
    date?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    starred,
    photos.sortedBy { it.sortOrder }.map { it.path },
    Instant.ofEpochMilli(createdAt),
    Instant.ofEpochMilli(updatedAt),
)

fun JournalEntry.asEntity() =
    JournalEntryEntity(id, editionId, text, date?.toString(), starred, createdAt.toEpochMilli(), updatedAt.toEpochMilli())
