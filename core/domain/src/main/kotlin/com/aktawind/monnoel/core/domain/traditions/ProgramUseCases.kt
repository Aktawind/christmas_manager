package com.aktawind.monnoel.core.domain.traditions

import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.IdGenerator
import com.aktawind.monnoel.core.common.TimeProvider
import com.aktawind.monnoel.core.domain.gifts.EditionGuard
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.model.CraftStatus
import com.aktawind.monnoel.core.model.CraftYear
import com.aktawind.monnoel.core.model.InspirationYear
import com.aktawind.monnoel.core.model.TraditionYear
import java.time.LocalDate
import javax.inject.Inject

/** Les trois listes d'envies, gérées de la même façon dans « Au programme ». */
enum class ProgramKind { TRADITION, INSPIRATION, CRAFT }

/** Ce qu'on retient d'un élément au programme d'un Noël. */
data class ProgramMemory(val done: Boolean, val photoPath: String?, val note: String, val date: LocalDate?, val place: String = "")

/** Met un élément (tradition, inspiration, bricolage) au programme d'un Noël, ou l'en retire. */
class SetProgramPlannedUseCase @Inject constructor(
    private val traditions: TraditionRepository,
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val guard: EditionGuard,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(kind: ProgramKind, editionId: String, itemId: String, planned: Boolean): AppResult<Unit> {
        guard.check(editionId)?.let { return AppResult.Failure(it) }
        val now = time.now()
        when (kind) {
            ProgramKind.TRADITION -> {
                val existing = traditions.getYear(editionId, itemId)
                if (planned && existing == null) traditions.saveYear(TraditionYear(ids.newId(), editionId, itemId, false, null, "", now))
                if (!planned && existing != null) {
                    traditions.deleteYear(existing.id)
                    existing.memoryPhotoPath?.let { photos.deletePhoto(it) }
                }
            }
            ProgramKind.INSPIRATION -> {
                val existing = traditions.getInspirationYear(editionId, itemId)
                if (planned && existing == null) {
                    traditions.saveInspirationYear(InspirationYear(ids.newId(), editionId, itemId, false, null, "", now))
                }
                if (!planned && existing != null) {
                    traditions.deleteInspirationYear(existing.id)
                    existing.memoryPhotoPath?.let { photos.deletePhoto(it) }
                }
            }
            ProgramKind.CRAFT -> {
                val existing = crafts.getYear(editionId, itemId)
                if (planned && existing == null) crafts.saveYear(CraftYear(ids.newId(), editionId, itemId, CraftStatus.PLANNED, null, now))
                if (!planned && existing != null) {
                    crafts.deleteYear(existing.id)
                    existing.resultPhotoPath?.let { photos.deletePhoto(it) }
                }
            }
        }
        return AppResult.Success(Unit)
    }
}

/** Fait ou non, photo souvenir, petit mot, date et lieu d'un élément au programme (il y passe s'il n'y était pas). */
class SaveProgramMemoryUseCase @Inject constructor(
    private val traditions: TraditionRepository,
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val guard: EditionGuard,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(kind: ProgramKind, editionId: String, itemId: String, memory: ProgramMemory): AppResult<Unit> {
        guard.check(editionId)?.let { return AppResult.Failure(it) }
        val now = time.now()
        val note = memory.note.trim()
        val place = memory.place.trim()
        when (kind) {
            ProgramKind.TRADITION -> {
                val existing = traditions.getYear(editionId, itemId)
                existing?.memoryPhotoPath?.takeIf { it != memory.photoPath }?.let { photos.deletePhoto(it) }
                val year = existing ?: TraditionYear(ids.newId(), editionId, itemId, false, null, "", now)
                traditions.saveYear(
                    year.copy(done = memory.done, memoryPhotoPath = memory.photoPath, memoryNote = note, date = memory.date, place = place),
                )
            }
            ProgramKind.INSPIRATION -> {
                val existing = traditions.getInspirationYear(editionId, itemId)
                existing?.memoryPhotoPath?.takeIf { it != memory.photoPath }?.let { photos.deletePhoto(it) }
                val year = existing ?: InspirationYear(ids.newId(), editionId, itemId, false, null, "", now)
                traditions.saveInspirationYear(
                    year.copy(done = memory.done, memoryPhotoPath = memory.photoPath, memoryNote = note, date = memory.date, place = place),
                )
            }
            ProgramKind.CRAFT -> {
                val existing = crafts.getYear(editionId, itemId)
                existing?.resultPhotoPath?.takeIf { it != memory.photoPath }?.let { photos.deletePhoto(it) }
                val year = existing ?: CraftYear(ids.newId(), editionId, itemId, CraftStatus.PLANNED, null, now)
                crafts.saveYear(
                    year.copy(
                        status = if (memory.done) CraftStatus.DONE else CraftStatus.PLANNED,
                        resultPhotoPath = memory.photoPath,
                        memoryNote = note,
                        date = memory.date,
                        place = place,
                    ),
                )
            }
        }
        return AppResult.Success(Unit)
    }
}
