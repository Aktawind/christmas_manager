package com.aktawind.monnoel.core.domain.edition

import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.IdGenerator
import com.aktawind.monnoel.core.common.TimeProvider
import com.aktawind.monnoel.core.domain.advent.AdventRepository
import com.aktawind.monnoel.core.domain.advent.DuplicateCalendarUseCase
import com.aktawind.monnoel.core.domain.meals.MealRepository
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.domain.repository.PlannedGiftRepository
import com.aktawind.monnoel.core.domain.traditions.CraftRepository
import com.aktawind.monnoel.core.domain.traditions.TraditionRepository
import com.aktawind.monnoel.core.model.CraftStatus
import com.aktawind.monnoel.core.model.CraftYear
import com.aktawind.monnoel.core.model.InspirationYear
import com.aktawind.monnoel.core.model.TraditionYear
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Ce qu'on peut reprendre d'un Noël pour le suivant. */
enum class CarryOver { TRADITIONS, INSPIRATIONS, CRAFTS, ENVELOPES, CALENDARS, MEALS }

/** Combien d'éléments de chaque sorte un Noël peut transmettre au suivant. */
class CountCarryOverUseCase @Inject constructor(
    private val traditions: TraditionRepository,
    private val gifts: PlannedGiftRepository,
    private val advent: AdventRepository,
    private val meals: MealRepository,
    private val crafts: CraftRepository,
) {
    suspend operator fun invoke(fromEditionId: String): Map<CarryOver, Int> = mapOf(
        CarryOver.TRADITIONS to traditions.observeYears(fromEditionId).first().size,
        CarryOver.INSPIRATIONS to traditions.observeInspirationYears(fromEditionId).first().size,
        CarryOver.ENVELOPES to gifts.observeBudgets(fromEditionId).first().size,
        CarryOver.CALENDARS to advent.observeCalendars(fromEditionId).first().size,
        CarryOver.MEALS to meals.observeMeals(fromEditionId).first().size,
        CarryOver.CRAFTS to crafts.observeYears().first().count { it.editionId == fromEditionId },
    ).filterValues { it > 0 }
}

/**
 * Reprend dans un nouveau Noël ce qui a plu l'année d'avant. Tout repart à zéro : pas de date,
 * rien de « fait », rien d'acheté ni de commandé, pas de souvenir.
 */
class CarryOverUseCase @Inject constructor(
    private val traditions: TraditionRepository,
    private val gifts: PlannedGiftRepository,
    private val advent: AdventRepository,
    private val duplicateCalendar: DuplicateCalendarUseCase,
    private val meals: MealRepository,
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(fromEditionId: String, toEditionId: String, what: Set<CarryOver>) {
        val now = time.now()
        if (CarryOver.TRADITIONS in what) {
            traditions.observeYears(fromEditionId).first().forEach { y ->
                val active = traditions.getTradition(y.traditionId)?.archived == false
                if (active && traditions.getYear(toEditionId, y.traditionId) == null) {
                    traditions.saveYear(TraditionYear(ids.newId(), toEditionId, y.traditionId, false, null, "", now))
                }
            }
        }
        if (CarryOver.INSPIRATIONS in what) {
            traditions.observeInspirationYears(fromEditionId).first().forEach { y ->
                val active = traditions.getInspiration(y.inspirationId)?.archived == false
                if (active && traditions.getInspirationYear(toEditionId, y.inspirationId) == null) {
                    traditions.saveInspirationYear(InspirationYear(ids.newId(), toEditionId, y.inspirationId, false, null, "", now))
                }
            }
        }
        if (CarryOver.ENVELOPES in what) {
            gifts.observeBudgets(fromEditionId).first().forEach { gifts.setBudget(toEditionId, it.personId, it.amountCents) }
        }
        if (CarryOver.CALENDARS in what) {
            advent.observeCalendars(fromEditionId).first().forEach { duplicateCalendar(it.id, toEditionId) as? AppResult.Success }
        }
        if (CarryOver.MEALS in what) {
            meals.observeMeals(fromEditionId).first().forEach { meal ->
                val copy = meal.copy(id = ids.newId(), editionId = toEditionId, date = null, createdAt = now, updatedAt = now)
                meals.saveMeal(copy)
                meals.getDishesOfMeal(meal.id).forEach { dish ->
                    meals.saveDish(
                        dish.copy(
                            id = ids.newId(),
                            mealId = copy.id,
                            photoPath = dish.photoPath?.let { photos.copyPhoto(it) },
                            ordered = false,
                            createdAt = now,
                        ),
                    )
                }
            }
        }
        if (CarryOver.CRAFTS in what) {
            crafts.observeYears().first().filter { it.editionId == fromEditionId }.forEach { y ->
                val active = crafts.getCraft(y.craftId)?.archived == false
                if (active && crafts.getYear(toEditionId, y.craftId) == null) {
                    crafts.saveYear(CraftYear(ids.newId(), toEditionId, y.craftId, CraftStatus.PLANNED, null, now))
                }
            }
        }
    }
}
