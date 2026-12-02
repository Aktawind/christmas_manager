package com.aktawind.monnoel.core.domain.journal

import com.aktawind.monnoel.core.common.AppError
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.domain.edition.FakeEditionRepository
import com.aktawind.monnoel.core.domain.edition.FixedTime
import com.aktawind.monnoel.core.domain.edition.SequentialIds
import com.aktawind.monnoel.core.domain.gifts.FakePhotos
import com.aktawind.monnoel.core.model.ChristmasEdition
import com.aktawind.monnoel.core.model.EditionStatus
import com.aktawind.monnoel.core.model.JournalEntry
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class FakeJournalRepository : JournalRepository {
    val entries = MutableStateFlow<List<JournalEntry>>(emptyList())

    override fun observeEntries() = entries

    override suspend fun getEntry(id: String) = entries.value.firstOrNull { it.id == id }

    override suspend fun saveEntry(entry: JournalEntry) {
        entries.value = entries.value.filterNot { it.id == entry.id } + entry
    }

    override suspend fun deleteEntry(id: String) {
        entries.value = entries.value.filterNot { it.id == id }
    }
}

class JournalUseCasesTest {
    private val t = Instant.EPOCH
    private val editions = FakeEditionRepository()
    private val journal = FakeJournalRepository()
    private val photos = FakePhotos()
    private val save = SaveJournalEntryUseCase(journal, editions, photos, FixedTime(), SequentialIds())

    @Test
    fun `le journal reste ouvert pour un Noel archive`() = runTest {
        editions.insert(ChristmasEdition("old", 2025, EditionStatus.ARCHIVED, null, t, t))
        assertEquals(AppResult.Failure(AppError.InvalidInput), save(null, "old", JournalDraft(" ")))
        assertEquals(AppResult.Failure(AppError.NotFound), save(null, "absent", JournalDraft("Coucou")))
        val entry = (
            save(
                null,
                "old",
                JournalDraft(" Tom a mis l'étoile ", photoPaths = listOf("a.jpg", "b.jpg")),
            ) as AppResult.Success
            ).value
        assertEquals("Tom a mis l'étoile", entry.text)
        // Retirer une photo la supprime du disque ; la photo seule suffit.
        save(entry.id, "old", JournalDraft("", starred = true, photoPaths = listOf("b.jpg")))
        assertEquals(listOf("a.jpg"), photos.deleted)
        assertEquals(true, journal.getEntry(entry.id)?.starred)
        DeleteJournalEntryUseCase(journal, photos)(entry.id)
        assertTrue(journal.entries.value.isEmpty())
        assertEquals(listOf("a.jpg", "b.jpg"), photos.deleted)
    }

    @Test
    fun `couverture du livre, meme pour un Noel archive`() = runTest {
        editions.insert(ChristmasEdition("old", 2025, EditionStatus.ARCHIVED, null, t, t))
        val cover = SetBookCoverUseCase(editions, photos, FixedTime())
        assertEquals(AppResult.Failure(AppError.NotFound), cover("absent", null, ""))
        cover("old", "photos/c1.jpg", " Le Noël de l'étoile ")
        assertEquals("photos/c1.jpg", editions.getById("old")?.coverPhotoPath)
        assertEquals("Le Noël de l'étoile", editions.getById("old")?.coverText)
        // Changer de photo supprime l'ancienne.
        cover("old", "photos/c2.jpg", "")
        assertEquals(listOf("photos/c1.jpg"), photos.deleted)
    }

    @Test
    fun `ordre du livre`() {
        fun e(id: String, date: LocalDate?, at: Long) = JournalEntry(id, "e", id, date, false, emptyList(), Instant.ofEpochSecond(at), t)
        val list = listOf(e("sans", null, 1), e("25", LocalDate.of(2026, 12, 25), 3), e("6", LocalDate.of(2026, 12, 6), 2))
        assertEquals(listOf("6", "25", "sans"), list.inBookOrder().map { it.id })
    }
}
