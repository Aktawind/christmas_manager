package com.aktawind.monnoel.core.domain.journal

import com.aktawind.monnoel.core.domain.advent.AdventRepository
import com.aktawind.monnoel.core.domain.budget.ObserveBudgetsUseCase
import com.aktawind.monnoel.core.domain.cooking.CookingRepository
import com.aktawind.monnoel.core.domain.edition.ObserveEditionsUseCase
import com.aktawind.monnoel.core.domain.meals.MealRepository
import com.aktawind.monnoel.core.domain.repository.PlannedGiftRepository
import com.aktawind.monnoel.core.domain.traditions.CraftRepository
import com.aktawind.monnoel.core.domain.traditions.TraditionRepository
import com.aktawind.monnoel.core.model.AdventBox
import com.aktawind.monnoel.core.model.AdventCalendar
import com.aktawind.monnoel.core.model.BoxStatus
import com.aktawind.monnoel.core.model.ChristmasEdition
import com.aktawind.monnoel.core.model.Craft
import com.aktawind.monnoel.core.model.CraftStatus
import com.aktawind.monnoel.core.model.CraftYear
import com.aktawind.monnoel.core.model.Inspiration
import com.aktawind.monnoel.core.model.JournalEntry
import com.aktawind.monnoel.core.model.Meal
import com.aktawind.monnoel.core.model.MealDish
import com.aktawind.monnoel.core.model.PlannedGift
import com.aktawind.monnoel.core.model.Production
import com.aktawind.monnoel.core.model.Tradition
import com.aktawind.monnoel.core.model.TraditionYear
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Les chiffres d'un Noël, pour le bilan et la comparaison avec l'année d'avant. */
data class YearSummary(
    val year: Int,
    val gifts: Int,
    val calendars: Int,
    val meals: Int,
    val traditions: Int,
    val crafts: Int,
    val moments: Int,
    val spentCents: Long,
)

/** Un calendrier du livre, avec les prénoms de ceux à qui il est destiné. */
data class BookCalendar(val calendar: AdventCalendar, val ready: Int, val forNames: List<String> = emptyList())

data class BookMeal(val meal: Meal, val dishes: List<MealDish>)

data class BookTradition(val tradition: Tradition, val year: TraditionYear)

data class BookCraft(val craft: Craft, val year: CraftYear)

/** Un cadeau reçu : son titre, sa photo et de la part de qui. */
data class BookReceivedGift(val title: String, val photoPath: String?, val from: String)

/** Le livre d'un Noël : le bilan, le journal et tout ce qui s'est passé cette année-là. */
data class YearBook(
    val edition: ChristmasEdition,
    val summary: YearSummary,
    /** Le Noël précédent (le plus proche avant celui-ci), pour comparer. */
    val previous: YearSummary?,
    val journal: List<JournalEntry>,
    /** Cadeaux offerts, par personne (nom figé au moment du cadeau). */
    val gifts: List<Pair<String, List<PlannedGift>>>,
    val calendars: List<BookCalendar>,
    val meals: List<BookMeal>,
    /** Les préparations de la cuisine (biscuits, bûche…), avec leur photo. */
    val productions: List<Production> = emptyList(),
    val traditions: List<BookTradition>,
    val crafts: List<BookCraft>,
    /**
     * La photo de couverture : celle choisie, sinon celle d'un moment ⭐ marquant du journal,
     * sinon la première photo du journal.
     */
    val coverPhotoPath: String? = null,
    /** Cadeaux reçus, par personne qui les a reçus. */
    val received: List<Pair<String, List<BookReceivedGift>>> = emptyList(),
    val inspirations: List<Inspiration>,
)

private data class Kitchen(
    val calendars: List<AdventCalendar>,
    val boxes: List<AdventBox>,
    val meals: List<Meal>,
    val dishes: List<MealDish>,
    val persons: List<com.aktawind.monnoel.core.model.Person>,
)

private data class Memories(
    val traditions: List<Tradition>,
    val traditionYears: List<TraditionYear>,
    val crafts: List<Craft>,
    val craftYears: List<CraftYear>,
    val journal: List<JournalEntry>,
)

