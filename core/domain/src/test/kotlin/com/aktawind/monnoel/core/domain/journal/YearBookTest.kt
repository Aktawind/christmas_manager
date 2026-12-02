package com.aktawind.monnoel.core.domain.journal

import com.aktawind.monnoel.core.domain.advent.FakeAdventRepository
import com.aktawind.monnoel.core.domain.budget.FakeExpenses
import com.aktawind.monnoel.core.domain.budget.ObserveBudgetsUseCase
import com.aktawind.monnoel.core.domain.edition.FakeEditionRepository
import com.aktawind.monnoel.core.domain.edition.FakePreferences
import com.aktawind.monnoel.core.domain.edition.FixedTime
import com.aktawind.monnoel.core.domain.edition.ObserveEditionsUseCase
import com.aktawind.monnoel.core.domain.gifts.FakeGifts
import com.aktawind.monnoel.core.domain.meals.FakeMealRepository
import com.aktawind.monnoel.core.domain.traditions.FakeCraftRepository
import com.aktawind.monnoel.core.domain.traditions.FakeTraditionRepository
import com.aktawind.monnoel.core.model.ChristmasEdition
import com.aktawind.monnoel.core.model.Craft
import com.aktawind.monnoel.core.model.CraftCategory
import com.aktawind.monnoel.core.model.CraftStatus
import com.aktawind.monnoel.core.model.CraftYear
import com.aktawind.monnoel.core.model.EditionStatus
import com.aktawind.monnoel.core.model.GiftStatus
import com.aktawind.monnoel.core.model.JournalEntry
import com.aktawind.monnoel.core.model.PlannedGift
import com.aktawind.monnoel.core.model.Tradition
import com.aktawind.monnoel.core.model.TraditionCategory
import com.aktawind.monnoel.core.model.TraditionPeriod
import com.aktawind.monnoel.core.model.TraditionYear
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class YearBookTest {
    private val t = Instant.EPOCH

    private fun gift(id: String, edition: String, name: String, price: Long) =
        PlannedGift(id, edition, null, name, null, "Cadeau $id", "", null, price, null, "", "", "", "", null, GiftStatus.GIVEN, t, t)

    @Test
    fun `le livre rassemble l'annee et la compare a la precedente`() = runTest {
        val editions = FakeEditionRepository()
        editions.insert(ChristmasEdition("e25", 2025, EditionStatus.ARCHIVED, null, t, t))
        editions.insert(ChristmasEdition("e26", 2026, EditionStatus.ACTIVE, null, t, t))
        val observeEditions = ObserveEditionsUseCase(editions, FakePreferences())
        val gifts = FakeGifts()
        gifts.items.value =
            listOf(
                gift("a", "e26", "Tom", 1_000),
                gift("b", "e26", "Léa", 2_000),
                gift("c", "e26", "Léa", 500),
                gift("d", "e25", "Léa", 900),
            )
        val advent = FakeAdventRepository()
        val meals = FakeMealRepository()
        val traditions = FakeTraditionRepository()
        traditions.traditions.value =
            listOf(Tradition("tr", "Lutin", null, TraditionCategory.HOME, TraditionPeriod.ADVENT, emptySet(), "", false, t, t))
        traditions.years.value = listOf(TraditionYear("ty", "e26", "tr", true, "photos/l.jpg", "Magique", t))
        val crafts = FakeCraftRepository()
        crafts.crafts.value = listOf(Craft("c", "Couronne", null, CraftCategory.DECORATION, "", "", t, t))
        crafts.years.value =
            listOf(
                CraftYear("cy", "e26", "c", CraftStatus.DONE, "photos/r.jpg", t),
                CraftYear("cy2", "e25", "c", CraftStatus.PLANNED, null, t),
            )
        val journal = FakeJournalRepository()
        journal.entries.value = listOf(
            JournalEntry("j0", "e26", "Sapin", null, false, listOf("photos/sapin.jpg"), t, t),
            JournalEntry("j", "e26", "Neige !", null, true, listOf("photos/neige.jpg"), t, t),
        )
        val persons = com.aktawind.monnoel.core.domain.gifts.FakePersons()
        persons.items.value = listOf(
            com.aktawind.monnoel.core.model.Person("p1", "Léa", "", null, "", "", t, t),
            com.aktawind.monnoel.core.model.Person("p2", "Mamie", "", null, "", "", t, t),
        )
        val whispers = com.aktawind.monnoel.core.domain.gifts.FakeWhispers()
        whispers.items.value = listOf(
            com.aktawind.monnoel.core.model.WhisperedIdea("w1", "e26", "p1", "Pull", null, "", "p2", "", true, "", t, t),
            com.aktawind.monnoel.core.model.WhisperedIdea("w2", "e26", "p1", "Montre", null, "", null, "Tata", false, "", t, t),
        )
        val budgets = ObserveBudgetsUseCase(observeEditions, gifts, advent, meals, FakeExpenses(), crafts, FixedTime())
        val observe = ObserveYearBookUseCase(
            observeEditions, gifts, advent, meals, com.aktawind.monnoel.core.domain.cooking.FakeCookingRepository(), traditions, crafts,
            journal, budgets, persons, whispers,
        )

        val book = observe("e26").first()!!
        assertEquals(3, book.summary.gifts)
        assertEquals(1, book.summary.traditions)
        assertEquals(1, book.summary.crafts)
        assertEquals(2, book.summary.moments)
        // Couverture par défaut : la photo du moment ⭐ marquant.
        assertEquals("photos/neige.jpg", book.coverPhotoPath)
        // Cadeaux reçus : seulement les idées soufflées reçues, avec « de la part de ».
        assertEquals(listOf("Léa" to listOf(BookReceivedGift("Pull", null, "Mamie"))), book.received)
        assertEquals(3_500, book.summary.spentCents)
        assertEquals(listOf("Léa", "Tom"), book.gifts.map { it.first })
        assertEquals("Magique", book.traditions.single().year.memoryNote)
        // L'année d'avant, pour comparer : un cadeau, aucun bricolage terminé.
        val previous = book.previous!!
        assertEquals(2025, previous.year)
        assertEquals(1, previous.gifts)
        assertEquals(0, previous.crafts)
        assertNull(observe("e25").first()!!.previous)
        assertNull(observe("absent").first())
    }
}
