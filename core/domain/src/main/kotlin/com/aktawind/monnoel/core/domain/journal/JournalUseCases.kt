package com.aktawind.monnoel.core.domain.journal

import com.aktawind.monnoel.core.common.AppError
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.IdGenerator
import com.aktawind.monnoel.core.common.TimeProvider
import com.aktawind.monnoel.core.domain.repository.EditionRepository
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.model.JournalEntry
import java.time.LocalDate
import javax.inject.Inject

data class JournalDraft(
    val text: String,
    val date: LocalDate? = null,
    val starred: Boolean = false,
    val photoPaths: List<String> = emptyList(),
)

/**
 * Enregistre un moment du journal. Le journal reste modifiable même pour un Noël archivé
 * (CLAUDE.md : une année archivée est en lecture seule, sauf journal et souvenirs).
 */
class SaveJournalEntryUseCase @Inject constructor(
    private val journal: JournalRepository,
    private val editions: EditionRepository,
    private val photos: PhotoRepository,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(id: String?, editionId: String, draft: JournalDraft): AppResult<JournalEntry> {
        if (draft.text.isBlank() && draft.photoPaths.isEmpty()) return AppResult.Failure(AppError.InvalidInput)
        editions.getById(editionId) ?: return AppResult.Failure(AppError.NotFound)
        val existing = id?.let { journal.getEntry(it) }
        existing?.photoPaths?.filterNot { it in draft.photoPaths }?.forEach { photos.deletePhoto(it) }
        val now = time.now()
        val entry = JournalEntry(
            existing?.id ?: ids.newId(),
            existing?.editionId ?: editionId,
            draft.text.trim(),
            draft.date,
            draft.starred,
            draft.photoPaths.distinct(),
            existing?.createdAt ?: now,
            now,
        )
        journal.saveEntry(entry)
        return AppResult.Success(entry)
    }
}

class DeleteJournalEntryUseCase @Inject constructor(private val journal: JournalRepository, private val photos: PhotoRepository) {
    suspend operator fun invoke(id: String): AppResult<Unit> {
        val entry = journal.getEntry(id) ?: return AppResult.Failure(AppError.NotFound)
        journal.deleteEntry(id)
        entry.photoPaths.forEach { photos.deletePhoto(it) }
        return AppResult.Success(Unit)
    }
}

/** Les moments dans l'ordre du livre : datés d'abord (chronologiques), puis les autres. */
fun List<JournalEntry>.inBookOrder(): List<JournalEntry> = sortedWith(compareBy({ it.date ?: LocalDate.MAX }, { it.createdAt }))
