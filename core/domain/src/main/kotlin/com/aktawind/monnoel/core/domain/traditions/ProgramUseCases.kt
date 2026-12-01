package com.aktawind.monnoel.core.domain.traditions

import com.aktawind.monnoel.core.common.AppError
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
data class ProgramMemory(val done: Boolean, val photoPath: String?, val note: String)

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

/** Fait ou non, photo souvenir et petit mot d'un élément au programme (il y passe s'il n'y était pas). */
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
        when (kind) {
            ProgramKind.TRADITION -> {
                val existing = traditions.getYear(editionId, itemId)
                existing?.memoryPhotoPath?.takeIf { it != memory.photoPath }?.let { photos.deletePhoto(it) }
                val year = existing ?: TraditionYear(ids.newId(), editionId, itemId, false, null, "", now)
                traditions.saveYear(
                    year.copy(done = memory.done, memoryPhotoPath = memory.photoPath, memoryNote = note),
                )
            }
            ProgramKind.INSPIRATION -> {
                val existing = traditions.getInspirationYear(editionId, itemId)
                existing?.memoryPhotoPath?.takeIf { it != memory.photoPath }?.let { photos.deletePhoto(it) }
                val year = existing ?: InspirationYear(ids.newId(), editionId, itemId, false, null, "", now)
                traditions.saveInspirationYear(
                    year.copy(done = memory.done, memoryPhotoPath = memory.photoPath, memoryNote = note),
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
                    ),
                )
            }
        }
        return AppResult.Success(Unit)
    }
}

/**
 * Date et lieu d'une tradition, d'une inspiration ou d'un bricolage : de simples informations,
 * qui ne le mettent pas au programme.
 */
class SetItemInfoUseCase @Inject constructor(
    private val traditions: TraditionRepository,
    private val crafts: CraftRepository,
) {
    suspend operator fun invoke(
        kind: ProgramKind,
        itemId: String,
        date: LocalDate?,
        place: String,
        yearly: Boolean = false,
    ): AppResult<Unit> {
        val clean = place.trim()
        val repeat = yearly && date != null
        when (kind) {
            ProgramKind.TRADITION -> traditions.getTradition(itemId)?.let {
                traditions.saveTradition(it.copy(date = date, place = clean, dateYearly = repeat))
            }
            ProgramKind.INSPIRATION ->
                traditions.getInspiration(itemId)?.let {
                    traditions.saveInspiration(it.copy(date = date, place = clean, dateYearly = repeat))
                }
            ProgramKind.CRAFT -> crafts.getCraft(itemId)?.let { crafts.saveCraft(it.copy(date = date, place = clean, dateYearly = repeat)) }
        } ?: return AppResult.Failure(AppError.NotFound)
        return AppResult.Success(Unit)
    }
}