class ObserveYearBookUseCase @Inject constructor(
    private val observeEditions: ObserveEditionsUseCase,
    private val gifts: PlannedGiftRepository,
    private val advent: AdventRepository,
    private val meals: MealRepository,
    private val cooking: CookingRepository,
    private val traditions: TraditionRepository,
    private val crafts: CraftRepository,
    private val journal: JournalRepository,
    private val observeBudgets: ObserveBudgetsUseCase,
    private val persons: com.aktawind.monnoel.core.domain.repository.PersonRepository,
    private val whispers: com.aktawind.monnoel.core.domain.gifts.WhisperRepository,
) {
    operator fun invoke(editionId: String): Flow<YearBook?> {
        val kitchen = combine(
            advent.observeAllCalendars(),
            advent.observeAllBoxes(),
            meals.observeAllMeals(),
            meals.observeAllDishes(),
            persons.observePersons(),
        ) { c, b, m, d, p -> Kitchen(c, b, m, d, p) }
        val memories = combine(
            traditions.observeTraditions(),
            traditions.observeAllYears(),
            crafts.observeCrafts(),
            crafts.observeYears(),
            journal.observeEntries(),
        ) { t, ty, c, cy, j -> Memories(t, ty, c, cy, j) }
        val inspirations = combine(
            traditions.observeInspirations(),
            traditions.observeInspirationYears(editionId),
            cooking.observeAllProductions(),
            whispers.observeWhispers(editionId),
        ) { list, years, productions, w ->
            val done = years.filter { it.done }.map { it.inspirationId }.toSet()
            Triple(list.filter { it.id in done }, productions.filter { it.editionId == editionId }, w.filter { it.received })
        }
        return combine(
            observeEditions(),
            gifts.observeAllGifts(),
            combine(kitchen, memories) { k, m -> k to m },
            inspirations,
            observeBudgets(),
        ) { editionState, allGifts, (k, m), (seen, productions, receivedGifts), budgets ->
            val edition = editionState.editions.firstOrNull { it.id == editionId } ?: return@combine null
            val spent = budgets.history.associate { it.editionId to it.spentCents }
            fun summary(e: ChristmasEdition) = YearSummary(
                year = e.year,
                gifts = allGifts.count { it.editionId == e.id },
                calendars = k.calendars.count { it.editionId == e.id },
                meals = k.meals.count { it.editionId == e.id },
                traditions = m.traditionYears.count { it.editionId == e.id && it.done },
                crafts = m.craftYears.count { it.editionId == e.id && it.status == CraftStatus.DONE },
                moments = m.journal.count { it.editionId == e.id },
                spentCents = spent[e.id] ?: 0,
            )
            val previous = editionState.editions.filter { it.year < edition.year }.maxByOrNull { it.year }
            val traditionsById = m.traditions.associateBy { it.id }
            val craftsById = m.crafts.associateBy { it.id }
            val dishesByMeal = k.dishes.groupBy { it.mealId }
            YearBook(
                edition = edition,
                summary = summary(edition),
                previous = previous?.let { summary(it) },
                coverPhotoPath = edition.coverPhotoPath
                    ?: m.journal.filter { it.editionId == editionId && it.starred }.firstNotNullOfOrNull { it.photoPaths.firstOrNull() }
                    ?: m.journal.filter { it.editionId == editionId }.firstNotNullOfOrNull { it.photoPaths.firstOrNull() },
                journal = m.journal.filter { it.editionId == editionId }.inBookOrder(),
                gifts = allGifts.filter { it.editionId == editionId }
                    .groupBy { it.recipientName }
                    .toList()
                    .sortedBy { it.first.lowercase() },
                calendars = k.calendars.filter { it.editionId == editionId }.map { c ->
                    BookCalendar(
                        c,
                        k.boxes.count { it.calendarId == c.id && it.status == BoxStatus.READY },
                        k.persons.filter { it.id in c.personIds }.map { it.firstName.ifBlank { it.displayName } }.sorted(),
                    )
                },
                meals = k.meals.filter { it.editionId == editionId }
                    .sortedBy { it.date ?: LocalDate.MAX }
                    .map {
                        BookMeal(it, dishesByMeal[it.id].orEmpty().sortedWith(compareBy({ d -> d.course.ordinal }, { d -> d.sortOrder })))
                    },
                received = receivedGifts.groupBy { it.recipientId }
                    .mapNotNull { (id, list) ->
                        val names = k.persons.associate { p -> p.id to p.displayName }
                        val name = names[id] ?: return@mapNotNull null
                        name to
                            list.map { g -> BookReceivedGift(g.title, g.photoPath, g.givenToPersonId?.let(names::get) ?: g.givenToName) }
                    }
                    .sortedBy { it.first.lowercase() },
                productions = productions,
                traditions = m.traditionYears.filter { it.editionId == editionId && it.done }
                    .mapNotNull { y -> traditionsById[y.traditionId]?.let { BookTradition(it, y) } }
                    .sortedBy { it.year.date ?: LocalDate.MAX },
                crafts = m.craftYears.filter { it.editionId == editionId && it.status == CraftStatus.DONE }
                    .mapNotNull { y -> craftsById[y.craftId]?.let { BookCraft(it, y) } },
                inspirations = seen,
            )
        }
    }
}
