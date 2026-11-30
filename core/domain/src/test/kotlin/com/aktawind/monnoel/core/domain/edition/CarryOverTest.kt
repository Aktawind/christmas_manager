package com.aktawind.monnoel.core.domain.edition

import com.aktawind.monnoel.core.domain.advent.DuplicateCalendarUseCase
import com.aktawind.monnoel.core.domain.advent.FakeAdventRepository
import com.aktawind.monnoel.core.domain.gifts.EditionGuard
import com.aktawind.monnoel.core.domain.gifts.FakeGifts
import com.aktawind.monnoel.core.domain.gifts.FakePhotos
import com.aktawind.monnoel.core.domain.meals.FakeMealRepository
import com.aktawind.monnoel.core.domain.traditions.FakeCraftRepository
import com.aktawind.monnoel.core.domain.traditions.FakeTraditionRepository
import com.aktawind.monnoel.core.model.AdventCalendar
import com.aktawind.monnoel.core.model.ChristmasEdition
import com.aktawind.monnoel.core.model.CourseType
import com.aktawind.monnoel.core.model.CraftStatus
import com.aktawind.monnoel.core.model.CraftYear
import com.aktawind.monnoel.core.model.EditionStatus
import com.aktawind.monnoel.core.model.Meal
import com.aktawind.monnoel.core.model.MealDish
import com.aktawind.monnoel.core.model.MealType
import com.aktawind.monnoel.core.model.PersonBudget
import com.aktawind.monnoel.core.model.TraditionYear
import com.aktawind.monnoel.core.model.defaultCourses
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class CarryOverTest {
    private val t = Instant.EPOCH

    @Test
    fun `le nouveau Noel reprend ce qui a plu, remis a zero`() = runTest {
        val editions = FakeEditionRepository()
        editions.insert(ChristmasEdition("a", 2025, EditionStatus.ARCHIVED, null, t, t))
        editions.insert(ChristmasEdition("b", 2026, EditionStatus.ACTIVE, null, t, t))
        val traditions = FakeTraditionRepository()
        traditions.traditions.value = listOf(
            com.aktawind.monnoel.core.model.Tradition(
                "lutin", "Lutin", null, com.aktawind.monnoel.core.model.TraditionCategory.HOME,
                com.aktawind.monnoel.core.model.TraditionPeriod.ADVENT, emptySet(), "", false, t, t,
            ),
        )
        traditions.years.value = listOf(TraditionYear("ty", "a", "lutin", true, "photos/l.jpg", "Magique", t, LocalDate.of(2025, 12, 6)))
        val gifts = FakeGifts()
        gifts.budgets.value = listOf(PersonBudget("a", "lea", 6_000))
        val advent = FakeAdventRepository()
        advent.calendars.value = listOf(AdventCalendar("c", "a", "Tom", emptySet(), "", null, "", 4_000, "", 24, t, t))
        val meals = FakeMealRepository()
        meals.meals.value = listOf(
            Meal(
                "m", "a", "Réveillon", MealType.CHRISTMAS_EVE, LocalDate.of(2025, 12, 24), "", emptySet(), listOf("Tata"), 12_000, "",
                MealType.CHRISTMAS_EVE.defaultCourses(), t, t,
            ),
        )
        meals.dishes.value = listOf(MealDish("d", "m", CourseType.DESSERT, null, "Bûche", null, "", true, true, 0, t))
        val crafts = FakeCraftRepository()
        crafts.crafts.value = listOf(
            com.aktawind.monnoel.core.model.Craft(
                "couronne",
                "Couronne",
                null,
                com.aktawind.monnoel.core.model.CraftCategory.DECORATION,
                "",
                "",
                t,
                t,
            ),
        )
        crafts.years.value = listOf(CraftYear("cy", "a", "couronne", CraftStatus.DONE, "photos/r.jpg", t))
        val photos = FakePhotos()
        val ids = SequentialIds()
        val time = FixedTime()
        val count = CountCarryOverUseCase(traditions, gifts, advent, meals, crafts)
        assertEquals(5, count("a").size) // pas d'inspiration au programme

        CarryOverUseCase(
            traditions, gifts, advent, DuplicateCalendarUseCase(advent, photos, EditionGuard(editions), time, ids), meals, crafts, photos,
            time, ids,
        )("a", "b", CarryOver.entries.toSet())

        val tradition = traditions.getYear("b", "lutin")!!
        assertEquals(false, tradition.done)
        assertNull(tradition.date)
        assertNull(tradition.memoryPhotoPath)
        assertEquals(6_000, gifts.observeBudgets("b").first().single().amountCents)
        assertEquals(listOf("Tom"), advent.calendars.value.filter { it.editionId == "b" }.map { it.name })
        val meal = meals.meals.value.single { it.editionId == "b" }
        assertNull(meal.date)
        assertEquals(listOf("Tata"), meal.guests)
        val dish = meals.dishes.value.single { it.mealId == meal.id }
        assertEquals(true, dish.toOrder)
        assertEquals(false, dish.ordered)
        assertEquals(CraftStatus.PLANNED, crafts.getYear("b", "couronne")?.status)
        // L'année d'avant ne bouge pas.
        assertEquals(true, traditions.getYear("a", "lutin")?.done)
    }
}
